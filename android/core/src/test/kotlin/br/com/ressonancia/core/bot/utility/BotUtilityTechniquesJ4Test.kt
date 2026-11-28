package br.com.ressonancia.core.bot.utility

import br.com.ressonancia.core.bot.BotPolicies
import br.com.ressonancia.core.bot.BotPolicyId
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.playtest.CoopPlaytestHarness
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.Callable
import java.util.concurrent.Executors

/**
 * 0.7.0 Etapa 1, Passo 4 (B13): o bot `bridge-8-utilidade` joga cada uma das 18 técnicas de Rhen e Ilsa no 5.0-J.4 ao menos uma vez
 * em 200 lutas simuladas com decks que a contêm.
 */
class BotUtilityTechniquesJ4Test {
    private val j4 = RulesetCatalogue.rulesetJ4

    private fun deckWith(card: CardAbilityId): DeckSelection {
        val def = RulesetCatalogue.cardDefinition(card, j4)
        val alt = def.alternativeTo!!
        val owner = CollectionCatalogue.ownerOf(card)!!
        return DeckSelection.defaultFor(j4).with(owner, CollectionCatalogue.baseAbilities(owner, j4).map { if (it == alt) card else it })
    }

    private val encounters: List<Triple<List<EnemyKind>, Int, Int>> = listOf(
        Triple(listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), 1, 0),
        Triple(listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO), 1, 0),
        Triple(listOf(EnemyKind.DRONE_VARREDURA, EnemyKind.DRONE_VARREDURA), 2, 0),
        Triple(listOf(EnemyKind.EXECUTOR_CROMO, EnemyKind.DRONE_VARREDURA), 4, 0),
        Triple(listOf(EnemyKind.SENTINELA_ANCESTRAL), 4, JourneyBalance.KAEL_BASE_OPENING_CHARGE)
    )

    private fun fightState(seed: Long, deck: DeckSelection): CombatState {
        val (kinds, level, charge) = encounters[(seed % encounters.size).toInt()]
        val rhenMax = 80 + (level - 1) * JourneyBalance.RHEN_HP_PER_LEVEL
        val ilsaMax = 60 + (level - 1) * JourneyBalance.ILSA_HP_PER_LEVEL
        val mods = JourneyBalance.modifiersFor(level, emptyList(), rhenMax, ilsaMax, eraId = EraCatalogue.PRESENTE)
        return GameEngine.setupCombat(
            "j4_bot_$seed", "a1", seed, kinds, bossOpeningCharge = charge,
            config = JourneyBalance.deriveConfig(j4, mods), deck = deck
        ).copy(modifiers = mods)
    }

    @Test
    fun utilityBotPlaysEveryJ4TechniqueAtLeastOnceIn200Fights() {
        val techniques = RulesetCatalogue.j4TechniqueAbilities.toList()
        assertEquals(18, techniques.size)
        val pool = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors().coerceIn(1, 8))
        val results = try {
            techniques.map { card ->
                pool.submit(Callable {
                    val deck = deckWith(card)
                    var played = 0
                    var fightsWithPlay = 0
                    for (seed in 1L..FIGHTS) {
                        var state = fightState(seed, deck)
                        val cfg = RulesetCatalogue.configFor(state)
                        var turns = 0
                        var inFight = 0
                        while (state.phase == CombatPhase.PLANNING && turns < CoopPlaytestHarness.TURN_CAP) {
                            val public = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
                            val first = public.initiative
                            val p1 = BotPolicies.plan(BotPolicyId.UTILITY_8, public, first, config = cfg)
                            val publicForSecond = public.updatePlan(first) {
                                HeroTurnPlan(first, pings = p1.pings, promotionRequest = p1.promotionRequest, isConfirmed = true)
                            }
                            val p2 = BotPolicies.plan(BotPolicyId.UTILITY_8, publicForSecond, first.partner(), config = cfg)
                            val (pr, pi) = if (first == HeroId.RHEN) p1 to p2 else p2 to p1
                            val r = GameEngine.resolveTurn(
                                state, pr, pi, "ub_${card.code}_${seed}_${turns++}",
                                autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA), config = cfg
                            )
                            inFight += r.events.count { it is CombatDomainEvent.ActionExecuted && it.verb == ActionVerb.PLAY && it.abilityId == card }
                            state = r.nextState
                        }
                        played += inFight
                        if (inFight > 0) fightsWithPlay++
                    }
                    Triple(card, played, fightsWithPlay)
                })
            }.map { it.get() }
        } finally {
            pool.shutdown()
        }

        for ((card, played, fightsWithPlay) in results) {
            println("B13 ${card.code}: $played PLAY em $fightsWithPlay/$FIGHTS lutas")
        }
        val missing = results.filter { it.second == 0 }.map { it.first.code }
        assertTrue("Técnicas nunca jogadas pelo bridge-8 em $FIGHTS lutas: $missing", missing.isEmpty())
    }

    private companion object {
        const val FIGHTS = 200L
    }
}
