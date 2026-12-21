package br.com.ressonancia.core.playtest.experiment

import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyConsequence
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.content.withEncounters
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.playtest.CoopPlaytestHarness
import br.com.ressonancia.core.playtest.DecisionProbe
import br.com.ressonancia.core.playtest.DuoBreakMeasure
import br.com.ressonancia.core.playtest.Profile
import br.com.ressonancia.core.playtest.SidegradeParity
import br.com.ressonancia.core.rules.DuoBreakRules
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.TurnSummary
import java.io.File
import java.util.Random

/**
 * BE-4 (rodada 3, Lote 2): a bancada única de experimentos de regra. Recebe um ruleset BASE e um CANDIDATO, uma sobreposição de
 * encontros só para o candidato, as duplas e as sementes, e joga cada luta nos dois braços com a MESMA semente (embaralhamento e ruído
 * iguais: diferenças pareadas). Devolve um CSV (uma linha por braço × luta × dupla × semente) e um md com as métricas padrão, o resumo de
 * turno do motor ([TurnSummary]: dano causado, evitado e segurado pela Guarda) e as métricas da sonda de decisões ([DecisionProbe], por
 * composição: os estados do braço são sondados pela própria sonda, sem mudar nada dela).
 *
 * É SIMULAÇÃO com perfis heurísticos e com o bot; não substitui partida com pessoas. Só `src/test`; os harnesses antigos continuam onde
 * estão (alimentam goldens e relatórios já publicados).
 *
 * Luta (a mesma do `DuoBreakMeasure`, que gerou a medição r1 da J.5): o nível do ato, Vida cheia, decks-base do ruleset, sem bênçãos,
 * Carga de abertura só em Kael. A composição vem, nesta ordem: da [Spec.candidateEncounters] (só no braço candidato), do bloco de encontros
 * do próprio ruleset (`duoBreak.encounters`, como na J.5) e do ato de Solvarra.
 *
 * Métricas por luta (colunas do CSV):
 * - turns, defeat, hpLossPct (Vida perdida pelos dois ÷ soma das Vidas máximas), falls (quedas de herói);
 * - blows, broken, chargedKilled, alphaEarly, maxCharged, ilsaFellT2: as da medição da J.5, com as mesmas definições (zero fora dela);
 * - dealt, announced, avoided, avoidedFell, guard: somas do [TurnSummary] de cada turno;
 * - probe*: só na dupla sondada e nas sementes sondadas: pontos de decisão, decisão, decisão com troca, sensível (M), sensível (A),
 *   queda evitável e turnos (as definições estão no topo de `DecisionProbe.kt`).
 */
internal object ExperimentRunner {

    /** Uma luta: a chave de combate do ato de Solvarra e a Carga de abertura do chefe. */
    data class Fight(val key: String, val act: Int, val bossOpeningCharge: Int = 0)

    val standardFights: List<Fight> = listOf(
        Fight("vila", 1), Fight("rastros", 1), Fight("caravana", 2), Fight("ravinas", 4), Fight("sentinela", 4),
        Fight("kael", 5, JourneyBalance.KAEL_BASE_OPENING_CHARGE)
    )

    const val BOT_BOT = "bot+bot"

    /** As 8 duplas da medição da J.5, na mesma ordem. */
    val standardDuos: Map<String, Pair<Profile, Profile>> = linkedMapOf(
        "coop+coop" to (Profile.COOP to Profile.COOP), "ego+ego" to (Profile.EGO to Profile.EGO),
        "nov+nov" to (Profile.NOVATO to Profile.NOVATO), BOT_BOT to (Profile.BOT_UTILITY to Profile.BOT_UTILITY),
        "nov(R)+bot(I)" to (Profile.NOVATO to Profile.BOT_UTILITY), "bot(R)+nov(I)" to (Profile.BOT_UTILITY to Profile.NOVATO),
        "coop(R)+bot(I)" to (Profile.COOP to Profile.BOT_UTILITY), "bot(R)+coop(I)" to (Profile.BOT_UTILITY to Profile.COOP)
    )

