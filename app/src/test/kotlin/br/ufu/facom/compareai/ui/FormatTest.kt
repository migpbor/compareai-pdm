package br.ufu.facom.compareai.ui

import br.ufu.facom.compareai.ui.components.parseDecimal
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FormatTest {
    @Test
    fun `ponto de milhar no formato brasileiro`() {
        assertEquals(4200.0, parseDecimal("4.200"))
        assertEquals(1234567.0, parseDecimal("1.234.567"))
        assertEquals(1234.5, parseDecimal("1.234,5"))
    }

    @Test
    fun `decimais com virgula ou ponto`() {
        assertEquals(1.4, parseDecimal("1,4"))
        assertEquals(1.4, parseDecimal("1.4"))
        assertEquals(0.096, parseDecimal("0.096"))
        assertEquals(99.99, parseDecimal("99,99"))
    }

    @Test
    fun `texto que nao e numero`() {
        assertNull(parseDecimal(""))
        assertNull(parseDecimal("abc"))
    }
}
