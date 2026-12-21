package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.bot.BotPolicies
import br.com.ressonancia.core.bot.BotPolicyId
import br.com.ressonancia.core.bot.utility.UtilityBotPlanner
import br.com.ressonancia.core.bot.utility.UtilityCoordination
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.util.Random

/**
 * Rodada 3, trilha B1 (Lote 2, MOB-2): o bot do solo anuncia antes (`bridge-10-anuncia`) × o solo de hoje (o humano planeja primeiro sem
 * sinal, o bot depois com `bridge-8`/`bridge-9`). É SIMULAÇÃO com perfis heurísticos (`nov`, `coop`) no assento humano, não partida com
 * pessoas. As lutas, a Vida perdida e o pareamento por semente são os do [DuoBreakMeasure] (6 lutas da J.5 §4, Vida cheia, decks-base).
 *
 * Braço COM anúncio, em cada turno: (1) o bot publica [BotPolicies.announce] no plano dele (não confirmado); (2) o humano planeja vendo esses
 * sinais; (3) o bot planeja com [BotPolicyId.UTILITY_10], vendo os sinais e o pedido públicos do humano. Braço SEM: o solo de hoje.
 *
 * Cumprimento: um turno com anúncio "cumpre no plano" quando o plano final do bot mantém todos os sinais anunciados
 * ([UtilityBotPlanner.PlanSummary.announcementMissing] = 0); "cumpre na resolução" quando, para cada sinal, ao menos uma ação do plano que o
 * mantém foi executada (evento ActionExecuted do bot naquele slot). Régua do Lote 2: [DecisionProbe] no assento humano (§ "régua").
 *
 * Opt-in: `MOB2_MEASURE=1`, `MOB2_SEEDS` (padrão 300) e `MOB2_PROBE_SEEDS` (padrão 200). Relatório em
 * `android/core/build/reports/mob2/bridge-10-medicao.md` (pasta de build, ignorada pelo git). O teste curto sempre roda.
 */
class AnnounceFirstHarnessTest {
    /** Sementes fixas, `nov`+bot no J.4, nas duas lutas de pressão: o bot cumpre o que anunciou em ≥ 80% dos turnos (critério da MOB-2). */
    @Test
    fun botKeepsWhatItAnnouncedOnFixedSeeds() {
        var announced = 0
        var kept = 0
        var resolved = 0
        for (key in listOf("caravana", "kael")) for (human in HeroId.entries) for (seed in 1L..4L) {
            val row = AnnounceFirst.playSolo(DuoBreakMeasure.fights.first { it.key == key }, human, Profile.NOVATO, seed, DuoBreakMeasure.j4, announce = true)
            announced += row.announcedTurns; kept += row.keptPlan; resolved += row.keptResolved
        }
        println("MOB-2 sementes fixas: anúncio em $announced turnos; cumprido no plano $kept; na resolução $resolved")
        assertTrue("há turnos com anúncio", announced > 40)
        assertTrue("cumprimento no plano ≥ 80% ($kept de $announced)", kept * 100 >= announced * 80)
    }

    @Test
    fun optInMeasure() {
        assumeTrue("medição da MOB-2 é opt-in: defina ${AnnounceFirst.ENV}=1", System.getenv(AnnounceFirst.ENV) == "1")
        AnnounceFirst.runBattery()
    }
}

internal object AnnounceFirst {
    const val ENV = "MOB2_MEASURE"

    data class Row(
        val turns: Int, val defeat: Boolean, val hpLossPct: Double,
        val botTurns: Int, val announcedTurns: Int, val keptPlan: Int, val keptResolved: Int,
        val announcedPings: Map<PingType, Int>, val keptPings: Map<PingType, Int>
    )

    /** O que o bot anunciou e planejou no turno em curso (para conferir a resolução no `onTurn`). */
    private class Pending(val announcement: List<PingType>, val plan: HeroTurnPlan, val missing: Int)

