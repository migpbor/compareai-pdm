package br.ufu.facom.compareai

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.ufu.facom.compareai.data.DatasetParser
import br.ufu.facom.compareai.domain.repository.CategoryRepository
import br.ufu.facom.compareai.domain.repository.DataSource
import br.ufu.facom.compareai.domain.repository.DataState
import br.ufu.facom.compareai.navigation.AppNavHost
import br.ufu.facom.compareai.ui.theme.CompareAiTheme
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Repositório em memória com o dataset embarcado: o teste não depende da rede. */
private class BundledRepository(state: DataState) : CategoryRepository {
    override val state = MutableStateFlow(state)

    override suspend fun refresh() = Unit
}

@RunWith(AndroidJUnit4::class)
class EvaluationFlowTest {
    @get:Rule
    val compose = createComposeRule()

    @Before
    fun setUp() {
        val assets = InstrumentationRegistry.getInstrumentation().targetContext.assets
        val parsed = DatasetParser().parse(assets.open("categorias.json").bufferedReader().use { it.readText() })
        val repository = BundledRepository(DataState(parsed.categories, DataSource.BUNDLED, parsed.updatedAt))
        compose.setContent {
            CompareAiTheme {
                AppNavHost(container = AppContainer { repository }, splashMillis = 0)
            }
        }
    }

    @Test
    fun fluxoCompletoDaCategoriaAteAAnalise() {
        compose.waitUntil(5_000) { compose.onAllNodes(hasTestTag("categories")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("offline-banner").assertIsDisplayed()
        compose.onNodeWithTag("category-notebooks_corporativos").performClick()

        compose.onNodeWithTag("product-nb_b").performClick()
        compose.onNodeWithText("Aero X14 Ultrabook", substring = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("Voltar").performClick()

        compose.onNodeWithTag("start-evaluation").performClick()
        compose.onNodeWithTag("cr-status").assertTextContains("Consistente")
        compose.onNodeWithTag("ahp-continue").assertIsEnabled().performClick()

        compose.onNodeWithTag("input-nb_c-c1").performTextReplacement("abc")
        compose.onNodeWithTag("scores-continue").assertIsNotEnabled()
        compose.onNodeWithTag("input-nb_c-c1").performTextReplacement("20000")
        compose.onNodeWithTag("scores-continue").assertIsEnabled().performClick()

        compose.onNodeWithTag("process").performClick()
        compose.waitUntil(5_000) { compose.onAllNodes(hasTestTag("winner")).fetchSemanticsNodes().isNotEmpty() }
        // Com 20000 pontos de desempenho, o mais barato dos notebooks passa a vencer.
        compose.onNode(hasTestTag("winner") and hasAnyDescendant(hasText("Notebook C"))).assertExists()

        compose.onNodeWithTag("see-analysis").performClick()
        compose.onNodeWithTag("analysis").assertIsDisplayed()
    }

    @Test
    fun julgamentosInconsistentesBloqueiamEASugestaoDesbloqueia() {
        compose.waitUntil(5_000) { compose.onAllNodes(hasTestTag("categories")).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithTag("category-notebooks_corporativos").performClick()
        compose.onNodeWithTag("start-evaluation").performClick()

        // Preço muito mais importante que desempenho, e desempenho muito mais que bateria: contradiz o resto.
        compose.onNodeWithTag("slider-pair-0-1").performSemanticsAction(SemanticsActions.SetProgress) { it(8f) }
        compose.onNodeWithTag("ahp-pairs").performScrollToNode(hasTestTag("pair-0-2"))
        compose.onNodeWithTag("slider-pair-0-2").performSemanticsAction(SemanticsActions.SetProgress) { it(-8f) }
        compose.waitForIdle()

        compose.onNodeWithTag("cr-status").assertTextContains("Inconsistente", substring = true)
        compose.onNodeWithTag("ahp-continue").assertIsNotEnabled()

        repeat(4) {
            if (compose.onAllNodes(hasTestTag("apply-hint")).fetchSemanticsNodes().isNotEmpty()) {
                compose.onNodeWithTag("apply-hint").performClick()
                compose.waitForIdle()
            }
        }
        compose.onNodeWithTag("cr-status").assertTextContains("Consistente")
        compose.onNodeWithTag("ahp-continue").assertIsEnabled()
    }
}
