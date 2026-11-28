package br.com.ressonancia.core

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class PromotionTargetStudyTest {
    private fun stack(hero: HeroId, id: String, ability: CardAbilityId, rank: CardRank = CardRank.BRONZE): HandStack {
        val type = RulesetCatalogue.cardDefinition(ability, RulesetCatalogue.defaultRuleset).cardType
        return HandStack(ability, type, rank, (1..rank.stars).map { PhysicalCard("${id}_$it", hero, ability, type) })
    }
    private fun fixture(): CombatState {
        val base = GameEngine.setupCombat("public-study", "a1", 42L, listOf(EnemyKind.KAEL))
        return base.copy(initiative = HeroId.RHEN,
            rhen = base.rhen.copy(hand = listOf(stack(HeroId.RHEN, "attack", CardAbilityId.IMPACTO_ALVORECER),
                stack(HeroId.RHEN, "posture", CardAbilityId.POSTURA_LEAO), stack(HeroId.RHEN, "bridge", CardAbilityId.PONTE_FLAMEJANTE))),
            ilsa = base.ilsa.copy(hand = listOf(stack(HeroId.ILSA, "elo", CardAbilityId.ELO_INSPIRACAO, CardRank.SILVER))),
            enemies = base.enemies.map { it.copy(currentIntention = EnemyIntention("wait", "Espera")) })
    }

    @Test fun everyVariantIsRepeatableAndIgnoresSecretPlansNamesDeckAndRng() {
        val state = fixture()
        val public = state.publicPartnerStateFor(HeroId.ILSA).copy(pings = listOf(PingType.BRIDGE), planConfirmed = true)
        val snapshot = Json.encodeToString(state)
        val hidden = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(
            PlannedAction(ActionVerb.PLAY, "attack_1", ActionTarget.EnemyTarget("secret"))), isConfirmed = true),
            rhen = state.rhen.copy(hand = state.rhen.hand.map { handStack ->
                if (handStack.cardType == CardType.ATTACK) handStack.copy(abilityId = CardAbilityId.INVESTIDA_RUBRA,
                    members = handStack.members.map { it.copy(abilityId = CardAbilityId.INVESTIDA_RUBRA) }) else handStack
            }, drawPile = state.rhen.drawPile.reversed()),
            rng = state.rng.copy(currentState = 101L, stepCount = 500L))
        for (variant in PromotionTargetStudy.Variant.entries) {
            val plan = PromotionTargetStudy.plan(state, public, variant)
            assertEquals(plan, PromotionTargetStudy.plan(state, public, variant))
            assertEquals(plan, PromotionTargetStudy.plan(hidden, public, variant))
        }
        assertEquals(snapshot, Json.encodeToString(state))
    }

    @Test fun combinedUsesSignalsToPreferAnAlternativeAndDoesNotBlanketSkipBridgePromotions() {
        val state = fixture()
        val public = state.publicPartnerStateFor(HeroId.ILSA).copy(pings = listOf(PingType.BRIDGE))
        val targets = PromotionTargetStudy.targets(public, CardRank.SILVER, 0, HeroId.RHEN, PromotionTargetStudy.Variant.COMBINED)
        assertEquals(listOf("posture_1"), targets)
        val bridgeOnly = public.copy(handView = public.handView.filter { it.cardType == CardType.BRIDGE })
        assertEquals(listOf("bridge_1"), PromotionTargetStudy.targets(bridgeOnly, CardRank.SILVER, 0,
            HeroId.RHEN, PromotionTargetStudy.Variant.COMBINED))
    }

    @Test fun twoIndistinguishablePartnerPlansProvePublicRankingCannotGuaranteeAPromotion() {
        val base = fixture()
        val state = base.copy(rhen = base.rhen.copy(hand = listOf(base.rhen.hand.last()), drawPile = emptyList(), discardPile = emptyList()),
            ilsa = base.ilsa.copy(drawPile = emptyList(), discardPile = emptyList()))
        val public = state.publicPartnerStateFor(HeroId.ILSA)
        val ilsa = PromotionTargetStudy.plan(state, public, PromotionTargetStudy.Variant.SIGNAL_U_WINDOW)
        val passes = HeroTurnPlan(HeroId.RHEN)
        val spendsTarget = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY,
            "bridge_1", ActionTarget.EnemyTarget(state.enemies.single().instanceId))))
        assertEquals(ilsa, PromotionTargetStudy.plan(state.copy(planRhen = spendsTarget), public, PromotionTargetStudy.Variant.SIGNAL_U_WINDOW))
        val success = GameEngine.resolveTurn(state, passes, ilsa)
        val failure = GameEngine.resolveTurn(state, spendsTarget, ilsa)
        assertEquals(1, success.events.filterIsInstance<CombatDomainEvent.CardPromoted>().size)
        assertEquals(ActionFailureReason.PROMOTION_TARGET_NOT_IN_HAND,
            failure.events.filterIsInstance<CombatDomainEvent.PromotionInvalid>().single().reason)
        assertTrue(failure.events.filterIsInstance<CombatDomainEvent.CardPromoted>().isEmpty())
    }

    @Test fun signalGuardIsNarrowAndTheUltimateExceptionOnlyCoversOneEarlierWindow() {
        val state = fixture()
        val public = state.publicPartnerStateFor(HeroId.ILSA).let {
            it.copy(handView = it.handView.filter { card -> card.cardType == CardType.BRIDGE }, pings = listOf(PingType.BRIDGE))
        }
        fun pick(partner: PartnerPublicState, slot: Int = 0, initiative: HeroId = HeroId.RHEN) =
            PromotionTargetStudy.targets(partner, CardRank.SILVER, slot, initiative, PromotionTargetStudy.Variant.SIGNAL_U_WINDOW)
        assertTrue(pick(public).isEmpty())
        assertEquals(listOf("bridge_1"), pick(public.copy(pings = emptyList())))
        assertEquals(listOf("bridge_1"), pick(public, initiative = HeroId.ILSA))
        val ready = public.copy(ultimateState = UltimateState.READY)
        assertEquals(listOf("bridge_1"), pick(ready))
        assertTrue(pick(ready, slot = 1).isEmpty())
    }
}
