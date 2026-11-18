package br.ufu.facom.compareai.ui.components

import java.text.NumberFormat
import java.util.Locale

private val ptBr: Locale = Locale.forLanguageTag("pt-BR")

/** Número com vírgula decimal, como o usuário brasileiro lê. */
fun Double.formatDecimal(maxFraction: Int = 4, minFraction: Int = 0): String =
    NumberFormat.getNumberInstance(ptBr).apply {
        maximumFractionDigits = maxFraction
        minimumFractionDigits = minFraction
    }.format(this)

/** Valor bruto de critério: sem separador de milhar quebrando o campo, até 3 casas. */
fun Double.formatInput(): String =
    NumberFormat.getNumberInstance(ptBr).apply {
        maximumFractionDigits = 3
        isGroupingUsed = false
    }.format(this)

/** Valor com unidade: moeda antes ("R$ 11.800"), o resto depois ("1,1 kg"). */
fun Double.formatWithUnit(unit: String): String {
    val number = formatDecimal(maxFraction = 3)

    return if (unit == "R$" || unit.startsWith("USD")) "$unit $number" else "$number $unit"
}

fun Double.formatPercent(): String = (this * 100).formatDecimal(maxFraction = 1, minFraction = 1) + "%"

private val thousandsOnly = Regex("""^[1-9]\d{0,2}(\.\d{3})+$""")

/** Lê "1.234,5", "4.200" (milhar), "1234,5" ou "1234.5". Nulo se não for número. */
fun parseDecimal(text: String): Double? {
    val t = text.trim().replace(" ", "")
    if (t.isEmpty()) return null
    val normalized = when {
        t.contains(',') -> t.replace(".", "").replace(',', '.')
        thousandsOnly.matches(t) -> t.replace(".", "")
        else -> t
    }

    return normalized.toDoubleOrNull()?.takeIf { it.isFinite() }
}
