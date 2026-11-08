package br.ufu.facom.compareai.domain.repository

import br.ufu.facom.compareai.domain.model.Category
import kotlinx.coroutines.flow.StateFlow

/** De onde vieram as categorias que estão na tela. */
enum class DataSource { NONE, BUNDLED, CACHE, REMOTE }

data class DataState(
    val categories: List<Category> = emptyList(),
    val source: DataSource = DataSource.NONE,
    val updatedAt: String? = null,
    val refreshing: Boolean = false,
    val lastError: String? = null,
)

interface CategoryRepository {
    val state: StateFlow<DataState>

    /** Busca o dataset remoto. Nunca lança: falha fica em [DataState.lastError] e o dado anterior é mantido. */
    suspend fun refresh()
}
