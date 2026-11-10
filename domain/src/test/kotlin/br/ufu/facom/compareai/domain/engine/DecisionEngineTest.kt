package br.ufu.facom.compareai.domain.engine

import br.ufu.facom.compareai.domain.model.Category
import br.ufu.facom.compareai.domain.model.Criterion
import br.ufu.facom.compareai.domain.model.Product
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DecisionEngineTest {
    private val engine = DecisionEngine()

    @Test
    fun `cenario do enunciado ranqueia C E A D B com posicoes de 1 a 5`() {
        val category = referenceCategory()
        val outcome = engine.evaluate(category, ReferenceScenario.pairwise, emptyMap())

        assertEquals(listOf("C", "E", "A", "D", "B"), outcome.ranking.map { it.product.id })
        assertEquals(listOf(1, 2, 3, 4, 5), outcome.ranking.map { it.rankPosition })
        assertEquals(0.8419, outcome.ranking.first().closenessCoefficient, 0.00005)
        assertEquals(0.0266, outcome.ranking.first().distanceToIdeal, 0.00005)
        assertEquals(0.1418, outcome.ranking.first().distanceToAntiIdeal, 0.00005)
    }

    @Test
    fun `valor editado pelo usuario substitui o do dataset`() {
        val category = referenceCategory()
        // B passa a ter a melhor CPU e RAM de longe.
        val edits = mapOf("B" to mapOf("c1" to 20000.0, "c2" to 64.0))
        val outcome = engine.evaluate(category, ReferenceScenario.pairwise, edits)

        assertEquals("B", outcome.ranking.first().product.id)
        assertEquals(20000.0, outcome.ranking.first().product.values["c1"])
    }

    @Test
    fun `julgamentos inconsistentes bloqueiam o TOPSIS`() {
        val category = referenceCategory()
        val bad = ReferenceScenario.pairwise.map { it.toMutableList() }
        bad[0][1] = 9.0
        bad[1][0] = 1.0 / 9
        bad[0][7] = 1.0 / 9
        bad[7][0] = 9.0
        val e = assertFailsWith<InconsistentJudgmentsException> { engine.evaluate(category, bad, emptyMap()) }
        assertEquals(false, e.ahp.consistent)
    }

    private fun referenceCategory(): Category {
        val criteria = ReferenceScenario.types.mapIndexed { j, t -> Criterion("c$j", "C$j", "u", t, "") }
        val products = ReferenceScenario.decision.mapIndexed { i, row ->
            Product("ABCDE"[i].toString(), "Produto ${"ABCDE"[i]}", "", "", "", null, row.mapIndexed { j, v -> "c$j" to v }.toMap())
        }

        return Category("ref", "Referência", "", "laptop", "#000000", criteria, ReferenceScenario.pairwise, products)
    }
}
