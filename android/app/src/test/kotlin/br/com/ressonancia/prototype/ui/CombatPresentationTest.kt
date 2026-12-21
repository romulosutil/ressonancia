package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.TurnPlaybackBuilder
import br.com.ressonancia.core.replay.ReferenceScenarios
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class CombatPresentationTest {
    private fun stack(id: String, hero: HeroId, ability: CardAbilityId, type: CardType, rank: CardRank = CardRank.BRONZE) =
        HandStack(ability, type, rank, listOf(PhysicalCard(id, hero, ability, type)))

    private fun base(enemies: List<EnemyKind> = listOf(EnemyKind.KAEL)): CombatState =
        // Pinned to 5.0-T.1: the expected HP below are T.1 numbers.
        GameEngine.setupCombat("presentation", "attempt", 20261021L, enemies, config = br.com.ressonancia.core.content.RulesetCatalogue.rulesetT1)
            .updateHero(HeroId.RHEN) { it.copy(hand = emptyList(), drawPile = emptyList(), discardPile = emptyList(), guard = 0) }
            .updateHero(HeroId.ILSA) { it.copy(hand = emptyList(), drawPile = emptyList(), discardPile = emptyList(), guard = 0) }

    @Test fun hpAndGuardChangeAtConfirmedImpactAndPlaybackNeverChangesTheResult() {
        val card = stack("corte", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val start = base().let { it.copy(enemies = listOf(it.enemies.single().copy(guard = 7))) }
            .updateHero(HeroId.RHEN) { it.copy(hand = listOf(card)) }
        val plan = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY, card.primaryPhysicalId,
            ActionTarget.EnemyTarget(start.enemies.single().instanceId))))
        val result = GameEngine.resolveTurn(start, plan, HeroTurnPlan(HeroId.ILSA))
        val saved = Json.encodeToString(result)
        val frames = CombatPresentation.frames(result)
        val hit = frames.first { it.event is CombatDomainEvent.DamageDealtToEnemy }
        val ev = hit.event as CombatDomainEvent.DamageDealtToEnemy
        assertEquals(start.enemies.single().hp, CombatPresentation.stateAt(result, frames, hit.index, false).enemies.single().hp)
        assertEquals(7, hit.before.enemies.single().guard)
        assertEquals(ev.remainingHp, CombatPresentation.stateAt(result, frames, hit.index, true).enemies.single().hp)
        assertEquals(3, ev.hpLost)
        assertEquals(0, hit.after.enemies.single().guard)
        assertEquals(CardAbilityId.CORTE_SOLAR, hit.card!!.abilityId)
        assertFalse("A card played publicly may be shown at its impact", hit.concealsHandCardFor(HeroId.ILSA))
        repeat(3) { CombatPresentation.frames(result) }
        assertEquals(saved, Json.encodeToString(result))
        assertEquals(start.rng, result.presentationStartState!!.rng)
        assertEquals(result.nextState, CombatPresentation.stateAt(result, frames, frames.size, false))
    }

    @Test fun fusionKeepsItsIncomingCardsAndResolvedRankForTheFollowingAttack() {
        val a = stack("corte_a", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val b = stack("corte_b", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val between = stack("postura", HeroId.RHEN, CardAbilityId.POSTURA_LEAO, CardType.POSTURE)
        val start = base().updateHero(HeroId.RHEN) { it.copy(hand = listOf(a, between, b)) }
        val plan = HeroTurnPlan(HeroId.RHEN,
            freeMove = PlannedAction(ActionVerb.FREE_MOVE, b.primaryPhysicalId, ActionTarget.MoveDestination(MoveTarget.AfterAnchor(a.primaryPhysicalId))),
            paidActions = listOf(PlannedAction(ActionVerb.PLAY, a.primaryPhysicalId, ActionTarget.EnemyTarget(start.enemies.single().instanceId))))
        val result = GameEngine.resolveTurn(start, plan, HeroTurnPlan(HeroId.ILSA))
        val frames = CombatPresentation.frames(result)
        val merge = frames.first { it.event is CombatDomainEvent.HandMerged }
        assertEquals(listOf(CardRank.BRONZE, CardRank.BRONZE), merge.mergeInputs.map { it.rank })
        assertEquals(CardRank.SILVER, merge.card!!.rank)
        assertFalse(merge.concealsHandCardFor(HeroId.RHEN))
        assertTrue("The partner's unplayed card stays concealed during fusion", merge.concealsHandCardFor(HeroId.ILSA))
        assertEquals(setOf("corte_a", "corte_b"), merge.after.rhen.hand.first().members.map { it.id }.toSet())
        val hit = frames.first { it.event is CombatDomainEvent.DamageDealtToEnemy }
        assertEquals(CardRank.SILVER, hit.card!!.rank)
        assertEquals(setOf("corte_a", "corte_b"), hit.card.physicalIds.toSet())
        assertTrue(merge.index < hit.index)
    }

    @Test fun bridgeArrivesBeforeFusionAndPreservesBothOwnersAndTransit() {
        val sent = stack("ponte_r", HeroId.RHEN, CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE)
        val receive = stack("ponte_i", HeroId.ILSA, CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE)
        val start = base().updateHero(HeroId.RHEN) { it.copy(hand = listOf(sent)) }
            .updateHero(HeroId.ILSA) { it.copy(hand = listOf(receive)) }
        val plan = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.BRIDGE, sent.primaryPhysicalId, ActionTarget.HeroTarget(HeroId.ILSA))))
        val result = GameEngine.resolveTurn(start, plan, HeroTurnPlan(HeroId.ILSA))
        val frames = CombatPresentation.frames(result)
        val travel = frames.first { it.event is CombatDomainEvent.BridgeTransferred }
        assertTrue(travel.after.rhen.hand.isEmpty())
        assertEquals("ponte_r", travel.after.ilsa.hand.first().primaryPhysicalId)
        val merge = frames.first { it.event is CombatDomainEvent.HandMerged }
        assertTrue(travel.index < merge.index)
        val merged = merge.after.ilsa.hand.single()
        assertTrue(merged.inTransit)
        assertEquals(setOf(HeroId.RHEN, HeroId.ILSA), merged.members.map { it.owner }.toSet())
        assertEquals(setOf("ponte_r", "ponte_i"), merged.members.map { it.id }.toSet())
    }

    @Test fun resonanceCelebrationDoesNotApplyDamageASecondTime() {
        val start = base()
        val enemy = start.enemies.single()
        val damage = CombatDomainEvent.DamageDealtToEnemy(null, "Ressonância", enemy.instanceId, "Kael", 30, 30, 10, 20, 320, 0, isResonance = true)
        val marker = CombatDomainEvent.DoubleResonanceTriggered(enemy.instanceId, "Kael", 30, true)
        val events = listOf(damage, marker)
        val result = TurnResolutionResult("res", 1, start.copy(enemies = listOf(enemy.copy(hp = 320))), events, emptyList(),
            TurnPlaybackBuilder.buildCauseAndEffectTimeline(events, br.com.ressonancia.core.content.RulesetCatalogue.defaultRuleset), presentationStartState = start)
        val frames = CombatPresentation.frames(result)
        assertEquals(320, frames.last().after.enemies.single().hp)
        assertNull(frames.first().card)
        assertEquals(frames.first().after.enemies.single().hp, frames.last().after.enemies.single().hp)
    }

    @Test fun damageToHeroUsesItsConfirmedTargetAndRemainingGuard() {
        val start = base().updateHero(HeroId.RHEN) { it.copy(guard = 8) }
        val event = CombatDomainEvent.DamageDealtToHero(start.enemies.single().instanceId, "Kael", HeroId.RHEN, 12, 12, 8, 4, 76, 0)
        val result = TurnResolutionResult("hero_hit", 1, start, listOf(event), emptyList(),
            TurnPlaybackBuilder.buildCauseAndEffectTimeline(listOf(event), br.com.ressonancia.core.content.RulesetCatalogue.defaultRuleset), presentationStartState = start)
        val frame = CombatPresentation.frames(result).single()
        assertEquals(80, frame.before.rhen.hp)
        assertEquals(76, frame.after.rhen.hp)
        assertEquals(0, frame.after.rhen.guard)
        assertEquals(60, frame.after.ilsa.hp)
        assertNull(frame.card)
    }

    @Test fun areaAttackHasOneConfirmedHitForEachTargetAndNoDamageOnOtherTargets() {
        val card = stack("area", HeroId.RHEN, CardAbilityId.INVESTIDA_RUBRA, CardType.ATTACK, CardRank.GOLD)
        val start = base(listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO)).updateHero(HeroId.RHEN) { it.copy(hand = listOf(card)) }
        val plan = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(PlannedAction(ActionVerb.PLAY, "area", ActionTarget.EnemyTarget(start.enemies.first().instanceId))))
        val frames = CombatPresentation.frames(GameEngine.resolveTurn(start, plan, HeroTurnPlan(HeroId.ILSA)))
        val hits = frames.filter { it.event is CombatDomainEvent.DamageDealtToEnemy }
        assertEquals(2, hits.size)
        assertEquals(35, hits.first().after.enemies[1].hp)
        assertEquals(27, hits.last().after.enemies[0].hp)
        assertEquals(17, hits.last().after.enemies[1].hp)
    }

    @Test fun serializationRetainsStartSnapshotTypedEventsAndPhysicalIdentity() {
        val start = base()
        val result = GameEngine.resolveTurn(start, HeroTurnPlan(HeroId.RHEN), HeroTurnPlan(HeroId.ILSA))
        val restored = Json.decodeFromString<TurnResolutionResult>(Json.encodeToString(result))
        assertEquals(result, restored)
        assertEquals(start, restored.presentationStartState)
        assertEquals(CombatPresentation.frames(result), CombatPresentation.frames(restored))
        assertTrue(restored.causeAndEffectSteps.all { it.confirmedEvent != null })
    }

    @Test fun olderSavedResultsStayReadableWithoutInventingAnimationState() {
        val result = TurnResolutionResult("legacy", 1, base(), emptyList(), listOf("Histórico"))
        val json = Json { encodeDefaults = false }
        val restored = json.decodeFromString<TurnResolutionResult>(json.encodeToString(result))
        assertNull(restored.presentationStartState)
        assertTrue(CombatPresentation.frames(restored).isEmpty())
    }

    @Test fun preparedVisualScenarioUsesExactlyTheOriginalTwelvePhysicalCardsPerHero() {
        val state = ReferenceScenarios.createVisualCombatScenario()
        assertTrue(state.isReferenceScenario)
        for (hero in listOf(state.rhen, state.ilsa)) {
            assertEquals(6, hero.hand.size)
            val cards = hero.hand.flatMap { it.members } + hero.drawPile
            assertEquals(12, cards.size)
            assertEquals(12, cards.map { it.id }.distinct().size)
            assertTrue(cards.all { it.owner == hero.heroId })
            assertEquals(0, hero.sparks)
            assertTrue(hero.hand.all { it.rank == CardRank.BRONZE })
        }
    }

    @Test fun victoryDoesNotPresentActionsThatNeverResolved() {
        val first = stack("fatal", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val second = stack("unused", HeroId.RHEN, CardAbilityId.INVESTIDA_RUBRA, CardType.ATTACK)
        val start = base(listOf(EnemyKind.ECO_LOBO)).let { it.copy(enemies = listOf(it.enemies.single().copy(hp = 10))) }
            .updateHero(HeroId.RHEN) { it.copy(hand = listOf(first, second)) }
        val plan = HeroTurnPlan(HeroId.RHEN, paidActions = listOf(first, second).map {
            PlannedAction(ActionVerb.PLAY, it.primaryPhysicalId, ActionTarget.EnemyTarget(start.enemies.single().instanceId))
        })
        val result = GameEngine.resolveTurn(start, plan, HeroTurnPlan(HeroId.ILSA))
        val frames = CombatPresentation.frames(result)
        assertEquals(CombatPhase.VICTORY, result.nextState.phase)
        assertEquals(1, frames.count { it.event is CombatDomainEvent.DamageDealtToEnemy })
        assertFalse(frames.any { it.card?.physicalIds?.contains("unused") == true })
        assertEquals(result.nextState, CombatPresentation.stateAt(result, frames, frames.size, true))
    }

    @Test fun bronzeInspirationHasItsOwnPublicBeatEvenWithoutDamageOrPromotion() {
        val elo = stack("elo_bronze", HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO, CardType.INSPIRATION)
        val start = base().updateHero(HeroId.ILSA) { it.copy(hand = listOf(elo)) }
        val plan = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(PlannedAction(ActionVerb.PLAY,
            elo.primaryPhysicalId, ActionTarget.HeroTarget(HeroId.RHEN))))
        val result = GameEngine.resolveTurn(start, HeroTurnPlan(HeroId.RHEN), plan)
        val frame = CombatPresentation.frames(result).first { (it.event as? CombatDomainEvent.ActionExecuted)?.abilityId == CardAbilityId.ELO_INSPIRACAO }
        assertTrue("The partner must see the support card they actually played", frame.isFeatured)
        assertEquals(CardAbilityId.ELO_INSPIRACAO, frame.card?.abilityId)
        assertEquals(listOf("elo_bronze"), frame.card?.physicalIds)
        assertFalse(frame.concealsHandCardFor(HeroId.RHEN))
        assertTrue(frame.durationMs >= 800)
        assertTrue(frame.summaryPt!!.contains("Rhen"))
    }

    @Test fun promotionRevealsThePlayedEloButKeepsItsUnplayedPartnerTargetConcealed() {
        val elo = stack("elo_silver", HeroId.ILSA, CardAbilityId.ELO_INSPIRACAO, CardType.INSPIRATION, CardRank.SILVER)
        val attack = stack("waiting_attack", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val start = base().updateHero(HeroId.ILSA) { it.copy(hand = listOf(elo)) }
            .updateHero(HeroId.RHEN) { it.copy(hand = listOf(attack)) }
        val plan = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(PlannedAction(ActionVerb.PLAY,
            elo.primaryPhysicalId, ActionTarget.PromotionTargets(listOf(attack.primaryPhysicalId)))))
        val frames = CombatPresentation.frames(GameEngine.resolveTurn(start, HeroTurnPlan(HeroId.RHEN), plan))
        val cast = frames.first { (it.event as? CombatDomainEvent.ActionExecuted)?.abilityId == CardAbilityId.ELO_INSPIRACAO }
        val promotion = frames.first { it.event is CombatDomainEvent.CardPromoted }
        assertTrue(cast.isFeatured)
        assertTrue(cast.index < promotion.index)
        assertFalse(cast.concealsHandCardFor(HeroId.RHEN))
        assertEquals(CardRank.SILVER, cast.card?.rank)
        assertEquals(CardAbilityId.CORTE_SOLAR, promotion.card?.abilityId)
        assertTrue("Ilsa sees a promoted back, never Rhen's unplayed illustration", promotion.concealsHandCardFor(HeroId.ILSA))
        assertFalse(promotion.concealsHandCardFor(HeroId.RHEN))
        // 0.6.0-dev.8 (author report "a carta evolui só de mover"): the arena says who promoted which card and that it is not a fusion.
        assertEquals("Ilsa → Rhen · Corte Solar vira Prata", promotion.title)
        assertEquals("Ilsa → Rhen · Corte Solar vira Prata", promotion.titleFor(HeroId.RHEN))
        assertEquals("The card stays unnamed for the viewer it is hidden from",
            "Ilsa → Rhen · carta vira Prata", promotion.titleFor(HeroId.ILSA))
        assertEquals("Promovida por Ilsa com Elo de Inspiração, não é fusão. Já vale Prata se for jogada depois.", promotion.summaryPt)
        assertFalse(promotion.step.effectSummaryPt.contains("#"))
    }

    @Test fun ultimateGuardOnBothHeroesUsesIlsasUltimateInsteadOfTheRecipientsPreviousCard() {
        val start = base().copy(initiative = HeroId.RHEN)
            .updateHero(HeroId.RHEN) { it.copy(sparks = 8, ultimateState = UltimateState.READY) }
            .updateHero(HeroId.ILSA) { it.copy(sparks = 8, ultimateState = UltimateState.READY) }
        fun plan(hero: HeroId) = HeroTurnPlan(hero, paidActions = listOf(PlannedAction(ActionVerb.ULTIMATE,
            target = ActionTarget.EnemyTarget(start.enemies.single().instanceId))))
        val frames = CombatPresentation.frames(GameEngine.resolveTurn(start, plan(HeroId.RHEN), plan(HeroId.ILSA)))
        val guards = frames.filter { it.event is CombatDomainEvent.GuardGainedByHero }
        assertEquals(2, guards.size)
        guards.forEach { frame ->
            assertEquals(HeroId.ILSA, frame.card?.heroId)
            assertEquals(true, frame.card?.ultimate)
            assertEquals("Reescrever Destino", frame.card?.name)
            assertFalse(frame.concealsHandCardFor(HeroId.RHEN))
            assertTrue(frame.durationMs >= 800)
        }
        assertEquals("Ilsa protege Rhen", guards.first().title)
    }

    @Test fun goldVeilRevealsTheSamePlayedPhysicalStackForBothRecipients() {
        val veil = stack("veil_gold", HeroId.ILSA, CardAbilityId.VEU_ESPELHADO, CardType.GUARD, CardRank.GOLD)
        val start = base().updateHero(HeroId.ILSA) { it.copy(hand = listOf(veil)) }
        val plan = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(PlannedAction(ActionVerb.PLAY,
            veil.primaryPhysicalId, ActionTarget.HeroTarget(HeroId.RHEN))))
        val frames = CombatPresentation.frames(GameEngine.resolveTurn(start, HeroTurnPlan(HeroId.RHEN), plan))
        val guards = frames.filter { it.event is CombatDomainEvent.GuardGainedByHero }
        assertEquals(2, guards.size)
        guards.forEach { frame ->
            assertEquals(CardAbilityId.VEU_ESPELHADO, frame.card?.abilityId)
            assertEquals(HeroId.ILSA, frame.card?.heroId)
            assertEquals(listOf("veil_gold"), frame.card?.physicalIds)
            assertEquals(CardRank.GOLD, frame.card?.rank)
            assertFalse(frame.concealsHandCardFor(HeroId.RHEN))
        }
    }

    /**
     * FE-2: every sealed subtype of [CombatDomainEvent] is classified for the projection ("muda estado" × "só celebra"), and only once.
     * `KClass.sealedSubclasses` needs kotlin-reflect, which the app does not ship; the JVM's PermittedSubclasses attribute (Kotlin emits it
     * for JVM 17) lists the same subtypes.
     */
    @Test fun everyCombatEventSubtypeIsClassifiedForTheProjection() {
        fun leaves(type: Class<*>): List<Class<*>> {
            val permitted = type.permittedSubclasses
            return if (permitted.isNullOrEmpty()) listOf(type) else permitted.flatMap(::leaves)
        }
        val root = CombatDomainEvent::class.java.permittedSubclasses
        assertNotNull("CombatDomainEvent precisa ser sealed com PermittedSubclasses no bytecode (JVM 17)", root)
        val subtypes = root!!.flatMap(::leaves).map { it.kotlin }.toSet()
        assertTrue("Subtipos lidos: ${subtypes.size}", subtypes.size >= 40)
        val changes = CombatPresentation.STATE_CHANGING_EVENTS
        val celebrates = CombatPresentation.CELEBRATION_ONLY_EVENTS
        val missing = subtypes - changes - celebrates
        assertTrue("Subtipos sem classificação no project (CombatPresentation): ${missing.map { it.simpleName }}", missing.isEmpty())
        assertTrue("Classificados nas duas listas: ${(changes intersect celebrates).map { it.simpleName }}", (changes intersect celebrates).isEmpty())
        assertTrue("Classes que não são subtipos: ${(changes + celebrates - subtypes).map { it.simpleName }}", (changes + celebrates - subtypes).isEmpty())
    }

    @Test fun celebrationOnlyEventsKeepTheShownState() {
        val start = base()
        val enemy = start.enemies.single()
        val events = listOf<CombatDomainEvent>(CombatDomainEvent.DoubleResonanceTriggered(enemy.instanceId, "Kael", 30, true))
        val result = TurnResolutionResult("celebrate", 1, start, events, emptyList(),
            TurnPlaybackBuilder.buildCauseAndEffectTimeline(events, br.com.ressonancia.core.content.RulesetCatalogue.defaultRuleset), presentationStartState = start)
        assertTrue(CombatDomainEvent.DoubleResonanceTriggered::class in CombatPresentation.CELEBRATION_ONLY_EVENTS)
        CombatPresentation.frames(result).forEach { assertEquals(it.before, it.after) }
    }
}
