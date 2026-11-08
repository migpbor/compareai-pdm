package br.ufu.facom.compareai.domain.engine

import br.ufu.facom.compareai.domain.model.Category
import br.ufu.facom.compareai.domain.model.Criterion
import br.ufu.facom.compareai.domain.model.CriterionType
import br.ufu.facom.compareai.domain.model.Product
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DatasetValidatorTest {
    private val validator = DatasetValidator()

    @Test
    fun `categoria valida passa`() {
        val r = validator.validate(listOf(category("ok")))
        assertEquals(listOf("ok"), r.valid.map { it.id })
        assertTrue(r.rejected.isEmpty())
    }

    @Test
    fun `categoria incoerente e descartada e as outras ficam`() {
        val noValue = category("sem_valor").let { c ->
            c.copy(products = c.products.map { it.copy(values = it.values - "c1") })
        }
        val badMatrix = category("matriz").copy(pairwiseMatrix = listOf(listOf(1.0)))
        val inconsistent = category("inconsistente").copy(
            pairwiseMatrix = listOf(
                listOf(1.0, 9.0, 1.0 / 9),
                listOf(1.0 / 9, 1.0, 9.0),
                listOf(9.0, 1.0 / 9, 1.0),
            ),
        )
        val dupCriterion = category("dup").let { c -> c.copy(criteria = c.criteria.map { it.copy(id = "c0") }) }
        val onlyOne = category("um").let { c -> c.copy(products = c.products.take(1)) }

        val r = validator.validate(listOf(category("ok"), noValue, badMatrix, inconsistent, dupCriterion, onlyOne, category("ok")))

        assertEquals(listOf("ok"), r.valid.map { it.id })
        assertEquals(setOf("sem_valor", "matriz", "inconsistente", "dup", "um", "ok"), r.rejected.keys)
        assertTrue(r.rejected.getValue("ok").contains("repetido"))
    }

    private fun category(id: String): Category {
        val criteria = (0 until 3).map { Criterion("c$it", "C$it", "u", CriterionType.BENEFIT, "") }
        val products = (0 until 2).map { i -> Product("p$i", "P$i", "", "", "", null, criteria.associate { it.id to (i + 1.0) }) }
        val matrix = List(3) { List(3) { 1.0 } }

        return Category(id, "Cat $id", "", "laptop", "#000000", criteria, matrix, products)
    }
}
