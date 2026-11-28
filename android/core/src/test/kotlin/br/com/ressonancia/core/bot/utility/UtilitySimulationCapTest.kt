package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.content.BotUtilityCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.model.CardAbilityId.*
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 0.6.0 Etapa 8 (B8.3): o teto de simulações por turno. (1) Nos estados de decisão do `behavior-bot-utility` e de lutas J.2, o número de
 * simulações de fim de turno nunca passa de [BotUtilityCatalogue.MAX_SIMULATIONS_PER_TURN] (o pior estado é impresso para o relatório).
 * (2) Num estado montado para estourar (dez cartas Ouro, quatro inimigos), a busca para exatamente no teto, de forma determinística, e o
 * plano é o melhor plano completo já avaliado, legal.
 */
class UtilitySimulationCapTest {
    @Test
    fun goldenStatesStayUnderTheCap() {
        val states = utilityAdventureStates(BotUtilityDigestGoldenTest.BOT_SEEDS_DEFAULT.toLong()) + volteriaUtilityStates(20)
        var worst = 0
        var total = 0L
        var plans = 0
        for (s in states) for (bot in HeroId.entries) {
            if (s.hero(bot).isFallen) continue
            val r = UtilityBotPlanner.planDetailed(s, bot, config = RulesetCatalogue.configFor(s))
            worst = maxOf(worst, r.simulations)
            total += r.simulations
            plans++
            assertTrue(r.simulations <= BotUtilityCatalogue.MAX_SIMULATIONS_PER_TURN)
        }
        println("CAP simulações por planejamento: média ${total / plans}, pior $worst, em $plans planejamentos")
    }

    @Test
    fun theCapCutsDeterministicallyAndKeepsTheBestEvaluatedPlan() {
        val scene = UtilityScene()
        val hand = listOf(IMPACTO_ALVORECER, CORTE_SOLAR, LAMINA_ASCENDENTE, CANHAO_DE_FORJA, NUCLEO_GIRATORIO, QUEDA_DA_BIGORNA,
            BRADO_RUBRO, LANCA_DE_CRISTAL, NEVASCA_FINA, PRISAO_CRISTAL).map { scene.stack(HeroId.RHEN, it, CardRank.GOLD) }
        val state = scene.state(
            rhenHand = hand,
            ilsaHand = listOf(scene.stack(HeroId.ILSA, VEU_ESPELHADO, CardRank.BRONZE)),
            foes = listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO, EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO).mapIndexed { i, k ->
                UtilityScene.Foe(k, hp = 200 + 10 * i, intention = scene.hit(if (i % 2 == 0) HeroId.RHEN else HeroId.ILSA, 6))
            }
        )
        val a = UtilityBotPlanner.planDetailed(state, HeroId.RHEN)
        val b = UtilityBotPlanner.planDetailed(state, HeroId.RHEN)
        println("CAP estado forçado: ${a.simulations} simulações, cortado=${a.capped}, ${a.evaluated.size} planos avaliados; ${a.plan.describe()}")
        assertTrue("o teto cortou", a.capped)
        assertEquals(BotUtilityCatalogue.MAX_SIMULATIONS_PER_TURN, a.simulations)
        assertEquals("determinístico", a.plan, b.plan)
        assertTrue(GameEngine.validatePlan(state, a.plan).isValid)
        val best = a.evaluated.filter { it.falls == a.chosen!!.falls && it.coordinationMissing == a.chosen!!.coordinationMissing }.maxOf { it.utility }
        assertTrue("o escolhido está no quase-empate do melhor avaliado", best - a.chosen!!.utility <= BotUtilityCatalogue.HYSTERESIS_MARGIN)
    }
}
