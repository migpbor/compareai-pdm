package br.ufu.facom.compareai.data

import br.ufu.facom.compareai.domain.engine.AhpEngine
import br.ufu.facom.compareai.domain.repository.DataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DefaultCategoryRepositoryTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val server = MockWebServer()
    private val dataset = File(System.getProperty("compareai.dataset")).readText()
    private lateinit var cacheFile: File

    @Before
    fun setUp() {
        server.start()
        cacheFile = File(tmp.root, "cache/categorias.json")
    }

    @After
    fun tearDown() {
        server.close()
    }

    private fun repository(bundled: String? = dataset, readTimeoutMs: Long = 2_000): DefaultCategoryRepository {
        val client = OkHttpClient.Builder().readTimeout(readTimeoutMs, TimeUnit.MILLISECONDS).build()

        return DefaultCategoryRepository(
            remote = RetrofitDatasetSource(server.url("/").toString(), client, retryDelayMs = 0),
            cache = DatasetCache(cacheFile),
            bundled = { bundled },
        )
    }

    private fun ok(body: String) = MockResponse.Builder().code(200).body(body).build()
    private fun status(code: Int) = MockResponse.Builder().code(code).body("erro").build()

    @Test
    fun `sem cache abre com o embarcado`() {
        val state = repository().state.value
        assertEquals(DataSource.BUNDLED, state.source)
        assertEquals(4, state.categories.size)
    }

    @Test
    fun `remoto valido grava cache e emite REMOTE`() = runTest {
        val remote = dataset.replace("\"Notebooks Corporativos\"", "\"Notebooks Remotos\"")
        server.enqueue(ok(remote))
        val repo = repository()

        repo.refresh()

        val state = repo.state.value
        assertEquals(DataSource.REMOTE, state.source)
        assertEquals("Notebooks Remotos", state.categories.first().name)
        assertNull(state.lastError)
        assertEquals(remote, cacheFile.readText())
        assertEquals("/categorias.json", server.takeRequest().target)
        // Próxima abertura usa o cache.
        assertEquals(DataSource.CACHE, repository().state.value.source)
    }

    @Test
    fun `erro 500 tenta de novo uma vez e mantem o embarcado`() = runTest {
        server.enqueue(status(500))
        server.enqueue(status(503))
        val repo = repository()

        repo.refresh()

        val state = repo.state.value
        assertEquals(DataSource.BUNDLED, state.source)
        assertEquals(4, state.categories.size)
        assertTrue(state.lastError!!.contains("503"), state.lastError)
        assertEquals(2, server.requestCount)
        assertTrue(!cacheFile.exists())
    }

    @Test
    fun `5xx seguido de sucesso recupera na segunda tentativa`() = runTest {
        server.enqueue(status(502))
        server.enqueue(ok(dataset))
        val repo = repository()

        repo.refresh()

        assertEquals(DataSource.REMOTE, repo.state.value.source)
    }

    @Test
    fun `404 nao tenta de novo`() = runTest {
        server.enqueue(status(404))
        val repo = repository()

        repo.refresh()

        assertEquals(1, server.requestCount)
        assertTrue(repo.state.value.lastError!!.contains("404"))
    }

    @Test
    fun `JSON quebrado nao sobrescreve cache bom`() = runTest {
        DatasetCache(cacheFile).write(dataset)
        server.enqueue(ok("{ isto não é json"))
        val repo = repository()

        repo.refresh()

        val state = repo.state.value
        assertEquals(DataSource.CACHE, state.source)
        assertEquals(dataset, cacheFile.readText())
        assertTrue(state.lastError!!.startsWith("Dados remotos inválidos"), state.lastError)
    }

    @Test
    fun `timeout cai no fallback`() = runTest {
        repeat(2) { server.enqueue(MockResponse.Builder().code(200).body(dataset).bodyDelay(1, TimeUnit.SECONDS).build()) }
        val repo = repository(readTimeoutMs = 100)

        repo.refresh()

        assertEquals(DataSource.BUNDLED, repo.state.value.source)
        assertNotNull(repo.state.value.lastError)
        assertTrue(!repo.state.value.refreshing)
    }

    @Test
    fun `servidor fora do ar vira mensagem de sem conexao`() = runTest {
        val repo = repository()
        server.close()

        repo.refresh()

        assertEquals("Sem conexão com a internet.", repo.state.value.lastError)
    }

    @Test
    fun `categoria remota incoerente e descartada e as outras entram`() = runTest {
        // Tira o valor c1 do primeiro produto de notebooks.
        val broken = dataset.replaceFirst("\"c1\": 9800,", "")
        server.enqueue(ok(broken))
        val repo = repository()

        repo.refresh()

        val ids = repo.state.value.categories.map { it.id }
        assertEquals(DataSource.REMOTE, repo.state.value.source)
        assertEquals(listOf("smartphones_premium", "veiculos_eletricos", "provedores_nuvem"), ids)
    }

    @Test
    fun `versao maior que a suportada e ignorada`() = runTest {
        server.enqueue(ok(dataset.replaceFirst("\"version\": 1", "\"version\": 99")))
        val repo = repository()

        repo.refresh()

        assertEquals(DataSource.BUNDLED, repo.state.value.source)
        assertTrue(repo.state.value.lastError!!.contains("99"))
    }

    @Test
    fun `cache corrompido cai no embarcado`() {
        cacheFile.parentFile!!.mkdirs()
        cacheFile.writeText("lixo")
        assertEquals(DataSource.BUNDLED, repository().state.value.source)
    }

    @Test
    fun `sem cache e sem embarcado fica vazio com erro`() {
        val state = repository(bundled = null).state.value
        assertEquals(DataSource.NONE, state.source)
        assertTrue(state.categories.isEmpty())
        assertNotNull(state.lastError)
    }

    @Test
    fun `dataset do repo e valido e todas as matrizes sugeridas tem RC ate 0,10`() {
        val parsed = DatasetParser().parse(dataset)
        assertEquals(4, parsed.categories.size)
        assertTrue(parsed.rejected.isEmpty(), parsed.rejected.toString())
        parsed.categories.forEach { c ->
            assertEquals(5, c.criteria.size, c.id)
            assertEquals(4, c.products.size, c.id)
            assertTrue(AhpEngine().calculate(c.pairwiseMatrix).cr <= 0.10, c.id)
        }
    }

    @Test
    fun `refresh simultaneo faz uma busca so e termina sem refreshing`() = runTest {
        server.enqueue(MockResponse.Builder().code(200).body(dataset).bodyDelay(300, TimeUnit.MILLISECONDS).build())
        server.enqueue(ok(dataset))
        val repo = repository()

        coroutineScope {
            launch(Dispatchers.IO) { repo.refresh() }
            launch(Dispatchers.IO) { repo.refresh() }
        }

        assertEquals(1, server.requestCount)
        assertEquals(DataSource.REMOTE, repo.state.value.source)
        assertTrue(!repo.state.value.refreshing)
    }

    @Test
    fun `falha ao gravar o cache nao apaga o cache bom`() {
        DatasetCache(cacheFile).write(dataset)
        // Um diretório no lugar do temporário faz a escrita falhar.
        File(cacheFile.parentFile, cacheFile.name + ".tmp").mkdirs()

        runCatching { DatasetCache(cacheFile).write("novo") }

        assertEquals(dataset, cacheFile.readText())
    }
}
