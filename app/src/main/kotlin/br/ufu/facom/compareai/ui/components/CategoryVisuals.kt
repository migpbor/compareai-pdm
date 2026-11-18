package br.ufu.facom.compareai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Laptop
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import br.ufu.facom.compareai.R
import br.ufu.facom.compareai.domain.model.Category
import br.ufu.facom.compareai.domain.model.Product
import androidx.core.graphics.toColorInt
import coil3.compose.SubcomposeAsyncImage

/** Ícone da lista fechada; nome desconhecido vira ícone genérico. */
fun categoryIcon(name: String): ImageVector = when (name) {
    "laptop" -> Icons.Outlined.Laptop
    "smartphone" -> Icons.Outlined.Smartphone
    "car" -> Icons.Outlined.DirectionsCar
    "cloud" -> Icons.Outlined.Cloud
    else -> Icons.Outlined.Category
}

/** Cor de destaque da categoria vinda do dataset; cai na primária do tema se inválida. */
@Composable
fun Category.accent(): Color =
    runCatching { Color(color.toColorInt()) }.getOrElse { MaterialTheme.colorScheme.primary }

/** Foto do produto pela URL do dataset; sem rede ou sem URL, uma arte com a cor e o ícone da categoria. */
@Composable
fun ProductImage(
    product: Product,
    category: Category,
    modifier: Modifier = Modifier,
    iconSize: Dp = 40.dp,
) {
    val fallback = @Composable { ProductArt(category, iconSize, Modifier.fillMaxSize()) }
    if (product.imageUrl == null) {
        Box(modifier) { fallback() }
        return
    }
    SubcomposeAsyncImage(
        model = product.imageUrl,
        contentDescription = stringResource(R.string.product_photo, product.name),
        contentScale = ContentScale.Crop,
        loading = { fallback() },
        // Sem rede: a cópia embarcada no APK; sem ela, a arte da categoria.
        error = {
            SubcomposeAsyncImage(
                model = "file:///android_asset/images/${product.id}.png",
                contentDescription = stringResource(R.string.product_photo, product.name),
                contentScale = ContentScale.Crop,
                error = { fallback() },
                modifier = Modifier.fillMaxSize(),
            )
        },
        modifier = modifier,
    )
}

@Composable
private fun ProductArt(category: Category, iconSize: Dp, modifier: Modifier = Modifier) {
    val accent = category.accent()
    Box(
        modifier = modifier.background(Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.7f)))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = categoryIcon(category.icon),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(iconSize),
        )
    }
}

/** Faixa fina com a cor da categoria, usada no topo de cards. */
@Composable
fun AccentStrip(category: Category, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .background(category.accent()),
    )
}
