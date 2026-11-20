package br.ufu.facom.compareai.ui.evaluation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.ufu.facom.compareai.R
import br.ufu.facom.compareai.domain.engine.AhpResult
import br.ufu.facom.compareai.domain.model.Category
import br.ufu.facom.compareai.ui.components.AppTopBar
import br.ufu.facom.compareai.ui.components.BarRow
import br.ufu.facom.compareai.ui.components.LoadingBox
import br.ufu.facom.compareai.ui.components.ScreenPadding
import br.ufu.facom.compareai.ui.components.formatDecimal
import br.ufu.facom.compareai.ui.components.formatPercent
import kotlin.math.roundToInt

/** S5: matriz pareada pela escala de Saaty, com RC ao vivo e bloqueio quando RC > 0,10. */
@Composable
fun AhpScreen(viewModel: EvaluationViewModel, onBack: () -> Unit, onContinue: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val category = state.category

    Scaffold(
        topBar = { AppTopBar(stringResource(R.string.ahp_title), onBack, category?.name) },
        bottomBar = {
            BottomAction(
                text = stringResource(R.string.continue_action),
                enabled = state.canLeaveAhp,
                onClick = onContinue,
                tag = "ahp-continue",
            )
        },
    ) { padding ->
        if (category == null) {
            LoadingBox(Modifier.padding(padding))
            return@Scaffold
        }
        val n = category.criteria.size
        val pairs = (0 until n).flatMap { i -> (i + 1 until n).map { j -> i to j } }
        val hint = state.ahp?.revisionHint?.takeIf { state.ahp?.consistent == false }

        Column(Modifier.padding(padding).fillMaxSize()) {
            ConsistencyPanel(category, state.ahp, state.ahpError, viewModel::applyHint)
            LazyColumn(
                contentPadding = PaddingValues(ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f).testTag("ahp-pairs"),
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.ahp_instructions),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(onClick = viewModel::restoreSuggestion) {
                            Icon(Icons.Outlined.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.ahp_restore))
                        }
                    }
                }
                items(pairs, key = { "${it.first}-${it.second}" }) { (i, j) ->
                    PairCard(
                        left = category.criteria[i].name,
                        right = category.criteria[j].name,
                        value = state.judgments[i to j] ?: 1.0,
                        flagged = hint != null && hint.row == i && hint.column == j,
                        tag = "pair-$i-$j",
                    ) { position -> viewModel.setJudgment(i, j, Saaty.valueOf(position)) }
                }
            }
        }
    }
}

@Composable
private fun ConsistencyPanel(category: Category, ahp: AhpResult?, error: String?, onApplyHint: () -> Unit) {
    val consistent = ahp?.consistent == true
    val container = if (consistent) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.errorContainer
    val content = if (consistent) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onErrorContainer

    Surface(color = container, contentColor = content, modifier = Modifier.fillMaxWidth().testTag("consistency-panel")) {
        Column(Modifier.padding(horizontal = ScreenPadding, vertical = 12.dp)) {
            if (ahp == null) {
                Text(error ?: stringResource(R.string.loading))
                return@Column
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (consistent) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                    contentDescription = null,
                    tint = if (consistent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.cr_value, ahp.cr.formatDecimal(4, 4)),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("cr-value"),
                    )
                    Text(
                        stringResource(if (consistent) R.string.ahp_consistent else R.string.ahp_inconsistent),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.testTag("cr-status"),
                    )
                }
                Text(
                    "λmax ${ahp.lambdaMax.formatDecimal(3, 3)}\nIC ${ahp.ci.formatDecimal(4, 4)}",
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.End,
                )
            }
            val hint = ahp.revisionHint
            if (!consistent && hint != null) {
                val left = category.criteria[hint.row].name
                val right = category.criteria[hint.column].name
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.ahp_blocked), style = MaterialTheme.typography.bodySmall)
                Text(
                    stringResource(R.string.ahp_hint, left, right, judgmentLabel(left, right, hint.suggestedValue)),
                    style = MaterialTheme.typography.bodyMedium,
                )
                FilledTonalButton(onClick = onApplyHint, modifier = Modifier.padding(top = 4.dp).testTag("apply-hint")) {
                    Text(stringResource(R.string.ahp_apply_hint))
                }
            }
            Spacer(Modifier.height(4.dp))
            run {
                val max = ahp.weights.maxOrNull() ?: 1.0
                category.criteria.forEachIndexed { index, criterion ->
                    BarRow(
                        label = criterion.name.substringBefore(" ("),
                        fraction = (ahp.weights[index] / max).toFloat(),
                        valueText = ahp.weights[index].formatPercent(),
                    )
                }
            }
        }
    }
}

@Composable
private fun PairCard(
    left: String,
    right: String,
    value: Double,
    flagged: Boolean,
    tag: String,
    onChange: (Int) -> Unit,
) {
    val position = Saaty.positionOf(value)
    val label = judgmentLabel(left, right, value)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = if (flagged) BorderStroke(2.dp, MaterialTheme.colorScheme.error) else null,
        modifier = Modifier.fillMaxWidth().testTag(tag),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row {
                Text(
                    left,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (position < 0) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    right,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (position > 0) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f),
                )
            }
            Slider(
                value = position.toFloat(),
                onValueChange = { onChange(it.roundToInt()) },
                valueRange = -Saaty.MAX_POSITION.toFloat()..Saaty.MAX_POSITION.toFloat(),
                steps = 2 * Saaty.MAX_POSITION - 1,
                modifier = Modifier.semantics { contentDescription = "$left × $right: $label" }.testTag("slider-$tag"),
            )
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** Botão principal fixo no rodapé das telas do fluxo. */
@Composable
fun BottomAction(text: String, enabled: Boolean, onClick: () -> Unit, tag: String, busy: Boolean = false) {
    Surface(tonalElevation = 3.dp) {
        Button(
            onClick = onClick,
            enabled = enabled && !busy,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = ScreenPadding, vertical = 12.dp)
                .height(52.dp)
                .testTag(tag),
        ) {
            Text(text)
        }
    }
}
