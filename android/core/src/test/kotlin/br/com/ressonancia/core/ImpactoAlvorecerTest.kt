package br.com.ressonancia.core

import br.com.ressonancia.core.content.*
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.*
import br.com.ressonancia.core.bot.BotPlanner
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class ImpactoAlvorecerTest {
    private fun fixture(rank: CardRank, count: Int = 3): CombatState {
        val base = GameEngine.setupCombat("impact-test", "attempt", 20261023L, List(count) { EnemyKind.KAEL }, isReferenceScenario = true)
        val card = PhysicalCard("impact-physical", HeroId.RHEN, CardAbilityId.IMPACTO_ALVORECER, CardType.ATTACK)
        return base.copy(
            rhen = base.rhen.copy(hand = listOf(HandStack(card.abilityId, card.cardType, rank, listOf(card))), drawPile = emptyList(), discardPile = emptyList()),
            ilsa = base.ilsa.copy(hand = emptyList(), drawPile = emptyList(), discardPile = emptyList())
        )
    }
    private fun plan(state: CombatState, target: String = state.enemies.first().instanceId) = HeroTurnPlan(HeroId.RHEN,
        paidActions = listOf(PlannedAction(ActionVerb.PLAY, "impact-physical", ActionTarget.EnemyTarget(target))))
    private fun resolve(state: CombatState, result: String = "impact-result") =
        GameEngine.resolveTurn(state, plan(state), HeroTurnPlan(HeroId.ILSA), result)
    private fun hits(result: TurnResolutionResult) = result.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>()

    @Test fun experimentalDeckReplacesExactlyThreeAttacksAndKeepsPhysicalOwnersAndBaselineReproducible() {
        val config = RulesetCatalogue.rulesetT1
        assertEquals("5.0-T.1", config.rulesetVersion)
        assertEquals("0.2.0", config.contentVersion)
        for (hero in HeroId.entries) {
            val deck = RulesetCatalogue.buildInitialDeckFor(hero, config)
            assertEquals(12, deck.size)
            assertEquals(12, deck.map { it.id }.toSet().size)
            assertTrue(deck.all { it.owner == hero })
            assertEquals(3, deck.count { it.abilityId == CardAbilityId.PONTE_FLAMEJANTE })
            assertEquals(if (hero == HeroId.RHEN) 3 else 0, deck.count { it.abilityId == CardAbilityId.IMPACTO_ALVORECER })
            assertFalse(deck.any { it.abilityId == CardAbilityId.CORTE_SOLAR })
        }
        val baseline = RulesetCatalogue.buildInitialDeckFor(HeroId.RHEN, RulesetConfig())
        assertEquals(3, baseline.count { it.abilityId == CardAbilityId.CORTE_SOLAR })
        assertEquals(3, baseline.count { it.abilityId == CardAbilityId.INVESTIDA_RUBRA })
    }

    @Test fun preparedImpactRanksKeepAllTwelveUniqueCardsAndCorrectOwners() {
        for (rank in CardRank.entries) {
            val state = br.com.ressonancia.core.replay.ReferenceScenarios.createImpactoScenario(rank)
            assertTrue(state.isReferenceScenario)
            assertEquals(rank, state.rhen.hand.first().rank)
            assertEquals(rank.stars, state.rhen.hand.first().members.size)
            for (hero in HeroId.entries) {
                val h = state.hero(hero)
                val physical = h.hand.flatMap { it.members } + h.drawPile + h.discardPile
                assertEquals(12, physical.size)
                assertEquals(12, physical.map { it.id }.toSet().size)
                assertTrue(physical.all { it.owner == hero })
            }
        }
    }

    @Test fun eachRankHitsPrimaryOnceAndOnlySilverAndGoldHitOthersWithoutScorchOrGuardRemoval() {
        for ((rank, expected) in listOf(CardRank.BRONZE to listOf(12), CardRank.SILVER to listOf(18,6,6), CardRank.GOLD to listOf(26,10,10))) {
            val state = fixture(rank)
            val result = resolve(state)
            assertEquals(expected, hits(result).map { it.receivedDamage })
            assertEquals(expected.size, hits(result).map { it.targetEnemyId }.toSet().size)
            assertEquals(0, result.events.filterIsInstance<CombatDomainEvent.StatusAppliedToEnemy>().count { it.statusNamePt == "Chamuscar" })
            assertEquals(if (rank == CardRank.GOLD) 1 else 0,
                result.events.filterIsInstance<CombatDomainEvent.StatusAppliedToEnemy>().count { it.statusNamePt == "Atordoar" })
        }
    }

    @Test fun primaryDeathDoesNotRetargetItsWaveBackOntoAnotherEnemy() {
        val base = fixture(CardRank.GOLD)
        val state = base.copy(enemies = base.enemies.mapIndexed { index, e -> if (index == 0) e.copy(hp = 1) else e })
        val result = resolve(state)
        assertEquals(listOf(26,10,10), hits(result).map { it.receivedDamage })
        assertEquals(0, result.events.filterIsInstance<CombatDomainEvent.StatusAppliedToEnemy>().count { it.statusNamePt == "Atordoar" })
        val alone = fixture(CardRank.SILVER, 1)
        assertEquals(listOf(18), hits(resolve(alone)).map { it.receivedDamage })
    }

    @Test fun everyHitSharesPreviewModifiersGuardAccountingAndConsumesEloOncePerCard() {
        val base = fixture(CardRank.GOLD)
        val state = base.copy(rhen = base.rhen.copy(careerSparksGained = 6, nextAttackBonusFixed = 4),
            enemies = base.enemies.map { it.copy(guard = 7, hasShatter = true, scorchStacks = 1) })
        val previews = state.enemies.mapIndexed { index, enemy ->
            GameEngine.previewCardHitAgainstEnemy(state, HeroId.RHEN, state.rhen.hand.single(), enemy, isSecondaryTarget = index > 0)!!
        }
        val saved = Json.encodeToString(state)
        val preview = GameEngine.preview(state, plan(state))
        assertEquals(saved, Json.encodeToString(state))
        assertTrue(preview.actionPreviews.first().modifierBreakdownPt.any { it.contains("Onda") })
        val result = resolve(state)
        assertEquals(previews.map { it.receivedDamage }, hits(result).map { it.receivedDamage })
        assertEquals(previews.map { it.absorbedByGuard }, hits(result).map { it.absorbedByGuard })
        assertEquals(previews.map { it.hpLost }, hits(result).map { it.hpLost })
        assertEquals(0, result.nextState.rhen.nextAttackBonusFixed)
        assertTrue(hits(result).all { it.absorbedByGuard == 7 })
        assertTrue(result.nextState.enemies.none { it.hasShatter })
    }

    @Test fun stunRespectsSharedResistanceAndProtectsThroughTPlusTwo() {
        val base = fixture(CardRank.GOLD)
        val state = base.copy(enemies = base.enemies.map { it.copy(resistanceUntilEndOfTurn = base.turnNumber + 2) })
        val blocked = resolve(state)
        assertEquals(1, blocked.events.filterIsInstance<CombatDomainEvent.ControlBlockedByResistance>().size)
        assertFalse(blocked.events.filterIsInstance<CombatDomainEvent.StatusAppliedToEnemy>().any { it.statusNamePt == "Atordoar" })
        val applied = resolve(base)
        val control = applied.events.filterIsInstance<CombatDomainEvent.StatusAppliedToEnemy>().single { it.statusNamePt == "Atordoar" }
        assertEquals(base.enemies.first().instanceId, control.enemyId)
        assertEquals(base.turnNumber + 2, applied.nextState.enemies.first().resistanceUntilEndOfTurn)
        val alreadyFrozen = DamageAndEffectsRules.applyControlToEnemy(base, base.enemies.first().instanceId, false, "Congelar", mutableListOf()).first
        assertEquals(1, resolve(alreadyFrozen).events.filterIsInstance<CombatDomainEvent.ControlBlockedByResistance>().size)
    }

    @Test fun savedStateAndCommittedResultRoundTripWithoutDuplicateDamageOrControl() {
        val state = fixture(CardRank.GOLD)
        val restored = Json.decodeFromString<CombatState>(Json.encodeToString(state))
        val first = resolve(state)
        assertEquals(first, resolve(restored))
        val committed = Json.decodeFromString<CombatState>(Json.encodeToString(first.nextState))
        val replay = resolve(committed)
        assertEquals(committed, replay.nextState)
        assertTrue(replay.events.isEmpty())
    }

    @Test fun botSimulatesThroughTheSameEngineAndIsRepeatableWithoutReadingSecretPlans() {
        val state = fixture(CardRank.GOLD)
        val snapshot = Json.encodeToString(state)
        val direct = GameEngine.simulateOwnActionForBot(state, HeroId.RHEN, "1", plan(state).paidActions.first(), RulesetCatalogue.defaultRuleset)
        assertEquals(26, state.enemies.first().hp - direct.enemies.first().hp)
        assertEquals(listOf(10,10), state.enemies.drop(1).zip(direct.enemies.drop(1)).map { (a,b) -> a.hp-b.hp })
        assertTrue(direct.enemies.first().isControlledThisTurn)
        val bot = BotPlanner.plan(state, HeroId.RHEN)
        assertEquals(bot, BotPlanner.plan(state, HeroId.RHEN))
        assertEquals(bot, BotPlanner.plan(state.copy(planIlsa = HeroTurnPlan(HeroId.ILSA, paidActions = listOf(PlannedAction(ActionVerb.ULTIMATE)))), HeroId.RHEN))
        assertTrue(bot.paidActions.any { it.originPhysicalCardId == "impact-physical" })
        assertEquals(snapshot, Json.encodeToString(state))
    }
}
