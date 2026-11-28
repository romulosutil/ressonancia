package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.bot.BotPlanner
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * A2-03/A2-04 measurement only (no rule). Opt-in: runs with env ENEMY_PRESSURE_PROBE=1 (ENEMY_PRESSURE_SEEDS, default 100).
 * Shipped bot plays both routes x both campfires per seed; per fight it records the damage each hero receives from enemies and
 * the share of resolved turns with no enemy damage at all. Rulesets: ENEMY_PRESSURE_RULESETS (comma list of versions resolved by
 * RulesetCatalogue.configForVersion, so candidates work; a harness arm label such as T3-MIN or OAT-M6 also works), default "5.0-T.1,5.0-T.2".
 * Output: build/reports/enemy-pressure/enemy-pressure.md (+ .csv) and, per ruleset, probe_<versão>.json read by scripts/playtest/metas.py.
 * Turns where the combat ends in the player phase (the enemies died before acting) are reported apart so they do not look like
 * "turns without pressure". T.3 columns (D1 §7 P0.3): Juízo executed/cancelled, D2 (both wolves alive, no damage), repeated main target,
 * first Supremo turn.
 */
class EnemyPressureProbeTest {
    private class Acc {
        var fights = 0; var victories = 0
        var turns = 0; var turnsNoDamage = 0; var turnsNoDamageEnemiesActed = 0; var turnsEndedByVictory = 0
        val raw = mutableMapOf(HeroId.RHEN to 0L, HeroId.ILSA to 0L)
        val hpLost = mutableMapOf(HeroId.RHEN to 0L, HeroId.ILSA to 0L)
        val hits = mutableMapOf(HeroId.RHEN to 0L, HeroId.ILSA to 0L)
        val perTurnNoDamage = sortedMapOf<Int, Pair<Int, Int>>() // turn -> (turns, noDamage)
        // T.3 columns
        var judgmentAnnounced = 0; var judgmentExecuted = 0; var judgmentCancelled = 0
        var twoWolvesTurns = 0; var twoWolvesNoDamage = 0
        var targetRepeat = 0; var targetPairs = 0
        var firstUltSum = 0L; var firstUltN = 0
    }

