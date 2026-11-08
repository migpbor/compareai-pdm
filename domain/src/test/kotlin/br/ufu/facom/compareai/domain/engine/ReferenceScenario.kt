package br.ufu.facom.compareai.domain.engine

import br.ufu.facom.compareai.domain.model.CriterionType.BENEFIT
import br.ufu.facom.compareai.domain.model.CriterionType.COST

/** Cenário do enunciado (docs/enunciado/ahp-topsis.txt): 8 critérios, 5 notebooks. */
object ReferenceScenario {
    val pairwise: List<List<Double>> = listOf(
        listOf(1.0, 1.0 / 3, 1.0 / 2, 1.0, 2.0, 2.0, 3.0, 4.0),
        listOf(3.0, 1.0, 2.0, 3.0, 4.0, 3.0, 5.0, 5.0),
        listOf(2.0, 1.0 / 2, 1.0, 2.0, 3.0, 2.0, 4.0, 4.0),
        listOf(1.0, 1.0 / 3, 1.0 / 2, 1.0, 2.0, 1.0, 3.0, 3.0),
        listOf(1.0 / 2, 1.0 / 4, 1.0 / 3, 1.0 / 2, 1.0, 1.0 / 2, 2.0, 2.0),
        listOf(1.0 / 2, 1.0 / 3, 1.0 / 2, 1.0, 2.0, 1.0, 3.0, 3.0),
        listOf(1.0 / 3, 1.0 / 5, 1.0 / 4, 1.0 / 3, 1.0 / 2, 1.0 / 3, 1.0, 1.0),
        listOf(1.0 / 4, 1.0 / 5, 1.0 / 4, 1.0 / 3, 1.0 / 2, 1.0 / 3, 1.0, 1.0),
    )

    /** Preço, Desempenho, RAM, Armazenamento, Bateria, Tela, Peso, Suporte. */
    val weights = listOf(0.1317, 0.2974, 0.1960, 0.1165, 0.0683, 0.1068, 0.0424, 0.0409)

    val decision: List<List<Double>> = listOf(
        listOf(4200.0, 8500.0, 16.0, 512.0, 9.0, 8.0, 1.4, 2.0),
        listOf(3600.0, 6200.0, 8.0, 256.0, 11.0, 6.0, 1.8, 1.0),
        listOf(5300.0, 9800.0, 32.0, 1024.0, 7.0, 9.0, 1.6, 3.0),
        listOf(3900.0, 7000.0, 16.0, 512.0, 10.0, 7.0, 1.3, 2.0),
        listOf(4800.0, 9100.0, 16.0, 512.0, 8.0, 9.0, 1.9, 3.0),
    )

    val types = listOf(COST, BENEFIT, BENEFIT, BENEFIT, BENEFIT, BENEFIT, COST, BENEFIT)

    /** Por alternativa A..E: S+, S-, C*. */
    val sPlus = listOf(0.0884, 0.1419, 0.0266, 0.0972, 0.0878)
    val sMinus = listOf(0.0607, 0.0264, 0.1418, 0.0506, 0.0680)
    val closeness = listOf(0.4068, 0.1570, 0.8419, 0.3423, 0.4365)

    /** Ordem esperada: C, E, A, D, B. */
    val rankingIndices = listOf(2, 4, 0, 3, 1)
}
