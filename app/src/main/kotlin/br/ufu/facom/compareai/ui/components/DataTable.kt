package br.ufu.facom.compareai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Linha de tabela: rótulo da primeira coluna, células e cor de fundo opcional para destaque. */
data class TableRow(val label: String, val cells: List<String>, val highlight: Color? = null)

/** Tabela simples com rolagem horizontal, para matrizes que não cabem na largura do telefone. */
@Composable
fun DataTable(
    headers: List<String>,
    rows: List<TableRow>,
    modifier: Modifier = Modifier,
    labelWidth: Dp = 128.dp,
    cellWidth: Dp = 104.dp,
) {
    Column(modifier.horizontalScroll(rememberScrollState())) {
        Row(Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
            HeaderCell("", labelWidth)
            headers.forEach { HeaderCell(it, cellWidth) }
        }
        rows.forEach { row ->
            HorizontalDivider()
            Row(if (row.highlight != null) Modifier.background(row.highlight) else Modifier) {
                Text(
                    row.label,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(labelWidth).padding(8.dp),
                )
                row.cells.forEach { cell ->
                    Text(
                        cell,
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        modifier = Modifier.width(cellWidth).padding(8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderCell(text: String, width: Dp) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.End,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.width(width).padding(8.dp),
    )
}
