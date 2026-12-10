package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.model.CardAbilityId.*
import br.com.ressonancia.core.rules.CardPlayTargets
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.PlayTargetKind
import br.com.ressonancia.core.rules.effects.LegacyCardCompiler
import br.com.ressonancia.core.rules.effects.usesInspirationLimit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies exact equivalence between [GameEngine.validatePreSimulatedPlayAction] and
 * [GameEngine.validatePlannedAction] across multi-slot plans, edge-bridge reservations,
 * inspiration-limit checks, and real Voltéria decision states.
 */
class UtilityPreSimulatedValidationTest {

    private fun paddedPlan(heroId: HeroId, freeMove: PlannedAction?, priorPaid: List<PlannedAction>, paidSlots: Int): HeroTurnPlan {
        val actions = priorPaid.toMutableList()
        while (actions.size < paidSlots) actions += PlannedAction.pass()
        return HeroTurnPlan(heroId = heroId, freeMove = freeMove, paidActions = actions)
    }

    private fun computePriorInspiration(
        root: CombatState,
        simBeforeSlot: CombatState,
        heroId: HeroId,
        priorPaid: List<PlannedAction>,
        config: br.com.ressonancia.core.content.RulesetConfig
    ): Boolean {
        val rootHero = root.hero(heroId)
        val simHero = simBeforeSlot.hero(heroId)
        return priorPaid.any { act ->
            if (act.verb != ActionVerb.PLAY) return@any false
            val originId = act.originPhysicalCardId ?: return@any false
            val stack = rootHero.findStackByPhysicalId(originId) ?: simHero.findStackByPhysicalId(originId)
            stack != null && LegacyCardCompiler.compile(stack.abilityId, stack.rank, config).usesInspirationLimit()
        }
    }

    private fun assertEquivalent(
        label: String,
        root: CombatState,
        simBeforeSlot: CombatState,
        heroId: HeroId,
        freeMove: PlannedAction?,
        priorPaid: List<PlannedAction>,
        slotIndex: Int,
        candidate: PlannedAction,
        config: br.com.ressonancia.core.content.RulesetConfig
    ) {
        val plan = paddedPlan(heroId, freeMove, priorPaid, config.paidActionsPerTurn)
        val expected = GameEngine.validatePlannedAction(root, heroId, plan, slotIndex, candidate, config)
        val stack = candidate.originPhysicalCardId?.let { id ->
            simBeforeSlot.hero(heroId).findStackByPhysicalId(id) ?: root.hero(heroId).findStackByPhysicalId(id)
        }
        val ops = stack?.let { LegacyCardCompiler.compile(it.abilityId, it.rank, config) }
        val priorInsp = computePriorInspiration(root, simBeforeSlot, heroId, priorPaid, config)

        val actualWithHints = GameEngine.validatePreSimulatedPlayAction(
            rootState = root,
            simulatedBeforeSlot = simBeforeSlot,
            heroId = heroId,
            priorPaidActions = priorPaid,
            slotIndex = slotIndex,
            candidateAction = candidate,
            config = config,
            precompiledOps = ops,
            priorInspirationPlanned = priorInsp
        )
        val actualWithoutHints = GameEngine.validatePreSimulatedPlayAction(
            rootState = root,
            simulatedBeforeSlot = simBeforeSlot,
            heroId = heroId,
            priorPaidActions = priorPaid,
            slotIndex = slotIndex,
            candidateAction = candidate,
            config = config
        )
        assertEquals("$label (with hints)", expected, actualWithHints)
        assertEquals("$label (without hints)", expected, actualWithoutHints)
    }

