package br.ufu.facom.compareai.domain.engine

import br.ufu.facom.compareai.domain.model.CriterionType.BENEFIT
import br.ufu.facom.compareai.domain.model.CriterionType.COST
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TopsisEngineTest {
    private val engine = TopsisEngine()
    private val ahp = AhpEngine()

    @Test
    fun `cenario do enunciado reproduz distancias, C estrela e ordem`() {
        val w = ahp.calculate(ReferenceScenario.pairwise).weights
        val r = engine.rank(ReferenceScenario.decision, w, ReferenceScenario.types)

        for (i in 0 until 5) {
            assertEquals(ReferenceScenario.sPlus[i], r.distancePositive[i], 0.00005, "S+ $i")
            assertEquals(ReferenceScenario.sMinus[i], r.distanceNegative[i], 0.00005, "S- $i")
            assertEquals(ReferenceScenario.closeness[i], r.closeness[i], 0.00005, "C* $i")
        }
        assertEquals(ReferenceScenario.rankingIndices, r.ranking)
    }

    @Test
    fun `ideais respeitam beneficio e custo`() {
        val w = ahp.calculate(ReferenceScenario.pairwise).weights
        val r = engine.rank(ReferenceScenario.decision, w, ReferenceScenario.types)
        val price = r.weighted.map { it[0] }
        val cpu = r.weighted.map { it[1] }

        assertEquals(price.min(), r.idealPositive[0])
        assertEquals(price.max(), r.idealNegative[0])
        assertEquals(cpu.max(), r.idealPositive[1])
        assertEquals(cpu.min(), r.idealNegative[1])
    }

    @Test
    fun `normalizacao vetorial tem norma 1 por coluna`() {
        val r = engine.rank(ReferenceScenario.decision, List(8) { 0.125 }, ReferenceScenario.types)
        for (j in 0 until 8) {
            assertEquals(1.0, r.normalized.sumOf { it[j] * it[j] }, 1e-12)
        }
    }

    @Test
    fun `trocar custo por beneficio no criterio dominante inverte o primeiro lugar`() {
        val x = listOf(listOf(10.0, 5.0), listOf(1.0, 5.0))
        val w = listOf(0.9, 0.1)
        assertEquals(0, engine.rank(x, w, listOf(BENEFIT, BENEFIT)).ranking.first())
        assertEquals(1, engine.rank(x, w, listOf(COST, BENEFIT)).ranking.first())
    }

    @Test
    fun `alternativas identicas empatam em meio e mantem a ordem de entrada`() {
        val x = List(3) { listOf(5.0, 2.0) }
        val r = engine.rank(x, listOf(0.5, 0.5), listOf(BENEFIT, COST))
        r.closeness.forEach { assertEquals(0.5, it, 1e-12) }
        assertEquals(listOf(0, 1, 2), r.ranking)
    }

    @Test
    fun `coluna toda zero nao gera NaN`() {
        val x = listOf(listOf(0.0, 3.0), listOf(0.0, 1.0))
        val r = engine.rank(x, listOf(0.5, 0.5), listOf(BENEFIT, BENEFIT))
        assertFalse(r.closeness.any { it.isNaN() })
        assertEquals(listOf(0, 1), r.ranking)
        assertEquals(1.0, r.closeness[0], 1e-12)
    }

    @Test
    fun `C estrela fica entre 0 e 1`() {
        val w = ahp.calculate(ReferenceScenario.pairwise).weights
        val r = engine.rank(ReferenceScenario.decision, w, ReferenceScenario.types)
        assertTrue(r.closeness.all { it in 0.0..1.0 })
    }

    @Test
    fun `rejeita entrada invalida`() {
        val t = listOf(BENEFIT, COST)
        assertFailsWith<IllegalArgumentException> { engine.rank(listOf(listOf(1.0, 2.0)), listOf(0.5, 0.5), t) }
        assertFailsWith<IllegalArgumentException> {
            engine.rank(listOf(listOf(1.0, 2.0), listOf(1.0)), listOf(0.5, 0.5), t)
        }
        assertFailsWith<IllegalArgumentException> {
            engine.rank(listOf(listOf(1.0, 2.0), listOf(1.0, 3.0)), listOf(1.0), t)
        }
        assertFailsWith<IllegalArgumentException> {
            engine.rank(listOf(listOf(1.0, -2.0), listOf(1.0, 3.0)), listOf(0.5, 0.5), t)
        }
        assertFailsWith<IllegalArgumentException> {
            engine.rank(listOf(listOf(1.0, Double.NaN), listOf(1.0, 3.0)), listOf(0.5, 0.5), t)
        }
    }
}
