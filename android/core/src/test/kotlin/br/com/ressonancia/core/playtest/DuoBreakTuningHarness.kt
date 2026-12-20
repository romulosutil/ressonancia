package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.playtest.DuoBreakMeasure.BOT
import br.com.ressonancia.core.playtest.DuoBreakMeasure.COOP
import br.com.ressonancia.core.playtest.DuoBreakMeasure.EGO
import br.com.ressonancia.core.playtest.DuoBreakMeasure.FightSpec
import br.com.ressonancia.core.playtest.DuoBreakMeasure.NOV
import br.com.ressonancia.core.playtest.DuoBreakMeasure.Row
import br.com.ressonancia.core.playtest.DuoBreakMeasure.duos
import br.com.ressonancia.core.playtest.DuoBreakMeasure.f
import br.com.ressonancia.core.playtest.DuoBreakMeasure.fights
import br.com.ressonancia.core.playtest.SidegradeParity.Duo
import br.com.ressonancia.core.playtest.SidegradeParity.Era
import br.com.ressonancia.core.rules.DuoBreakRules
import br.com.ressonancia.core.rules.EnemyRules
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.util.Random

/**
 * Números da §5 de docs/quebra-em-dupla-5.0-J.5.md trocados no config JÁ derivado de uma luta, só em simulação: o catálogo não muda.
 * Campos de [values]: [FIELDS]. [sentinelaOpensAtStrike] é o diagnóstico da ordem (Golpe, Golpe Pesado, Cobrir), não a regra aprovada.
 */
internal data class BreakTuning(val values: Map<String, Int> = emptyMap(), val sentinelaOpensAtStrike: Boolean = false) {
    init { require(values.keys.all { it in FIELDS }) { "número desconhecido em $values (${FIELDS})" } }

    val label: String get() = values.entries.joinToString(" ") { "${it.key}=${it.value}" }.ifEmpty { "catálogo" }

    fun apply(c: RulesetConfig): RulesetConfig {
        val rule = c.duoBreak ?: return c
        if (values.isEmpty()) return c
        fun v(name: String, current: Int) = values[name] ?: current
        return c.copy(
            sentinelaGuardGain = v("cover", c.sentinelaGuardGain), sentinelaStrikeDamage = v("strike", c.sentinelaStrikeDamage),
            duoBreak = rule.copy(
                alphaMaxHp = v("alphaHp", rule.alphaMaxHp), alphaBiteDamage = v("bite", rule.alphaBiteDamage), packCallBonus = v("callBonus", rule.packCallBonus),
                alphaBreak = v("alphaBreak", rule.alphaBreak), sentinelaHeavyStrikeDamage = v("heavy", rule.sentinelaHeavyStrikeDamage),
                sentinelaBreak = v("sentinelaBreak", rule.sentinelaBreak), ancestralBreak = v("marco", rule.ancestralBreak), kaelBreak = v("juizo", rule.kaelBreak)
            )
        )
    }

    /** O turno 1 de uma luta já montada, anunciado de novo com [config]: Vida do Alfa, ações do Alfa e da Sentinela e os N. Não lê o RNG. */
    fun reopen(state: CombatState, config: RulesetConfig): CombatState {
        val rule = config.duoBreak ?: return state
        require(state.turnNumber == 1) { "só o turno 1 pode ser reaberto" }
        val before = state.enemies.map { e ->
            when (e.kind) {
                EnemyKind.LOBO_ALFA -> e.copy(maxHp = rule.alphaMaxHp, hp = rule.alphaMaxHp, cycleStep = 0)
                EnemyKind.SENTINELA_LASCA -> e.copy(cycleStep = if (sentinelaOpensAtStrike) 1 else 0)
                else -> e
            }
        }
        val revealed = before.map { e ->
            if (e.kind != EnemyKind.LOBO_ALFA && e.kind != EnemyKind.SENTINELA_LASCA) e
            else EnemyRules.revealNextIntention(e, state.rhen, state.ilsa, state.initiative, 1, state.rng, config).first
        }
        return DuoBreakRules.announce(before, state.copy(enemies = revealed), config)
    }

