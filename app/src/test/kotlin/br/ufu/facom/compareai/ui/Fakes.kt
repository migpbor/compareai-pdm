package br.ufu.facom.compareai.ui

import br.ufu.facom.compareai.domain.model.Category
import br.ufu.facom.compareai.domain.model.Criterion
import br.ufu.facom.compareai.domain.model.CriterionType
import br.ufu.facom.compareai.domain.model.Product
import br.ufu.facom.compareai.domain.repository.CategoryRepository
import br.ufu.facom.compareai.domain.repository.DataSource
import br.ufu.facom.compareai.domain.repository.DataState
import kotlinx.coroutines.flow.MutableStateFlow

class FakeRepository(initial: DataState) : CategoryRepository {
    override val state = MutableStateFlow(initial)
    var refreshCalls = 0

    override suspend fun refresh() {
        refreshCalls++
    }
}

/** Categoria com 3 critérios (desempenho e qualidade benefício, preço custo) e 3 produtos. */
fun sampleCategory(): Category {
    val criteria = listOf(
        Criterion("perf", "Desempenho", "pontos", CriterionType.BENEFIT, ""),
        Criterion("price", "Preço", "R$", CriterionType.COST, ""),
        Criterion("quality", "Qualidade", "nota 1-10", CriterionType.BENEFIT, ""),
    )
    val products = listOf(
        Product("a", "A", "", "", "", null, mapOf("perf" to 9000.0, "price" to 5000.0, "quality" to 8.0)),
        Product("b", "B", "", "", "", null, mapOf("perf" to 6000.0, "price" to 3000.0, "quality" to 7.0)),
        Product("c", "C", "", "", "", null, mapOf("perf" to 4000.0, "price" to 2500.0, "quality" to 5.0)),
    )
    val matrix = listOf(
        listOf(1.0, 3.0, 5.0),
        listOf(1.0 / 3, 1.0, 2.0),
        listOf(1.0 / 5, 1.0 / 2, 1.0),
    )

    return Category("cat", "Categoria", "", "laptop", "#3F51B5", criteria, matrix, products)
}

fun dataState(vararg categories: Category, source: DataSource = DataSource.REMOTE) =
    DataState(categories = categories.toList(), source = source, updatedAt = "2026-11-28")
