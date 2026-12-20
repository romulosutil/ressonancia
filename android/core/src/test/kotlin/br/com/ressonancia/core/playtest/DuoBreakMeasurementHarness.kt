package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.bot.BotPolicies
import br.com.ressonancia.core.bot.BotPolicyId
import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyConsequence
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.content.withEncounters
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.DeckPolicy
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.OwnedPolicy
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.Scenario
import br.com.ressonancia.core.playtest.SidegradeParity.Duo
import br.com.ressonancia.core.playtest.SidegradeParity.Era
import br.com.ressonancia.core.rules.DuoBreakRules
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.util.Locale
import java.util.Random
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import kotlin.math.sqrt

/**
 * Quebra em Dupla (docs/quebra-em-dupla-5.0-J.5.md §9): mede o 5.0-J.5 contra o 5.0-J.4, com sementes pareadas, e escreve uma linha por
 * critério em `<raiz>/entregas/evidencias-0.8.0/quebra-em-dupla-medicao.md`. É SIMULAÇÃO com perfis heurísticos, não partida com pessoas.
 *
 * Opt-in: `DUO_BREAK_MEASURE=1`. `DUO_BREAK_SEEDS` (padrão 1000) vale para os três blocos; `DUO_BREAK_FIGHTS`, `DUO_BREAK_JOURNEYS` e
 * `DUO_BREAK_PARITY` trocam um só (0 = não medir: o critério sai como NÃO MEDIDO). A paridade guarda cada luta na memória: use também
 * `SIDEGRADE_HEAP=8g` em rodadas grandes. O teste só falha por erro de execução; um critério reprovado é resultado, não falha.
 *
 * PERFIS ([PlayerProfiles]). No 5.0-J.4 todos jogam como sempre jogaram.
 * - `coop`: cooperativo. Com golpe carregado anunciado e os dois heróis de pé, envia o sinal "Quebrar" e bate no inimigo carregado até
 *   cumprir a sua metade da Quebra (arredondada para cima). Só a defesa que evita uma queda passa à frente. Não lê o plano do parceiro.
 * - `ego`: egoísta. Ignora o golpe carregado: maior dano próprio, nunca envia Ponte, não sinaliza.
 * - `nov`: novato. Maior dano impresso, no inimigo da esquerda; não sinaliza. No 5.0-J.5 o da esquerda é o Lobo Alfa.
 * - `bot`: o bot do solo no ruleset da luta ([BotPolicies.soloDefaultFor]): bridge-8 no 5.0-J.4, bridge-9 no 5.0-J.5.
 * - `x(R)+y(I)`: Rhen é x, Ilsa é y. Com um bot só, o humano planeja antes e o bot vê os sinais dele; nas outras, quem tem a Iniciativa.
 * - `coop` com `bot` é acréscimo fora dos critérios: nas duplas pedidas ninguém envia "Quebrar" a um bot.
 *
 * BLOCO DE LUTAS: as 6 lutas da §4 no nível do seu ato, Vida cheia, decks-base, sem bênçãos, Carga de abertura só em Kael (como na
 * jornada; o `J4MeasurementHarness` abria a elite com 1). A semente i dá o mesmo embaralhamento e o mesmo ruído nos dois rulesets.
 *
 * BLOCO DE JORNADAS: jornadas completas de Solvarra, sem Provas, com a coleção, os decks e o rótulo de sementes do braço-base da paridade
 * das técnicas (a origem dos 28,5%). Conta só a 1ª tentativa em Kael, com a Vida e as bênçãos com que a dupla chegou.
 *
 * MÉTRICAS
 * - Vida perdida: soma da Vida perdida pelos dois na luta ÷ soma das Vidas máximas (cura não desconta).
 * - Golpe carregado: turno que começa com um inimigo carregado vivo ([DuoBreakRules.chargedEnemy]).
 * - Taxa de quebra: golpes quebrados (evento EnemyBlowBroken) ÷ todos os golpes carregados da luta. Inimigo morto antes da quebra, ou dupla
 *   com um herói Caído, conta como não quebrado.
 * - Alfa morto cedo: lutas em que os heróis derrubam o Alfa antes de o 1º Chamado se resolver ÷ lutas com Alfa. Resolver é chegar à vez dos
 *   inimigos ou ser quebrado.
 * - Duração: mediana simples dos turnos. O alvo é julgado nas duplas competentes; as outras aparecem na tabela.
 * - Competentes: `coop+coop` e `bot+bot`.
 * - Derrota em Kael dos competentes: a pior entre a luta isolada e a jornada.
 * - Paridade D1-A: [SidegradeParity.verdicts] das 18 técnicas (nov+nov e bot+bot), com o 5.0-J.5 no lugar do 5.0-J.4.
 */
