package br.ufu.facom.compareai.domain.engine

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow

/** Como derivar o vetor de pesos da matriz pareada. */
enum class WeightMethod {
    /** w_i = (Π_j a_ij)^(1/n) normalizado. Padrão: reproduz os números do enunciado. */
    GEOMETRIC_MEAN,

    /** Normaliza cada coluna pela soma e tira a média de cada linha. */
    COLUMN_NORMALIZATION,
}

/** Julgamento que mais destoa dos pesos, e o valor da escala de Saaty que mais reduz o CR nesse par. */
data class RevisionHint(
    val row: Int,
    val column: Int,
    val currentValue: Double,
    val suggestedValue: Double,
)

data class AhpResult(
    val weights: List<Double>,
    val lambdaMax: Double,
    val ci: Double,
    val ri: Double,
    val cr: Double,
    val consistent: Boolean,
    val revisionHint: RevisionHint?,
)

/**
 * Fase 1 do método híbrido: pesos dos critérios a partir da matriz de comparação pareada
 * (escala de Saaty) e validação da consistência lógica.
 *
 * λmax = (1/n) Σ (A·w)_i / w_i, CI = (λmax - n)/(n - 1), CR = CI/RI, consistente se CR ≤ 0,10.
 */
class AhpEngine {

    /** @throws IllegalArgumentException se a matriz não for quadrada, recíproca, positiva, com diagonal 1 e n ≤ 10. */
    fun calculate(matrix: List<List<Double>>, method: WeightMethod = WeightMethod.GEOMETRIC_MEAN): AhpResult {
        validate(matrix)
        val core = consistency(matrix, method)
        val hint = if (core.consistent) null else revisionHint(matrix, core.weights, method)

        return core.copy(revisionHint = hint)
    }

    private fun consistency(a: List<List<Double>>, method: WeightMethod): AhpResult {
        val n = a.size
        val w = weights(a, method)
        val aw = DoubleArray(n) { i -> (0 until n).sumOf { j -> a[i][j] * w[j] } }
        val lambdaMax = (0 until n).sumOf { i -> aw[i] / w[i] } / n
        val ci = if (n > 1) (lambdaMax - n) / (n - 1) else 0.0
        val ri = RANDOM_INDEX.getValue(n)
        val cr = if (ri == 0.0) 0.0 else ci / ri

        return AhpResult(
            weights = w,
            lambdaMax = lambdaMax,
            ci = ci,
            ri = ri,
            cr = cr,
            consistent = cr <= CONSISTENCY_THRESHOLD,
            revisionHint = null,
        )
    }

    private fun weights(a: List<List<Double>>, method: WeightMethod): List<Double> {
        val n = a.size

        return when (method) {
            WeightMethod.GEOMETRIC_MEAN -> {
                val gm = a.map { row -> row.fold(1.0) { acc, v -> acc * v }.pow(1.0 / n) }
                val sum = gm.sum()
                gm.map { it / sum }
            }

            WeightMethod.COLUMN_NORMALIZATION -> {
                val colSums = (0 until n).map { j -> (0 until n).sumOf { i -> a[i][j] } }
                (0 until n).map { i -> (0 until n).sumOf { j -> a[i][j] / colSums[j] } / n }
            }
        }
    }

    private fun revisionHint(a: List<List<Double>>, w: List<Double>, method: WeightMethod): RevisionHint {
        val n = a.size
        var worst = 0 to 1
        var worstDeviation = -1.0
        for (i in 0 until n) {
            for (j in i + 1 until n) {
                val deviation = abs(ln(a[i][j]) - ln(w[i] / w[j]))
                if (deviation > worstDeviation) {
                    worstDeviation = deviation
                    worst = i to j
                }
            }
        }

        val (row, col) = worst
        val best = SAATY_VALUES.minBy { candidate ->
            val trial = a.map { it.toMutableList() }
            trial[row][col] = candidate
            trial[col][row] = 1.0 / candidate
            consistency(trial, method).cr
        }

        return RevisionHint(
            row = row,
            column = col,
            currentValue = a[row][col],
            suggestedValue = best,
        )
    }

    private fun validate(a: List<List<Double>>) {
        val n = a.size
        require(n in 1..MAX_CRITERIA) { "A matriz deve ter de 1 a $MAX_CRITERIA critérios; tem $n." }
        require(a.all { it.size == n }) { "A matriz de comparação deve ser quadrada ($n x $n)." }
        for (i in 0 until n) {
            for (j in 0 until n) {
                val v = a[i][j]
                require(v.isFinite() && v > 0.0) { "Valor inválido na posição [$i][$j]: $v (deve ser positivo)." }
            }
            require(abs(a[i][i] - 1.0) < TOLERANCE) { "A diagonal deve ser 1; posição [$i][$i] vale ${a[i][i]}." }
        }
        for (i in 0 until n) {
            for (j in i + 1 until n) {
                require(abs(a[i][j] * a[j][i] - 1.0) < TOLERANCE) {
                    "Matriz não recíproca na posição [$i][$j]: ${a[i][j]} e [$j][$i]: ${a[j][i]}."
                }
            }
        }
    }

    companion object {
        const val CONSISTENCY_THRESHOLD = 0.10
        const val MAX_CRITERIA = 10
        private const val TOLERANCE = 1e-6

        /** Índice Aleatório de Saaty por tamanho da matriz. */
        val RANDOM_INDEX: Map<Int, Double> = mapOf(
            1 to 0.0,
            2 to 0.0,
            3 to 0.58,
            4 to 0.90,
            5 to 1.12,
            6 to 1.24,
            7 to 1.32,
            8 to 1.41,
            9 to 1.45,
            10 to 1.49,
        )

        /** Os 17 valores da escala de Saaty, de 1/9 a 9. */
        val SAATY_VALUES: List<Double> = (9 downTo 2).map { 1.0 / it } + (1..9).map { it.toDouble() }

        /** Monta a matriz completa a partir do triângulo superior, com diagonal 1 e recíprocos. */
        fun fromUpperTriangle(n: Int, upper: Map<Pair<Int, Int>, Double>): List<List<Double>> =
            List(n) { i ->
                List(n) { j ->
                    when {
                        i == j -> 1.0
                        i < j -> upper[i to j] ?: 1.0
                        else -> 1.0 / (upper[j to i] ?: 1.0)
                    }
                }
            }
    }
}
