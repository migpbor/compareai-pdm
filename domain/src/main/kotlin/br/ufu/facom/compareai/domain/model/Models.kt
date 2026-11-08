package br.ufu.facom.compareai.domain.model

/** Natureza do critério: benefício (maior é melhor) ou custo (menor é melhor). */
enum class CriterionType { BENEFIT, COST }

data class Criterion(
    val id: String,
    val name: String,
    val unit: String,
    val type: CriterionType,
    val description: String,
) {
    /** Critério de nota de 1 a 10, editado por seletor em vez de campo livre. */
    val isScore: Boolean get() = unit.startsWith("nota", ignoreCase = true)
}

/** Alternativa avaliada. [values] guarda o valor bruto de cada critério, pela chave do id do critério. */
data class Product(
    val id: String,
    val name: String,
    val model: String,
    val manufacturer: String,
    val description: String,
    val imageUrl: String?,
    val values: Map<String, Double>,
)

data class Category(
    val id: String,
    val name: String,
    val description: String,
    val icon: String,
    val color: String,
    val criteria: List<Criterion>,
    val pairwiseMatrix: List<List<Double>>,
    val products: List<Product>,
)

/** Resultado de uma alternativa no método híbrido, no formato do enunciado. */
data class DecisionResult(
    val product: Product,
    val distanceToIdeal: Double,
    val distanceToAntiIdeal: Double,
    val closenessCoefficient: Double,
    val rankPosition: Int,
)
