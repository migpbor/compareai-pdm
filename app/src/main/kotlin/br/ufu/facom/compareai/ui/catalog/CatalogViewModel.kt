package br.ufu.facom.compareai.ui.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.ufu.facom.compareai.domain.model.Category
import br.ufu.facom.compareai.domain.repository.CategoryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Uma categoria pelo id, acompanhando atualizações do repositório. Serve às telas de produtos e de detalhe. */
class CatalogViewModel(repository: CategoryRepository, private val categoryId: String) : ViewModel() {

    val category: StateFlow<Category?> = repository.state
        .map { s -> s.categories.firstOrNull { it.id == categoryId } }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            repository.state.value.categories.firstOrNull { it.id == categoryId },
        )
}