    companion object {
        val FIELDS = listOf("alphaHp", "bite", "callBonus", "alphaBreak", "cover", "strike", "heavy", "sentinelaBreak", "marco", "juizo")
        val NONE = BreakTuning()
        /** "alphaBreak=2,callBonus=8". */
        fun parse(text: String) = BreakTuning(text.split(',').filter { it.isNotBlank() }.associate { p -> p.split('=').let { it[0].trim() to it[1].trim().toInt() } })
    }
}

/** Um conjunto de números por nível do grupo (0 = todos os níveis), para as lutas isoladas, as jornadas e a paridade. */
internal class LevelTuning(val byLevel: Map<Int, BreakTuning>) {
    fun forLevel(level: Int) = BreakTuning(byLevel[0]?.values.orEmpty() + byLevel[level]?.values.orEmpty())
    val label: String get() = byLevel.toSortedMap().entries.joinToString("; ") { (l, t) -> (if (l == 0) "todos" else "nível $l") + ": " + t.label }.ifEmpty { "catálogo" }

    fun setup(state: CombatState, config: RulesetConfig): Pair<CombatState, RulesetConfig> {
        val t = forLevel(state.modifiers?.level ?: 1)
        return t.apply(config).let { t.reopen(state, it) to it }
    }

    companion object {
        /** "1:sentinelaBreak=1;2:callBonus=9;*:juizo=4". */
        fun parse(text: String) = LevelTuning(text.split(';').filter { it.isNotBlank() }.associate { p ->
            p.substringBefore(':').trim().let { if (it == "*") 0 else it.toInt() } to BreakTuning.parse(p.substringAfter(':'))
        })
    }
}

/**
 * Ajuste e diagnóstico da Quebra em Dupla, com as lutas, duplas e métricas do [DuoBreakMeasurementHarness]. Opt-in, não afirma critério:
 * `DUO_BREAK_TUNE` = tarefas separadas por vírgula.
 * - `grid`: `DUO_BREAK_TUNE_GRID`, ex. `caravana:alphaBreak=2|3,callBonus=3|9;kael:juizo=4|5` (produto cartesiano por luta). `opens=1` abre a
 *   Sentinela no Golpe (diagnóstico da ordem).
 * - `ablation`: no 5.0-J.5, `coop+coop` com × sem tentar quebrar, e `bot+bot` com o sinal "Quebrar" já no plano do parceiro × sem sinal.
 * - `order`: a Sentinela abrindo no Golpe (só rastros e ravinas).
 * - `final`: cada conjunto ([LevelTuning], `DUO_BREAK_TUNE_SET`, separados por `/`) nas 6 lutas e nas jornadas (critérios 1 a 8).
 * - `parity`: o critério 9 com cada conjunto (separados por `/`), nas 3 reprovadas da r1 ou, com `DUO_BREAK_TUNE_PAIRS=all`, nas 18. `parity3`: as 3 reprovadas, `nov+nov`, derrota absoluta no 5.0-J.4 e no 5.0-J.5.
 * `DUO_BREAK_TUNE_SEEDS` (300), `DUO_BREAK_TUNE_START` (1ª semente, 100001) e `DUO_BREAK_TUNE_OUT` (arquivo, relativo à raiz).
 */
class DuoBreakTuningHarness {
    @Test
    fun tuneDuoBreak() {
        val tasks = System.getenv(DuoBreakTune.ENV)
        assumeTrue("ajuste da Quebra em Dupla é opt-in: defina ${DuoBreakTune.ENV}", !tasks.isNullOrBlank())
        DuoBreakTune.run(tasks!!.split(',').map { it.trim() })
    }
}

internal object DuoBreakTune {
    const val ENV = "DUO_BREAK_TUNE"
    private val j4 = DuoBreakMeasure.j4
    private val j5 = DuoBreakMeasure.j5
    private val seeds = System.getenv("DUO_BREAK_TUNE_SEEDS")?.toInt() ?: 300
    private val start = System.getenv("DUO_BREAK_TUNE_START")?.toLong() ?: 100_001L
    private val range = (start until start + seeds).toList()
    private val set get() = LevelTuning.parse(System.getenv("DUO_BREAK_TUNE_SET").orEmpty())