    @Test
    fun matchesValidatePlannedActionAcrossMultiSlotPlansAndMerges() {
        val s = UtilityScene()
        val atk1 = s.stack(HeroId.RHEN, CORTE_SOLAR, CardRank.BRONZE)
        val guard = s.stack(HeroId.RHEN, POSTURA_LEAO, CardRank.BRONZE)
        val atk2 = s.stack(HeroId.RHEN, CORTE_SOLAR, CardRank.BRONZE)
        val inTransitAtk = s.stack(HeroId.RHEN, CORTE_SOLAR, CardRank.BRONZE).copy(inTransit = true)
        val veil = s.stack(HeroId.ILSA, VEU_ESPELHADO, CardRank.BRONZE)

        val root = s.state(
            rhenHand = listOf(atk1, guard, atk2, inTransitAtk),
            ilsaHand = listOf(veil),
            foes = listOf(UtilityScene.Foe(EnemyKind.ECO_LOBO, hp = 80, intention = s.hit(HeroId.RHEN, 6)))
        )
        val enemyId = root.enemies.first().instanceId

        // Free move moves atk2 to start -> merges with atk1 into Silver
        val freeMove = PlannedAction(ActionVerb.FREE_MOVE, atk2.primaryPhysicalId, ActionTarget.MoveDestination(MoveTarget.ToStart))
        val afterFree = GameEngine.simulateOwnActionForBot(root, HeroId.RHEN, "M", freeMove, s.config)
        val mergedId = afterFree.rhen.hand.first().primaryPhysicalId

        // Slot 0: valid play of merged stack, invalid inTransit stack
        val playMerged = PlannedAction(ActionVerb.PLAY, mergedId, ActionTarget.EnemyTarget(enemyId))
        val playInTransit = PlannedAction(ActionVerb.PLAY, inTransitAtk.primaryPhysicalId, ActionTarget.EnemyTarget(enemyId))
        assertEquivalent("slot0 merged", root, afterFree, HeroId.RHEN, freeMove, emptyList(), 0, playMerged, s.config)
        assertEquivalent("slot0 inTransit", root, afterFree, HeroId.RHEN, freeMove, emptyList(), 0, playInTransit, s.config)

        // Slot 1 after playing merged stack: replaying either member id must fail ORIGIN_ALREADY_SCHEDULED; playing guard succeeds
        val afterSlot0 = GameEngine.simulateOwnActionForBot(afterFree, HeroId.RHEN, "1", playMerged, s.config)
        val prior1 = listOf(playMerged)
        val playGuard = PlannedAction(ActionVerb.PLAY, guard.primaryPhysicalId, ActionTarget.HeroTarget(HeroId.RHEN))
        val replayAtk1 = PlannedAction(ActionVerb.PLAY, atk1.primaryPhysicalId, ActionTarget.EnemyTarget(enemyId))
        val replayAtk2 = PlannedAction(ActionVerb.PLAY, atk2.primaryPhysicalId, ActionTarget.EnemyTarget(enemyId))
        assertEquivalent("slot1 guard", root, afterSlot0, HeroId.RHEN, freeMove, prior1, 1, playGuard, s.config)
        assertEquivalent("slot1 replay atk1", root, afterSlot0, HeroId.RHEN, freeMove, prior1, 1, replayAtk1, s.config)
        assertEquivalent("slot1 replay atk2", root, afterSlot0, HeroId.RHEN, freeMove, prior1, 1, replayAtk2, s.config)

        // Fallen target hero check for CHOSEN_HERO (VEU_ESPELHADO targeting fallen Rhen)
        val fallenRhenRoot = root.updateHero(HeroId.RHEN) { it.copy(hp = 0) }
        val veilOnFallen = PlannedAction(ActionVerb.PLAY, veil.primaryPhysicalId, ActionTarget.HeroTarget(HeroId.RHEN))
        assertEquivalent("veil on fallen target", fallenRhenRoot, fallenRhenRoot, HeroId.ILSA, null, emptyList(), 0, veilOnFallen, s.config)
    }