    private fun botTurn(config: RulesetConfig, state: CombatState, id: String): TurnResolutionResult {
        val public = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
        return GameEngine.resolveTurn(public, BotPlanner.plan(public, HeroId.RHEN, config = config),
            BotPlanner.plan(public, HeroId.ILSA, config = config), id,
            autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA), config = config)
    }

    private fun play(config: RulesetConfig, seed: Long, route: String, camp: String, acc: (String) -> Acc) {
        var adv = AdventureEngine.createNewAdventure("pp", "pp", seed, GameMode.SOLO_BOT, HeroId.ILSA, config)
        adv = AdventureEngine.commitChoice(adv, "opt_rota_$route", "route", config = config)
        for (fight in listOf("enc", "kael")) {
            val a = acc(if (fight == "enc") route else "kael")
            var combat = adv.activeCombat!!
            var n = 0
            var prevTop: HeroId? = null
            a.fights++
            while (combat.phase == CombatPhase.PLANNING && n < 60) {
                val result = botTurn(config, combat, "${fight}_${n++}")
                val dmg = result.events.filterIsInstance<CombatDomainEvent.DamageDealtToHero>().filter { it.rawDamage > 0 }
                val ended = result.events.any { it is CombatDomainEvent.CombatEnded && it.victory }
                val none = dmg.isEmpty()
                a.turns++
                if (none) a.turnsNoDamage++
                if (none && ended) a.turnsEndedByVictory++
                if (none && !ended) a.turnsNoDamageEnemiesActed++
                val (t, z) = a.perTurnNoDamage[combat.turnNumber] ?: (0 to 0)
                a.perTurnNoDamage[combat.turnNumber] = (t + 1) to (z + if (none) 1 else 0)
                for (d in dmg) {
                    a.raw[d.targetHeroId] = a.raw.getValue(d.targetHeroId) + d.rawDamage
                    a.hpLost[d.targetHeroId] = a.hpLost.getValue(d.targetHeroId) + d.hpLost
                    a.hits[d.targetHeroId] = a.hits.getValue(d.targetHeroId) + 1
                }
                // D2: both wolves alive before and after the turn (so both acted) and nobody got hurt.
                val wolvesBefore = combat.enemies.filter { it.kind == EnemyKind.ECO_LOBO && it.isAlive }
                if (wolvesBefore.size == 2 && result.nextState.enemies.count { it.kind == EnemyKind.ECO_LOBO && it.isAlive } == 2) {
                    a.twoWolvesTurns++; if (none) a.twoWolvesNoDamage++
                }
                // D4: the hero hit hardest this turn is the same as last turn's.
                val top = dmg.maxByOrNull { it.rawDamage }?.targetHeroId
                if (top != null) { if (prevTop != null) { a.targetPairs++; if (top == prevTop) a.targetRepeat++ }; prevTop = top }
                // Juízo (B4's inference): announced, executed or cancelled by control.
                val kael = combat.enemies.firstOrNull { it.kind == EnemyKind.KAEL && it.isAlive }
                if (kael != null && kael.currentIntention.intentionId == "kael_juizo") {
                    a.judgmentAnnounced++
                    val cancelled = result.events.any { it is CombatDomainEvent.StatusAppliedToEnemy && it.enemyId == kael.instanceId &&
                        (it.statusNamePt.startsWith("Congelar") || it.statusNamePt.startsWith("Atordoar")) }
                    val hit = dmg.any { it.sourceEnemyId == kael.instanceId }
                    if (cancelled) a.judgmentCancelled++ else if (hit) a.judgmentExecuted++
                }
                combat = result.nextState
            }
            combat.rhen.firstUltimateUsedTurn?.let { a.firstUltSum += it; a.firstUltN++ }
            if (combat.phase != CombatPhase.VICTORY) return
            a.victories++
            adv = AdventureEngine.confirmCombatVictoryAndAdvance(adv.copy(activeCombat = combat), "win_$fight", config)
            if (fight == "enc") {
                adv = AdventureEngine.commitChoice(adv, "opt_fogueira_$camp", "camp", config = config)
                adv = AdventureEngine.commitChoice(adv, "opt_iniciar_kael", "kael", config = config)
            }
        }
    }

    private fun pct(a: Number, b: Number) = if (b.toDouble() == 0.0) "n/a" else "%.1f%%".format(100.0 * a.toDouble() / b.toDouble())
    private fun frac(a: Number, b: Number) = if (b.toDouble() == 0.0) 0.0 else a.toDouble() / b.toDouble()

    @Test
    fun measureEnemyPressure() {
        assumeTrue("defina ENEMY_PRESSURE_PROBE=1 para rodar a sonda", System.getenv("ENEMY_PRESSURE_PROBE") == "1")
        val seeds = (System.getenv("ENEMY_PRESSURE_SEEDS") ?: "100").toInt()
        val labels = (System.getenv("ENEMY_PRESSURE_RULESETS") ?: "5.0-T.1,5.0-T.2").split(',').map { it.trim() }
        val configs = labels.map { CoopPlaytestHarness.allVariants[it]?.config ?: RulesetCatalogue.configForVersion(it) }
        val outDir = File("build/reports/enemy-pressure").apply { mkdirs() }
        val md = StringBuilder("# Sonda de pressão inimiga (A2-03/A2-04)\n\nBot+bot, $seeds seeds x 2 rotas x 2 fogueiras. Medição, não regra.\n\n")
        val csv = StringBuilder("ruleset,fight,fights,victories,turns,turnsNoDamage,turnsNoDamageEnemiesActed,rhenRaw,ilsaRaw,rhenHpLost,ilsaHpLost,rhenHits,ilsaHits,judgmentAnnounced,judgmentExecuted,judgmentCancelled,twoWolvesTurns,twoWolvesNoDamage,targetRepeat,targetPairs,firstUltMean\n")
        for ((label, config) in labels.zip(configs)) {
            val accs = sortedMapOf<String, Acc>()
            for (seed in 1L..seeds) for (route in listOf("vila", "rastros")) for (camp in listOf("descansar", "ponte"))
                play(config, seed, route, camp) { accs.getOrPut(it) { Acc() } }
            md.append("## $label (${config.rulesetVersion})\n\n| Luta | Lutas | Vitórias | Turnos | Sem dano inimigo | Sem dano e inimigos agiram | Dano bruto Rhen | Dano bruto Ilsa | Parcela Rhen | Vida perdida Rhen | Vida perdida Ilsa | Golpes Rhen/Ilsa |\n|---|---|---|---|---|---|---|---|---|---|---|---|\n")
            for ((fight, a) in accs) {
                val rawTotal = a.raw.values.sum()
                md.append("| $fight | ${a.fights} | ${a.victories} | ${a.turns} | ${pct(a.turnsNoDamage, a.turns)} | ${pct(a.turnsNoDamageEnemiesActed, a.turns)} | " +
                    "${a.raw.getValue(HeroId.RHEN)} | ${a.raw.getValue(HeroId.ILSA)} | ${pct(a.raw.getValue(HeroId.RHEN), rawTotal)} | " +
                    "${a.hpLost.getValue(HeroId.RHEN)} | ${a.hpLost.getValue(HeroId.ILSA)} | ${a.hits.getValue(HeroId.RHEN)}/${a.hits.getValue(HeroId.ILSA)} |\n")
                csv.append("$label,$fight,${a.fights},${a.victories},${a.turns},${a.turnsNoDamage},${a.turnsNoDamageEnemiesActed},${a.raw.getValue(HeroId.RHEN)},${a.raw.getValue(HeroId.ILSA)},${a.hpLost.getValue(HeroId.RHEN)},${a.hpLost.getValue(HeroId.ILSA)},${a.hits.getValue(HeroId.RHEN)},${a.hits.getValue(HeroId.ILSA)}," +
                    "${a.judgmentAnnounced},${a.judgmentExecuted},${a.judgmentCancelled},${a.twoWolvesTurns},${a.twoWolvesNoDamage},${a.targetRepeat},${a.targetPairs},${if (a.firstUltN == 0) "" else "%.2f".format(java.util.Locale.ROOT, a.firstUltSum.toDouble() / a.firstUltN)}\n")
            }
            md.append("\n### Turnos sem dano inimigo por número do turno\n\n")
            for ((fight, a) in accs) {
                md.append("- $fight: " + a.perTurnNoDamage.entries.take(8).joinToString(" · ") { (t, p) -> "T$t ${pct(p.second, p.first)} (n=${p.first})" } + "\n")
            }
            md.append("\n### Colunas T.3 (bot+bot)\n\n| Luta | Juízo anunciado | executado | cancelado | D2: 2 lobos vivos sem dano | alvo principal repete | 1º Supremo do Rhen (média) |\n|---|---|---|---|---|---|---|\n")
            for ((fight, a) in accs) md.append("| $fight | ${a.judgmentAnnounced} | ${pct(a.judgmentExecuted, a.judgmentAnnounced)} | ${pct(a.judgmentCancelled, a.judgmentAnnounced)} | " +
                "${a.twoWolvesNoDamage} de ${a.twoWolvesTurns} | ${pct(a.targetRepeat, a.targetPairs)} (n=${a.targetPairs}) | ${if (a.firstUltN == 0) "n/a" else "%.2f".format(java.util.Locale.ROOT, a.firstUltSum.toDouble() / a.firstUltN)} |\n")
            md.append("\n")
            // machine-readable, for scripts/playtest/metas.py (B4, D1-D4)
            val kael = accs["kael"]; val vila = accs["vila"]; val rastros = accs["rastros"]
            val allTargets = accs.values.sumOf { it.targetRepeat } to accs.values.sumOf { it.targetPairs }
            fun share(a: Acc?) = if (a == null) 0.0 else frac(a.raw.getValue(HeroId.RHEN), a.raw.values.sum())
            fun actedNoDmg(a: Acc?) = if (a == null) 0.0 else frac(a.turnsNoDamageEnemiesActed, a.turns)
            val t4 = kael?.perTurnNoDamage?.get(4)
            val json = """{"ruleset":"$label","seeds":$seeds,"fightsKael":${kael?.fights ?: 0},
 "B4":${frac(t4?.second ?: 0, t4?.first ?: 0)},"B4n":${t4?.first ?: 0},
 "D1":{"vila":${actedNoDmg(vila)},"rastros":${actedNoDmg(rastros)},"kael":${actedNoDmg(kael)}},
 "D2":${vila?.twoWolvesNoDamage ?: 0},"D2n":${vila?.twoWolvesTurns ?: 0},
 "D3":{"vila":${share(vila)},"rastros":${share(rastros)},"kael":${share(kael)}},
 "D4":${frac(allTargets.first, allTargets.second)},"D4kael":${frac(kael?.targetRepeat ?: 0, kael?.targetPairs ?: 0)},"D4n":${allTargets.second},
 "juizo":{"announced":${kael?.judgmentAnnounced ?: 0},"executed":${kael?.judgmentExecuted ?: 0},"cancelled":${kael?.judgmentCancelled ?: 0}}}"""
            outDir.resolve("probe_$label.json").writeText(json)
        }
        outDir.resolve("enemy-pressure.md").writeText(md.toString()); outDir.resolve("enemy-pressure.csv").writeText(csv.toString())
    }
}
