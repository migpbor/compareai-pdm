package br.ufu.facom.compareai.ui.evaluation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.ufu.facom.compareai.R
import br.ufu.facom.compareai.domain.model.CriterionType
import br.ufu.facom.compareai.ui.components.AppTopBar
import br.ufu.facom.compareai.ui.components.BarRow
import br.ufu.facom.compareai.ui.components.DataTable
import br.ufu.facom.compareai.ui.components.LoadingBox
import br.ufu.facom.compareai.ui.components.ScreenPadding
import br.ufu.facom.compareai.ui.components.SectionTitle
import br.ufu.facom.compareai.ui.components.TableRow
import br.ufu.facom.compareai.ui.components.formatDecimal
import br.ufu.facom.compareai.ui.components.formatPercent
import br.ufu.facom.compareai.ui.components.parseDecimal

/** S7: pesos, matriz de decisão e o botão de processar. */
@Composable
fun SummaryScreen(
    viewModel: EvaluationViewModel,
    onBack: () -> Unit,
    onEditWeights: () -> Unit,
    onEditValues: () -> Unit,
    onDone: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val category = state.category
    val ahp = state.ahp

    Scaffold(
        topBar = { AppTopBar(stringResource(R.string.summary_title), onBack, category?.name) },
        bottomBar = {
            BottomAction(
                text = stringResource(if (state.processing) R.string.processing else R.string.process_topsis),
                enabled = state.canProcess,
                busy = state.processing,
                onClick = { viewModel.process(onDone) },
                tag = "process",
            )
        },
    ) { padding ->
        if (category == null || ahp == null) {
            LoadingBox(Modifier.padding(padding))
            return@Scaffold
        }
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenPadding),
        ) {
            SectionHeader(stringResource(R.string.summary_weights), onEditWeights)
            Text(
                stringResource(
                    R.string.analysis_consistency,
                    ahp.lambdaMax.formatDecimal(4, 4),
                    ahp.ci.formatDecimal(4, 4),
                    ahp.cr.formatDecimal(4, 4),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val max = ahp.weights.maxOrNull() ?: 1.0
            category.criteria.forEachIndexed { i, c ->
                BarRow(c.name.substringBefore(" ("), (ahp.weights[i] / max).toFloat(), ahp.weights[i].formatPercent())
            }

            SectionHeader(stringResource(R.string.summary_matrix), onEditValues)
            DataTable(
                headers = category.criteria.map { c ->
                    (if (c.type == CriterionType.BENEFIT) "▲ " else "▼ ") + c.name.substringBefore(" (") + "\n(" + c.unit + ")"
                },
                rows = category.products.map { p ->
                    TableRow(
                        label = p.name,
                        cells = category.criteria.map { c ->
                            parseDecimal(state.inputs[p.id to c.id].orEmpty())?.formatDecimal(3) ?: "-"
                        },
                    )
                },
            )
            Text(
                "▲ " + stringResource(R.string.benefit) + "   ▼ " + stringResource(R.string.cost),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp),
            )
            state.processError?.let {
                Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(vertical = 8.dp))
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, onEdit: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        SectionTitle(title, Modifier.weight(1f))
        TextButton(onClick = onEdit) { Text(stringResource(R.string.summary_edit)) }
    }
}