    fun run(tasks: List<String>) {
        val t0 = System.nanoTime()
        val text = buildString {
            appendLine("Sementes $start a ${start + seeds - 1} ($seeds). Tarefas: ${tasks.joinToString()}.")
            for (t in tasks) {
                appendLine()
                append(when (t) {
                    "grid" -> grid(System.getenv("DUO_BREAK_TUNE_GRID").orEmpty())
                    "ablation" -> ablation()
                    "order" -> order()
                    "final" -> final()
                    "parity" -> parity()
                    "parity3" -> parity3()
                    else -> error("tarefa desconhecida: $t")
                })
            }
            appendLine()
            appendLine("Tempo: ${f((System.nanoTime() - t0) / 1e9)} s.")
        }
        File(SidegradeParity.projectRoot(), System.getenv("DUO_BREAK_TUNE_OUT") ?: "android/core/build/duo-break-tune.md").apply { parentFile.mkdirs() }.writeText(text)
    }

    /** Critério 2 sem os golpes cujo dono morreu no turno sem ser quebrado: quebrados ÷ (golpes − mortos). */
    private fun breakRateSurvivors(r: List<Row>) = DuoBreakMeasure.share(r.sumOf { it.broken }, r.sumOf { it.blows - it.chargedKilled })
    private fun defeats(r: List<Row>) = DuoBreakMeasure.share(r.count { it.defeat }, r.size)
    private fun blows(r: List<Row>) = DuoBreakMeasure.median(r.map { it.blows })
    private fun turns(r: List<Row>) = DuoBreakMeasure.median(r.map { it.turns })
    private fun early(r: List<Row>) = DuoBreakMeasure.share(r.count { it.alphaEarly }, r.size)
    private fun rows(spec: FightSpec, duo: String, tuning: BreakTuning = BreakTuning.NONE) =
        DuoBreakMeasure.parallel(range) { DuoBreakMeasure.play(spec, duos.getValue(duo), it, j5, tuning = tuning) }

    // ------------------------------------------------------------------ varredura

    private fun product(axes: List<Pair<String, List<Int>>>): List<Map<String, Int>> =
        axes.fold(listOf(emptyMap())) { acc, (name, values) -> acc.flatMap { m -> values.map { m + (name to it) } } }

    private fun header() = "| Números | Vida perdida coop / ego | Quebra coop / ego | Sem os mortos coop / ego | Golpes (mediana): menor dupla; média nov | Alfa cedo (pior) | " +
        "Turnos coop / bot | Derrota coop / bot | Critérios reprovados |\n|---|---|---|---|---|---|---|---|---|"

    /** Uma linha por configuração, com os critérios 1 a 5 e a parte isolada do 7 que valem para [spec]. */
    private fun line(spec: FightSpec, label: String, r: Map<String, List<Row>>): String {
        val coop = r.getValue(COOP); val ego = r.getValue(EGO); val bot = r.getValue(BOT); val nov = r.getValue(NOV)
        val rates = DuoBreakMeasure.breakRate(coop) to DuoBreakMeasure.breakRate(ego)
        val fewest = r.keys.minBy { blows(r.getValue(it)) }
        val worstEarly = r.values.maxOf { early(it) }
        val failed = buildList {
            if (spec.key in listOf("caravana", "kael") && DuoBreakMeasure.lossOf(coop) >= DuoBreakMeasure.lossOf(ego)) add("1")
            // Sem nenhum golpe carregado não há taxa: conta como reprovado.
            if (rates.first !in 50.0..90.0) add("2 coop")
            if (!(rates.second < 50.0)) add("2 ego")
            if (r.values.any { blows(it) < spec.minBlows }) add("3")
            if (spec.hasAlpha && worstEarly > 25.0) add("4")
            if (listOf(coop, bot).any { turns(it) !in spec.turns.first.toDouble()..spec.turns.last.toDouble() }) add("5")
            if (spec.key == "kael" && maxOf(defeats(coop), defeats(bot)) > 2.0) add("7")
        }
        return "| $label | ${f(DuoBreakMeasure.lossOf(coop))} / ${f(DuoBreakMeasure.lossOf(ego))} | ${f(rates.first)} / ${f(rates.second)} | " +
            "${f(breakRateSurvivors(coop))} / ${f(breakRateSurvivors(ego))} | ${f(blows(r.getValue(fewest)))} ($fewest); ${f(nov.map { it.blows }.average(), 2)} | " +
            "${if (spec.hasAlpha) f(worstEarly) else "—"} | ${f(turns(coop))} / ${f(turns(bot))} | ${f(defeats(coop))} / ${f(defeats(bot))} | ${failed.joinToString().ifEmpty { "**nenhum**" }} |"
    }

