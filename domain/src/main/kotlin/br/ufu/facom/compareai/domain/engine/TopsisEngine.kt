package br.ufu.facom.compareai.domain.engine

import br.ufu.facom.compareai.domain.model.CriterionType
import kotlin.math.sqrt

data class TopsisResult(
    val normalized: List<List<Double>>,
    val weighted: List<List<Double>>,
    val idealPositive: List<Double>,
    val idealNegative: List<Double>,
    val distancePositive: List<Double>,
    val distanceNegative: List<Double>,
    val closeness: List<Double>,
    /** Índices das alternativas em ordem decrescente de C*; empate mantém a ordem de entrada. */
    val ranking: List<Int>,
)

/**
 * Fase 2 do método híbrido: ranqueia alternativas pela proximidade às soluções ideais.
 *
 * r_ij = x_ij / sqrt(Σ_k x_kj²), v_ij = w_j r_ij, S± = distância euclidiana a A±, C* = S- / (S+ + S-).
 */
class TopsisEngine {

    /** @throws IllegalArgumentException com menos de 2 alternativas, tamanhos divergentes ou valor negativo ou não finito. */
    fun rank(decision: List<List<Double>>, weights: List<Double>, types: List<CriterionType>): TopsisResult {
        val m = decision.size
        require(m >= 2) { "São necessárias ao menos 2 alternativas; há $m." }
        val n = weights.size
        require(n >= 1) { "É necessário ao menos 1 critério." }
        require(types.size == n) { "Nº de tipos (${types.size}) deve ser igual ao nº de pesos ($n)." }
        decision.forEachIndexed { i, row ->
            require(row.size == n) { "A alternativa $i tem ${row.size} valores; esperado $n." }
            row.forEachIndexed { j, v ->
                require(v.isFinite() && v >= 0.0) { "Valor inválido na alternativa $i, critério $j: $v." }
            }
        }

        val norms = (0 until n).map { j -> sqrt(decision.sumOf { it[j] * it[j] }) }
        val normalized = decision.map { row -> row.mapIndexed { j, x -> if (norms[j] == 0.0) 0.0 else x / norms[j] } }
        val weighted = normalized.map { row -> row.mapIndexed { j, r -> weights[j] * r } }

        val idealPositive = (0 until n).map { j ->
            val col = weighted.map { it[j] }
            if (types[j] == CriterionType.BENEFIT) col.max() else col.min()
        }
        val idealNegative = (0 until n).map { j ->
            val col = weighted.map { it[j] }
            if (types[j] == CriterionType.BENEFIT) col.min() else col.max()
        }

        val distancePositive = weighted.map { distance(it, idealPositive) }
        val distanceNegative = weighted.map { distance(it, idealNegative) }
        val closeness = (0 until m).map { i ->
            val sum = distancePositive[i] + distanceNegative[i]
            // decision: empate total vale 0,5 (indiferença), não 0.
            if (sum == 0.0) 0.5 else distanceNegative[i] / sum
        }
        val ranking = (0 until m).sortedByDescending { closeness[it] }

        return TopsisResult(
            normalized = normalized,
            weighted = weighted,
            idealPositive = idealPositive,
            idealNegative = idealNegative,
            distancePositive = distancePositive,
            distanceNegative = distanceNegative,
            closeness = closeness,
            ranking = ranking,
        )
    }

    private fun distance(a: List<Double>, b: List<Double>): Double =
        sqrt(a.indices.sumOf { (a[it] - b[it]) * (a[it] - b[it]) })
}
