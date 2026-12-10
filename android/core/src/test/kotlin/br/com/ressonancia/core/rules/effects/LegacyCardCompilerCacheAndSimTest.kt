package br.com.ressonancia.core.rules.effects

import br.com.ressonancia.core.bot.utility.UtilityBotPlanner
import br.com.ressonancia.core.content.CardDefinition
import br.com.ressonancia.core.content.CardRankSpec
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.HandAndMergeRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class LegacyCardCompilerCacheAndSimTest {

    private fun syntheticAttackDef(baseDamage: Int, hits: Int = 1): CardDefinition = CardDefinition(
        abilityId = CardAbilityId.CORTE_SOLAR,
        namePt = "Corte Sintético $baseDamage",
        cardType = CardType.ATTACK,
        flavorTextPt = "",
        ranks = mapOf(
            CardRank.BRONZE to CardRankSpec(
                rank = CardRank.BRONZE,
                baseDamage = baseDamage,
                hits = hits,
                effectTextPt = "Causa $baseDamage de dano.",
                targetSummaryPt = "1 inimigo"
            )
        )
    )

    @Test
    fun compileReturnsCachedInstanceForRepeatedCalls() {
        val config = RulesetCatalogue.defaultRuleset
        val cardDef = RulesetCatalogue.cardDefinition(CardAbilityId.CORTE_SOLAR, config)

        val first = LegacyCardCompiler.compile(cardDef, CardRank.BRONZE, config)
        val second = LegacyCardCompiler.compile(cardDef, CardRank.BRONZE, config)
        val viaAbilityId = LegacyCardCompiler.compile(CardAbilityId.CORTE_SOLAR, CardRank.BRONZE, config)
        val silver = LegacyCardCompiler.compile(cardDef, CardRank.SILVER, config)

        assertSame("Repeated compile on same CardDefinition+rank+config should hit cache", first, second)
        assertSame("compile(abilityId, rank, config) should share cache with compile(cardDef, rank, config)", first, viaAbilityId)
        assertNotSame("Different ranks must not collide in cache", first, silver)
    }

    @Test
    fun compileCacheIsolatesDistinctCardDefinitionsAndConfigFlagsAndNeverCachesFailures() {
        val defA = syntheticAttackDef(baseDamage = 7)
        val defB = syntheticAttackDef(baseDamage = 13)

        val opsA = LegacyCardCompiler.compile(defA, CardRank.BRONZE)
        val opsB = LegacyCardCompiler.compile(defB, CardRank.BRONZE)

        assertEquals(7, opsA.filterIsInstance<EffectOp.Damage>().single().amount)
        assertEquals(13, opsB.filterIsInstance<EffectOp.Damage>().single().amount)
        assertSame(opsA, LegacyCardCompiler.compile(defA, CardRank.BRONZE))
        assertSame(opsB, LegacyCardCompiler.compile(defB, CardRank.BRONZE))

        // Multi-hit card: valid when multiHitSumsPerTarget = true, refused when false.
        val multiHitDef = syntheticAttackDef(baseDamage = 5, hits = 2)
        val j4Config = RulesetCatalogue.defaultRuleset.copy(multiHitSumsPerTarget = true)
        val classicConfig = RulesetCatalogue.defaultRuleset.copy(multiHitSumsPerTarget = false)

        val compiledJ4 = LegacyCardCompiler.compile(multiHitDef, CardRank.BRONZE, j4Config)
        val multiHit = compiledJ4.filterIsInstance<EffectOp.MultiHit>().single()
        assertEquals(2, multiHit.hits)
        assertEquals(5, multiHit.perHit)
        assertSame(compiledJ4, LegacyCardCompiler.compile(multiHitDef, CardRank.BRONZE, j4Config))

        repeat(2) {
            try {
                LegacyCardCompiler.compile(multiHitDef, CardRank.BRONZE, classicConfig)
                fail("Multi-hit card must be refused when multiHitSumsPerTarget is false")
            } catch (_: IllegalArgumentException) {
                // Expected: validation failure must never be cached.
            }
        }
    }

    @Test
    fun returnStackToOwnersDiscardPreservesExactOrderForSingleAndMixedOwnerGoldStacks() {
        val config = RulesetCatalogue.defaultRuleset
        val baseState = GameEngine.setupCombat(
            combatId = "discard_order_test",
            attemptId = "att_1",
            seed = 42L,
            enemiesToSpawn = listOf(EnemyKind.ECO_LOBO),
            config = config
        )

        val existingRhen = PhysicalCard("r_existing", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val existingIlsa = PhysicalCard("i_existing", HeroId.ILSA, CardAbilityId.PRISAO_CRISTAL, CardType.CONTROL)
        val stateWithExisting = baseState.copy(
            rhen = baseState.rhen.copy(discardPile = listOf(existingRhen)),
            ilsa = baseState.ilsa.copy(discardPile = listOf(existingIlsa))
        )

        // 1. Single-owner Gold stack (3 Rhen cards)
        val r1 = PhysicalCard("r_1", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val r2 = PhysicalCard("r_2", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val r3 = PhysicalCard("r_3", HeroId.RHEN, CardAbilityId.CORTE_SOLAR, CardType.ATTACK)
        val singleOwnerGold = HandStack(
            abilityId = CardAbilityId.CORTE_SOLAR,
            cardType = CardType.ATTACK,
            rank = CardRank.GOLD,
            members = listOf(r1, r2, r3)
        )
        val afterSingle = HandAndMergeRules.returnStackToOwnersDiscard(stateWithExisting, singleOwnerGold)
        assertEquals(listOf("r_existing", "r_1", "r_2", "r_3"), afterSingle.rhen.discardPile.map { it.id })
        assertEquals(listOf("i_existing"), afterSingle.ilsa.discardPile.map { it.id })

        // 2. Mixed-owner Gold stack (Rhen, Ilsa, Rhen)
        val mr1 = PhysicalCard("mr_1", HeroId.RHEN, CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE)
        val mi1 = PhysicalCard("mi_1", HeroId.ILSA, CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE)
        val mr2 = PhysicalCard("mr_2", HeroId.RHEN, CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE)
        val mixedGold = HandStack(
            abilityId = CardAbilityId.PONTE_FLAMEJANTE,
            cardType = CardType.BRIDGE,
            rank = CardRank.GOLD,
            members = listOf(mr1, mi1, mr2)
        )
        val afterMixed = HandAndMergeRules.returnStackToOwnersDiscard(stateWithExisting, mixedGold)
        assertEquals(listOf("r_existing", "mr_1", "mr_2"), afterMixed.rhen.discardPile.map { it.id })
        assertEquals(listOf("i_existing", "mi_1"), afterMixed.ilsa.discardPile.map { it.id })

        // 3. Mixed-owner Gold stack (Ilsa, Rhen, Ilsa)
        val mi2 = PhysicalCard("mi_2", HeroId.ILSA, CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE)
        val mr3 = PhysicalCard("mr_3", HeroId.RHEN, CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE)
        val mi3 = PhysicalCard("mi_3", HeroId.ILSA, CardAbilityId.PONTE_FLAMEJANTE, CardType.BRIDGE)
        val mixedGold2 = HandStack(
            abilityId = CardAbilityId.PONTE_FLAMEJANTE,
            cardType = CardType.BRIDGE,
            rank = CardRank.GOLD,
            members = listOf(mi2, mr3, mi3)
        )
        val afterMixed2 = HandAndMergeRules.returnStackToOwnersDiscard(afterMixed, mixedGold2)
        assertEquals(listOf("r_existing", "mr_1", "mr_2", "mr_3"), afterMixed2.rhen.discardPile.map { it.id })
        assertEquals(listOf("i_existing", "mi_1", "mi_2", "mi_3"), afterMixed2.ilsa.discardPile.map { it.id })
    }

    @Test
    fun botSimulationSkipsPresentationEventsAndPreservesGameplayEventsAndPreview() {
        val config = RulesetCatalogue.defaultRuleset
        val state = GameEngine.setupCombat(
            combatId = "sim_events_test",
            attemptId = "att_1",
            seed = 7L,
            enemiesToSpawn = listOf(EnemyKind.ECO_LOBO, EnemyKind.SENTINELA_LASCA),
            config = config
        )

        val attackStack = state.rhen.hand.first { it.cardType == CardType.ATTACK }
        val enemyId = state.enemies.first().instanceId
        val playAction = PlannedAction(
            verb = ActionVerb.PLAY,
            originPhysicalCardId = attackStack.primaryPhysicalId,
            target = ActionTarget.EnemyTarget(enemyId)
        )

        // 1. simulateOwnActionWithEventsForBot skips ActionExecuted, PlayedStackDiscarded, and discardPile copy
        //    while keeping DamageDealtToEnemy.
        val botStep = GameEngine.simulateOwnActionWithEventsForBot(state, HeroId.RHEN, "1", playAction, config)
        assertFalse(botStep.events.any { it is CombatDomainEvent.ActionExecuted })
        assertFalse(botStep.events.any { it is CombatDomainEvent.PlayedStackDiscarded })
        assertTrue(botStep.events.any { it is CombatDomainEvent.DamageDealtToEnemy })
        assertEquals(state.rhen.discardPile, botStep.state.rhen.discardPile)

        // 2. resolveCardPlayEffect with emitPresentationEvents = false matches emitPresentationEvents = true
        //    for resulting state and all non-presentation domain events.
        val cardDef = RulesetCatalogue.cardDefinition(attackStack.abilityId, config)
        val ops = LegacyCardCompiler.compile(cardDef, attackStack.rank, config)
        val eventsFull = mutableListOf<CombatDomainEvent>()
        val eventsQuiet = mutableListOf<CombatDomainEvent>()
        val handIdx = state.rhen.hand.indexOf(attackStack)

        val stateFull = GameEngine.resolveCardPlayEffect(
            state = state,
            heroId = HeroId.RHEN,
            slotLabel = "1",
            originId = attackStack.primaryPhysicalId,
            originHandIndex = handIdx,
            playedStack = attackStack,
            cardDef = cardDef,
            ops = ops,
            target = playAction.target,
            eventsOut = eventsFull,
            config = config,
            emitPresentationEvents = true
        )
        val stateQuiet = GameEngine.resolveCardPlayEffect(
            state = state,
            heroId = HeroId.RHEN,
            slotLabel = "1",
            originId = attackStack.primaryPhysicalId,
            originHandIndex = handIdx,
            playedStack = attackStack,
            cardDef = cardDef,
            ops = ops,
            target = playAction.target,
            eventsOut = eventsQuiet,
            config = config,
            emitPresentationEvents = false
        )
        assertEquals(stateFull, stateQuiet)
        assertTrue(eventsFull.any { it is CombatDomainEvent.ActionExecuted })
        assertFalse(eventsQuiet.any { it is CombatDomainEvent.ActionExecuted })
        assertEquals(
            eventsFull.filterNot { it is CombatDomainEvent.ActionExecuted },
            eventsQuiet
        )

        // 3. GameEngine.preview still emits ActionExecuted so summaryPt and resolvedRank remain populated.
        val previewPlan = HeroTurnPlan(
            heroId = HeroId.RHEN,
            paidActions = listOf(playAction, PlannedAction.pass(), PlannedAction.pass())
        )
        val preview = GameEngine.preview(state, previewPlan, config)
        val slot1 = preview.actionPreviews.first { it.slotLabel == "1" }
        assertTrue(slot1.isValidInPreview)
        assertEquals(attackStack.rank, slot1.resolvedRank)
        assertNotNull(slot1.summaryPt)
        assertTrue(slot1.summaryPt.contains(cardDef.namePt))

        // 4. Illegal action in simulateOwnActionWithEventsForBot still emits ActionFailed.
        val illegalStep = GameEngine.simulateOwnActionWithEventsForBot(
            state,
            HeroId.RHEN,
            "1",
            PlannedAction(ActionVerb.PLAY, "non_existent_card_id", ActionTarget.EnemyTarget(enemyId)),
            config
        )
        assertTrue(illegalStep.events.any { it is CombatDomainEvent.ActionFailed && it.heroId == HeroId.RHEN })

        // 5. UtilityBotPlanner produces deterministic, identical plans with emitPresentationEvents = false.
        val plannedA = UtilityBotPlanner.planDetailed(state, HeroId.RHEN, state.publicPartnerStateFor(HeroId.RHEN), config)
        val plannedB = UtilityBotPlanner.planDetailed(state, HeroId.RHEN, state.publicPartnerStateFor(HeroId.RHEN), config)
        assertEquals(plannedA.plan, plannedB.plan)
        assertEquals(plannedA.traces, plannedB.traces)
    }
}
