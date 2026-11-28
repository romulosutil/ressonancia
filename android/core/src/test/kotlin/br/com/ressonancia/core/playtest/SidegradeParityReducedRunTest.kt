package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.playtest.SidegradeParity.Duo
import br.com.ressonancia.core.playtest.SidegradeParity.Era
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 0.6.0 Etapa 9, Passo 1 (regra de ouro 4 e 7, B9.3): rodadas reduzidas do harness de paridade, na bateria padrão.
 * - Determinismo: a mesma configuração sai igual, CSV a CSV, em duas execuções e com 1 e com N threads.
 * - Invariantes: braços BASE de pares diferentes idênticos, 0 empréstimos com a coleção da era (nas duas jornadas), 0 violações.
 * Os critérios não são afirmados (o teste não reprova carta).
 */
class SidegradeParityReducedRunTest {
    private fun csvs(run: SidegradeParity.Run): List<String> {
        val cells = SidegradeParity.cells(run)
        return listOf(SidegradeParityEvidence.cellsCsv(cells), SidegradeParityEvidence.fightsCsv(run.rows),
            SidegradeParityEvidence.playsCsv(run.rows), SidegradeParityEvidence.extrasCsv(cells))
    }

    private fun assertClean(run: SidegradeParity.Run) {
        assertEquals("violações: ${run.violations.take(3)}", 0, run.violations.size)
        assertEquals("empréstimos: ${run.loans.take(3)}", 0, run.loans.size)
        assertEquals("braços BASE idênticos entre pares", 0, SidegradeParity.baseArmsIdentical(run))
        assertTrue(SidegradeParity.executionProblems(run).isEmpty())
        assertTrue("mediu alguma luta", run.rows.isNotEmpty())
    }

    @Test fun presentReducedRunIsDeterministicAndClean() {
        val s = SidegradeParity.Settings(
            era = Era.PRESENTE, seedsNov = 3, seedsComp = 3, threads = 1,
            pairFilter = setOf(CardAbilityId.LAMINA_ASCENDENTE, CardAbilityId.RUNA_DA_FISSURA)
        )
        val a = SidegradeParity.run(s)
        val b = SidegradeParity.run(s.copy(threads = 4))
        assertClean(a)
        assertEquals(csvs(a), csvs(b))
        assertEquals(2, a.pairs.size)
    }

    @Test fun volteriaReducedRunIsDeterministicAndCleanInEveryDuo() {
        // Duas cartas (uma do Rhen, a Ponte da dupla) e as quatro duplas; o bot das duplas com bot é o bridge-8 (PB-6 A).
        val s = SidegradeParity.Settings(
            era = Era.VOLTERIA, seedsNov = 2, seedsComp = 1, seedsSolo = 1, threads = 1,
            pairFilter = setOf(CardAbilityId.FORNALHA_AZUL, CardAbilityId.ALVORADA_DUPLA)
        )
        val a = SidegradeParity.run(s)
        val b = SidegradeParity.run(s.copy(threads = 6))
        assertClean(a)
        assertEquals(csvs(a), csvs(b))
        assertEquals(Duo.entries.toSet(), a.rows.map { it.duo }.toSet())
        // O NOVATO joga a carta nova (jogadas > 0 no braço ALT de nov+nov) e a Alvorada aparece nas métricas novas.
        val novAlt = a.rows.filter { it.duo == Duo.NOV && it.arm == SidegradeParity.Arm.ALT }
        assertTrue("o novato jogou a Fornalha", novAlt.filter { it.pair.startsWith("fornalha") }.sumOf { it.playsAlt } > 0)
        assertTrue("o novato jogou a Alvorada", novAlt.filter { it.pair.startsWith("alvorada") }.sumOf { it.extras.alvoradaPlays } > 0)
    }

    /**
     * Auditoria da Etapa 9 (B10), controle positivo do contador de empréstimos: o "0 empréstimos" das rodadas só prova algo se o contador
     * acusa um empréstimo quando ele existe. Com a coleção do Presente (base + as C do Presente, SEM as técnicas de Voltéria), a jornada
     * de Voltéria empresta as cartas da era (D6), e o mesmo braço com a coleção da era (B9.3) não empresta nada.
     */
    @Test fun theLoanCounterSeesALoanWhenTheCollectionLacksTheEraCards() {
        val s = SidegradeParity.Settings(era = Era.VOLTERIA, seedsNov = 3, threads = 1, duos = listOf(Duo.NOV))
        val pair = SidegradeParity.pairs(Era.VOLTERIA).first { it.alt == CardAbilityId.FORNALHA_AZUL }
        val presentOnly = SidegradeParity.ownedFor(SidegradeParity.collectionPairs(Era.PRESENTE))
        val withLoans = SidegradeParity.runArm(pair, SidegradeParity.Arm.BASE, Duo.NOV, 3, 1L, null, presentOnly, s)
        assertTrue("a coleção sem as cartas de Voltéria tem de gerar empréstimo", withLoans.loans.isNotEmpty())
        assertEquals(0, withLoans.violations.size)
        val eraCollection = SidegradeParity.ownedFor(SidegradeParity.collectionPairs(Era.VOLTERIA))
        val clean = SidegradeParity.runArm(pair, SidegradeParity.Arm.BASE, Duo.NOV, 3, 1L, null, eraCollection, s)
        assertEquals("a coleção da era (B9.3) não empresta", emptyList<String>(), clean.loans)
    }

    @Test fun tecnicasJ4ReducedRunIsDeterministicCleanAndPlaysEverySampledTechniqueWithoutFailures() {
        val sample = RulesetCatalogue.j4TechniqueAbilities
        val s = SidegradeParity.Settings(
            era = Era.TECNICAS_J4, seedsNov = 20, seedsComp = 10, seedsSolo = 4, threads = 4,
            pairFilter = sample
        )
        val a = SidegradeParity.run(s.copy(threads = 1))
        val b = SidegradeParity.run(s)
        assertClean(a)
        assertEquals(csvs(a), csvs(b))
        assertEquals(Duo.entries.toSet(), a.rows.map { it.duo }.toSet())
        for (c in sample) {
            val novAlt = a.rows.filter { it.duo == Duo.NOV && it.arm == SidegradeParity.Arm.ALT && it.pair.startsWith(c.code) }
            val compAlt = a.rows.filter { it.duo == Duo.COMP && it.arm == SidegradeParity.Arm.ALT && it.pair.startsWith(c.code) }
            val novPlays = novAlt.sumOf { it.playsAlt }
            val compPlays = compAlt.sumOf { it.playsAlt }
            val novFailed = novAlt.sumOf { it.extras.failed[c.code] ?: 0 }
            val compFailed = compAlt.sumOf { it.extras.failed[c.code] ?: 0 }
            println("J4 smoke ${c.code}: novPlays=$novPlays novFailed=$novFailed | botPlays=$compPlays botFailed=$compFailed")
            assertTrue("NOVATO jogou ${c.code} ($novPlays)", novPlays > 0)
            assertTrue("BOT jogou ${c.code} ($compPlays)", compPlays > 0)
            assertEquals("NOVATO sem ActionFailed em ${c.code}", 0, novFailed)
            assertEquals("BOT sem ActionFailed em ${c.code}", 0, compFailed)
        }
    }
}
