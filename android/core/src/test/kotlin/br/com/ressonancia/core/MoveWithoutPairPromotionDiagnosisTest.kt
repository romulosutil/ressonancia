package br.com.ressonancia.core

import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.PromotionTextPt
import br.com.ressonancia.core.rules.TurnPlaybackBuilder
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

/**
 * Regressão do relato do 0.6.0-dev.7: "uma carta evoluía só de mover ela, sem ter outra para isso".
 * Não era regra: com Iniciativa de Ilsa, o M de Rhen resolve antes do Elo Prata do bot (ação 1). O Elo promovia a carta que
 * Rhen acabara de mover e o playback dizia só "A carta #id subiu..."; a prévia de Rhen (sem o plano secreto do bot) mostrava
 * Bronze. A correção é de apresentação: o evento leva o nome da carta e de quem promoveu, e o texto diz que não é fusão.
 */
class MoveWithoutPairPromotionDiagnosisTest {

    private fun card(id: String, owner: HeroId, ability: CardAbilityId, type: CardType) = PhysicalCard(id, owner, ability, type)
    private fun single(c: PhysicalCard) = HandStack(c.abilityId, c.cardType, CardRank.BRONZE, listOf(c))

    private fun state(): CombatState {
        val base = GameEngine.setupCombat("diag_move", "a1", 42L, listOf(EnemyKind.ECO_LOBO))
        val rhenHand = listOf(
            single(card("r_ir_1", HeroId.RHEN, CardAbilityId.INVESTIDA_RUBRA, CardType.ATTACK)),
            single(card("r_ia_1", HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, CardType.ATTACK)),
            single(card("r_pf_1", HeroId.RHEN, CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE)),
            single(card("r_ir_2", HeroId.RHEN, CardAbilityId.INVESTIDA_RUBRA, CardType.ATTACK)),
            single(card("r_pl_1", HeroId.RHEN, CardAbilityId.POSTURA_LEAO, CardType.POSTURE))
        )
        val elo = HandStack(CardAbilityId.ELO_INSPIRACAO, CardType.INSPIRATION, CardRank.SILVER, listOf(
            card("i_elo_1", HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO, CardType.INSPIRATION),
            card("i_elo_2", HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO, CardType.INSPIRATION)))
        val ilsaHand = listOf(
            single(card("i_pc_1", HeroId.ILSA, CardAbilityId.PRISAO_CRISTAL, CardType.CONTROL)),
            elo,
            single(card("i_pc_2", HeroId.ILSA, CardAbilityId.PRISAO_CRISTAL, CardType.CONTROL)),
            single(card("i_ve_1", HeroId.ILSA, CardAbilityId.VEU_ESPELHADO, CardType.GUARD))
        )
        return base.copy(initiative = HeroId.ILSA)
            .updateHero(HeroId.RHEN) { it.copy(hand = rhenHand, sparks = 0, sparksGainedThisTurn = 0) }
            .updateHero(HeroId.ILSA) { it.copy(hand = ilsaHand, sparks = 0, sparksGainedThisTurn = 0) }
    }

    private fun rhenPlan(s: CombatState): HeroTurnPlan {
        val enemy = s.enemies.first().instanceId
        return HeroTurnPlan(
            heroId = HeroId.RHEN,
            freeMove = PlannedAction(ActionVerb.FREE_MOVE, "r_pf_1", ActionTarget.MoveDestination(MoveTarget.ToStart)),
            paidActions = listOf(
                PlannedAction(ActionVerb.PLAY, "r_pf_1", ActionTarget.EnemyTarget(enemy)),
                PlannedAction(ActionVerb.PLAY, "r_ir_1", ActionTarget.EnemyTarget(enemy)),
                PlannedAction(ActionVerb.PLAY, "r_ir_2", ActionTarget.EnemyTarget(enemy))
            )
        )
    }

    @Test fun moveWithoutSameAbilityNeighbourNeverChangesRankOrGrantsMoveSpark() {
        val s = state()
        val preview = GameEngine.preview(s, rhenPlan(s).copy(paidActions = listOf(PlannedAction.pass(), PlannedAction.pass(), PlannedAction.pass())))
        val ponte = preview.simulatedHandAfterPlan.first()
        assertEquals("r_pf_1", ponte.primaryPhysicalId)
        assertEquals(CardRank.BRONZE, ponte.rank)
        assertEquals(1, ponte.members.size)
        assertEquals(5, preview.simulatedHandAfterPlan.size)
        assertEquals(0, preview.predictedSparksGainedOwnActions)
    }