class DuoBreakMeasurementHarness {
    @Test
    fun measureDuoBreak() {
        assumeTrue("medição da Quebra em Dupla é opt-in: defina ${DuoBreakMeasure.ENV}=1", System.getenv(DuoBreakMeasure.ENV) == "1")
        DuoBreakMeasure.runAll()
    }
}

/** `internal` só para o [DuoBreakTuningHarness] medir com as mesmas lutas, duplas e métricas. */
internal object DuoBreakMeasure {
    const val ENV = "DUO_BREAK_MEASURE"
    private const val FULL_SAMPLE = 1000
    private const val OUT = "entregas/evidencias-0.8.0/quebra-em-dupla-medicao.md"

    val j4 = RulesetCatalogue.rulesetJ4
    val j5 = RulesetCatalogue.rulesetJ5
    private val threads = Runtime.getRuntime().availableProcessors()

    private fun seedsOf(name: String): Int = (System.getenv(name) ?: System.getenv("DUO_BREAK_SEEDS"))?.toIntOrNull() ?: FULL_SAMPLE

    // ------------------------------------------------------------------ lutas

    class FightSpec(val key: String, val act: Int, val turns: IntRange, val minBlows: Int) {
        val hasAlpha: Boolean get() = EnemyKind.LOBO_ALFA in enemies(j5)
        fun enemies(config: RulesetConfig): List<EnemyKind> {
            val act = JourneyCatalogue.world1.acts[act - 1].let { a -> config.duoBreak?.let { a.withEncounters(it.encounters) } ?: a }
            return act.options.flatMap { it.consequences }.filterIsInstance<JourneyConsequence.Combat>().first { it.combatKey == key }.enemies
        }
    }

    val fights = listOf(
        FightSpec("vila", 1, 3..5, 1), FightSpec("rastros", 1, 3..5, 1), FightSpec("caravana", 2, 3..5, 2),
        FightSpec("ravinas", 4, 3..5, 1), FightSpec("sentinela", 4, 4..6, 1), FightSpec("kael", 5, 6..8, 2)
    )

    const val COOP = "coop+coop"
    const val EGO = "ego+ego"
    const val NOV = "nov+nov"
    const val BOT = "bot+bot"
    val duos:Map<String, Pair<Profile, Profile>> = linkedMapOf(
        COOP to (Profile.COOP to Profile.COOP), EGO to (Profile.EGO to Profile.EGO), NOV to (Profile.NOVATO to Profile.NOVATO),
        BOT to (Profile.BOT_UTILITY to Profile.BOT_UTILITY),
        "nov(R)+bot(I)" to (Profile.NOVATO to Profile.BOT_UTILITY), "bot(R)+nov(I)" to (Profile.BOT_UTILITY to Profile.NOVATO)
    )
    private val extraDuos: Map<String, Pair<Profile, Profile>> = linkedMapOf(
        "coop(R)+bot(I)" to (Profile.COOP to Profile.BOT_UTILITY), "bot(R)+coop(I)" to (Profile.BOT_UTILITY to Profile.COOP)
    )
    private val competent = listOf(COOP, BOT)

