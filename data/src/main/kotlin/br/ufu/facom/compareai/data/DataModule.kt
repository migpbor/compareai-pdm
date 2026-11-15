package br.ufu.facom.compareai.data

import android.content.Context
import android.util.Log
import br.ufu.facom.compareai.domain.repository.CategoryRepository
import java.io.File

/** Monta o repositório com as peças do Android: assets, diretório de arquivos e a URL do build. */
fun createCategoryRepository(context: Context, baseUrl: String = BuildConfig.DATASET_BASE_URL): CategoryRepository {
    val app = context.applicationContext

    return DefaultCategoryRepository(
        remote = RetrofitDatasetSource(baseUrl),
        cache = DatasetCache(File(app.filesDir, "dataset/categorias.json")),
        bundled = { runCatching { app.assets.open("categorias.json").bufferedReader().use { it.readText() } }.getOrNull() },
        log = { Log.w("CompareAI", it) },
    )
}