    data class Spec(
        val name: String,
        val base: RulesetConfig,
        val candidate: RulesetConfig,
        /** Chave de luta → inimigos, só no braço candidato (um encontro novo sem mexer no ruleset). */
        val candidateEncounters: Map<String, List<EnemyKind>> = emptyMap(),
        val fights: List<Fight> = standardFights,
        val duos: Map<String, Pair<Profile, Profile>> = standardDuos,
        val seeds: LongRange = 1L..1000L,
        /** Sementes sondadas pela [DecisionProbe] (vazio = nenhuma), na dupla [probeDuo]. A sonda custa ~3 planos do bot por herói e turno. */
        val probeSeeds: LongRange = 1L..200L,
        val probeDuo: String = BOT_BOT
    )

    enum class Arm(val label: String) { BASE("base"), CANDIDATE("candidato") }

    data class Probe(val points: Int, val turns: Int, val decision: Int, val trade: Int, val sensMasked: Int, val sensRetarget: Int, val fallAvoided: Int) {
        companion object {
            fun of(points: List<DecisionProbe.Point>): Probe = DecisionProbe.Summary.of(points).let {
                Probe(it.n, it.turns, it.decision, it.trade, it.sensMasked, it.sensRetarget, it.fallAvoided)
            }
        }
    }

    data class Row(
        val arm: Arm, val fight: String, val duo: String, val seed: Long,
        val turns: Int, val defeat: Boolean, val hpLossPct: Double, val falls: Int,
        val blows: Int, val broken: Int, val chargedKilled: Int, val alphaEarly: Boolean, val maxCharged: Int, val ilsaFellT2: Boolean,
        val dealt: Int, val announced: Int, val avoided: Int, val avoidedFell: Int, val guard: Int,
        /** Os pontos da sonda (só na dupla e nas sementes sondadas). */
        val probePoints: List<DecisionProbe.Point>? = null
    ) {
        val probe: Probe? get() = probePoints?.let { Probe.of(it) }
    }

    class Result(val spec: Spec, val rows: List<Row>, val seconds: Double) {
        fun cell(arm: Arm, fight: String, duo: String): List<Row> = rows.filter { it.arm == arm && it.fight == fight && it.duo == duo }
    }

    // ------------------------------------------------------------------ luta

    fun configOf(spec: Spec, arm: Arm): RulesetConfig = if (arm == Arm.BASE) spec.base else spec.candidate

    fun enemiesOf(fight: Fight, config: RulesetConfig, overlay: Map<String, List<EnemyKind>>): List<EnemyKind> = overlay[fight.key] ?: run {
        val act = JourneyCatalogue.world1.acts[fight.act - 1].let { a -> config.duoBreak?.let { a.withEncounters(it.encounters) } ?: a }
        act.options.flatMap { it.consequences }.filterIsInstance<JourneyConsequence.Combat>().first { it.combatKey == fight.key }.enemies
    }

    /** O estado inicial e o config derivado do nível do ato (o `DuoBreakMeasure.start` sem afinação). */
    fun start(fight: Fight, seed: Long, config: RulesetConfig, overlay: Map<String, List<EnemyKind>>): Pair<CombatState, RulesetConfig> {
        val rhenMax = 80 + (fight.act - 1) * JourneyBalance.RHEN_HP_PER_LEVEL
        val ilsaMax = 60 + (fight.act - 1) * JourneyBalance.ILSA_HP_PER_LEVEL
        val mods = JourneyBalance.modifiersFor(fight.act, emptyList(), rhenMax, ilsaMax, eraId = EraCatalogue.PRESENTE)
        val derived = JourneyBalance.deriveConfig(config, mods)
        val state = GameEngine.setupCombat("qd_${fight.key}_$seed", "a1", seed, enemiesOf(fight, config, overlay),
            bossOpeningCharge = fight.bossOpeningCharge, config = derived, deck = DeckSelection.defaultFor(config)).copy(modifiers = mods)
        return state to derived
    }