    data class Row(
        val turns: Int, val defeat: Boolean, val hpLossPct: Double, val blows: Int, val broken: Int, val chargedKilled: Int,
        val alphaEarly: Boolean, val ilsaFellTurn2: Boolean, /** O maior número de golpes carregados anunciados num mesmo turno. */ val maxCharged: Int
    )

    /** O estado inicial e o config da luta inteira: o derivado do nível com os números de [tuning] (nenhum, na medição oficial). */
    fun start(spec: FightSpec, seed: Long, config: RulesetConfig, tuning: BreakTuning = BreakTuning.NONE): Pair<CombatState, RulesetConfig> {
        val rhenMax = 80 + (spec.act - 1) * JourneyBalance.RHEN_HP_PER_LEVEL
        val ilsaMax = 60 + (spec.act - 1) * JourneyBalance.ILSA_HP_PER_LEVEL
        val mods = JourneyBalance.modifiersFor(spec.act, emptyList(), rhenMax, ilsaMax, eraId = EraCatalogue.PRESENTE)
        val derived = tuning.apply(JourneyBalance.deriveConfig(config, mods))
        val state = GameEngine.setupCombat("qd_${spec.key}_$seed", "a1", seed, spec.enemies(config),
            bossOpeningCharge = if (spec.key == "kael") JourneyBalance.KAEL_BASE_OPENING_CHARGE else 0,
            config = derived, deck = DeckSelection.defaultFor(config)).copy(modifiers = mods)
        return (if (tuning.sentinelaOpensAtStrike) tuning.reopen(state, derived) else state) to derived
    }

    /** True quando os heróis derrubam o Alfa neste turno, antes da vez dos inimigos e dos golpes adiados. */
    private fun alphaKilledByHeroes(alphaId: String, events: List<CombatDomainEvent>): Boolean {
        val dead = events.indexOfFirst { it is CombatDomainEvent.EnemyDefeated && it.enemyId == alphaId }
        val afterHeroes = events.indexOfFirst {
            it is CombatDomainEvent.DamageDealtToHero || it is CombatDomainEvent.GuardGainedByEnemy || it is CombatDomainEvent.DelayedStrikeDetonated ||
                (it is CombatDomainEvent.DamageDealtToEnemy && it.isReaction)
        }
        return dead >= 0 && (afterHeroes < 0 || dead < afterHeroes)
    }

