package br.ufu.facom.compareai.ui

import br.ufu.facom.compareai.domain.repository.DataSource
import br.ufu.facom.compareai.domain.repository.DataState
import br.ufu.facom.compareai.ui.categories.CategoriesUiState
import br.ufu.facom.compareai.ui.categories.CategoriesViewModel
import br.ufu.facom.compareai.ui.categories.Offline
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class CategoriesViewModelTest {
    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `dado remoto nao mostra aviso offline`() {
        val vm = CategoriesViewModel(FakeRepository(dataState(sampleCategory())))
        val s = assertIs<CategoriesUiState.Success>(vm.uiState.value)
        assertNull(s.offline)
    }

    @Test
    fun `dado do cache mostra aviso com a data`() {
        val vm = CategoriesViewModel(FakeRepository(dataState(sampleCategory(), source = DataSource.CACHE)))
        val s = assertIs<CategoriesUiState.Success>(vm.uiState.value)
        assertEquals(Offline(DataSource.CACHE, "2026-11-28"), s.offline)
    }

    @Test
    fun `sem dado e com erro vira Error, e carregando vira Loading`() {
        val repo = FakeRepository(DataState(source = DataSource.NONE, lastError = "Sem conexão"))
        val vm = CategoriesViewModel(repo)
        assertEquals(CategoriesUiState.Error("Sem conexão"), vm.uiState.value)

        repo.state.value = DataState(refreshing = true)
        assertEquals(CategoriesUiState.Loading, vm.uiState.value)

        repo.state.value = dataState(sampleCategory())
        assertIs<CategoriesUiState.Success>(vm.uiState.value)
    }

    @Test
    fun `refresh chama o repositorio`() {
        val repo = FakeRepository(dataState(sampleCategory()))
        CategoriesViewModel(repo).refresh()
        assertEquals(1, repo.refreshCalls)
    }
}
