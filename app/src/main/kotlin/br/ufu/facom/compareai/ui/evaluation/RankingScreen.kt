package br.ufu.facom.compareai.ui.evaluation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.ufu.facom.compareai.R
import br.ufu.facom.compareai.domain.model.Category
import br.ufu.facom.compareai.domain.model.DecisionResult
import br.ufu.facom.compareai.ui.components.AppTopBar
import br.ufu.facom.compareai.ui.components.LoadingBox
import br.ufu.facom.compareai.ui.components.ProductImage
import br.ufu.facom.compareai.ui.components.ScreenPadding
import br.ufu.facom.compareai.ui.components.SectionTitle
import br.ufu.facom.compareai.ui.components.formatDecimal
import br.ufu.facom.compareai.ui.components.formatPercent

/** S8: ranking por C*, com o vencedor em destaque dourado, elevado e com estrela. */
@Composable
fun RankingScreen(
    viewModel: EvaluationViewModel,
    onBack: () -> Unit,
    onAnalysis: () -> Unit,
    onNewEvaluation: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val category = state.category
    val outcome = state.outcome

    Scaffold(
        topBar = { AppTopBar(stringResource(R.string.ranking_title), onBack, category?.name) },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Row(
                    Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = ScreenPadding, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(onClick = onNewEvaluation, modifier = Modifier.weight(1f).height(52.dp).testTag("new-evaluation")) {
                        Text(stringResource(R.string.new_evaluation))
                    }
                    Button(onClick = onAnalysis, modifier = Modifier.weight(1f).height(52.dp).testTag("see-analysis")) {
                        Text(stringResource(R.string.see_analysis))
                    }
                }
            }
        },
    ) { padding ->
        if (category == null || outcome == null) {
            LoadingBox(Modifier.padding(padding))
            return@Scaffold
        }
        LazyColumn(
            contentPadding = PaddingValues(ScreenPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(padding).fillMaxSize().testTag("ranking"),
        ) {
            itemsIndexed(outcome.ranking, key = { _, r -> r.product.id }) { index, result ->
                if (index == 0) WinnerCard(result, category) else RankCard(result, category)
            }
            item {
                SectionTitle(stringResource(R.string.ranking_weights_used))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    category.criteria.forEachIndexed { i, c ->
                        SuggestionChip(onClick = {}, label = { Text("${c.name}: ${outcome.ahp.weights[i].formatPercent()}") })
                    }
                }
                Text(
                    stringResource(R.string.cr_value, outcome.ahp.cr.formatDecimal(4, 4)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun WinnerCard(result: DecisionResult, category: Category) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        modifier = Modifier.fillMaxWidth().testTag("winner"),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Star,
                    contentDescription = stringResource(R.string.winner_star),
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(32.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.ranking_winner).uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Text(stringResource(R.string.ranking_position, result.rankPosition), style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.height(12.dp))
            ProductImage(
                result.product,
                category,
                iconSize = 56.dp,
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(12.dp)),
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text(result.product.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(result.product.model, style = MaterialTheme.typography.bodyMedium)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("C*", style = MaterialTheme.typography.labelMedium)
                    Text(
                        result.closenessCoefficient.formatDecimal(4, 4),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Text(
                stringResource(
                    R.string.ranking_metrics,
                    result.distanceToIdeal.formatDecimal(4, 4),
                    result.distanceToAntiIdeal.formatDecimal(4, 4),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun RankCard(result: DecisionResult, category: Category) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth().testTag("rank-${result.rankPosition}"),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.ranking_position, result.rankPosition),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(40.dp),
            )
            ProductImage(
                result.product,
                category,
                iconSize = 24.dp,
                modifier = Modifier.size(width = 64.dp, height = 48.dp).clip(RoundedCornerShape(8.dp)),
            )
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(result.product.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(
                        R.string.ranking_metrics,
                        result.distanceToIdeal.formatDecimal(4, 4),
                        result.distanceToAntiIdeal.formatDecimal(4, 4),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("C*", style = MaterialTheme.typography.labelSmall)
                Text(result.closenessCoefficient.formatDecimal(4, 4), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
