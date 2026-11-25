package br.ufu.facom.compareai

import android.app.Application
import br.ufu.facom.compareai.data.createCategoryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CompareAiApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer { createCategoryRepository(this) }
        // Uma atualização remota ao abrir; o resto vem do puxar para atualizar.
        appScope.launch { container.categoryRepository.refresh() }
    }
}
