package br.ufu.facom.compareai.domain.engine

import br.ufu.facom.compareai.domain.model.Category
import br.ufu.facom.compareai.domain.model.DecisionResult
import br.ufu.facom.compareai.domain.model.Product

/** Julgamentos com CR acima de 0,10: os pesos não podem ir para o TOPSIS. */
class InconsistentJudgmentsException(val ahp: AhpResult) :
    IllegalStateException("Julgamentos inconsistentes (RC = ${"%.4f".format(ahp.cr)} > 0,10). Revise a matriz.")

data class EvaluationOutcome(
    val ahp: AhpResult,
    val topsis: TopsisResult,
    val ranking: List<DecisionResult>,
)

/** Integra as duas fases: AHP valida e pondera, TOPSIS ranqueia. */
class DecisionEngine(
    private val ahpEngine: AhpEngine = AhpEngine(),
    private val topsisEngine: TopsisEngine = TopsisEngine(),
) {

    /**
     * @param pairwise matriz pareada dos critérios da categoria, na ordem de [Category.criteria].
     * @param values valor de cada produto por critério: produto id -> critério id -> valor.
     * @throws InconsistentJudgmentsException se CR > 0,10.
     */
    fun evaluate(category: Category, pairwise: List<List<Double>>, values: Map<String, Map<String, Double>>): EvaluationOutcome {
        val ahp = ahpEngine.calculate(pairwise)
        if (!ahp.consistent) throw InconsistentJudgmentsException(ahp)

        val products = category.products
        val decision = products.map { product ->
            category.criteria.map { criterion ->
                values[product.id]?.get(criterion.id)
                    ?: product.values[criterion.id]
                    ?: throw IllegalArgumentException("Falta o valor de ${criterion.name} para ${product.name}.")
            }
        }
        val topsis = topsisEngine.rank(decision, ahp.weights, category.criteria.map { it.type })
        val ranking = topsis.ranking.mapIndexed { position, index ->
            DecisionResult(
                product = products[index].withValues(category, decision[index]),
                distanceToIdeal = topsis.distancePositive[index],
                distanceToAntiIdeal = topsis.distanceNegative[index],
                closenessCoefficient = topsis.closeness[index],
                rankPosition = position + 1,
            )
        }

        return EvaluationOutcome(ahp = ahp, topsis = topsis, ranking = ranking)
    }

    private fun Product.withValues(category: Category, row: List<Double>): Product =
        copy(values = category.criteria.mapIndexed { j, c -> c.id to row[j] }.toMap())
}