    @Test
    fun matchesValidatePlannedActionUnderEdgeBridgeReservation() {
        val s = UtilityScene()
        val bridge0 = s.stack(HeroId.ILSA, PONTE_FLAMEJANTE, CardRank.BRONZE)
        val midAtk = s.stack(HeroId.ILSA, PRISAO_CRISTAL, CardRank.BRONZE)
        val bridge2 = s.stack(HeroId.ILSA, PONTE_FLAMEJANTE, CardRank.BRONZE)
        val extraAtk = s.stack(HeroId.ILSA, PRISAO_CRISTAL, CardRank.SILVER)
        val partnerBridge = s.stack(HeroId.RHEN, PONTE_FLAMEJANTE, CardRank.BRONZE)

        val root = s.state(
            rhenHand = listOf(partnerBridge),
            ilsaHand = listOf(bridge0, midAtk, bridge2, extraAtk),
            foes = listOf(UtilityScene.Foe(EnemyKind.ECO_LOBO, hp = 80, intention = s.hit(HeroId.ILSA, 5))),
            initiative = HeroId.RHEN
        )
        val partnerPublic = root.publicPartnerStateFor(HeroId.ILSA)
        val enemyId = root.enemies.first().instanceId

        // Slot 0: reserveIncomingEdge marks bridge0 inTransit; playing midAtk keeps non-inTransit candidates equivalent
        val reserved0 = UtilityCoordination.reserveIncomingEdge(root, HeroId.ILSA, partnerPublic, slotIdx = 0)
        assertTrue("edge bridge should be marked inTransit", reserved0.ilsa.hand.first().inTransit)

        val playMid = PlannedAction(ActionVerb.PLAY, midAtk.primaryPhysicalId, ActionTarget.EnemyTarget(enemyId))
        val afterSlot0Reserved = GameEngine.simulateOwnActionForBot(reserved0, HeroId.ILSA, "1", playMid, s.config)

        // Slot 1: every non-inTransit stack (the exact filter used by utilityCandidates) matches validatePlannedAction
        for (stack in afterSlot0Reserved.ilsa.hand) {
            if (stack.inTransit) continue
            val candidate = PlannedAction(ActionVerb.PLAY, stack.primaryPhysicalId, ActionTarget.EnemyTarget(enemyId))
            assertEquivalent(
                "edge-bridge reservation non-inTransit parity",
                root, afterSlot0Reserved, HeroId.ILSA, null, listOf(playMid), 1, candidate, s.config
            )
        }

        // Full planner must produce a valid plan in this state
        val planned = UtilityBotPlanner.plan(root, HeroId.ILSA, partnerPublic, s.config)
        assertTrue("planner output must be valid", GameEngine.validatePlan(root, planned, s.config).isValid)
    }

    @Test
    fun matchesValidatePlannedActionForInspirationLimitAndFreeMoveMerge() {
        val s = UtilityScene()
        val rhenTarget = s.stack(HeroId.RHEN, CORTE_SOLAR, CardRank.BRONZE)
        val elo1 = s.stack(HeroId.ILSA, ELO_INSPIRACAO, CardRank.BRONZE)
        val atk = s.stack(HeroId.ILSA, PRISAO_CRISTAL, CardRank.BRONZE)
        val elo2 = s.stack(HeroId.ILSA, ELO_INSPIRACAO, CardRank.BRONZE)
        val fio = s.stack(HeroId.ILSA, FIO_CONDUTOR, CardRank.BRONZE)

        val root = s.state(
            rhenHand = listOf(rhenTarget),
            ilsaHand = listOf(elo1, atk, elo2, fio),
            foes = listOf(UtilityScene.Foe(EnemyKind.ECO_LOBO, hp = 80, intention = s.hit(HeroId.RHEN, 6)))
        )
        val enemyId = root.enemies.first().instanceId

        // Free move merges elo1 + elo2 into Silver ELO_INSPIRACAO while root still had them Bronze
        val freeMove = PlannedAction(ActionVerb.FREE_MOVE, elo2.primaryPhysicalId, ActionTarget.MoveDestination(MoveTarget.ToStart))
        val afterFree = GameEngine.simulateOwnActionForBot(root, HeroId.ILSA, "M", freeMove, s.config)
        val mergedEloId = afterFree.ilsa.hand.first().primaryPhysicalId
        assertEquals(CardRank.SILVER, afterFree.ilsa.hand.first().rank)

        // Slot 0: play merged ELO_INSPIRACAO
        val playElo = PlannedAction(ActionVerb.PLAY, mergedEloId, ActionTarget.PromotionTargets(listOf(rhenTarget.primaryPhysicalId)))
        assertEquivalent("slot0 merged elo", root, afterFree, HeroId.ILSA, freeMove, emptyList(), 0, playElo, s.config)

        // Slot 1 after playing ELO_INSPIRACAO: playing FIO_CONDUTOR must fail INSPIRATION_LIMIT_EXCEEDED
        val afterSlot0 = GameEngine.simulateOwnActionForBot(afterFree, HeroId.ILSA, "1", playElo, s.config)
        val playFio = PlannedAction(ActionVerb.PLAY, fio.primaryPhysicalId, ActionTarget.HeroTarget(HeroId.RHEN))
        val expectedFio = GameEngine.validatePlannedAction(
            root, HeroId.ILSA, paddedPlan(HeroId.ILSA, freeMove, listOf(playElo), s.config.paidActionsPerTurn), 1, playFio, s.config
        )
        assertFalse("second inspiration card must be rejected", expectedFio.isValid)
        assertEquals(ActionFailureReason.ELO_LIMIT_EXCEEDED, expectedFio.failureReason)
        assertEquivalent("slot1 second inspiration after merged elo", root, afterSlot0, HeroId.ILSA, freeMove, listOf(playElo), 1, playFio, s.config)

        // Slot 1 after playing non-inspiration attack: playing FIO_CONDUTOR must succeed
        val playAtk = PlannedAction(ActionVerb.PLAY, atk.primaryPhysicalId, ActionTarget.EnemyTarget(enemyId))
        val afterAtk = GameEngine.simulateOwnActionForBot(afterFree, HeroId.ILSA, "1", playAtk, s.config)
        assertEquivalent("slot1 inspiration after attack", root, afterAtk, HeroId.ILSA, freeMove, listOf(playAtk), 1, playFio, s.config)
    }

