package br.com.ressonancia.core.replay

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine

data class AgencySimulationMetrics(
    val modeLabel: String,
    val totalRuns: Int,
    val kaelWins: Int,
    val avgKaelTurnsOnWin: Double,
    val resonanceRateCount: Int,
    val anyHeroFallenCount: Int,
    val avgRhenOffensiveContribution: Double,
    val avgIlsaOffensiveContribution: Double,
    val avgHumanActionCountPerTurn: Double
)

object AgencyExplorationProbe {
    /**
     * Investigates the 24-simulation exploratory finding from VALIDACAO-APK-0.1.md §8:
     * Compares (1) Active Coop Bot+Bot, (2) Passive Rhen + Bot Ilsa, and (3) Passive Ilsa + Bot Rhen
     * across 4 deterministic seeds × 2 routes (with Descansar on Campfire).
     * Proves why passive wins occur (shared 140 HP pool absorbs single-target hits while active Bot
     * executes 3 paid actions + 1 free move per turn) and quantifies the cost of passivity:
     * longer fights, 0% Double Resonance, 0% human action/damage contribution, and higher knockdown/defeat risk.
     */
    fun run24SimulationComparison(
        seeds: List<Long> = listOf(101L, 202L, 303L, 20261019L),
        routes: List<String> = listOf("opt_rota_vila", "opt_rota_rastros"),
        config: RulesetConfig = RulesetCatalogue.defaultRuleset
    ): List<AgencySimulationMetrics> {
        val modes = listOf("DUPLA_ATIVA", "RHEN_PASSIVO_BOT_ILSA", "ILSA_PASSIVA_BOT_RHEN")
        return modes.map { modeKey ->
            var kaelWins = 0
            var totalWinTurns = 0
            var resonanceCount = 0
            var fallenCount = 0
            var totalRhenOff = 0
            var totalIlsaOff = 0
            var totalHumanActions = 0
            var totalTurnsAll = 0
            var runs = 0

            for (seed in seeds) {
                for (route in routes) {
                    runs++
                    var adv = br.com.ressonancia.core.adventure.AdventureEngine.createNewAdventure(
                        adventureId = "probe_${modeKey}_${seed}_$route",
                        sessionId = "sess_probe",
                        seed = seed,
                        mode = GameMode.SOLO_BOT,
                        humanHero = if (modeKey == "ILSA_PASSIVA_BOT_RHEN") HeroId.ILSA else HeroId.RHEN,
                        config = config
                    )
                    adv = br.com.ressonancia.core.adventure.AdventureEngine.commitChoice(adv, route, "c_r_${runs}")
                    var enc = adv.activeCombat!!
                    var encTurns = 0
                    while (enc.phase == CombatPhase.PLANNING && encTurns < 35) {
                        val pR = if (modeKey == "RHEN_PASSIVO_BOT_ILSA") HeroTurnPlan(HeroId.RHEN, isConfirmed = true)
                        else br.com.ressonancia.core.bot.BotPlanner.plan(enc, HeroId.RHEN)
                        val pI = if (modeKey == "ILSA_PASSIVA_BOT_RHEN") HeroTurnPlan(HeroId.ILSA, isConfirmed = true)
                        else br.com.ressonancia.core.bot.BotPlanner.plan(enc, HeroId.ILSA)
                        enc = GameEngine.resolveTurn(
                            state = enc,
                            planRhen = pR,
                            planIlsa = pI,
                            resultId = "enc_${runs}_$encTurns",
                            autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA)
                        ).nextState
                        encTurns++
                    }
                    if (enc.phase != CombatPhase.VICTORY) continue
                    adv = adv.copy(activeCombat = enc)
                    adv = br.com.ressonancia.core.adventure.AdventureEngine.confirmCombatVictoryAndAdvance(adv, "c_w1_$runs")
                    adv = br.com.ressonancia.core.adventure.AdventureEngine.commitChoice(adv, "opt_fogueira_descansar", "c_f_$runs")
                    adv = br.com.ressonancia.core.adventure.AdventureEngine.commitChoice(adv, "opt_iniciar_kael", "c_k_$runs")

                    var kael = adv.activeCombat!!
                    var kTurns = 0
                    var rOff = 0
                    var iOff = 0
                    var hActs = 0
                    while (kael.phase == CombatPhase.PLANNING && kTurns < 40) {
                        val pR = if (modeKey == "RHEN_PASSIVO_BOT_ILSA") HeroTurnPlan(HeroId.RHEN, isConfirmed = true)
                        else br.com.ressonancia.core.bot.BotPlanner.plan(kael, HeroId.RHEN)
                        val pI = if (modeKey == "ILSA_PASSIVA_BOT_RHEN") HeroTurnPlan(HeroId.ILSA, isConfirmed = true)
                        else br.com.ressonancia.core.bot.BotPlanner.plan(kael, HeroId.ILSA)
                        val res = GameEngine.resolveTurn(
                            state = kael,
                            planRhen = pR,
                            planIlsa = pI,
                            resultId = "kael_${runs}_$kTurns",
                            autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA)
                        )
                        rOff += res.contributionSummary.rhen.totalOffensiveOutput
                        iOff += res.contributionSummary.ilsa.totalOffensiveOutput
                        hActs += if (modeKey == "ILSA_PASSIVA_BOT_RHEN") {
                            res.contributionSummary.ilsa.actionsExecuted
                        } else {
                            res.contributionSummary.rhen.actionsExecuted
                        }
                        kael = res.nextState
                        kTurns++
                    }
                    totalRhenOff += rOff
                    totalIlsaOff += iOff
                    totalHumanActions += hActs
                    totalTurnsAll += maxOf(1, kTurns)
                    if (kael.resonanceTriggeredThisCombat) resonanceCount++
                    if (kael.rhen.isFallen || kael.ilsa.isFallen) fallenCount++
                    if (kael.phase == CombatPhase.VICTORY) {
                        kaelWins++
                        totalWinTurns += kTurns
                    }
                }
            }

            AgencySimulationMetrics(
                modeLabel = modeKey,
                totalRuns = runs,
                kaelWins = kaelWins,
                avgKaelTurnsOnWin = if (kaelWins > 0) totalWinTurns.toDouble() / kaelWins else 0.0,
                resonanceRateCount = resonanceCount,
                anyHeroFallenCount = fallenCount,
                avgRhenOffensiveContribution = totalRhenOff.toDouble() / maxOf(1, runs),
                avgIlsaOffensiveContribution = totalIlsaOff.toDouble() / maxOf(1, runs),
                avgHumanActionCountPerTurn = totalHumanActions.toDouble() / maxOf(1, totalTurnsAll)
            )
        }
    }
}
