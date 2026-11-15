package br.ufu.facom.compareai.data

import kotlinx.serialization.Serializable

/** Formato de categorias.json. */
@Serializable
internal data class DatasetDto(
    val version: Int,
    val updatedAt: String? = null,
    val categories: List<CategoryDto> = emptyList(),
)

@Serializable
internal data class CategoryDto(
    val id: String,
    val name: String,
    val description: String = "",
    val icon: String = "",
    val color: String = "#3F51B5",
    val criteria: List<CriterionDto> = emptyList(),
    val pairwiseMatrix: List<List<Double>> = emptyList(),
    val products: List<ProductDto> = emptyList(),
)

@Serializable
internal data class CriterionDto(
    val id: String,
    val name: String,
    val type: String,
    val unit: String = "",
    val description: String = "",
)

@Serializable
internal data class ProductDto(
    val id: String,
    val name: String,
    val model: String = "",
    val manufacturer: String = "",
    val description: String = "",
    val imageUrl: String? = null,
    val values: Map<String, Double> = emptyMap(),
)