    /** [tuning] e [planner] são só do [DuoBreakTuningHarness]; [prepare] mexe no estado inicial (testes). */
    fun play(
        spec: FightSpec, pair: Pair<Profile, Profile>, seed: Long, config: RulesetConfig, states: MutableList<CombatState>? = null,
        tuning: BreakTuning = BreakTuning.NONE,
        planner: ((CombatState, RulesetConfig, Random) -> Pair<HeroTurnPlan, HeroTurnPlan>)? = null,
        prepare: (CombatState) -> CombatState = { it }
    ): Row {
        val (initial, fightConfig) = start(spec, seed, config, tuning)
        val first = prepare(initial)
        var blows = 0; var broken = 0; var chargedKilled = 0; var maxCharged = 0
        var alphaEarly = false; var callSettled = false; var ilsaFell = false
        val f = CoopPlaytestHarness.fight(first, pair, fightConfig, Random(seed), planner = planner, onTurn = { before, events ->
            maxCharged = maxOf(maxCharged, before.enemies.count { it.isAlive && it.instanceId in before.duoBreak.breakThresholds })
            states?.add(before.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA)))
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
        })
        return Row(f.turns, f.state.phase != CombatPhase.VICTORY, 100.0 * f.m.hpLoss.sum() / (first.rhen.maxHp + first.ilsa.maxHp),
            blows, broken, chargedKilled, alphaEarly, ilsaFell, maxCharged)
    }

    /** Cada item de [items] calculado em paralelo; a ordem do resultado é a de [items], qualquer que seja o número de threads. */
    fun <T, R> parallel(items: List<T>, f: (T) -> R): List<R> {
        val pool = Executors.newFixedThreadPool(threads)
        try {
            return items.chunked(10).map { c -> pool.submit(Callable { c.map(f) }) }.flatMap { it.get() }
        } finally {
            pool.shutdown()
        }
    }

    class Cell(val base: List<Row>, val new: List<Row>)

    private fun runFights(n: Int): Map<Pair<String, String>, Cell> = (duos + extraDuos).flatMap { (duo, pair) ->
        fights.map { spec ->
            val rows = parallel((1L..n).toList()) { seed -> play(spec, pair, seed, j4) to play(spec, pair, seed, j5) }
            (duo to spec.key) to Cell(rows.map { it.first }, rows.map { it.second })
        }
    }.toMap()

    // ------------------------------------------------------------------ jornadas

    /** Desfecho da 1ª tentativa em Kael por semente (só jornadas que chegaram lá). */
    class JourneyArm(val kaelDefeat: Map<Long, Boolean>, val violations: List<String>)

    fun runJourneys(duo: String, n: Int, config: RulesetConfig, seedStart: Long = 1L, tuning: LevelTuning? = null): JourneyArm {
        val owned = SidegradeParity.ownedFor(SidegradeParity.collectionPairs(Era.TECNICAS_J4), config)
        val scenario = Scenario(duos.getValue(duo), GameMode.LOCAL_DUO, DeckPolicy.DEFAULT, OwnedPolicy.BASE,
            deckOverride = DeckSelection.defaultFor(config), ownedOverride = owned, seedLabel = "etapa9/${Era.TECNICAS_J4.code}/$duo")
        val results = parallel((seedStart until seedStart + n).toList()) { seed ->
            val r = JourneyPlaytestHarness.runJourney(seed, scenario, definition = JourneyCatalogue.world1, config = config, fightSetup = tuning?.let { it::setup })
            Triple(seed, r.combats.firstOrNull { it.combatKey == "kael" && it.attempt == 1 }?.let { it.outcome != "V" }, r.violations)
        }
        return JourneyArm(results.mapNotNull { (s, d, _) -> d?.let { s to it } }.toMap(), results.flatMap { it.third })
    }

    // ------------------------------------------------------------------ tempo por plano

    private class PlanTime(val label: String, val states: Int, val median8: Double, val p95of8: Double, val median9: Double, val p95of9: Double)

    /** Tempo de um plano (µs) com a bridge-8 e a bridge-9 nos mesmos estados do 5.0-J.5, numa thread só: o menor de 5 medidas por estado. */
    private fun planTimes(): List<PlanTime> {
        val states = mutableListOf<CombatState>()
        for (spec in fights) for (seed in 1L..4L) play(spec, duos.getValue(BOT), seed, j5, states)
        val charged = states.filter { DuoBreakRules.chargedEnemy(it) != null && !it.rhen.isFallen && !it.ilsa.isFallen }
        fun micros(id: BotPolicyId, s: CombatState): Double {
            val config = RulesetCatalogue.configFor(s)
            return (0 until 5).minOf { val t = System.nanoTime(); BotPolicies.plan(id, s, HeroId.ILSA, config = config); System.nanoTime() - t } / 1000.0
        }
        fun time(label: String, list: List<CombatState>, ping: PingType?): PlanTime {
            val input = list.filter { !it.ilsa.isFallen }.map { s ->
                if (ping == null) s else s.updatePlan(HeroId.RHEN) { HeroTurnPlan(HeroId.RHEN, pings = listOf(ping), isConfirmed = true) }
            }
            repeat(2) { for (s in input) for (id in listOf(BotPolicyId.UTILITY_8, BotPolicyId.UTILITY_9)) micros(id, s) }
            val t8 = input.map { micros(BotPolicyId.UTILITY_8, it) }.sorted()
            val t9 = input.map { micros(BotPolicyId.UTILITY_9, it) }.sorted()
            fun p95(x: List<Double>) = x[(0.95 * (x.size - 1)).toInt()]
            return PlanTime(label, input.size, t8[t8.size / 2], p95(t8), t9[t9.size / 2], p95(t9))
        }
        return listOf(
            time("todos os turnos, sem sinal", states, null),
            time("turnos com golpe carregado, sinal Atacar", charged, PingType.ATTACK),
            time("turnos com golpe carregado, sinal Quebrar", charged, PingType.BREAK)
        )
    }

    // ------------------------------------------------------------------ números

    fun f(x: Double, d: Int = 1): String = if (x.isNaN()) "—" else "%.${d}f".format(Locale.ROOT, x).replace('.', ',')
    fun share(k: Int, n: Int): Double = if (n == 0) Double.NaN else 100.0 * k / n
    fun median(xs: List<Int>): Double = xs.sorted().let { if (it.isEmpty()) Double.NaN else (it[(it.size - 1) / 2] + it[it.size / 2]) / 2.0 }

    /** Média e IC95 (normal) das diferenças pareadas. */
    fun diff(d: List<Double>): Triple<Double, Double, Double> {
        val mean = d.average()
        val se = if (d.size < 2) Double.NaN else sqrt(d.sumOf { (it - mean) * (it - mean) } / (d.size - 1) / d.size)
        return Triple(mean, mean - 1.96 * se, mean + 1.96 * se)
    }

    fun fmt(d: Triple<Double, Double, Double>, unit: String) = "${f(d.first)}$unit [${f(d.second)}; ${f(d.third)}]"

    class Criterion(val name: String, val target: String, val value: String, val verdict: String)

    private fun verdict(ok: Boolean) = if (ok) "PASSA" else "FALHA"
    private fun notMeasured(name: String, target: String) = Criterion(name, target, "—", "NÃO MEDIDO")

    fun breakRate(rows: List<Row>): Double = share(rows.sumOf { it.broken }, rows.sumOf { it.blows })
    fun lossOf(rows: List<Row>): Double = rows.map { it.hpLossPct }.average()

    fun fightCriteria(cells: Map<Pair<String, String>, Cell>): List<Criterion> {
        fun new(duo: String, key: String) = cells.getValue(duo to key).new
        fun perFight(specs: List<FightSpec> = fights, text: (FightSpec) -> String) = specs.joinToString("; ") { "${it.key} ${text(it)}" }
        val out = mutableListOf<Criterion>()

        val pressure = listOf("caravana", "kael")
        out += Criterion("1. Vida perdida na caravana e em Kael", "`coop+coop` menor que `ego+ego`",
            pressure.joinToString("; ") { k ->
                val c = new(COOP, k); val e = new(EGO, k)
                "$k coop ${f(lossOf(c))}% × ego ${f(lossOf(e))}%, Δ ${fmt(diff(c.indices.map { c[it].hpLossPct - e[it].hpLossPct }), " pp")}"
            }, verdict(pressure.all { lossOf(new(COOP, it)) < lossOf(new(EGO, it)) }))

        out += Criterion("2. A quebra é uma escolha, em cada luta", "`coop+coop` de 50% a 90% dos golpes carregados; `ego+ego` menos de 50%",
            perFight { "coop ${f(breakRate(new(COOP, it.key)))}% / ego ${f(breakRate(new(EGO, it.key)))}%" },
            verdict(fights.all { breakRate(new(COOP, it.key)) in 50.0..90.0 && breakRate(new(EGO, it.key)) < 50.0 }))

        fun blows(duo: String, s: FightSpec) = median(new(duo, s.key).map { it.blows })
        out += Criterion("3. O momento acontece", "mediana de ao menos 1 golpe carregado por luta; 2 na caravana e em Kael, em toda dupla",
            perFight { s -> duos.keys.minOf { blows(it, s) }.let { min -> "${f(min)} (${duos.keys.filter { blows(it, s) == min }.let { l -> if (l.size == duos.size) "todas" else l.joinToString() }})" } },
            verdict(fights.all { s -> duos.keys.all { blows(it, s) >= s.minBlows } }))

        fun early(duo: String, s: FightSpec) = new(duo, s.key).let { r -> share(r.count { it.alphaEarly }, r.size) }
        val withAlpha = fights.filter { it.hasAlpha }
        out += Criterion("4. O Alfa não morre cedo", "derrubado antes de resolver o 1º Chamado em até 25% das lutas, em toda dupla",
            perFight(withAlpha) { s -> duos.keys.maxBy { early(it, s) }.let { "pior ${f(early(it, s))}% ($it)" } },
            verdict(withAlpha.all { s -> duos.keys.all { early(it, s) <= 25.0 } }))

        fun turns(duo: String, s: FightSpec) = median(new(duo, s.key).map { it.turns })
        out += Criterion("5. Duração (mediana de turnos)", "comuns 3–5, elite 4–6, Kael 6–8, nas duplas competentes",
            perFight { s -> "coop ${f(turns(COOP, s))} / bot ${f(turns(BOT, s))}" },
            verdict(fights.all { s -> competent.all { turns(it, s) in s.turns.first.toDouble()..s.turns.last.toDouble() } }))
        return out
    }

    private fun ilsaCriterion(cells: Map<Pair<String, String>, Cell>) = Criterion("8. Quedas da Ilsa no turno 2 da caravana", "medidas e relatadas",
        duos.keys.joinToString("; ") { d -> cells.getValue(d to "caravana").let { c -> "$d ${f(share(c.new.count { it.ilsaFellTurn2 }, c.new.size))}% (J.4 ${f(share(c.base.count { it.ilsaFellTurn2 }, c.base.size))}%)" } },
        "MEDIDO (sem alvo)")

    // ------------------------------------------------------------------ relatório

    private class Block(val name: String, val seeds: Int, val seconds: Double)

    fun runAll() {
        val nFights = seedsOf("DUO_BREAK_FIGHTS"); val nJourneys = seedsOf("DUO_BREAK_JOURNEYS"); val nParity = seedsOf("DUO_BREAK_PARITY")
        val blocks = mutableListOf<Block>()
        fun <T> timed(name: String, seeds: Int, f: () -> T): T? {
            if (seeds <= 0) return null
            val t = System.nanoTime()
            return f().also { blocks += Block(name, seeds, (System.nanoTime() - t) / 1e9) }
        }
        val cells = timed("Lutas (8 duplas × 6 lutas × 2 rulesets)", nFights) { runFights(nFights) }
        val journeyDuos = listOf(NOV, COOP, BOT)
        val journeys = timed("Jornadas (3 duplas × 2 rulesets)", nJourneys) {
            journeyDuos.associateWith { runJourneys(it, nJourneys, j4) to runJourneys(it, nJourneys, j5) }
        }
        val parity = timed("Paridade (18 técnicas × 2 braços × 2 duplas)", nParity) {
            SidegradeParity.run(SidegradeParity.Settings(era = Era.TECNICAS_J4, seedsNov = nParity, seedsComp = nParity,
                duos = listOf(Duo.NOV, Duo.COMP), rulesetOverride = j5))
        }
        val times = planTimes()

        val criteria = mutableListOf<Criterion>()
        criteria += cells?.let { fightCriteria(it) } ?: listOf("1. Vida perdida na caravana e em Kael", "2. A quebra é uma escolha, em cada luta",
            "3. O momento acontece", "4. O Alfa não morre cedo", "5. Duração (mediana de turnos)").map { notMeasured(it, "ver §9") }

        val novName = "6. Derrota de `nov+nov` em Kael, 1ª tentativa"; val novTarget = "no máximo 3 pontos acima da base J.4 refeita"
        criteria += journeys?.getValue(NOV)?.let { (base, new) ->
            val seeds = base.kaelDefeat.keys.intersect(new.kaelDefeat.keys).sorted()
            fun k(b: Boolean) = if (b) 100.0 else 0.0
            val d = diff(seeds.map { k(new.kaelDefeat.getValue(it)) - k(base.kaelDefeat.getValue(it)) })
            Criterion(novName, novTarget, "J.4 ${f(share(seeds.count { base.kaelDefeat.getValue(it) }, seeds.size))}% → J.5 " +
                "${f(share(seeds.count { new.kaelDefeat.getValue(it) }, seeds.size))}%, Δ ${fmt(d, " pp")}, ${seeds.size} pares", verdict(d.first <= 3.0))
        } ?: notMeasured(novName, novTarget)

        val compName = "7. Derrota de competentes em Kael"; val compTarget = "até 2%"
        if (cells == null && journeys == null) criteria += notMeasured(compName, compTarget) else {
            val values = competent.flatMap { d ->
                listOfNotNull(
                    cells?.getValue(d to "kael")?.new?.let { r -> "$d na luta isolada" to share(r.count { it.defeat }, r.size) },
                    journeys?.getValue(d)?.second?.kaelDefeat?.let { m -> "$d na jornada" to share(m.count { it.value }, m.size) }
                )
            }
            criteria += Criterion(compName, compTarget, values.joinToString("; ") { "${it.first} ${f(it.second)}%" }, verdict(values.all { it.second <= 2.0 }))
        }
        criteria += cells?.let { ilsaCriterion(it) } ?: notMeasured("8. Quedas da Ilsa no turno 2 da caravana", "medidas e relatadas")

        val verdicts = parity?.let { SidegradeParity.verdicts(SidegradeParity.cells(it)) }
        val parName = "9. Técnicas à venda em paridade D1-A no 5.0-J.5"; val parTarget = "18 de 18"
        criteria += verdicts?.let { v -> Criterion(parName, parTarget, "${v.count { it.passesAll }} de ${v.size} passam", verdict(v.size == 18 && v.all { it.passesAll })) }
            ?: notMeasured(parName, parTarget)

        val problems = mutableListOf<String>()
        journeys?.forEach { (d, arms) -> (arms.first.violations + arms.second.violations).takeIf { it.isNotEmpty() }?.let { problems += "jornadas $d: ${it.size} violações (${it.first()})" } }
        parity?.let { problems += SidegradeParity.executionProblems(it) }

        val text = render(criteria, cells, parity, verdicts, times, blocks, problems)
        File(SidegradeParity.projectRoot(), OUT).apply { parentFile.mkdirs() }.writeText(text)
        println(text)
        check(problems.isEmpty()) { "medição com erro de execução (relatório gravado):\n" + problems.joinToString("\n") }
    }

    private fun render(
        criteria: List<Criterion>, cells: Map<Pair<String, String>, Cell>?, parity: SidegradeParity.Run?, verdicts: List<SidegradeParity.Verdict>?,
        times: List<PlanTime>, blocks: List<Block>, problems: List<String>
    ): String = buildString {
        appendLine("# Quebra em Dupla — medição do `5.0-J.5` contra o `5.0-J.4`")
        appendLine()
        appendLine("Gerado por `DuoBreakMeasurementHarness` (`${ENV}=1`). É **simulação** com perfis heurísticos, não partida com pessoas. Contrato: `docs/quebra-em-dupla-5.0-J.5.md` §9. As definições de perfis e métricas estão no topo do arquivo do harness.")
        appendLine()
        val small = blocks.filter { it.seeds < FULL_SAMPLE }
        if (small.isNotEmpty()) {
            appendLine("> **Amostra pequena** (${small.joinToString("; ") { "${it.name.substringBefore(" (")}: ${it.seeds} sementes" }}). Serve para provar que a medição funciona. Nenhum PASSA ou FALHA abaixo é conclusivo.")
            appendLine()
        }
        appendLine("## Critérios")
        appendLine()
        appendLine("| Critério | Alvo | Medido | Resultado |")
        appendLine("|---|---|---|---|")
        for (c in criteria) appendLine("| ${c.name} | ${c.target} | ${c.value} | **${c.verdict}** |")
        appendLine()
        if (cells != null) {
            appendLine("## Lutas, por dupla (J.4 → J.5)")
            appendLine()
            appendLine("As duplas de `coop` com `bot` não entram nos critérios: mostram o bot recebendo o sinal \"Quebrar\".")
            for (spec in fights) {
                appendLine()
                appendLine("### ${spec.key}: ${spec.enemies(j5).joinToString(" + ") { it.displayName }}")
                appendLine()
                appendLine("| Dupla | Turnos (mediana) | Vida perdida | Derrota | Golpes carregados (mediana) | Quebrados | Carregado morto sem quebra | Alfa morto cedo |")
                appendLine("|---|---|---|---|---|---|---|---|")
                for (duo in duos.keys + extraDuos.keys) {
                    val c = cells.getValue(duo to spec.key); val n = c.new.size
                    appendLine("| `$duo` | ${f(median(c.base.map { it.turns }))} → ${f(median(c.new.map { it.turns }))} | ${f(lossOf(c.base))}% → ${f(lossOf(c.new))}% | " +
                        "${f(share(c.base.count { it.defeat }, n))}% → ${f(share(c.new.count { it.defeat }, n))}% | ${f(median(c.new.map { it.blows }))} | " +
                        "${f(breakRate(c.new))}% (${c.new.sumOf { it.broken }}/${c.new.sumOf { it.blows }}) | " +
                        "${f(share(c.new.sumOf { it.chargedKilled }, c.new.sumOf { it.blows }))}% | " +
                        "${if (spec.hasAlpha) f(share(c.new.count { it.alphaEarly }, n)) + "%" else "—"} |")
                }
            }
            appendLine()
        }
        if (parity != null && verdicts != null) {
            appendLine("## Paridade D1-A das técnicas no `5.0-J.5`")
            appendLine()
            appendLine("| Técnica × carta-base | (1) Sem dominância | (2) Tolerância | (3) Chefe com novatos | D1-A | Detalhe |")
            appendLine("|---|---|---|---|---|---|")
            for (v in verdicts) appendLine("| ${v.pair.altName} × ${v.pair.baseName} | ${verdict(v.c1)} | ${verdict(v.c2)} | ${v.c3Text} | **${verdict(v.passesAll)}** | ${v.c2Why} |")
            appendLine()
        }
        appendLine("## Tempo por plano do bot (5.0-J.5, nesta máquina, uma thread)")
        appendLine()
        appendLine("| Estados | N | bridge-8 mediana / p95 (µs) | bridge-9 mediana / p95 (µs) | Razão das medianas |")
        appendLine("|---|---|---|---|---|")
        for (t in times) appendLine("| ${t.label} | ${t.states} | ${f(t.median8, 0)} / ${f(t.p95of8, 0)} | ${f(t.median9, 0)} / ${f(t.p95of9, 0)} | ${f(t.median9 / t.median8, 2)} |")
        appendLine()
        appendLine("## Tempo da medição ($threads threads)")
        appendLine()
        appendLine("| Bloco | Sementes | Tempo (s) | Estimativa para $FULL_SAMPLE sementes (min) |")
        appendLine("|---|---|---|---|")
        fun full(b: Block) = b.seconds * FULL_SAMPLE / b.seeds / 60
        for (b in blocks) appendLine("| ${b.name} | ${b.seeds} | ${f(b.seconds)} | ${f(full(b))} |")
        appendLine("| Total | — | ${f(blocks.sumOf { it.seconds })} | ${f(blocks.sumOf { full(it) })} |")
        appendLine()
        appendLine("Erros de execução: ${if (problems.isEmpty()) "nenhum" else problems.joinToString("; ")}.")
    }
}
