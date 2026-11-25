package br.ufu.facom.compareai.ui.evaluation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.ufu.facom.compareai.R
import br.ufu.facom.compareai.ui.components.AppTopBar
import br.ufu.facom.compareai.ui.components.BarRow
import br.ufu.facom.compareai.ui.components.DataTable
import br.ufu.facom.compareai.ui.components.LoadingBox
import br.ufu.facom.compareai.ui.components.ScreenPadding
import br.ufu.facom.compareai.ui.components.SectionTitle
import br.ufu.facom.compareai.ui.components.TableRow
import br.ufu.facom.compareai.ui.components.formatDecimal
import br.ufu.facom.compareai.ui.components.formatPercent

/** S9: gráficos de C* e pesos, matriz V com A+ e A-, e a comparação dos dois métodos de peso. */
@Composable
fun AnalysisScreen(viewModel: EvaluationViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val category = state.category
    val outcome = state.outcome

    Scaffold(topBar = { AppTopBar(stringResource(R.string.analysis_title), onBack, category?.name) }) { padding ->
        if (category == null || outcome == null) {
            LoadingBox(Modifier.padding(padding))
            return@Scaffold
        }
        val topsis = outcome.topsis
        val weights = outcome.ahp.weights
        val shortNames = category.criteria.map { it.name.substringBefore(" (") }

        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ScreenPadding)
                .testTag("analysis"),
        ) {
            SectionTitle(stringResource(R.string.analysis_closeness))
            outcome.ranking.forEachIndexed { index, r ->
                BarRow(
                    label = r.product.name,
                    fraction = r.closenessCoefficient.toFloat(),
                    valueText = r.closenessCoefficient.formatDecimal(4, 4),
                    color = if (index == 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                    emphasized = index == 0,
                )
            }

            SectionTitle(stringResource(R.string.analysis_weights))
            val maxWeight = weights.maxOrNull() ?: 1.0
            shortNames.forEachIndexed { i, name ->
                BarRow(name, (weights[i] / maxWeight).toFloat(), weights[i].formatPercent())
            }
            Text(
                stringResource(
                    R.string.analysis_consistency,
                    outcome.ahp.lambdaMax.formatDecimal(4, 4),
                    outcome.ahp.ci.formatDecimal(4, 4),
                    outcome.ahp.cr.formatDecimal(4, 4),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            SectionTitle(stringResource(R.string.analysis_weighted_matrix))
            val products = category.products
            DataTable(
                headers = shortNames,
                cellWidth = 124.dp,
                rows = products.indices.map { i ->
                    TableRow(products[i].name, topsis.weighted[i].map { it.formatDecimal(4, 4) })
                } + listOf(
                    TableRow(
                        stringResource(R.string.analysis_ideal_positive),
                        topsis.idealPositive.map { it.formatDecimal(4, 4) },
                        MaterialTheme.colorScheme.primaryContainer,
                    ),
                    TableRow(
                        stringResource(R.string.analysis_ideal_negative),
                        topsis.idealNegative.map { it.formatDecimal(4, 4) },
                        MaterialTheme.colorScheme.errorContainer,
                    ),
                ),
            )

            val columns = state.columnWeights
            if (columns != null) {
                SectionTitle(stringResource(R.string.analysis_methods))
                DataTable(
                    headers = listOf(stringResource(R.string.analysis_gm), stringResource(R.string.analysis_cn)),
                    rows = shortNames.mapIndexed { i, name ->
                        TableRow(name, listOf(weights[i].formatDecimal(4, 4), columns[i].formatDecimal(4, 4)))
                    },
                    labelWidth = 160.dp,
                )
                Text(
                    stringResource(R.string.analysis_methods_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