    /** Os heróis derrubam o Alfa antes da vez dos inimigos (a mesma leitura da medição da J.5, para os números baterem). */
    private fun alphaKilledByHeroes(alphaId: String, events: List<CombatDomainEvent>): Boolean {
        val dead = events.indexOfFirst { it is CombatDomainEvent.EnemyDefeated && it.enemyId == alphaId }
        val afterHeroes = events.indexOfFirst {
            it is CombatDomainEvent.DamageDealtToHero || it is CombatDomainEvent.GuardGainedByEnemy || it is CombatDomainEvent.DelayedStrikeDetonated ||
                (it is CombatDomainEvent.DamageDealtToEnemy && it.isReaction)
        }
        return dead >= 0 && (afterHeroes < 0 || dead < afterHeroes)
    }

    fun play(spec: Spec, arm: Arm, fight: Fight, duo: String, seed: Long): Row {
        val config = configOf(spec, arm)
        val overlay = if (arm == Arm.CANDIDATE) spec.candidateEncounters else emptyMap()
        val pair = spec.duos.getValue(duo)
        val (first, fightConfig) = start(fight, seed, config, overlay)
        val probing = duo == spec.probeDuo && seed in spec.probeSeeds
        val probeStates = mutableListOf<CombatState>()
        var blows = 0; var broken = 0; var chargedKilled = 0; var maxCharged = 0
        var alphaEarly = false; var callSettled = false; var ilsaFell = false
        var dealt = 0; var announced = 0; var avoided = 0; var avoidedFell = 0; var guard = 0; var falls = 0
        var plans: Pair<HeroTurnPlan, HeroTurnPlan>? = null
        // Same call and same Random as the default planner of the harness: wrapping it only records the plans for the TurnSummary.
        val planner = { s: CombatState, c: RulesetConfig, r: Random -> CoopPlaytestHarness.planTurn(s, pair, c, r).also { plans = it } }
        val f = CoopPlaytestHarness.fight(first, pair, fightConfig, Random(seed), planner = planner, onTurn = { before, events ->
            maxCharged = maxOf(maxCharged, before.enemies.count { it.isAlive && it.instanceId in before.duoBreak.breakThresholds })
            if (probing) probeStates += before.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
            val brokenIds = events.filterIsInstance<CombatDomainEvent.EnemyBlowBroken>().map { it.enemyId }
            DuoBreakRules.chargedEnemy(before)?.let { charged ->
                blows++
                if (charged.instanceId in brokenIds) broken++
                else if (events.any { it is CombatDomainEvent.EnemyDefeated && it.enemyId == charged.instanceId }) chargedKilled++
            }
            val alpha = before.enemies.firstOrNull { it.kind == EnemyKind.LOBO_ALFA && it.isAlive }
            if (alpha != null && !callSettled) {
                if (alpha.instanceId !in brokenIds && alphaKilledByHeroes(alpha.instanceId, events)) alphaEarly = true
                if (alpha.currentIntention.intentionId == DuoBreakRules.ALPHA_CALL) callSettled = true
            }
            if (before.turnNumber == 2 && events.any { it is CombatDomainEvent.HeroFallen && it.heroId == HeroId.ILSA }) ilsaFell = true
            falls += events.count { it is CombatDomainEvent.HeroFallen }
            val (pr, pi) = requireNotNull(plans)
            val s = requireNotNull(TurnSummary.of(before, pr, pi, events, config = fightConfig)) { "resumo do turno nulo em ${fight.key}#$seed T${before.turnNumber}" }
            dealt += s.damageDealt; announced += s.announcedDamage; avoided += s.avoidedDamage; avoidedFell += s.fellBeforeActing.size; guard += s.guardAbsorbed
        })
        val probePoints = if (probing) probeStates.flatMap { DecisionProbe.probeTurn(it, fightConfig, seed) } else null
        return Row(arm, fight.key, duo, seed, f.turns, f.state.phase != CombatPhase.VICTORY,
            100.0 * f.m.hpLoss.sum() / (first.rhen.maxHp + first.ilsa.maxHp), falls,
            blows, broken, chargedKilled, alphaEarly, maxCharged, ilsaFell, dealt, announced, avoided, avoidedFell, guard, probePoints)
    }