    /**
     * Uma luta solo: [humanHero] com [humanProfile] planeja primeiro; o bot é o parceiro. [announce] liga a `bridge-10`. [states] recebe o
     * estado no início de cada turno, sem planos (para a sonda).
     */
    fun playSolo(
        spec: DuoBreakMeasure.FightSpec, humanHero: HeroId, humanProfile: Profile, seed: Long, config: RulesetConfig, announce: Boolean,
        states: MutableList<CombatState>? = null
    ): Row {
        val (first, fightConfig) = DuoBreakMeasure.start(spec, seed, config)
        val bot = humanHero.partner()
        var pending: Pending? = null
        var botTurns = 0; var announcedTurns = 0; var keptPlan = 0; var keptResolved = 0
        val announcedPings = sortedMapOf<PingType, Int>(); val keptPings = sortedMapOf<PingType, Int>()
        val planner = { state: CombatState, cfg: RulesetConfig, rnd: Random ->
            var s = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
            val ann = if (announce) BotPolicies.announce(BotPolicyId.UTILITY_10, s, bot, cfg) else emptyList()
            s = s.updatePlan(bot) { HeroTurnPlan(bot, pings = ann) }
            val hp = PlayerProfiles.plan(humanProfile, s, humanHero, cfg, rnd)
            s = s.updatePlan(humanHero) { HeroTurnPlan(humanHero, pings = hp.pings, promotionRequest = hp.promotionRequest, isConfirmed = true) }
            val bp = if (announce) {
                val r = UtilityBotPlanner.planDetailed(s, bot, config = cfg, variant = UtilityBotPlanner.Variant.BRIDGE_10)
                pending = Pending(ann, r.plan, r.chosen?.announcementMissing ?: 0)
                r.plan
            } else {
                pending = null
                if (s.hero(bot).isFallen) HeroTurnPlan(bot, isConfirmed = true) else BotPolicies.plan(BotPolicies.soloDefaultFor(cfg), s, bot, config = cfg)
            }
            if (humanHero == HeroId.RHEN) hp to bp else bp to hp
        }
        val f = CoopPlaytestHarness.fight(first, Profile.NOVATO to Profile.NOVATO, fightConfig, Random(seed), planner = planner, onTurn = { before, events ->
            states?.add(before.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA)))
            if (!before.hero(bot).isFallen) botTurns++
            val p = pending
            if (p != null && p.announcement.isNotEmpty()) {
                announcedTurns++
                for (ping in p.announcement) announcedPings.merge(ping, 1, Int::plus)
                if (p.missing == 0) keptPlan++
                // Cada sinal: as ações do plano que o mantêm (lidas como o bot as lê) e se alguma delas foi executada.
                val executed = events.filterIsInstance<CombatDomainEvent.ActionExecuted>().filter { it.heroId == bot }.map { it.slotLabel }.toSet()
                // A pilha de cada ação como o bot a viu ao planejar: o plano próprio simulado em ordem (movimento livre e fusões incluídos).
                var sim = before.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
                p.plan.freeMove?.takeIf { it.verb == ActionVerb.FREE_MOVE }?.let { sim = GameEngine.simulateOwnActionForBot(sim, bot, "M", it, fightConfig) }
                val stacks = p.plan.paidActions.mapIndexed { i, a ->
                    val stack = a.originPhysicalCardId?.let { sim.hero(bot).findStackByPhysicalId(it) }
                    if (a.verb != ActionVerb.PASS) sim = GameEngine.simulateOwnActionForBot(sim, bot, (i + 1).toString(), a, fightConfig)
                    stack
                }
                var all = true
                for (ping in p.announcement) {
                    val ok = p.plan.paidActions.withIndex().any { (i, a) ->
                        ping in UtilityCoordination.keptSignals(listOf(a), listOf(stacks[i]), fightConfig) && (i + 1).toString() in executed
                    }
                    if (ok) keptPings.merge(ping, 1, Int::plus) else all = false
                }
                if (all) keptResolved++
            }
        })
        return Row(f.turns, f.state.phase != CombatPhase.VICTORY, 100.0 * f.m.hpLoss.sum() / (first.rhen.maxHp + first.ilsa.maxHp),
            botTurns, announcedTurns, keptPlan, keptResolved, announcedPings, keptPings)
    }

    // ------------------------------------------------------------------ bateria

    private val humans = listOf(Profile.NOVATO, Profile.COOP)

    /** Rótulo da dupla, como no [DuoBreakMeasure]: `nov(R)+bot(I)`. */
    private fun duoLabel(human: HeroId, profile: Profile) =
        if (human == HeroId.RHEN) "${profile.code}(R)+bot(I)" else "bot(R)+${profile.code}(I)"

    class Cell(val without: List<Row>, val with: List<Row>)

    fun runBattery() {
        val n = System.getenv("MOB2_SEEDS")?.toIntOrNull() ?: 300
        val nProbe = System.getenv("MOB2_PROBE_SEEDS")?.toIntOrNull() ?: 200
        val t0 = System.nanoTime()
        val cells = linkedMapOf<Triple<String, String, String>, Cell>()
        for (cfg in listOf(DuoBreakMeasure.j4, DuoBreakMeasure.j5)) for (profile in humans) for (human in HeroId.entries) for (spec in DuoBreakMeasure.fights) {
            val rows = DuoBreakMeasure.parallel((1L..n).toList()) { seed ->
                playSolo(spec, human, profile, seed, cfg, announce = false) to playSolo(spec, human, profile, seed, cfg, announce = true)
            }
            cells[Triple(DecisionProbe.rulesetLabel(cfg), duoLabel(human, profile), spec.key)] = Cell(rows.map { it.first }, rows.map { it.second })
        }
        val tFights = (System.nanoTime() - t0) / 1e9
        val t1 = System.nanoTime()
        val probe = runProbe(nProbe)
        val tProbe = (System.nanoTime() - t1) / 1e9
        val text = render(n, nProbe, cells, probe, tFights, tProbe)
        File(SidegradeParity.projectRoot(), "android/core/build/reports/mob2/bridge-10-medicao.md").apply { parentFile.mkdirs() }.writeText(text)
        println(text)
    }

    // ------------------------------------------------------------------ régua (DecisionProbe no assento humano)

    /**
     * Três braços por semente, com o assento humano jogado pelo planejador de utilidade (`bridge-8`/`bridge-9`, o "jogador competente" da
     * sonda) e sondado em cada turno: SEM = trajetória e sonda sem anúncio (o solo de hoje: o humano planeja primeiro, sem sinal); COM =
     * trajetória com `bridge-10` e sonda vendo o anúncio; COM-oculto = os mesmos estados de COM, sonda sem ver o anúncio (isola o efeito da
     * informação, sem a mudança de trajetória).
     */
    class ProbeArms(val without: List<List<DecisionProbe.Point>>, val with: List<List<DecisionProbe.Point>>, val withHidden: List<List<DecisionProbe.Point>>)

    private val probeCases: List<Pair<String, RulesetConfig>> =
        listOf("vila", "caravana", "rastros", "ravinas", "sentinela", "kael").map { it to DuoBreakMeasure.j4 } + ("caravana" to DuoBreakMeasure.j5)

    fun probeSolo(spec: DuoBreakMeasure.FightSpec, human: HeroId, seed: Long, config: RulesetConfig, announce: Boolean): Pair<List<DecisionProbe.Point>, List<DecisionProbe.Point>> {
        val (_, fightConfig) = DuoBreakMeasure.start(spec, seed, config)
        val states = mutableListOf<CombatState>()
        playSolo(spec, human, Profile.BOT_UTILITY, seed, config, announce, states)
        val bot = human.partner()
        val seen = mutableListOf<DecisionProbe.Point>()
        val hidden = mutableListOf<DecisionProbe.Point>()
        for (s in states) {
            if (s.hero(human).isFallen || s.enemies.none { it.isAlive }) continue
            val ann = if (announce) BotPolicies.announce(BotPolicyId.UTILITY_10, s, bot, fightConfig) else emptyList()
            seen += DecisionProbe.probeSeat(s.updatePlan(bot) { HeroTurnPlan(bot, pings = ann) }, human, 1, fightConfig, seed)
            if (announce) hidden += DecisionProbe.probeSeat(s, human, 1, fightConfig, seed)
        }
        return seen to hidden
    }

    private fun runProbe(n: Int): Map<String, ProbeArms> = probeCases.associate { (key, cfg) ->
        val spec = DuoBreakMeasure.fights.first { it.key == key }
        val rows = DuoBreakMeasure.parallel((1L..n).toList()) { seed ->
            HeroId.entries.map { h -> probeSolo(spec, h, seed, cfg, announce = false).first to probeSolo(spec, h, seed, cfg, announce = true) }
        }
        "${DecisionProbe.rulesetLabel(cfg)}/$key" to ProbeArms(
            rows.map { r -> r.flatMap { it.first } },
            rows.map { r -> r.flatMap { it.second.first } },
            rows.map { r -> r.flatMap { it.second.second } }
        )
    }

    // ------------------------------------------------------------------ relatório

    private fun f(x: Double, d: Int = 1) = DuoBreakMeasure.f(x, d)
    private fun pct(k: Int, n: Int) = if (n == 0) "—" else f(100.0 * k / n) + "%"

    private fun lossOf(rows: List<Row>): Double = rows.map { it.hpLossPct }.average()

    private fun pairedLoss(c: Cell) = DuoBreakMeasure.diff(c.with.indices.map { c.with[it].hpLossPct - c.without[it].hpLossPct })

    /** Diferença pareada por semente (pp) da taxa de [p] entre dois braços da sonda. */
    private fun pairedRate(a: List<List<DecisionProbe.Point>>, b: List<List<DecisionProbe.Point>>, p: (DecisionProbe.Point) -> Boolean) =
        DuoBreakMeasure.diff(a.indices.mapNotNull { i ->
            val x = a[i]; val y = b[i]
            if (x.isEmpty() || y.isEmpty()) null else 100.0 * (y.count(p).toDouble() / y.size - x.count(p).toDouble() / x.size)
        })

    private fun render(
        n: Int, nProbe: Int, cells: Map<Triple<String, String, String>, Cell>, probe: Map<String, ProbeArms>, tFights: Double, tProbe: Double
    ): String = buildString {
        appendLine("# MOB-2 · `bridge-10-anuncia` × solo de hoje (simulação, $n sementes por luta; sonda com $nProbe)")
        appendLine()
        appendLine("Gerado por `AnnounceFirstHarnessTest.optInMeasure` (`$ENV=1`). Simulação com perfis heurísticos no assento humano, não partida com pessoas.")
        appendLine()
        appendLine("## Critérios")
        appendLine()
        val all = cells.filterKeys { it.second.contains("nov") }
        val ann = all.values.sumOf { c -> c.with.sumOf { it.announcedTurns } }
        val kept = all.values.sumOf { c -> c.with.sumOf { it.keptPlan } }
        val res = all.values.sumOf { c -> c.with.sumOf { it.keptResolved } }
        appendLine("| Critério | Medido | Resultado |")
        appendLine("|---|---|---|")
        for (rs in listOf("J.4", "J.5")) {
            val car = cells.filterKeys { it.first == rs && it.third == "caravana" && it.second.contains("nov") }
            val text = car.entries.joinToString("; ") { (k, c) ->
                "${k.second} ${f(lossOf(c.without))}% → ${f(lossOf(c.with))}%, Δ ${DuoBreakMeasure.fmt(pairedLoss(c), " pp")}"
            }
            appendLine("| Vida perdida na caravana ($rs), com anúncio ≤ sem | $text | **${if (car.values.all { lossOf(it.with) <= lossOf(it.without) }) "PASSA" else "FALHA"}** |")
        }
        appendLine("| Cumprimento no plano ≥ 80% (todas as lutas `nov`+bot, J.4 e J.5) | ${pct(kept, ann)} ($kept de $ann turnos com anúncio); na resolução ${pct(res, ann)} | **${if (kept * 100 >= ann * 80) "PASSA" else "FALHA"}** |")
        appendLine()
        appendLine("## Lutas (sem anúncio → com anúncio)")
        appendLine()
        appendLine("| Ruleset | Dupla | Luta | Vida perdida | Δ pareado [IC95] | Derrota | Turnos (mediana) | Turnos do bot com anúncio | Cumpre no plano | Cumpre na resolução |")
        appendLine("|---|---|---|---|---|---|---|---|---|---|")
        for ((k, c) in cells) {
            val a = c.with.sumOf { it.announcedTurns }; val bt = c.with.sumOf { it.botTurns }
            appendLine("| ${k.first} | `${k.second}` | ${k.third} | ${f(lossOf(c.without))}% → ${f(lossOf(c.with))}% | ${DuoBreakMeasure.fmt(pairedLoss(c), " pp")} | " +
                "${pct(c.without.count { it.defeat }, c.without.size)} → ${pct(c.with.count { it.defeat }, c.with.size)} | " +
                "${f(DuoBreakMeasure.median(c.without.map { it.turns }))} → ${f(DuoBreakMeasure.median(c.with.map { it.turns }))} | ${pct(a, bt)} | " +
                "${pct(c.with.sumOf { it.keptPlan }, a)} | ${pct(c.with.sumOf { it.keptResolved }, a)} |")
        }
        appendLine()
        appendLine("## Sinais anunciados e cumpridos na resolução (todas as lutas, por perfil humano)")
        appendLine()
        appendLine("| Sinal | " + humans.joinToString(" | ") { "Anunciado com `${it.code}` | Cumprido na resolução" } + " |")
        appendLine("|---|" + humans.joinToString("") { "---|---|" })
        for (ping in PingType.entries) {
            val parts = humans.map { h ->
                val mine = cells.filterKeys { it.second.contains("${h.code}(") }.values
                mine.sumOf { c -> c.with.sumOf { it.announcedPings[ping] ?: 0 } } to mine.sumOf { c -> c.with.sumOf { it.keptPings[ping] ?: 0 } }
            }
            if (parts.all { it.first == 0 }) continue
            appendLine("| ${ping.displayName} | " + parts.joinToString(" | ") { (a, k) -> "$a | ${pct(k, a)}" } + " |")
        }
        appendLine()
        appendLine("## Régua do Lote 2 (`DecisionProbe`, assento humano jogado pela utilidade)")
        appendLine()
        appendLine("SEM: o solo de hoje (sem sinal do bot). COM: trajetória `bridge-10` e o assento vê o anúncio. COM-oculto: os mesmos estados de COM sem ver o anúncio. Δ pareado por semente, em pp, IC95.")
        appendLine()
        appendLine("| Luta | Pontos SEM / COM | Decisão com troca SEM → COM (COM-oculto) | Δ COM−SEM | Δ COM−oculto | Sensível (M) SEM → COM (COM-oculto) | Δ COM−SEM | Δ COM−oculto | Queda evitável SEM → COM | Decisão SEM → COM |")
        appendLine("|---|---|---|---|---|---|---|---|---|---|")
        fun line(label: String, a: ProbeArms) {
            val s0 = DecisionProbe.Summary(a.without.flatten()); val s1 = DecisionProbe.Summary(a.with.flatten()); val s2 = DecisionProbe.Summary(a.withHidden.flatten())
            appendLine("| $label | ${s0.n} / ${s1.n} | ${pct(s0.trade, s0.n)} → ${pct(s1.trade, s1.n)} (${pct(s2.trade, s2.n)}) | " +
                "${DuoBreakMeasure.fmt(pairedRate(a.without, a.with) { it.tradeOff }, "")} | ${DuoBreakMeasure.fmt(pairedRate(a.withHidden, a.with) { it.tradeOff }, "")} | " +
                "${pct(s0.sensMasked, s0.n)} → ${pct(s1.sensMasked, s1.n)} (${pct(s2.sensMasked, s2.n)}) | " +
                "${DuoBreakMeasure.fmt(pairedRate(a.without, a.with) { it.sensMasked }, "")} | ${DuoBreakMeasure.fmt(pairedRate(a.withHidden, a.with) { it.sensMasked }, "")} | " +
                "${pct(s0.fallAvoided, s0.n)} → ${pct(s1.fallAvoided, s1.n)} | ${pct(s0.decision, s0.n)} → ${pct(s1.decision, s1.n)} |")
        }
        for ((k, a) in probe) line(k, a)
        val j4 = probe.filterKeys { it.startsWith("J.4") }.values
        line("**J.4 todas**", ProbeArms(j4.flatMap { it.without }, j4.flatMap { it.with }, j4.flatMap { it.withHidden }))
        appendLine()
        appendLine("Tempo: lutas ${f(tFights)} s; sonda ${f(tProbe)} s.")
    }
}
