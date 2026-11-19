package br.ufu.facom.compareai.ui.catalog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.ufu.facom.compareai.R
import br.ufu.facom.compareai.domain.model.Criterion
import br.ufu.facom.compareai.domain.model.CriterionType
import br.ufu.facom.compareai.ui.components.AppTopBar
import br.ufu.facom.compareai.ui.components.LoadingBox
import br.ufu.facom.compareai.ui.components.ProductImage
import br.ufu.facom.compareai.ui.components.ScreenPadding
import br.ufu.facom.compareai.ui.components.SectionTitle
import br.ufu.facom.compareai.ui.components.formatWithUnit

/** S4: foto, identificação e valores de cada critério. */
@Composable
fun ProductDetailScreen(viewModel: CatalogViewModel, productId: String, onBack: () -> Unit) {
    val category by viewModel.category.collectAsStateWithLifecycle()
    val product = category?.products?.firstOrNull { it.id == productId }

    Scaffold(topBar = { AppTopBar(product?.name ?: stringResource(R.string.product_detail_title), onBack) }) { padding ->
        val c = category
        if (c == null || product == null) {
            LoadingBox(Modifier.padding(padding))
            return@Scaffold
        }
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(ScreenPadding),
        ) {
            ProductImage(
                product,
                c,
                iconSize = 72.dp,
                modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(16.dp)),
            )
            Spacer(Modifier.height(16.dp))
            Text(product.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.product_model, product.model), style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(R.string.product_manufacturer, product.manufacturer),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            Text(product.description, style = MaterialTheme.typography.bodyMedium)
            SectionTitle(stringResource(R.string.product_specs))
            c.criteria.forEachIndexed { index, criterion ->
                if (index > 0) HorizontalDivider()
                SpecRow(criterion, product.values[criterion.id])
            }
        }
    }
}

@Composable
private fun SpecRow(criterion: Criterion, value: Double?) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(criterion.name, style = MaterialTheme.typography.bodyLarge)
            TypeBadge(criterion.type)
        }
        Text(
            value?.formatWithUnit(criterion.unit) ?: "-",
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@Composable
fun TypeBadge(type: CriterionType, modifier: Modifier = Modifier) {
    val benefit = type == CriterionType.BENEFIT
    Surface(
        color = if (benefit) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(6.dp),
        modifier = modifier.padding(top = 4.dp),
    ) {
        Text(
            (if (benefit) "▲ " else "▼ ") + stringResource(if (benefit) R.string.benefit else R.string.cost),
            style = MaterialTheme.typography.labelSmall,
            color = if (benefit) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}
