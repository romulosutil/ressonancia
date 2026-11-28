package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.playtest.SidegradeD1.Cell
import br.com.ressonancia.core.playtest.SidegradeD1.Est
import br.com.ressonancia.core.playtest.SidegradeD1.Option
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 0.6.0 Etapa 9, Passo 2: as regras das opções D1-A…D1-E e das marcas da B9.9 em células sintéticas (a leitura de "A D1 nesta etapa"),
 * para a auditoria conferir sem rodar a medição. Nenhum veredito de carta real é afirmado aqui.
 */
class SidegradeD1Test {
    private val card = CardAbilityId.SENTENCA_EM_CONTAGEM
    private fun cell(duo: String, enc: String, dt: Double = 0.0, dd: Double = 0.0, w: Double = 0.1, playsC: Double = 1.0) =
        Cell(card, CardAbilityId.PRISAO_CRISTAL, duo, enc, 1000, Est(dt, dt - w, dt + w), Est(dd, dd - 2 * w, dd + 2 * w), 20.0, 1.0, playsC)

    private fun cells(vararg over: Cell): List<Cell> {
        val base = listOf("nov+nov", "bot+bot").flatMap { d -> SidegradeD1.criteriaEncounters.map { cell(d, it) } }
        return base.map { c -> over.firstOrNull { it.duo == c.duo && it.enc == c.enc } ?: c }
    }

    @Test fun allInsideTolerancePassesEveryOption() {
        val cs = cells()
        for (o in Option.entries) assertTrue(o.code, SidegradeD1.decide(o, cs).passes)
    }

    @Test fun bossDefeatOfTheNoviceFailsAButNotC2AndNotTheNoviceToleranceInC() {
        // nov+nov chefe +4 pp: fora do (2) (3 pp), dentro do (3) (5 pp).
        val cs = cells(cell("nov+nov", "chefe", dd = 4.0))
        assertFalse(SidegradeD1.decide(Option.A, cs).passes)
        assertTrue("D1-C: nov+nov só responde ao (3)", SidegradeD1.decide(Option.C, cs).passes)
        assertTrue("D1-E: a média dos 4 perfis (1 pp) fica dentro", SidegradeD1.decide(Option.E, cs).passes)
        val d = SidegradeD1.decide(Option.D, cs)
        assertTrue("D1-D: pior além da tolerância vira aviso", d.passes)
        assertTrue(d.warning.startsWith("troca desfavorável"))
    }

    @Test fun theIntervalDecidesInB() {
        // +3,5 pp com IC [3,3; 3,7] fica fora pelo IC inteiro; com IC largo [1,5; 5,5] (cruza) passa em D1-B e falha em D1-A.
        val narrow = cells(cell("nov+nov", "chefe", dd = 3.5, w = 0.1))
        val wide = cells(cell("nov+nov", "chefe", dd = 3.5, w = 1.0))
        assertFalse(SidegradeD1.decide(Option.B, narrow).passes)
        assertTrue(SidegradeD1.decide(Option.B, wide).passes)
        assertFalse(SidegradeD1.decide(Option.A, wide).passes)
        assertNotNull("decisão frágil", SidegradeD1.fragile(wide, SidegradeD1.decide(Option.A, wide)))
    }

    @Test fun theFragileMarkNamesTheCriterion() {
        // Auditoria B6 (o caso de Martelo/Colmeia/Alvorada): +5,1 pp com IC [3,6; 6,6] tem o IC inteiro fora do (2) (3 pp) e cruza só o (3) (5 pp).
        val boss = Cell(card, CardAbilityId.PRISAO_CRISTAL, "nov+nov", "chefe", 1000, Est(0.0, -0.1, 0.1), Est(5.1, 3.6, 6.6), 20.0, 1.0, 1.0)
        val cs = cells(boss)
        val a = SidegradeD1.decide(Option.A, cs)
        assertFalse(a.c2)
        assertEquals(false, a.c3)
        assertEquals("frágil (IC cruza): (3) chefe/nov+nov", SidegradeD1.fragile(cs, a))
        // +3,5 pp com IC [1,5; 5,5]: o IC cruza o (2) e o (3) passa pela estimativa; a marca é do (2).
        val wide = cells(cell("nov+nov", "chefe", dd = 3.5, w = 1.0))
        assertEquals("frágil (IC cruza): (2) chefe/nov+nov", SidegradeD1.fragile(wide, SidegradeD1.decide(Option.A, wide)))
    }

    @Test fun dominanceInEveryProfileOfADuoFailsCriterionOne() {
        val better = SidegradeD1.criteriaEncounters.map { cell("bot+bot", it, dt = -0.8) }.toTypedArray()
        val cs = cells(*better)
        val a = SidegradeD1.decide(Option.A, cs)
        assertFalse(a.c1)
        assertFalse("D1-D: melhor além da tolerância continua reprovando", SidegradeD1.decide(Option.D, cs).passes)
    }

    @Test fun marksLowUseAndBotConditioned() {
        // C jogada a 0,2 de A no nov+nov: "pouco uso". Só bot+bot fora do limite numa carta de P18: "condicionado ao bot".
        val low = cells(*SidegradeD1.criteriaEncounters.map { cell("nov+nov", it, playsC = 0.2) }.toTypedArray())
        assertTrue(SidegradeD1.useRatio(low).getValue("nov+nov") < SidegradeD1.LOW_USE_RATIO)
        val botOnly = cells(cell("bot+bot", "elite", dt = 0.7))
        val a = SidegradeD1.decide(Option.A, botOnly)
        assertFalse(a.passes)
        assertEquals(true, SidegradeD1.botConditioned(card, botOnly, a)?.contains("P18"))
        val novToo = cells(cell("bot+bot", "elite", dt = 0.7), cell("nov+nov", "elite", dt = 0.7))
        assertNull(SidegradeD1.botConditioned(card, novToo, SidegradeD1.decide(Option.A, novToo)))
    }
}
