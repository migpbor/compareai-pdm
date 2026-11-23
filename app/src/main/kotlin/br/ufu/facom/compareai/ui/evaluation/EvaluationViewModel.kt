package br.ufu.facom.compareai.ui.evaluation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.ufu.facom.compareai.domain.engine.AhpEngine
import br.ufu.facom.compareai.domain.engine.AhpResult
import br.ufu.facom.compareai.domain.engine.DecisionEngine
import br.ufu.facom.compareai.domain.engine.EvaluationOutcome
import br.ufu.facom.compareai.domain.engine.InconsistentJudgmentsException
import br.ufu.facom.compareai.domain.engine.WeightMethod
import br.ufu.facom.compareai.domain.model.Category
import br.ufu.facom.compareai.domain.repository.CategoryRepository
import br.ufu.facom.compareai.ui.components.formatInput
import br.ufu.facom.compareai.ui.components.parseDecimal
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Par (i, j) do triângulo superior, com i < j. */
typealias CriteriaPair = Pair<Int, Int>

/** Célula da matriz de decisão: id do produto e id do critério. */
typealias Cell = Pair<String, String>

data class EvaluationUiState(
    val category: Category? = null,
    /** Julgamentos do triângulo superior: a_ij para i < j. */
    val judgments: Map<CriteriaPair, Double> = emptyMap(),
    val ahp: AhpResult? = null,
    /** Julgamentos que geraram [ahp]; diferente de [judgments] enquanto o recálculo não termina. */
    val ahpJudgments: Map<CriteriaPair, Double>? = null,
    val ahpError: String? = null,
    /** Texto digitado em cada célula, para não perder o que o usuário escreveu. */
    val inputs: Map<Cell, String> = emptyMap(),
    val invalidCells: Set<Cell> = emptySet(),
    val processing: Boolean = false,
    val processError: String? = null,
    val outcome: EvaluationOutcome? = null,
    /** Pesos pela normalização de colunas, só para a comparação da tela de análise. */
    val columnWeights: List<Double>? = null,
) {
    val canLeaveAhp: Boolean get() = ahp?.consistent == true && ahpJudgments == judgments
    val canLeaveScores: Boolean get() = category != null && invalidCells.isEmpty()
    val canProcess: Boolean get() = canLeaveAhp && canLeaveScores && !processing
}

/**
 * Estado compartilhado do fluxo de avaliação (AHP, notas, resumo, ranking, análise), com escopo no grafo aninhado.
 * Cálculo roda em [compute], fora da Main.
 */
class EvaluationViewModel(
    repository: CategoryRepository,
    private val categoryId: String,
    private val ahpEngine: AhpEngine,
    private val decisionEngine: DecisionEngine,
    private val compute: CoroutineDispatcher = Dispatchers.Default,
) : ViewModel() {

    private val _state = MutableStateFlow(EvaluationUiState())
    val state: StateFlow<EvaluationUiState> = _state.asStateFlow()

    private var ahpJob: Job? = null

    init {
        viewModelScope.launch {
            val category = repository.state
                .map { s -> s.categories.firstOrNull { it.id == categoryId } }
                .filterNotNull()
                .first()
            start(category)
        }
    }

    private fun start(category: Category) {
        _state.value = EvaluationUiState(
            category = category,
            judgments = suggestedJudgments(category),
            inputs = category.products.flatMap { p ->
                category.criteria.map { c -> (p.id to c.id) to (p.values[c.id]?.formatInput() ?: "") }
            }.toMap(),
        )
        _state.update { it.copy(invalidCells = invalidCells(it)) }
        recalculateAhp()
    }

    fun setJudgment(i: Int, j: Int, value: Double) {
        val pair = if (i < j) i to j else j to i
        val stored = if (i < j) value else 1.0 / value
        _state.update { it.copy(judgments = it.judgments + (pair to stored), outcome = null) }
        recalculateAhp()
    }

    fun restoreSuggestion() {
        val category = _state.value.category ?: return
        _state.update { it.copy(judgments = suggestedJudgments(category), outcome = null) }
        recalculateAhp()
    }

    fun applyHint() {
        val hint = _state.value.ahp?.revisionHint ?: return
        setJudgment(hint.row, hint.column, hint.suggestedValue)
    }

    fun setValue(productId: String, criterionId: String, text: String) {
        _state.update { s ->
            val next = s.copy(inputs = s.inputs + ((productId to criterionId) to text), outcome = null)
            next.copy(invalidCells = invalidCells(next))
        }
    }

    /** Roda o método híbrido e chama [onDone] na Main quando houver resultado. */
    fun process(onDone: () -> Unit = {}) {
        val s = _state.value
        val category = s.category ?: return
        if (!s.canProcess) return
        _state.update { it.copy(processing = true, processError = null) }
        viewModelScope.launch {
            val result = withContext(compute) {
                runCatching {
                    val matrix = AhpEngine.fromUpperTriangle(category.criteria.size, s.judgments)
                    val values = s.inputs.entries
                        .groupBy({ it.key.first }, { it.key.second to (parseDecimal(it.value) ?: error("valor inválido")) })
                        .mapValues { (_, v) -> v.toMap() }
                    val outcome = decisionEngine.evaluate(category, matrix, values)
                    val columns = ahpEngine.calculate(matrix, WeightMethod.COLUMN_NORMALIZATION).weights
                    outcome to columns
                }
            }
            result
                .onSuccess { (outcome, columns) ->
                    val current = _state.value
                    // Entrada mudou durante o cálculo: o resultado não vale mais.
                    if (current.judgments != s.judgments || current.inputs != s.inputs) {
                        _state.update { it.copy(processing = false) }
                        return@onSuccess
                    }
                    _state.update { it.copy(processing = false, outcome = outcome, columnWeights = columns) }
                    onDone()
                }
                .onFailure { e ->
                    val message = when (e) {
                        is InconsistentJudgmentsException -> e.message
                        else -> "Não foi possível processar: ${e.message}"
                    }
                    _state.update { it.copy(processing = false, processError = message) }
                }
        }
    }

    private fun recalculateAhp() {
        val s = _state.value
        val category = s.category ?: return
        val judgments = s.judgments
        ahpJob?.cancel()
        ahpJob = viewModelScope.launch {
            val result = withContext(compute) {
                runCatching { ahpEngine.calculate(AhpEngine.fromUpperTriangle(category.criteria.size, judgments)) }
            }
            _state.update { current ->
                if (current.judgments != judgments) {
                    current
                } else {
                    current.copy(
                        ahp = result.getOrNull(),
                        ahpJudgments = judgments,
                        ahpError = result.exceptionOrNull()?.message,
                    )
                }
            }
        }
    }

    private fun invalidCells(s: EvaluationUiState): Set<Cell> =
        s.inputs.filterValues { text -> parseDecimal(text)?.let { it < 0.0 } ?: true }.keys

    private fun suggestedJudgments(category: Category): Map<CriteriaPair, Double> {
        val m = category.pairwiseMatrix
        val n = category.criteria.size

        return buildMap {
            for (i in 0 until n) for (j in i + 1 until n) put(i to j, m[i][j])
        }
    }
}