    fun run(spec: Spec): Result {
        val t0 = System.nanoTime()
        val rows = spec.duos.keys.flatMap { duo ->
            spec.fights.flatMap { fight ->
                DuoBreakMeasure.parallel(spec.seeds.toList()) { seed -> listOf(play(spec, Arm.BASE, fight, duo, seed), play(spec, Arm.CANDIDATE, fight, duo, seed)) }.flatten()
            }
        }
        return Result(spec, rows, (System.nanoTime() - t0) / 1e9)
    }

    // ------------------------------------------------------------------ saída

    const val CSV_HEADER = "arm,ruleset,fight,duo,seed,turns,defeat,hpLossPct,falls,blows,broken,chargedKilled,alphaEarly,maxCharged,ilsaFellT2," +
        "dealt,announced,avoided,avoidedFell,guard,probePoints,probeTurns,probeDecision,probeTrade,probeSensM,probeSensA,probeFallAvoided"

    fun csv(result: Result): String = buildString {
        appendLine(CSV_HEADER)
        for (r in result.rows) {
            val p = r.probe
            appendLine(listOf(r.arm.label, configOf(result.spec, r.arm).rulesetVersion, r.fight, r.duo, r.seed, r.turns, r.defeat, "%.4f".format(java.util.Locale.ROOT, r.hpLossPct),
                r.falls, r.blows, r.broken, r.chargedKilled, r.alphaEarly, r.maxCharged, r.ilsaFellT2, r.dealt, r.announced, r.avoided, r.avoidedFell, r.guard,
                p?.points ?: "", p?.turns ?: "", p?.decision ?: "", p?.trade ?: "", p?.sensMasked ?: "", p?.sensRetarget ?: "", p?.fallAvoided ?: "").joinToString(","))
        }
    }

    private fun f(x: Double, d: Int = 1) = DuoBreakMeasure.f(x, d)
    private fun share(k: Int, n: Int) = DuoBreakMeasure.share(k, n)
    private fun median(xs: List<Int>) = DuoBreakMeasure.median(xs)
    private fun loss(rows: List<Row>) = rows.map { it.hpLossPct }.average()
    private fun perTurn(rows: List<Row>, v: (Row) -> Int) = if (rows.isEmpty()) Double.NaN else rows.sumOf(v).toDouble() / rows.sumOf { it.turns }

    /** A linha de uma dupla na tabela "Lutas, por dupla" da medição da J.5 (mesmo formato, para comparar com a r1). */
    fun r1Line(result: Result, fight: Fight, duo: String): String {
        val b = result.cell(Arm.BASE, fight.key, duo); val c = result.cell(Arm.CANDIDATE, fight.key, duo); val n = c.size
        val hasAlpha = EnemyKind.LOBO_ALFA in enemiesOf(fight, result.spec.candidate, result.spec.candidateEncounters)
        val blows = c.sumOf { it.blows }
        return "| `$duo` | ${f(median(b.map { it.turns }))} → ${f(median(c.map { it.turns }))} | ${f(loss(b))}% → ${f(loss(c))}% | " +
            "${f(share(b.count { it.defeat }, n))}% → ${f(share(c.count { it.defeat }, n))}% | ${f(median(c.map { it.blows }))} | " +
            "${f(share(c.sumOf { it.broken }, blows))}% (${c.sumOf { it.broken }}/$blows) | ${f(share(c.sumOf { it.chargedKilled }, blows))}% | " +
            "${if (hasAlpha) f(share(c.count { it.alphaEarly }, n)) + "%" else "—"} |"
    }

    private fun pct(k: Int, n: Int) = if (n == 0) "—" else f(100.0 * k / n) + "%"

