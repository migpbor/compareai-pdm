package br.ufu.facom.compareai

import br.ufu.facom.compareai.domain.engine.AhpEngine
import br.ufu.facom.compareai.domain.engine.DecisionEngine
import br.ufu.facom.compareai.domain.repository.CategoryRepository

/** Dependências do app, montadas à mão. */
class AppContainer(repository: () -> CategoryRepository) {
    val categoryRepository: CategoryRepository by lazy(repository)
    val ahpEngine = AhpEngine()
    val decisionEngine = DecisionEngine(ahpEngine)
}
