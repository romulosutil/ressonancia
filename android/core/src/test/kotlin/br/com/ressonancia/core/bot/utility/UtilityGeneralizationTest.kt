package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.content.CardDefinition
import br.com.ressonancia.core.content.CardRankSpec
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 0.6.0 Etapa 8 (B8.7): a política nova não tem ramo por carta. (1) Uma carta sintética, só deste teste, com uma combinação de ops que
 * existe no compilador e que nenhuma carta do catálogo tem (Guarda a todos + bônus de próximo Ataque próprio, numa Postura sem Provocar)
 * é jogada no cenário em que ela é a melhor, sem nenhuma linha nova no bot. Como [CardAbilityId] é um enum do modelo, o "ID novo" é um id
 * existente redefinido por `cardOverrides` só na config deste teste (Lâmina Ascendente vira o "Bastião Sintético", outra carta, outro
 * tipo); o bridge-7, que decide por id, nunca a joga. (2) Uma varredura do código-fonte de `core/bot/utility/` e de `core/bot/shared/`
 * falha se achar um id de carta literal ou os ramos por id do bridge-7.
 */
class UtilityGeneralizationTest {
    private val syntheticId = CardAbilityId.LAMINA_ASCENDENTE

    private fun syntheticConfig() = RulesetCatalogue.localJourneyRuleset.let { base ->
        val ranks = CardRank.entries.associateWith { r ->
            CardRankSpec(
                rank = r, allHeroesGuardGain = 6 + 2 * r.stars, selfNextAttackBonusFixed = 4 + 2 * r.stars,
                effectTextPt = "Guarda a todos e bônus no próximo Ataque (carta de teste).", targetSummaryPt = "Você"
            )
        }
        val def = CardDefinition(
            abilityId = syntheticId, namePt = "Bastião Sintético", cardType = CardType.POSTURE,
            flavorTextPt = "Carta que só existe neste teste.", ranks = ranks
        )
        base.copy(cardOverrides = base.cardOverrides + (syntheticId to def))
    }

    @Test
    fun syntheticCardIsPlayedWhereItIsBestWithoutABotBranch() {
        val config = syntheticConfig()
        val scene = UtilityScene(config)
        val synthetic = scene.stack(HeroId.RHEN, syntheticId, CardRank.BRONZE, cardConfig = config)
        assertEquals(CardType.POSTURE, synthetic.cardType)
        val attack = scene.stack(HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, CardRank.BRONZE)
        val state = scene.state(
            rhenHand = listOf(attack, synthetic),
            ilsaHand = listOf(scene.stack(HeroId.ILSA, CardAbilityId.PRISAO_CRISTAL, CardRank.BRONZE)),
            foes = listOf(UtilityScene.Foe(EnemyKind.ECO_LOBO, hp = 60, intention = scene.hit(HeroId.ILSA, 10))),
            ilsaHp = 6
        )
        val b8 = UtilityBotPlanner.planDetailed(state, HeroId.RHEN, config = config)
        val b7 = br.com.ressonancia.core.bot.BotPlanner.plan(state, HeroId.RHEN, config = config)
        println("GENERALIZATION bridge-7: ${b7.describe()} | bridge-8: ${b8.plan.describe()} | ${b8.traces.joinToString(" / ") { it.linePt() }}")
        val s = b8.plan.slotOf(synthetic)
        assertTrue("bridge-8 joga a carta sintética", s >= 0)
        assertTrue("antes do Ataque, que consome o bônus", b8.plan.slotOf(attack) > s)
        assertEquals("ninguém cai", 0, b8.chosen!!.falls)
        assertEquals("o bridge-7 (por id) não a joga", -1, b7.slotOf(synthetic))
        val after = GameEngine.stateBeforePaidSlot(state, b8.plan, b8.plan.paidActions.size, config)
        assertEquals("bônus consumido", 0, after.selfNextAttackBonusFixed[HeroId.RHEN] ?: 0)
    }

    @Test
    fun utilityAndSharedSourcesNameNoCardId() {
        val files = coreMainSources("bot/utility") + coreMainSources("bot/shared")
        assertTrue("fontes de bot/utility encontradas", files.any { it.name == "UtilityBotPlanner.kt" })
        val forbidden = listOf("CardAbilityId.", "otherEraBranchOf", "isPromotingEloTechnique", "abilityId ==", "abilityId !=")
        val hits = files.flatMap { f ->
            f.readLines().withIndex().filter { (_, line) -> forbidden.any { it in line } }.map { (i, line) -> "${f.name}:${i + 1}: ${line.trim()}" }
        }
        assertEquals("id de carta no bot novo", emptyList<String>(), hits)
    }
}