    fun markdown(result: Result): String = buildString {
        val spec = result.spec
        appendLine("# Experimento `${spec.name}`: `${spec.candidate.rulesetVersion}` contra `${spec.base.rulesetVersion}`")
        appendLine()
        appendLine("Gerado pelo `ExperimentRunner` (BE-4). É **simulação** com perfis heurísticos e o bot, não partida com pessoas. Sementes pareadas " +
            "${spec.seeds.first}–${spec.seeds.last} (${spec.seeds.count()} por luta e dupla); sonda de decisões na dupla `${spec.probeDuo}`, " +
            if (spec.probeSeeds.isEmpty()) "desligada." else "sementes ${spec.probeSeeds.first}–${spec.probeSeeds.last}.")
        if (spec.candidateEncounters.isNotEmpty()) {
            appendLine()
            appendLine("Encontros sobrepostos no candidato: ${spec.candidateEncounters.entries.joinToString("; ") { (k, v) -> "$k = ${v.joinToString(" + ") { it.displayName }}" }}.")
        }
        appendLine()
        appendLine("Definições: topo de `ExperimentRunner.kt` (métricas da luta e do resumo do turno) e de `DecisionProbe.kt` (sonda). Δ = candidato − base, pareado por semente, com IC95 normal.")
        for (fight in spec.fights) {
            appendLine()
            appendLine("## ${fight.key}: ${enemiesOf(fight, spec.base, emptyMap()).joinToString(" + ") { it.displayName }} → ${enemiesOf(fight, spec.candidate, spec.candidateEncounters).joinToString(" + ") { it.displayName }}")
            appendLine()
            appendLine("| Dupla | Turnos (mediana) | Vida perdida | Δ Vida perdida [IC95] | Derrota | Quedas por luta | Golpes carregados (mediana) | Quebrados | Carregado morto sem quebra | Alfa morto cedo | Dano causado por turno | Dano evitado por turno | Guarda segurou por turno |")
            appendLine("|---|---|---|---|---|---|---|---|---|---|---|---|---|")
            for (duo in spec.duos.keys) {
                val b = result.cell(Arm.BASE, fight.key, duo); val c = result.cell(Arm.CANDIDATE, fight.key, duo); val n = c.size
                val d = DuoBreakMeasure.diff(c.indices.map { c[it].hpLossPct - b[it].hpLossPct })
                val blows = c.sumOf { it.blows }
                val hasAlpha = EnemyKind.LOBO_ALFA in enemiesOf(fight, spec.candidate, spec.candidateEncounters)
                appendLine("| `$duo` | ${f(median(b.map { it.turns }))} → ${f(median(c.map { it.turns }))} | ${f(loss(b))}% → ${f(loss(c))}% | ${DuoBreakMeasure.fmt(d, " pp")} | " +
                    "${f(share(b.count { it.defeat }, n))}% → ${f(share(c.count { it.defeat }, n))}% | ${f(b.sumOf { it.falls }.toDouble() / n, 2)} → ${f(c.sumOf { it.falls }.toDouble() / n, 2)} | " +
                    "${f(median(c.map { it.blows }))} | ${if (blows == 0) "—" else "${f(share(c.sumOf { it.broken }, blows))}% (${c.sumOf { it.broken }}/$blows)"} | " +
                    "${if (blows == 0) "—" else f(share(c.sumOf { it.chargedKilled }, blows)) + "%"} | ${if (hasAlpha) f(share(c.count { it.alphaEarly }, n)) + "%" else "—"} | " +
                    "${f(perTurn(b) { it.dealt })} → ${f(perTurn(c) { it.dealt })} | ${f(perTurn(b) { it.avoided })} → ${f(perTurn(c) { it.avoided })} | ${f(perTurn(b) { it.guard })} → ${f(perTurn(c) { it.guard })} |")
            }
        }
        val probed = result.rows.filter { it.probePoints != null }
        if (probed.isNotEmpty()) {
            appendLine()
            appendLine("## Sonda de decisões (`${spec.probeDuo}`), base → candidato")
            appendLine()
            appendLine("A régua do Lote 2 (P43): \"decisão com troca\", \"sensível (M)\" e \"queda evitável\". Subir só \"decisão\" pode ser apenas mais alvos equivalentes.")
            appendLine()
            appendLine("| Luta | Pontos | Decisão | Decisão com troca | Δ com troca [IC95] | Sensível (M) | Δ sensível (M) [IC95] | Sensível (A) | Queda evitável | Δ queda evitável [IC95] | Decisões por turno |")
            appendLine("|---|---|---|---|---|---|---|---|---|---|---|")
            val keys = spec.fights.map { it.key }
            for (k in keys + "**todas**") {
                val b = probed.filter { it.arm == Arm.BASE && (k == "**todas**" || it.fight == k) }.sortedWith(compareBy({ it.fight }, { it.seed }))
                val c = probed.filter { it.arm == Arm.CANDIDATE && (k == "**todas**" || it.fight == k) }.sortedWith(compareBy({ it.fight }, { it.seed }))
                val pb = Probe.of(b.flatMap { it.probePoints!! }); val pc = Probe.of(c.flatMap { it.probePoints!! })
                fun paired(p: (DecisionProbe.Point) -> Boolean) = DuoBreakMeasure.diff(b.indices.mapNotNull { i ->
                    val x = b[i].probePoints!!; val y = c[i].probePoints!!
                    if (x.isEmpty() || y.isEmpty()) null else 100.0 * (y.count(p).toDouble() / y.size - x.count(p).toDouble() / x.size)
                })
                appendLine("| $k | ${pb.points} → ${pc.points} | ${pct(pb.decision, pb.points)} → ${pct(pc.decision, pc.points)} | ${pct(pb.trade, pb.points)} → ${pct(pc.trade, pc.points)} | " +
                    "${DuoBreakMeasure.fmt(paired { it.tradeOff }, " pp")} | ${pct(pb.sensMasked, pb.points)} → ${pct(pc.sensMasked, pc.points)} | ${DuoBreakMeasure.fmt(paired { it.sensMasked }, " pp")} | " +
                    "${pct(pb.sensRetarget, pb.points)} → ${pct(pc.sensRetarget, pc.points)} | ${pct(pb.fallAvoided, pb.points)} → ${pct(pc.fallAvoided, pc.points)} | " +
                    "${DuoBreakMeasure.fmt(paired { it.fallAvoided }, " pp")} | ${if (pb.turns == 0) "—" else f(pb.decision.toDouble() / pb.turns, 2)} → ${if (pc.turns == 0) "—" else f(pc.decision.toDouble() / pc.turns, 2)} |")
            }
        }
        appendLine()
        appendLine("Tempo: ${f(result.seconds)} s.")
    }

    /** Grava `experimento.csv` e `experimento.md` em `android/core/build/reports/experiments/<nome>/` (pasta de build, ignorada pelo git). */
    fun write(result: Result): File {
        val dir = File(SidegradeParity.projectRoot(), "android/core/build/reports/experiments/${result.spec.name}").apply { mkdirs() }
        File(dir, "experimento.csv").writeText(csv(result))
        File(dir, "experimento.md").writeText(markdown(result))
        return dir
    }

    // ------------------------------------------------------------------ experimentos registrados

    /** A Quebra em Dupla: o mesmo par da medição r1 (`entregas/evidencias-0.8.0/quebra-em-dupla-medicao-r1.md`). */
    fun j5(seeds: LongRange = 1L..1000L, probeSeeds: LongRange = 1L..200L) =
        Spec("j5-quebra-em-dupla", RulesetCatalogue.rulesetJ4, RulesetCatalogue.rulesetJ5, seeds = seeds, probeSeeds = probeSeeds)

    val registered: Map<String, (LongRange, LongRange) -> Spec> = mapOf("j5" to { s, p -> j5(s, p) })
}
