package br.ufu.facom.compareai.domain.engine

import br.ufu.facom.compareai.domain.model.Category

data class ValidationReport(
    val valid: List<Category>,
    /** Categoria descartada (id ou posição) -> motivo. */
    val rejected: Map<String, String>,
)

/** Confere a coerência de cada categoria do dataset antes de ela chegar à tela. */
class DatasetValidator(private val ahpEngine: AhpEngine = AhpEngine()) {

    fun validate(categories: List<Category>): ValidationReport {
        val valid = mutableListOf<Category>()
        val rejected = linkedMapOf<String, String>()
        val seen = mutableSetOf<String>()
        categories.forEachIndexed { index, category ->
            val key = category.id.ifBlank { "#$index" }
            val problem = problemOf(category) ?: if (!seen.add(category.id)) "id de categoria repetido" else null
            if (problem == null) valid += category else rejected[key] = problem
        }

        return ValidationReport(valid = valid, rejected = rejected)
    }

    private fun problemOf(c: Category): String? {
        val n = c.criteria.size
        val criterionIds = c.criteria.map { it.id }
        val productIds = c.products.map { it.id }

        return when {
            c.id.isBlank() || c.name.isBlank() -> "categoria sem id ou nome"
            n !in 1..AhpEngine.MAX_CRITERIA -> "número de critérios fora de 1 a ${AhpEngine.MAX_CRITERIA}: $n"
            criterionIds.toSet().size != n -> "id de critério repetido"
            c.products.size < 2 -> "menos de 2 produtos"
            productIds.toSet().size != productIds.size -> "id de produto repetido"
            c.pairwiseMatrix.size != n || c.pairwiseMatrix.any { it.size != n } -> "matriz pareada não é $n x $n"
            else -> productProblem(c) ?: matrixProblem(c)
        }
    }

    private fun productProblem(c: Category): String? {
        for (p in c.products) {
            for (criterion in c.criteria) {
                val v = p.values[criterion.id] ?: return "produto ${p.id} sem valor para ${criterion.id}"
                if (!v.isFinite() || v < 0.0) return "produto ${p.id} com valor inválido em ${criterion.id}"
            }
        }

        return null
    }

    private fun matrixProblem(c: Category): String? =
        try {
            val r = ahpEngine.calculate(c.pairwiseMatrix)
            if (r.consistent) null else "matriz sugerida inconsistente (RC = ${"%.3f".format(r.cr)})"
        } catch (e: IllegalArgumentException) {
            e.message ?: "matriz pareada inválida"
        }
}
