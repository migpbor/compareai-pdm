package br.ufu.facom.compareai.ui.evaluation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.ufu.facom.compareai.R
import br.ufu.facom.compareai.domain.model.Criterion
import br.ufu.facom.compareai.domain.model.Product
import br.ufu.facom.compareai.ui.catalog.TypeBadge
import br.ufu.facom.compareai.ui.components.AppTopBar
import br.ufu.facom.compareai.ui.components.LoadingBox
import br.ufu.facom.compareai.ui.components.ScreenPadding
import br.ufu.facom.compareai.ui.components.formatInput
import br.ufu.facom.compareai.ui.components.parseDecimal
import kotlin.math.roundToInt

/** S6: uma aba por critério, com o valor de cada produto editável. */
@Composable
fun ScoresScreen(viewModel: EvaluationViewModel, onBack: () -> Unit, onContinue: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val category = state.category
    var selected by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        topBar = { AppTopBar(stringResource(R.string.scores_title), onBack, category?.name) },
        bottomBar = {
            BottomAction(stringResource(R.string.continue_action), state.canLeaveScores, onContinue, "scores-continue")
        },
    ) { padding ->
        if (category == null) {
            LoadingBox(Modifier.padding(padding))
            return@Scaffold
        }
        val criterion = category.criteria[selected.coerceIn(category.criteria.indices)]
        Column(Modifier.padding(padding).fillMaxSize()) {
            PrimaryScrollableTabRow(selectedTabIndex = selected, edgePadding = ScreenPadding) {
                category.criteria.forEachIndexed { index, c ->
                    val hasError = state.invalidCells.any { it.second == c.id }
                    Tab(
                        selected = index == selected,
                        onClick = { selected = index },
                        text = {
                            Text(
                                (if (hasError) "⚠ " else "") + c.name,
                                color = if (hasError) MaterialTheme.colorScheme.error else androidx.compose.ui.graphics.Color.Unspecified,
                            )
                        },
                        modifier = Modifier.testTag("tab-${c.id}"),
                    )
                }
            }
            LazyColumn(
                contentPadding = PaddingValues(ScreenPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                item {
                    Column {
                        Text(stringResource(R.string.scores_instructions), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            criterion.description + " (" + criterion.unit + ")",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TypeBadge(criterion.type)
                    }
                }
                items(category.products, key = { "${criterion.id}-${it.id}" }) { product ->
                    val cell = product.id to criterion.id
                    ValueRow(
                        product = product,
                        criterion = criterion,
                        text = state.inputs[cell].orEmpty(),
                        invalid = cell in state.invalidCells,
                    ) { viewModel.setValue(product.id, criterion.id, it) }
                }
            }
        }
    }
}

@Composable
private fun ValueRow(product: Product, criterion: Criterion, text: String, invalid: Boolean, onChange: (String) -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(product.name, style = MaterialTheme.typography.titleSmall)
                    Text(product.model, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (criterion.isScore) {
                    Text(text, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                } else {
                    OutlinedTextField(
                        value = text,
                        onValueChange = onChange,
                        isError = invalid,
                        singleLine = true,
                        suffix = { Text(criterion.unit) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.width(180.dp).testTag("input-${product.id}-${criterion.id}"),
                    )
                }
            }
            if (criterion.isScore) {
                val score = parseDecimal(text)?.coerceIn(1.0, 10.0) ?: 1.0
                Slider(
                    value = score.toFloat(),
                    onValueChange = { onChange(it.roundToInt().toDouble().formatInput()) },
                    valueRange = 1f..10f,
                    steps = 8,
                    modifier = Modifier.semantics { contentDescription = "${product.name}: ${criterion.name}" },
                )
            }
            if (invalid) {
                Text(stringResource(R.string.scores_invalid), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
