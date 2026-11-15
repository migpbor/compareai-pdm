package br.ufu.facom.compareai.data

import br.ufu.facom.compareai.domain.repository.CategoryRepository
import br.ufu.facom.compareai.domain.repository.DataSource
import br.ufu.facom.compareai.domain.repository.DataState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import retrofit2.HttpException

/**
 * Cache, depois embarcado, ao iniciar; remoto em [refresh]. Falha nunca apaga o que já está na tela.
 */
class DefaultCategoryRepository(
    private val remote: RemoteDatasetSource,
    private val cache: DatasetCache,
    private val bundled: () -> String?,
    private val parser: DatasetParser = DatasetParser(),
    private val log: (String) -> Unit = {},
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : CategoryRepository {

    // ponytail: leitura local síncrona na criação (arquivo de ~10 KB); se o dataset crescer, mover para IO.
    private val _state = MutableStateFlow(loadLocal())
    override val state: StateFlow<DataState> = _state.asStateFlow()

    private val refreshLock = Mutex()

    /** Uma busca por vez: chamada concorrente é ignorada, porque a que está em voo já vai atualizar o estado. */
    override suspend fun refresh() {
        if (!refreshLock.tryLock()) return
        try {
            doRefresh()
        } finally {
            refreshLock.unlock()
        }
    }

    private suspend fun doRefresh() {
        _state.update { it.copy(refreshing = true) }
        try {
            val text = remote.fetch()
            val parsed = withContext(io) { parser.parse(text) }
            parsed.rejected.forEach { (id, why) -> log("categoria remota descartada: $id: $why") }
            withContext(io) {
                runCatching { cache.write(text) }.onFailure { log("falha ao gravar cache: ${it.message}") }
            }
            _state.value = DataState(
                categories = parsed.categories,
                source = DataSource.REMOTE,
                updatedAt = parsed.updatedAt,
                refreshing = false,
                lastError = null,
            )
        } catch (e: CancellationException) {
            _state.update { it.copy(refreshing = false) }
            throw e
        } catch (e: Exception) {
            val message = describe(e)
            log("refresh falhou: $message")
            _state.update { it.copy(refreshing = false, lastError = message) }
        }
    }

    private fun loadLocal(): DataState {
        val fromCache = cache.read()?.let { text ->
            runCatching { parser.parse(text) }
                .onFailure { log("cache inválido: ${it.message}") }
                .getOrNull()
        }
        if (fromCache != null) {
            return DataState(fromCache.categories, DataSource.CACHE, fromCache.updatedAt)
        }

        val fromBundle = runCatching { bundled()?.let(parser::parse) }
            .onFailure { log("dataset embarcado inválido: ${it.message}") }
            .getOrNull()
        if (fromBundle != null) {
            return DataState(fromBundle.categories, DataSource.BUNDLED, fromBundle.updatedAt)
        }

        return DataState(lastError = "Nenhum dado local disponível.")
    }

    private fun describe(e: Exception): String = when (e) {
        is HttpException -> "Servidor respondeu HTTP ${e.code()}."
        is InvalidDatasetException -> "Dados remotos inválidos: ${e.message}"
        is java.net.SocketTimeoutException -> "Tempo de conexão esgotado."
        is java.io.IOException -> "Sem conexão com a internet."
        else -> e.message ?: e::class.simpleName.orEmpty()
    }
}
