package br.ufu.facom.compareai.ui.evaluation

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import br.ufu.facom.compareai.R
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Posição do seletor de 17 pontos: -8 a 8. Negativo pende para o critério da esquerda (linha i), positivo para o
 * da direita (coluna j), 0 é igual importância.
 */
object Saaty {
    const val MAX_POSITION = 8

    fun valueOf(position: Int): Double = when {
        position < 0 -> 1.0 - position
        position > 0 -> 1.0 / (1 + position)
        else -> 1.0
    }

    fun positionOf(value: Double): Int = when {
        value >= 1.0 -> -(value.roundToInt() - 1)
        else -> (1.0 / value).roundToInt() - 1
    }.coerceIn(-MAX_POSITION, MAX_POSITION)
}

private val intensityNames = listOf(
    R.string.saaty_1,
    R.string.saaty_2,
    R.string.saaty_3,
    R.string.saaty_4,
    R.string.saaty_5,
    R.string.saaty_6,
    R.string.saaty_7,
    R.string.saaty_8,
    R.string.saaty_9,
)

/** "Preço: forte (5×)", ou "Igual importância". */
@Composable
fun judgmentLabel(left: String, right: String, value: Double): String {
    val position = Saaty.positionOf(value)
    if (position == 0) return stringResource(R.string.saaty_equal)
    val intensity = abs(position) + 1
    val winner = if (position < 0) left else right

    return stringResource(R.string.saaty_more, winner, stringResource(intensityNames[intensity - 1]), intensity)
}