    private fun grid(text: String): String = buildString {
        for (part in text.split(';').filter { it.isNotBlank() }) {
            val spec = fights.first { it.key == part.substringBefore(':').trim() }
            val axes = part.substringAfter(':').split(',').filter { it.isNotBlank() }.map { a -> a.substringBefore('=').trim() to a.substringAfter('=').split('|').map { it.trim().toInt() } }
            appendLine("### ${spec.key}: ${axes.joinToString("; ") { "${it.first} ${it.second.joinToString("/")}" }}")
            appendLine()
            appendLine(header())
            for (values in product(axes)) {
                val t = BreakTuning(values - "opens", sentinelaOpensAtStrike = values["opens"] == 1)
                appendLine(line(spec, t.label + if (t.sentinelaOpensAtStrike) " (abre no Golpe)" else "",duos.keys.associateWith { rows(spec, it, t) }))
            }
            appendLine()
        }
    }

    // ------------------------------------------------------------------ ablação

    private fun paired(label: String, spec: FightSpec, with: List<Row>, without: List<Row>): String {
        fun d(g: (Row) -> Double) = DuoBreakMeasure.diff(with.indices.map { g(with[it]) - g(without[it]) })
        return "| ${spec.key} | $label | ${f(DuoBreakMeasure.lossOf(without))}% → ${f(DuoBreakMeasure.lossOf(with))}% | ${DuoBreakMeasure.fmt(d { it.hpLossPct }, " pp")} | " +
            "${f(without.map { it.turns }.average(), 2)} → ${f(with.map { it.turns }.average(), 2)} | ${DuoBreakMeasure.fmt(d { it.turns.toDouble() }.let { Triple(it.first, it.second, it.third) }, "")} | " +
            "${f(defeats(without))}% → ${f(defeats(with))}% | ${f(DuoBreakMeasure.breakRate(without))}% → ${f(DuoBreakMeasure.breakRate(with))}% |"
    }

    private fun ablation(): String = buildString {
        appendLine("| Luta | Dupla | Vida perdida: sem → com | Δ Vida perdida | Turnos (média): sem → com | Δ turnos | Derrota | Quebra |")
        appendLine("|---|---|---|---|---|---|---|---|")
        for (spec in fights) {
            val coop = duos.getValue(COOP)
            val off = DuoBreakMeasure.parallel(range) { s ->
                DuoBreakMeasure.play(spec, coop, s, j5, planner = { st, c, r -> CoopPlaytestHarness.planTurn(st, coop, c, r, coopBreaks = false) })
            }
            appendLine(paired("`$COOP`, tentar quebrar", spec, rows(spec, COOP), off))
            val bot = duos.getValue(BOT)
            val called = DuoBreakMeasure.parallel(range) { s ->
                DuoBreakMeasure.play(spec, bot, s, j5, planner = { st, c, r ->
                    val charged = DuoBreakRules.chargedEnemy(st)?.let { DuoBreakRules.progress(st, it.instanceId) }?.available == true
                    CoopPlaytestHarness.planTurn(st, bot, c, r, standingPings = if (charged) listOf(PingType.BREAK) else emptyList())
                })
            }
            appendLine(paired("`$BOT`, sinal \"Quebrar\"", spec, called, rows(spec, BOT)))
        }
    }

    // ------------------------------------------------------------------ ordem da Sentinela

