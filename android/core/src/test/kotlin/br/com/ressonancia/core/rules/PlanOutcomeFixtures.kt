package br.com.ressonancia.core.rules

import br.com.ressonancia.core.bot.BotPolicies
import br.com.ressonancia.core.bot.BotPolicyId
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.DeckRules
import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import java.util.Random

/**
 * Generated planning states for the L1-2 tests (rodada 2): a fight of [RulesetConfig] chosen by the seed, a random kit (one técnica
 * swapped in where the ruleset has them), 0 to 4 turns played by the bridge-7 on both sides, and then one hero's own plan for the
 * current turn, made by a bot or at random (an invalid random action is kept: preview and resolution must fail it the same way).
 */
internal object PlanOutcomeFixtures {
    data class Case(val seed: Long, val label: String, val state: CombatState, val plan: HeroTurnPlan, val config: RulesetConfig)

    private val commonEncounters: List<List<EnemyKind>> = listOf(
        listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO),
        listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO),
        listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO),
        listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO),
        listOf(EnemyKind.SENTINELA_ANCESTRAL),
        listOf(EnemyKind.KAEL)
    )

    private val packEncounters: List<List<EnemyKind>> = listOf(
        listOf(EnemyKind.LOBO_ALFA, EnemyKind.ECO_LOBO),
        listOf(EnemyKind.LOBO_ALFA, EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO),
        listOf(EnemyKind.LOBO_ALFA, EnemyKind.SENTINELA_LASCA)
    )

    private fun encountersFor(config: RulesetConfig): List<List<EnemyKind>> =
        if (config.duoBreak != null) commonEncounters + packEncounters else commonEncounters

    private fun randomDeck(rnd: Random, config: RulesetConfig): DeckSelection? {
        if (!config.baseKitJ4 || rnd.nextInt(3) == 0) return null
        val abilities = HeroId.entries.associateWith { hero ->
            val base = CollectionCatalogue.baseAbilities(hero, config)
            val techniques = RulesetCatalogue.j4TechniqueAbilities.filter { CollectionCatalogue.ownerOf(it) == hero }.sortedBy { it.name }
            if (techniques.isEmpty()) return@associateWith base
            val swapped = base.toMutableList().also { it[rnd.nextInt(it.size)] = techniques[rnd.nextInt(techniques.size)] }
            if (DeckRules.validate(hero, swapped, config).isEmpty()) swapped else base
        }
        return DeckSelection(abilities)
    }

    private fun randomTarget(rnd: Random, state: CombatState, hero: HeroId): ActionTarget {
        val living = state.enemies.filter { it.isAlive }
        return when (rnd.nextInt(10)) {
            0 -> ActionTarget.None
            1 -> ActionTarget.HeroTarget(if (rnd.nextBoolean()) hero else hero.partner())
            else -> if (living.isEmpty()) ActionTarget.None else ActionTarget.EnemyTarget(living[rnd.nextInt(living.size)].instanceId)
        }
    }

    /** Up to three paid actions drawn from the hand (a stack may repeat: the second use fails in both paths), a Supremo when ready. */
    private fun randomPlan(rnd: Random, state: CombatState, hero: HeroId): HeroTurnPlan {
        val h = state.hero(hero)
        val paid = List(3) {
            when {
                rnd.nextInt(8) == 0 -> PlannedAction.pass()
                h.ultimateState == UltimateState.READY && rnd.nextInt(4) == 0 ->
                    PlannedAction(ActionVerb.ULTIMATE, null, randomTarget(rnd, state, hero))
                h.hand.isEmpty() -> PlannedAction.pass()
                else -> {
                    val stack = h.hand[rnd.nextInt(h.hand.size)]
                    val verb = if (stack.cardType == CardType.BRIDGE && rnd.nextBoolean()) ActionVerb.BRIDGE else ActionVerb.PLAY
                    PlannedAction(verb, stack.primaryPhysicalId, if (verb == ActionVerb.BRIDGE) ActionTarget.None else randomTarget(rnd, state, hero))
                }
            }
        }
        val freeMove = if (h.hand.size >= 2 && rnd.nextInt(4) == 0) {
            val moved = h.hand[rnd.nextInt(h.hand.size)]
            PlannedAction(ActionVerb.FREE_MOVE, moved.primaryPhysicalId, ActionTarget.MoveDestination(MoveTarget.ToStart))
        } else null
        return HeroTurnPlan(hero, freeMove = freeMove, paidActions = paid)
    }

    fun case(seed: Long, config: RulesetConfig): Case {
        val rnd = Random(seed * 7_919L + config.rulesetVersion.hashCode())
        val encounters = encountersFor(config)
        val enemies = encounters[rnd.nextInt(encounters.size)]
        val deck = randomDeck(rnd, config)
        val start = GameEngine.setupCombat(
            combatId = "plan_outcome_$seed", attemptId = "a1", seed = seed, enemiesToSpawn = enemies,
            bossOpeningCharge = rnd.nextInt(3), heroOpeningSparks = rnd.nextInt(config.sparkMeterMax + 1), config = config, deck = deck
        )
        var state = start
        repeat(rnd.nextInt(5)) {
            if (state.phase != CombatPhase.PLANNING) return@repeat
            val r = BotPolicies.plan(BotPolicyId.BRIDGE_7, state, HeroId.RHEN, config = config)
            val i = BotPolicies.plan(BotPolicyId.BRIDGE_7, state, HeroId.ILSA, config = config)
            val next = GameEngine.resolveTurn(state, r, i, autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA), config = config).nextState
            if (next.phase == CombatPhase.PLANNING) state = next
        }
        val first = if (rnd.nextBoolean()) HeroId.RHEN else HeroId.ILSA
        val hero = if (state.hero(first).isFallen) first.partner() else first
        val botPolicy = if (config.duoBreak != null) BotPolicyId.UTILITY_9 else BotPolicyId.UTILITY_8
        val (label, plan) = when (rnd.nextInt(3)) {
            0 -> "bridge-7" to BotPolicies.plan(BotPolicyId.BRIDGE_7, state, hero, config = config)
            1 -> botPolicy.version to BotPolicies.plan(botPolicy, state, hero, config = config)
            else -> "random" to randomPlan(rnd, state, hero)
        }
        return Case(seed, "${config.rulesetVersion}#$seed ${enemies.joinToString("+") { it.code }} T${state.turnNumber} ${hero.name} $label", state, plan, config)
    }
}
