package br.ufu.facom.compareai.data

import br.ufu.facom.compareai.domain.engine.DatasetValidator
import br.ufu.facom.compareai.domain.model.Category
import br.ufu.facom.compareai.domain.model.Criterion
import br.ufu.facom.compareai.domain.model.CriterionType
import br.ufu.facom.compareai.domain.model.Product
import kotlinx.serialization.json.Json

data class ParsedDataset(
    val categories: List<Category>,
    val updatedAt: String?,
    /** Categoria descartada -> motivo. */
    val rejected: Map<String, String>,
)

class InvalidDatasetException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Converte o JSON em modelo, descartando categorias incoerentes e mantendo as outras. */
class DatasetParser(private val validator: DatasetValidator = DatasetValidator()) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = false
    }

    /** @throws InvalidDatasetException se o JSON for ilegível, de versão não suportada ou sem nenhuma categoria válida. */
    fun parse(text: String): ParsedDataset {
        val dto = try {
            json.decodeFromString(DatasetDto.serializer(), text)
        } catch (e: IllegalArgumentException) {
            throw InvalidDatasetException("JSON inválido: ${e.message?.lineSequence()?.firstOrNull()}", e)
        }
        if (dto.version > SUPPORTED_VERSION) {
            throw InvalidDatasetException("Versão ${dto.version} do dataset não suportada (máximo $SUPPORTED_VERSION).")
        }

        val rejected = linkedMapOf<String, String>()
        val mapped = dto.categories.mapNotNull { c ->
            runCatching { c.toDomain() }
                .onFailure { rejected[c.id.ifBlank { c.name }] = it.message ?: "categoria inválida" }
                .getOrNull()
        }
        val report = validator.validate(mapped)
        rejected.putAll(report.rejected)
        if (report.valid.isEmpty()) {
            throw InvalidDatasetException("Nenhuma categoria válida no dataset: $rejected")
        }

        return ParsedDataset(categories = report.valid, updatedAt = dto.updatedAt, rejected = rejected)
    }

    private fun CategoryDto.toDomain() = Category(
        id = id,
        name = name,
        description = description,
        icon = icon,
        color = color,
        criteria = criteria.map { it.toDomain() },
        pairwiseMatrix = pairwiseMatrix,
        products = products.map { it.toDomain() },
    )

    private fun CriterionDto.toDomain(): Criterion {
        val parsedType = CriterionType.entries.firstOrNull { it.name == type.uppercase() }
            ?: throw IllegalArgumentException("tipo de critério desconhecido: $type")

        return Criterion(
            id = id,
            name = name,
            unit = unit,
            type = parsedType,
            description = description,
        )
    }

    private fun ProductDto.toDomain() = Product(
        id = id,
        name = name,
        model = model,
        manufacturer = manufacturer,
        description = description,
        imageUrl = imageUrl?.takeIf { it.isNotBlank() },
        values = values,
    )

    companion object {
        const val SUPPORTED_VERSION = 1
    }
}