    private fun order(): String = buildString {
        for (spec in fights.filter { EnemyKind.SENTINELA_LASCA in it.enemies(j5) }) {
            val arms = linkedMapOf("Cobrir → Golpe → Pesado (aprovada)" to BreakTuning.NONE, "Golpe → Pesado → Cobrir" to BreakTuning(sentinelaOpensAtStrike = true))
                .mapValues { (_, t) -> duos.keys.associateWith { rows(spec, it, t) } }
            appendLine("### ${spec.key}")
            appendLine()
            appendLine(header())
            for ((label, r) in arms) appendLine(line(spec, label, r))
            appendLine()
            appendLine("| Dupla | Vida perdida | Turnos (mediana) | Golpes (mediana) | Quebra | Sem os mortos | Máx. de carregados no mesmo turno |")
            appendLine("|---|---|---|---|---|---|---|")
            val (a, b) = arms.values.toList()
            for (duo in duos.keys) {
                fun both(g: (List<Row>) -> String) = "${g(a.getValue(duo))} → ${g(b.getValue(duo))}"
                appendLine("| `$duo` | ${both { f(DuoBreakMeasure.lossOf(it)) + "%" }} | ${both { f(turns(it)) }} | ${both { f(blows(it)) }} | ${both { f(DuoBreakMeasure.breakRate(it)) + "%" }} | " +
                    "${both { f(breakRateSurvivors(it)) + "%" }} | ${both { r -> r.maxOf { it.maxCharged }.toString() }} |")
            }
            appendLine()
        }
    }

    // ------------------------------------------------------------------ finalista

    private fun final(): String = System.getenv("DUO_BREAK_TUNE_SET").orEmpty().split('/').joinToString("\n") { final(LevelTuning.parse(it)) }

    private fun final(tuning: LevelTuning): String = buildString {
        appendLine("## Conjunto: ${tuning.label}")
        appendLine()
        val rows = fights.associateWith { spec -> duos.keys.associateWith { rows(spec, it, tuning.forLevel(spec.act)) } }
        appendLine("| Critério | Medido | Resultado |")
        appendLine("|---|---|---|")
        for (c in DuoBreakMeasure.fightCriteria(rows.flatMap { (spec, r) -> r.map { (duo, l) -> (duo to spec.key) to DuoBreakMeasure.Cell(l, l) } }.toMap()))
            appendLine("| ${c.name} | ${c.value} | **${c.verdict}** |")
        val base = DuoBreakMeasure.runJourneys(NOV, seeds, j4, start)
        val arms = listOf(NOV, COOP, BOT).associateWith { DuoBreakMeasure.runJourneys(it, seeds, j5, start, tuning) }
        val violations = (arms.values + base).flatMap { it.violations }
        val nov = arms.getValue(NOV)
        val both = base.kaelDefeat.keys.intersect(nov.kaelDefeat.keys).sorted()
        fun pct(m: Map<Long, Boolean>, keys: Collection<Long> = m.keys) = DuoBreakMeasure.share(keys.count { m.getValue(it) }, keys.size)
        val d = DuoBreakMeasure.diff(both.map { (if (nov.kaelDefeat.getValue(it)) 100.0 else 0.0) - (if (base.kaelDefeat.getValue(it)) 100.0 else 0.0) })
        appendLine("| 6. Derrota de `$NOV` em Kael, 1ª tentativa | J.4 ${f(pct(base.kaelDefeat, both))}% → ${f(pct(nov.kaelDefeat, both))}%, Δ ${DuoBreakMeasure.fmt(d, " pp")}, ${both.size} pares | **${if (d.first <= 3.0) "PASSA" else "FALHA"}** |")
        val kael = rows.getValue(fights.first { it.key == "kael" })
        val comp = listOf(COOP, BOT).flatMap { listOf("$it isolada" to defeats(kael.getValue(it)), "$it jornada" to pct(arms.getValue(it).kaelDefeat)) }
        appendLine("| 7. Derrota de competentes em Kael | ${comp.joinToString("; ") { "${it.first} ${f(it.second)}%" }} | **${if (comp.all { it.second <= 2.0 }) "PASSA" else "FALHA"}** |")
        val caravana = rows.getValue(fights.first { it.key == "caravana" })
        appendLine("| 8. Quedas da Ilsa no turno 2 da caravana | ${caravana.entries.joinToString("; ") { (duo, l) -> "$duo ${f(DuoBreakMeasure.share(l.count { it.ilsaFellTurn2 }, l.size))}%" }} | **MEDIDO (sem alvo)** |")
        appendLine()
        appendLine("Por luta:")
        for ((spec, r) in rows) {
            appendLine()
            appendLine("**${spec.key}**")
            appendLine()
            appendLine(header())
            appendLine(line(spec, tuning.forLevel(spec.act).label, r))
        }
        appendLine()
        appendLine("Violações de invariante nas jornadas: ${violations.size}${violations.firstOrNull()?.let { " ($it)" } ?: ""}.")
    }

