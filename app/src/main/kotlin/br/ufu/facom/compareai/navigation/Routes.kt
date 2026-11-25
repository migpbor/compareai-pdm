package br.ufu.facom.compareai.navigation

import kotlinx.serialization.Serializable

@Serializable
data object SplashRoute

@Serializable
data object CategoriesRoute

@Serializable
data class ProductsRoute(val categoryId: String)

@Serializable
data class ProductDetailRoute(val categoryId: String, val productId: String)

/** Grafo aninhado do fluxo de avaliação; o EvaluationViewModel vive na entrada dele. */
@Serializable
data class EvaluationGraph(val categoryId: String)

@Serializable
data object AhpRoute

@Serializable
data object ScoresRoute

@Serializable
data object SummaryRoute

@Serializable
data object RankingRoute

@Serializable
data object AnalysisRoute
