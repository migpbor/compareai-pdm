package br.ufu.facom.compareai.ui.categories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.ufu.facom.compareai.domain.model.Category
import br.ufu.facom.compareai.domain.repository.CategoryRepository
import br.ufu.facom.compareai.domain.repository.DataSource
import br.ufu.facom.compareai.domain.repository.DataState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CategoriesUiState {
    data object Loading : CategoriesUiState

    data class Error(val message: String?) : CategoriesUiState

    data class Success(
        val categories: List<Category>,
        val refreshing: Boolean,
        /** Preenchido quando o dado na tela não veio da rede agora: origem e data do dataset. */
        val offline: Offline?,
    ) : CategoriesUiState
}

data class Offline(val source: DataSource, val updatedAt: String?)

class CategoriesViewModel(private val repository: CategoryRepository) : ViewModel() {

    val uiState: StateFlow<CategoriesUiState> = repository.state
        .map(::toUiState)
        .stateIn(viewModelScope, SharingStarted.Eagerly, toUiState(repository.state.value))

    fun refresh() {
        viewModelScope.launch { repository.refresh() }
    }

    companion object {
        fun toUiState(s: DataState): CategoriesUiState = when {
            s.categories.isEmpty() && (s.refreshing || s.source == DataSource.NONE && s.lastError == null) -> CategoriesUiState.Loading
            s.categories.isEmpty() -> CategoriesUiState.Error(s.lastError)
            else -> CategoriesUiState.Success(
                categories = s.categories,
                refreshing = s.refreshing,
                offline = if (s.source == DataSource.REMOTE) null else Offline(s.source, s.updatedAt),
            )
        }
    }
}
