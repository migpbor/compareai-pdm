package br.ufu.facom.compareai.ui

import br.ufu.facom.compareai.domain.engine.AhpEngine
import br.ufu.facom.compareai.domain.engine.DecisionEngine
import br.ufu.facom.compareai.ui.evaluation.EvaluationViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class EvaluationViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(repo: FakeRepository = FakeRepository(dataState(sampleCategory()))) =
        EvaluationViewModel(repo, "cat", AhpEngine(), DecisionEngine(), compute = dispatcher)

    @Test
    fun `abre com a matriz sugerida e os valores do dataset`() {
        val s = viewModel().state.value

        assertEquals(3.0, s.judgments[0 to 1])
        assertEquals("9000", s.inputs["a" to "perf"])
        val ahp = assertNotNull(s.ahp)
        assertTrue(ahp.consistent)
        assertTrue(s.canLeaveAhp)
        assertTrue(s.canProcess)
    }

    @Test
    fun `espera a categoria chegar no repositorio`() {
        val repo = FakeRepository(dataState())
        val vm = viewModel(repo)
        assertNull(vm.state.value.category)

        repo.state.value = dataState(sampleCategory())

        assertEquals("cat", vm.state.value.category?.id)
    }

    @Test
    fun `julgamento incoerente bloqueia e a sugestao desbloqueia`() {
        val vm = viewModel()
        // Desempenho 9x preço, preço 9x qualidade, mas qualidade 9x desempenho: ciclo.
        vm.setJudgment(0, 1, 9.0)
        vm.setJudgment(1, 2, 9.0)
        vm.setJudgment(0, 2, 1.0 / 9)

        val blocked = vm.state.value
        assertFalse(blocked.ahp!!.consistent)
        assertFalse(blocked.canLeaveAhp)
        assertFalse(blocked.canProcess)
        assertNotNull(blocked.ahp!!.revisionHint)

        repeat(3) { if (!vm.state.value.canLeaveAhp) vm.applyHint() }
        assertTrue(vm.state.value.canLeaveAhp, "cr=${vm.state.value.ahp?.cr}")
    }

    @Test
    fun `julgamento no sentido inverso grava o reciproco`() {
        val vm = viewModel()
        vm.setJudgment(2, 0, 4.0)
        assertEquals(0.25, vm.state.value.judgments[0 to 2])
    }

    @Test
    fun `restaurar sugestao volta a matriz do dataset`() {
        val vm = viewModel()
        vm.setJudgment(0, 1, 1.0 / 9)
        vm.restoreSuggestion()
        assertEquals(3.0, vm.state.value.judgments[0 to 1])
    }

    @Test
    fun `valor invalido marca a celula e bloqueia, virgula decimal vale`() {
        val vm = viewModel()
        vm.setValue("a", "price", "abc")
        assertEquals(setOf("a" to "price"), vm.state.value.invalidCells)
        assertFalse(vm.state.value.canLeaveScores)

        vm.setValue("a", "price", "-1")
        assertFalse(vm.state.value.canLeaveScores)

        vm.setValue("a", "price", "4.999,90")
        assertTrue(vm.state.value.canLeaveScores)
    }

    @Test
    fun `processar gera ranking com valores editados e pesos por colunas`() = runTest(dispatcher) {
        val vm = viewModel()
        // C passa a ser o melhor em tudo.
        vm.setValue("c", "perf", "20000")
        vm.setValue("c", "price", "1000")
        vm.setValue("c", "quality", "10")
        var done = false

        vm.process { done = true }

        val s = vm.state.value
        assertTrue(done)
        val outcome = assertNotNull(s.outcome)
        assertEquals("c", outcome.ranking.first().product.id)
        assertEquals(1, outcome.ranking.first().rankPosition)
        assertEquals(1.0, outcome.ranking.first().closenessCoefficient, 1e-9)
        assertEquals(3, assertNotNull(s.columnWeights).size)
        assertFalse(s.processing)
    }

    @Test
    fun `processar nao roda com julgamentos inconsistentes`() {
        val vm = viewModel()
        vm.setJudgment(0, 1, 9.0)
        vm.setJudgment(1, 2, 9.0)
        vm.setJudgment(0, 2, 1.0 / 9)
        var done = false

        vm.process { done = true }

        assertFalse(done)
        assertNull(vm.state.value.outcome)
    }

    @Test
    fun `mudar entrada depois do resultado descarta o resultado antigo`() {
        val vm = viewModel()
        vm.process()
        assertNotNull(vm.state.value.outcome)

        vm.setValue("a", "perf", "1")

        assertNull(vm.state.value.outcome)
    }

    @Test
    fun `enquanto o RC novo nao chega, o avanco fica bloqueado`() {
        val pending = StandardTestDispatcher(dispatcher.scheduler)
        val vm = EvaluationViewModel(FakeRepository(dataState(sampleCategory())), "cat", AhpEngine(), DecisionEngine(), compute = pending)
        dispatcher.scheduler.advanceUntilIdle()
        assertTrue(vm.state.value.canLeaveAhp)

        vm.setJudgment(0, 1, 1.0 / 9)

        assertFalse(vm.state.value.canLeaveAhp)
        dispatcher.scheduler.advanceUntilIdle()
        assertNotNull(vm.state.value.ahp)
    }

    @Test
    fun `resultado de processamento antigo e descartado se a entrada mudou no meio`() {
        val pending = StandardTestDispatcher(dispatcher.scheduler)
        val vm = EvaluationViewModel(FakeRepository(dataState(sampleCategory())), "cat", AhpEngine(), DecisionEngine(), compute = pending)
        dispatcher.scheduler.advanceUntilIdle()
        var done = false

        vm.process { done = true }
        vm.setValue("a", "perf", "1")
        dispatcher.scheduler.advanceUntilIdle()

        assertFalse(done)
        assertNull(vm.state.value.outcome)
        assertFalse(vm.state.value.processing)
    }
}