    @Test
    fun matchesValidatePlannedActionAcrossRealVolteriaStates() {
        val states = volteriaUtilityStates(fights = 8)
        assertTrue("expected real Volteria states", states.isNotEmpty())
        var checked = 0
        for (state in states) {
            val config = RulesetCatalogue.configFor(state)
            for (bot in HeroId.entries) {
                if (state.hero(bot).isFallen) continue
                val root = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
                val plan = UtilityBotPlanner.plan(root, bot, config = config)
                var sim = if (plan.freeMove != null && plan.freeMove.verb == ActionVerb.FREE_MOVE) {
                    GameEngine.simulateOwnActionForBot(root, bot, "M", plan.freeMove, config)
                } else {
                    root
                }
                val prior = mutableListOf<PlannedAction>()
                for (slot in 0 until config.paidActionsPerTurn) {
                    val living = sim.enemies.filter { it.isAlive }.sortedBy { it.positionIndex }
                    for (stack in sim.hero(bot).hand) {
                        val ops = LegacyCardCompiler.compile(stack.abilityId, stack.rank, config)
                        val targets: List<ActionTarget> = when (CardPlayTargets.kindOf(ops)) {
                            PlayTargetKind.PROMOTION -> emptyList()
                            PlayTargetKind.CHOSEN_ENEMY -> living.map { ActionTarget.EnemyTarget(it.instanceId) }
                            PlayTargetKind.ALL_ENEMIES -> listOfNotNull(living.firstOrNull()?.let { ActionTarget.EnemyTarget(it.instanceId) })
                            PlayTargetKind.CHOSEN_HERO -> HeroId.entries.map { ActionTarget.HeroTarget(it) }
                            PlayTargetKind.PARTNER -> listOf(ActionTarget.HeroTarget(bot.partner()))
                            PlayTargetKind.SELF -> listOf(ActionTarget.HeroTarget(bot))
                        }
                        for (target in targets) {
                            val candidate = PlannedAction(ActionVerb.PLAY, stack.primaryPhysicalId, target)
                            assertEquivalent(
                                "${root.combatId} T${root.turnNumber} ${bot.name} slot=$slot",
                                root, sim, bot, plan.freeMove, prior, slot, candidate, config
                            )
                            checked++
                        }
                    }
                    val act = plan.paidActions.getOrElse(slot) { PlannedAction.pass() }
                    sim = GameEngine.simulateOwnActionForBot(sim, bot, (slot + 1).toString(), act, config)
                    prior += act
                }
            }
        }
        assertTrue("expected >500 candidate equivalence checks, got $checked", checked > 500)
    }
}