    @Test fun botEloPromotionAfterRhensMoveIsNamedAndNotReadAsAFusion() {
        val s = state()
        val ilsa = BotPlanner.plan(s, HeroId.ILSA)
        val rhen = rhenPlan(s)
        // The human's preview cannot know the bot's secret Elo: the Ponte is predicted as Bronze.
        assertEquals(CardRank.BRONZE, GameEngine.preview(s, rhen).actionPreviews.first { it.slotLabel == "1" }.resolvedRank)

        val res = GameEngine.resolveTurn(s, rhen, ilsa, "diag_move_t1")
        assertTrue("Rhen não teve fusão ao mover",
            res.events.filterIsInstance<CombatDomainEvent.HandMerged>().none { it.heroId == HeroId.RHEN && !it.fromDrawOrUninspire })
        assertTrue("Rhen não ganhou Centelha de fusão por movimento",
            res.events.filterIsInstance<CombatDomainEvent.SparkGained>().none { it.heroId == HeroId.RHEN && it.sourcePt == "Fusão por movimento" })

        val promoted = res.events.filterIsInstance<CombatDomainEvent.CardPromoted>().single()
        assertEquals("r_pf_1", promoted.targetPhysicalCardId)
        assertEquals(CardAbilityId.PONTE_FLAMEJANTE, promoted.abilityId)
        assertEquals(CardAbilityId.ELO_INSPIRACAO, promoted.sourceAbilityId)
        val rhenPlay = res.events.filterIsInstance<CombatDomainEvent.ActionExecuted>()
            .first { it.heroId == HeroId.RHEN && it.originPhysicalCardId == "r_pf_1" && it.verb == ActionVerb.PLAY }
        assertEquals(CardRank.SILVER, rhenPlay.resolvedRank)

        val steps = res.causeAndEffectSteps
        val moveStep = steps.indexOfFirst { it.causeTitlePt.startsWith("Rhen [M]") }
        val promoStep = steps.single { it.confirmedEvent is CombatDomainEvent.CardPromoted }
        assertTrue("No playback, o M de Rhen vem antes da promoção", moveStep in 0 until promoStep.stepIndex)
        assertEquals(HeroId.ILSA, promoStep.actorHeroId)
        assertEquals("Elo de Inspiração → Rhen", promoStep.causeTitlePt)
        assertEquals("Elo de Inspiração da Ilsa promoveu Ponte Flamejante de Rhen: Bronze → Prata (Inspirada; não funde neste turno).",
            promoStep.effectSummaryPt)
        assertFalse("Sem ID físico no texto ao jogador", promoStep.effectSummaryPt.contains("r_pf_1"))
    }

    @Test fun promotionSavedBeforeTheNamesExistedStillReadsWithoutPhysicalIds() {
        val legacy = Json.decodeFromString<CombatDomainEvent>(
            Json.encodeToString<CombatDomainEvent>(CombatDomainEvent.CardPromoted(HeroId.RHEN, "rhen_corte_solar_1", CardRank.BRONZE, CardRank.SILVER))
                .replace(",\"abilityId\":null", "").replace(",\"sourceAbilityId\":null", "")
        ) as CombatDomainEvent.CardPromoted
        assertNull(legacy.abilityId)
        val config = RulesetCatalogue.defaultRuleset
        val step = TurnPlaybackBuilder.buildCauseAndEffectTimeline(listOf(legacy), config).single()
        assertEquals("Ilsa promoveu uma carta de Rhen: Bronze → Prata (Inspirada; não funde neste turno).", step.effectSummaryPt)
        assertEquals("Ilsa → Rhen · carta vira Prata", PromotionTextPt.arenaTitle(legacy, config))
        assertEquals("Promovida por Ilsa, não é fusão. Já vale Prata se for jogada depois.", PromotionTextPt.arenaHint(legacy, config))
    }

    @Test fun promotionToStringKeepsThePreDev8ShapeForTheGoldenDigests() {
        val ev = CombatDomainEvent.CardPromoted(HeroId.RHEN, "r_pf_1", CardRank.BRONZE, CardRank.SILVER,
            CardAbilityId.PONTE_FLAMEJANTE, CardAbilityId.ELO_INSPIRACAO)
        assertEquals("CardPromoted(targetHeroId=RHEN, targetPhysicalCardId=r_pf_1, fromRank=BRONZE, toRank=SILVER)", ev.toString())
    }
}
