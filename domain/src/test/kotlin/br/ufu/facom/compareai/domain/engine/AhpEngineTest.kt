package br.ufu.facom.compareai.domain.engine

import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AhpEngineTest {
    private val engine = AhpEngine()

    @Test
    fun `cenario do enunciado reproduz pesos e consistencia ate 4 casas`() {
        val r = engine.calculate(ReferenceScenario.pairwise)

        ReferenceScenario.weights.forEachIndexed { i, expected ->
            assertEquals(expected, r.weights[i], 0.00005, "peso $i")
        }
        assertEquals(8.1467, r.lambdaMax, 0.00005)
        assertEquals(0.0210, r.ci, 0.00005)
        assertEquals(1.41, r.ri, 1e-12)
        assertEquals(0.0149, r.cr, 0.00005)
        assertTrue(r.consistent)
        assertNull(r.revisionHint)
    }

    @Test
    fun `matriz ciclica e inconsistente e a dica aponta um par do ciclo`() {
        // A muito mais que B, B muito mais que C, C muito mais que A.
        val m = listOf(
            listOf(1.0, 9.0, 1.0 / 9),
            listOf(1.0 / 9, 1.0, 9.0),
            listOf(9.0, 1.0 / 9, 1.0),
        )
        val r = engine.calculate(m)

        assertFalse(r.consistent)
        assertTrue(r.cr > 0.10, "cr=${r.cr}")
        val hint = assertNotNull(r.revisionHint)
        assertTrue(hint.row < hint.column)
        assertTrue(hint.row to hint.column in setOf(0 to 1, 1 to 2, 0 to 2))
    }

    @Test
    fun `dica aponta o par mais incoerente e um valor de Saaty que baixa o CR`() {
        // O par (0, 2) foi dito 1/5, mas os outros julgamentos pedem algo perto de 1.
        val m = listOf(
            listOf(1.0, 2.0, 1.0 / 5, 4.0),
            listOf(1.0 / 2, 1.0, 3.0, 2.0),
            listOf(5.0, 1.0 / 3, 1.0, 1.0 / 2),
            listOf(1.0 / 4, 1.0 / 2, 2.0, 1.0),
        )
        val r = engine.calculate(m)

        assertFalse(r.consistent)
        val hint = assertNotNull(r.revisionHint)
        assertEquals(0 to 2, hint.row to hint.column)
        assertTrue(hint.suggestedValue in AhpEngine.SAATY_VALUES)
        val fixed = m.map { it.toMutableList() }
        fixed[0][2] = hint.suggestedValue
        fixed[2][0] = 1.0 / hint.suggestedValue
        assertTrue(engine.calculate(fixed).cr < r.cr / 2, "sugerido=${hint.suggestedValue}")
    }

    @Test
    fun `n igual a 1 e 2 sempre consistentes`() {
        val one = engine.calculate(listOf(listOf(1.0)))
        assertEquals(listOf(1.0), one.weights)
        assertEquals(0.0, one.cr)
        assertTrue(one.consistent)

        val two = engine.calculate(listOf(listOf(1.0, 9.0), listOf(1.0 / 9, 1.0)))
        assertEquals(0.9, two.weights[0], 1e-12)
        assertEquals(0.0, two.cr)
        assertTrue(two.consistent)
    }

    @Test
    fun `tabela RI de Saaty`() {
        val expected = mapOf(3 to 0.58, 4 to 0.90, 5 to 1.12, 6 to 1.24, 7 to 1.32, 9 to 1.45, 10 to 1.49)
        expected.forEach { (n, ri) ->
            assertEquals(ri, engine.calculate(identity(n)).ri, 1e-12, "n=$n")
        }
    }

    @Test
    fun `identidade tem pesos iguais e CR zero`() {
        val r = engine.calculate(identity(5))
        r.weights.forEach { assertEquals(0.2, it, 1e-12) }
        assertEquals(5.0, r.lambdaMax, 1e-12)
        assertEquals(0.0, r.cr, 1e-12)
    }

    @Test
    fun `pesos somam 1 em matriz reciproca aleatoria`() {
        val rnd = Random(42)
        repeat(50) {
            val n = rnd.nextInt(3, 11)
            val m = MutableList(n) { MutableList(n) { 1.0 } }
            for (i in 0 until n) for (j in i + 1 until n) {
                val v = AhpEngine.SAATY_VALUES[rnd.nextInt(AhpEngine.SAATY_VALUES.size)]
                m[i][j] = v
                m[j][i] = 1.0 / v
            }
            val r = engine.calculate(m)
            assertEquals(1.0, r.weights.sum(), 1e-9)
            assertTrue(r.lambdaMax >= n - 1e-9, "lambdaMax ${r.lambdaMax} < n $n")
        }
    }

    @Test
    fun `metodo de normalizacao de colunas`() {
        val r = engine.calculate(ReferenceScenario.pairwise, WeightMethod.COLUMN_NORMALIZATION)
        val expected = listOf(0.1332, 0.2970, 0.1937, 0.1155, 0.0685, 0.1082, 0.0426, 0.0414)
        expected.forEachIndexed { i, w -> assertEquals(w, r.weights[i], 0.00005, "peso $i") }
    }

    @Test
    fun `rejeita matriz invalida com mensagem`() {
        assertFailsWith<IllegalArgumentException> { engine.calculate(emptyList()) }
        assertFailsWith<IllegalArgumentException> { engine.calculate(listOf(listOf(1.0, 2.0))) }
        assertFailsWith<IllegalArgumentException> { engine.calculate(identity(11)) }
        val e = assertFailsWith<IllegalArgumentException> {
            engine.calculate(listOf(listOf(1.0, 3.0), listOf(3.0, 1.0)))
        }
        assertTrue(e.message!!.contains("[0][1]") || e.message!!.contains("[1][0]"), e.message)
        assertFailsWith<IllegalArgumentException> {
            engine.calculate(listOf(listOf(1.0, 0.0), listOf(0.0, 1.0)))
        }
        assertFailsWith<IllegalArgumentException> {
            engine.calculate(listOf(listOf(2.0, 1.0), listOf(1.0, 0.5)))
        }
    }

    @Test
    fun `fromUpperTriangle preenche reciprocos`() {
        val m = AhpEngine.fromUpperTriangle(3, mapOf((0 to 1) to 3.0, (0 to 2) to 5.0, (1 to 2) to 1.0 / 2))
        assertEquals(1.0 / 3, m[1][0], 1e-12)
        assertEquals(1.0 / 5, m[2][0], 1e-12)
        assertEquals(2.0, m[2][1], 1e-12)
        assertTrue((0 until 3).all { abs(m[it][it] - 1.0) < 1e-12 })
    }

    @Test
    fun `fronteira do RC em 0,10`() {
        // a12 = 3, a23 = 3: com a13 = 4 o RC fica em 0,0634; com a13 = 3, em 0,1169.
        val accepted = engine.calculate(triad(3.0, 4.0))
        assertEquals(0.0634, accepted.cr, 0.00005)
        assertTrue(accepted.consistent)

        val blocked = engine.calculate(triad(3.0, 3.0))
        assertEquals(0.1169, blocked.cr, 0.00005)
        assertFalse(blocked.consistent)
    }

    private fun triad(a: Double, c: Double) = listOf(
        listOf(1.0, a, c),
        listOf(1.0 / a, 1.0, a),
        listOf(1.0 / c, 1.0 / a, 1.0),
    )

    private fun identity(n: Int) = List(n) { List(n) { 1.0 } }
}
