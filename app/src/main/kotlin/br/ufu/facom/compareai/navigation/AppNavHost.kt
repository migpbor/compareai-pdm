package br.ufu.facom.compareai.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import br.ufu.facom.compareai.AppContainer
import br.ufu.facom.compareai.ui.catalog.CatalogViewModel
import br.ufu.facom.compareai.ui.catalog.ProductDetailScreen
import br.ufu.facom.compareai.ui.catalog.ProductsScreen
import br.ufu.facom.compareai.ui.categories.CategoriesScreen
import br.ufu.facom.compareai.ui.categories.CategoriesViewModel
import br.ufu.facom.compareai.ui.evaluation.AhpScreen
import br.ufu.facom.compareai.ui.evaluation.AnalysisScreen
import br.ufu.facom.compareai.ui.evaluation.EvaluationViewModel
import br.ufu.facom.compareai.ui.evaluation.RankingScreen
import br.ufu.facom.compareai.ui.evaluation.ScoresScreen
import br.ufu.facom.compareai.ui.evaluation.SummaryScreen
import br.ufu.facom.compareai.ui.splash.SplashScreen

@Composable
fun AppNavHost(
    container: AppContainer,
    navController: NavHostController = rememberNavController(),
    splashMillis: Long = 2_000,
) {
    NavHost(navController = navController, startDestination = SplashRoute) {
        composable<SplashRoute> {
            SplashScreen(durationMillis = splashMillis) {
                navController.navigate(CategoriesRoute) { popUpTo(SplashRoute) { inclusive = true } }
            }
        }

        composable<CategoriesRoute> {
            val vm: CategoriesViewModel = viewModel(
                factory = viewModelFactory { initializer { CategoriesViewModel(container.categoryRepository) } },
            )
            CategoriesScreen(vm) { categoryId -> navController.navigate(ProductsRoute(categoryId)) }
        }

        composable<ProductsRoute> { entry ->
            val route = entry.toRoute<ProductsRoute>()
            ProductsScreen(
                viewModel = catalogViewModel(container, route.categoryId),
                onBack = { navController.popBackStack() },
                onProduct = { productId -> navController.navigate(ProductDetailRoute(route.categoryId, productId)) },
                onStart = { navController.navigate(EvaluationGraph(route.categoryId)) },
            )
        }

        composable<ProductDetailRoute> { entry ->
            val route = entry.toRoute<ProductDetailRoute>()
            ProductDetailScreen(
                viewModel = catalogViewModel(container, route.categoryId),
                productId = route.productId,
                onBack = { navController.popBackStack() },
            )
        }

        navigation<EvaluationGraph>(startDestination = AhpRoute) {
            composable<AhpRoute> { entry ->
                AhpScreen(
                    viewModel = evaluationViewModel(navController, entry, container),
                    onBack = { navController.popBackStack() },
                    onContinue = { navController.navigate(ScoresRoute) },
                )
            }
            composable<ScoresRoute> { entry ->
                ScoresScreen(
                    viewModel = evaluationViewModel(navController, entry, container),
                    onBack = { navController.popBackStack() },
                    onContinue = { navController.navigate(SummaryRoute) },
                )
            }
            composable<SummaryRoute> { entry ->
                SummaryScreen(
                    viewModel = evaluationViewModel(navController, entry, container),
                    onBack = { navController.popBackStack() },
                    onEditWeights = { navController.popBackStack(AhpRoute, inclusive = false) },
                    onEditValues = { navController.popBackStack(ScoresRoute, inclusive = false) },
                    onDone = { navController.navigate(RankingRoute) },
                )
            }
            composable<RankingRoute> { entry ->
                RankingScreen(
                    viewModel = evaluationViewModel(navController, entry, container),
                    onBack = { navController.popBackStack() },
                    onAnalysis = { navController.navigate(AnalysisRoute) },
                    onNewEvaluation = {
                        navController.navigate(CategoriesRoute) { popUpTo(CategoriesRoute) { inclusive = true } }
                    },
                )
            }
            composable<AnalysisRoute> { entry ->
                AnalysisScreen(
                    viewModel = evaluationViewModel(navController, entry, container),
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}

@Composable
private fun catalogViewModel(container: AppContainer, categoryId: String): CatalogViewModel =
    viewModel(
        key = "catalog-$categoryId",
        factory = viewModelFactory { initializer { CatalogViewModel(container.categoryRepository, categoryId) } },
    )

/** O mesmo EvaluationViewModel para todas as telas do grafo: dono é a entrada do EvaluationGraph. */
@Composable
private fun evaluationViewModel(
    navController: NavHostController,
    entry: NavBackStackEntry,
    container: AppContainer,
): EvaluationViewModel {
    val parent = remember(entry) { navController.getBackStackEntry<EvaluationGraph>() }
    val categoryId = parent.toRoute<EvaluationGraph>().categoryId

    return viewModel(
        viewModelStoreOwner = parent,
        factory = viewModelFactory {
            initializer {
                EvaluationViewModel(container.categoryRepository, categoryId, container.ahpEngine, container.decisionEngine)
            }
        },
    )
}