    // ------------------------------------------------------------------ paridade

    private fun settings(ruleset: RulesetConfig?, tuning: LevelTuning?, parityDuos: List<Duo>, only: Set<CardAbilityId>?) = SidegradeParity.Settings(
        era = Era.TECNICAS_J4, seedsNov = seeds, seedsComp = seeds, seedStart = start, duos = parityDuos, pairFilter = only,
        rulesetOverride = ruleset, fightSetup = tuning?.let { it::setup }
    )

    /** As 3 técnicas reprovadas na medição r1 ou, com `DUO_BREAK_TUNE_PAIRS=all`, as 18. Vários conjuntos: separados por `/`. */
    private fun parity(): String = buildString {
        val only = if (System.getenv("DUO_BREAK_TUNE_PAIRS") == "all") null else failedInR1()
        for (tuning in System.getenv("DUO_BREAK_TUNE_SET").orEmpty().split('/').map { LevelTuning.parse(it) }) {
            val run = SidegradeParity.run(settings(j5, tuning, listOf(Duo.NOV, Duo.COMP), only))
            val v = SidegradeParity.verdicts(SidegradeParity.cells(run))
            appendLine("**Conjunto: ${tuning.label}.** Passam ${v.count { it.passesAll }} de ${v.size} medidas. Erros de execução: " +
                "${SidegradeParity.executionProblems(run).ifEmpty { listOf("nenhum") }.joinToString("; ")}.")
            appendLine()
            for (x in v) appendLine("- ${x.pair.altName}: ${if (x.passesAll) "PASSA" else "**FALHA**"}; ${x.c2Why}; ${x.c3Why}")
            appendLine()
        }
    }

    private fun failedInR1(): Set<CardAbilityId> {
        val names = setOf("Onda do Sol Nascente", "Dragão do Crepúsculo", "Transmutação de Batalha")
        return SidegradeParity.pairs(Era.TECNICAS_J4).filter { it.altName in names }.map { it.alt }.toSet().also { check(it.size == names.size) { "técnicas não encontradas: $it" } }
    }

    private fun parity3(): String = buildString {
        val only = failedInR1()
        appendLine("| Técnica | Regras | Derrota em Kael com a carta-base | Com a técnica | Δ | Turnos: base → técnica | N |")
        appendLine("|---|---|---|---|---|---|---|")
        for ((label, ruleset, tuning) in listOf(Triple("5.0-J.4", null, null), Triple("5.0-J.5", j5, null), Triple("5.0-J.5 ajustado", j5, set)).filter { it.third?.byLevel?.isEmpty() != true }) {
            val run = SidegradeParity.run(settings(ruleset, tuning, listOf(Duo.NOV), only))
            check(SidegradeParity.executionProblems(run).isEmpty())
            for (c in SidegradeParity.cells(run).filter { it.enc.role == SidegradeParity.Role.BOSS })
                appendLine("| ${c.pair.altName} | $label | ${f(c.base.defeatPct)}% [${f(c.base.defeatWilson.first)}; ${f(c.base.defeatWilson.second)}] | " +
                    "${f(c.alt.defeatPct)}% [${f(c.alt.defeatWilson.first)}; ${f(c.alt.defeatWilson.second)}] | ${c.stats.dDefeatPp.fmt(1, " pp").replace('.', ',')} | " +
                    "${f(c.base.turnsMean, 2)} → ${f(c.alt.turnsMean, 2)} | ${c.stats.n} |")
        }
    }
}
