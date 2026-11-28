package br.com.ressonancia.core

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import java.io.File

/** Deterministic bot surrogates, NOT human playtests or prepared U-ready scenarios. */
object KaelBalanceProbe {
    @JvmStatic
    fun main(args: Array<String>) {
        val folder = File(args[0]).apply { mkdirs() }
        val label = args[1]
        val start = args[3].toLong()
        val seeds = (start until start + args[2].toLong()).toList() + if (start == 1L) listOf(20261019L) else emptyList()
        val rows = mutableListOf<String>()
        rows += "hp,seed,route,camp,policy,encounterOutcome,kaelOutcome,turns,rhenReady,ilsaReady,rhenUsed,ilsaUsed,resonance,fallen,eligibleHeroTurns,twoSparkHeroTurns,failedActions,kaelSeed,rhenMoveSparks,rhenBridgeSparks,ilsaBridgeSparks,bridgeSends,bridgeMerges,bridgeFailures,rhenSparks,ilsaSparks"
        for (hp in args[4].split(',').map(String::toInt)) {
            val config = RulesetCatalogue.defaultRuleset.copy(kaelMaxHp = hp, kaelPhase2ThresholdHp = hp / 2)
            for (seed in seeds) for (route in listOf("vila", "rastros"))
                for (camp in listOf("descansar", "ponte")) for (policy in args[5].split(',')) {
                    var adv = AdventureEngine.createNewAdventure("probe", "probe", seed, GameMode.SOLO_BOT, HeroId.ILSA, config)
                    adv = AdventureEngine.commitChoice(adv, "opt_rota_$route", "route", config = config)
                    var encounter = adv.activeCombat!!
                    var encTurns = 0
                    while (encounter.phase == CombatPhase.PLANNING && encTurns < 40) {
                        encounter = resolve(encounter, policy, config, "enc_${encTurns++}").nextState
                    }
                    val prefix = "$hp,$seed,$route,$camp,$policy,${encounter.phase}"
                    if (encounter.phase != CombatPhase.VICTORY) {
                        rows += "$prefix,NOT_REACHED,0,,,,,false,false,0,0,0,,0,0,0,0,0,0,0,0"
                        continue
                    }
                    adv = AdventureEngine.confirmCombatVictoryAndAdvance(adv.copy(activeCombat = encounter), "win", config)
                    adv = AdventureEngine.commitChoice(adv, "opt_fogueira_$camp", "camp", config = config)
                    adv = AdventureEngine.commitChoice(adv, "opt_iniciar_kael", "kael", config = config)
                    var kael = adv.activeCombat!!
                    val kaelSeed = kael.rng.initialSeed
                    var turns = 0
                    var eligible = 0
                    var twoSparks = 0
                    var failed = 0
                    var rhenMoveSparks = 0
                    var rhenBridgeSparks = 0
                    var ilsaBridgeSparks = 0
                    var bridgeSends = 0
                    var bridgeMerges = 0
                    var bridgeFailures = 0
                    while (kael.phase == CombatPhase.PLANNING && turns < 40) {
                        val result = resolve(kael, policy, config, "kael_${turns++}")
                        for (hero in listOf(kael.rhen, kael.ilsa)) {
                            if (!hero.isFallen && hero.ultimateState == UltimateState.INACTIVE && hero.sparks - hero.sparksGainedThisTurn < config.sparkMeterMax) {
                                eligible++
                                // Calmaria already granted at the start belongs to this turn;
                                // the next TurnStarted and its Calmaria belong to the following one.
                                val gains = hero.sparksGainedThisTurn + result.events
                                    .takeWhile { it !is CombatDomainEvent.TurnStarted || it.turnNumber <= kael.turnNumber }
                                    .filterIsInstance<CombatDomainEvent.SparkGained>().count { it.heroId == hero.heroId }
                                if (gains == 2) twoSparks++
                            }
                        }
                        failed += result.events.filterIsInstance<CombatDomainEvent.ActionFailed>().size
                        val sparkEvents = result.events.filterIsInstance<CombatDomainEvent.SparkGained>()
                        rhenMoveSparks += sparkEvents.count { it.heroId == HeroId.RHEN && it.sourcePt == "Fusão por movimento" }
                        rhenBridgeSparks += sparkEvents.count { it.heroId == HeroId.RHEN && it.sourcePt.startsWith("Fusão de Ponte") }
                        ilsaBridgeSparks += sparkEvents.count { it.heroId == HeroId.ILSA && it.sourcePt.startsWith("Fusão de Ponte") }
                        bridgeSends += result.events.filterIsInstance<CombatDomainEvent.BridgeTransferred>().size
                        bridgeMerges += result.events.filterIsInstance<CombatDomainEvent.BridgeTransferred>().count { it.mergedWithReceiverBridge }
                        bridgeFailures += result.events.filterIsInstance<CombatDomainEvent.ActionFailed>().count { it.verb == ActionVerb.BRIDGE }
                        kael = result.nextState
                    }
                    rows += "$prefix,${kael.phase},$turns,${kael.rhen.firstUltimateReadyTurn ?: ""},${kael.ilsa.firstUltimateReadyTurn ?: ""},${kael.rhen.firstUltimateUsedTurn ?: ""},${kael.ilsa.firstUltimateUsedTurn ?: ""},${kael.resonanceTriggeredThisCombat},${kael.rhen.isFallen || kael.ilsa.isFallen},$eligible,$twoSparks,$failed,$kaelSeed,$rhenMoveSparks,$rhenBridgeSparks,$ilsaBridgeSparks,$bridgeSends,$bridgeMerges,$bridgeFailures,${kael.rhen.careerSparksGained},${kael.ilsa.careerSparksGained}"
                }
            println("Kael HP $hp completed")
        }
        File(folder, "$label.csv").writeText(rows.joinToString("\n") + "\n")
        println("Wrote ${rows.size - 1} runs to ${File(folder, "$label.csv")}")
    }

    private fun resolve(state: CombatState, policy: String, config: RulesetConfig, id: String): TurnResolutionResult {
        val publicState = state.copy(
            planRhen = HeroTurnPlan(HeroId.RHEN, pings = if (policy in listOf("BOT_PONTE", "PING_RHEN")) listOf(PingType.BRIDGE) else emptyList(), isConfirmed = policy == "PING_RHEN"),
            planIlsa = HeroTurnPlan(HeroId.ILSA, pings = if (policy in listOf("BOT_PONTE", "PING_ILSA")) listOf(PingType.BRIDGE) else emptyList(), isConfirmed = policy == "PING_ILSA")
        )
        return GameEngine.resolveTurn(publicState,
            BotPlanner.plan(publicState, HeroId.RHEN, config = config),
            BotPlanner.plan(publicState, HeroId.ILSA, config = config), id,
            autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA), config = config)
    }
}
