package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.bot.utility.UtilityBotPlanner
import br.com.ressonancia.core.content.BotUtilityCatalogue
import br.com.ressonancia.core.content.BotUtilityCatalogue.Consideration
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.util.Locale
import org.junit.Assert.assertEquals

/**
 * Rodada 2, trilha D (L1-5 ≡ BE-1 ≡ M0): sonda de decisões. Mede, a cada turno de cada herói de pé, quantas jogadas DIFERENTES EM RESULTADO
 * o planejador `bridge-8`/`bridge-9` tinha, se a melhor venceu a 2ª por muito, e se a melhor muda quando a intenção inimiga muda.
 * Só leitura: estados das lutas `bot+bot` do [DuoBreakMeasure] e [UtilityBotPlanner.planDetailed]; nada de `main` muda.
 *
 * É SIMULAÇÃO relativa ao bot: mede as opções que a utilidade do bot enxerga, não a diversão de uma pessoa.
 *
 * DEFINIÇÕES (um "ponto de decisão" = um herói de pé planejando um turno, na ordem da dupla `bot+bot`: a Iniciativa planeja primeiro, o
 * outro vê os sinais dela, como em [CoopPlaytestHarness.planTurn]).
 * - Resultado de um plano: a classe do plano no bot (quedas, coordenação faltando, quebra faltando, atraso de promoção) mais o valor de
 *   cada consideração no ponto de leitura (fim do turno, depois dos inimigos), menos o foco (g), que é estilo e não resultado.
 * - Jogada: o multiconjunto verbo × habilidade × grau × alvo das ações pagas, sem passes nem ordem. Na classe do escolhido, cada jogada
 *   vale pela sua melhor ordem, e jogadas com o mesmo resultado viram uma (carta trocada por outra de efeito igual, alvo simétrico).
 * - Opções: resultados distintos entre todos os planos avaliados. Jogadas na classe: as jogadas assim reduzidas.
 * - Valor do turno V: utilidade da melhor jogada da classe − utilidade de passar tudo. Denominador D = max(V, [VALUE_FLOOR]).
 * - Margem: (U1 − U2) ÷ D, com U2 a 2ª melhor jogada da classe.
 * - Turno com decisão: ≥ 2 jogadas da classe a até [NEAR_PCT]% de D da melhor. "Com troca": uma delas ganha ≥ a faixa num grupo de
 *   considerações (dano, proteção, apoio) e perde ≥ a faixa noutro (atacar × defender, dano próprio × bônus do parceiro).
 * - Automático: margem ≥ [DOMINANT_PCT]% de D (a 2ª jogada perde mais que uma das três ações), ou uma só jogada na classe.
 *   "Forçado" separa o caso em que a classe do escolhido só tem uma jogada: por queda (as outras jogadas derrubam um herói) ou por
 *   coordenação (envio da Ponte, promoção ou quebra chamada).
 * - Inclinado: entre os dois limiares.
 * - Ordem pesa: as ordens das cartas da jogada escolhida diferem em ≥ a faixa (sequenciar é escolha; não entra em "decisão").
 * - Sensível à intenção: a jogada escolhida muda quando (M) todas as intenções inimigas são canceladas ("mascaradas") ou (A) o alvo de
 *   cada golpe anunciado passa para o outro herói de pé.
 *
 * Teste travado (sempre roda): sementes 1 e 2 das seis lutas no 5.0-J.4 e da caravana no 5.0-J.5. Bateria opt-in: `DECISION_PROBE=1`,
 * `DECISION_PROBE_SEEDS` (padrão 200), relatório em `core/build/reports/decision-probe/sonda-de-decisoes.md`.
 */
class DecisionProbeTest {
    @Test
    fun lockedBaselineOnFixedSeeds() {
        val got = DecisionProbe.lockedCases.associate { (key, cfg) ->
            val points = (1L..2L).flatMap { DecisionProbe.probeFight(DecisionProbe.spec(key), it, cfg) }
            "${DecisionProbe.rulesetLabel(cfg)}/$key" to DecisionProbe.Summary.of(points).locked()
        }
        // Travados em 20/12/2026 (commit-base 9657b15). Legenda: docs/time-gameplay/rodada-2/D-sonda-de-decisoes.md §5. Se um destes mudar
        // sem mudança intencional de regra ou do bot, algo no 5.0-J.4 mudou de comportamento.
        val expected = mapOf(
            "J.4/vila" to "pd=14 t=7 dec=7 tr=3 om=6 inc=6 aut=1 fq=0 fc=0 u=0 le=0 sm=2 sa=0 op=311 oc=181 near=26 td=5 cap=0",
            "J.4/caravana" to "pd=18 t=9 dec=9 tr=1 om=6 inc=8 aut=1 fq=0 fc=0 u=0 le=0 sm=7 sa=2 op=411 oc=252 near=39 td=7 cap=0",
            "J.4/rastros" to "pd=16 t=8 dec=8 tr=3 om=7 inc=7 aut=1 fq=0 fc=0 u=0 le=0 sm=6 sa=2 op=391 oc=218 near=31 td=7 cap=0",
            "J.4/ravinas" to "pd=16 t=8 dec=9 tr=4 om=7 inc=5 aut=2 fq=0 fc=0 u=0 le=0 sm=6 sa=1 op=369 oc=213 near=37 td=5 cap=0",
            "J.4/sentinela" to "pd=22 t=11 dec=11 tr=7 om=10 inc=6 aut=5 fq=0 fc=0 u=0 le=0 sm=9 sa=2 op=465 oc=268 near=36 td=7 cap=0",
            "J.4/kael" to "pd=26 t=13 dec=12 tr=4 om=12 inc=13 aut=1 fq=0 fc=0 u=0 le=0 sm=8 sa=5 op=520 oc=243 near=44 td=10 cap=0",
            "J.5/caravana" to "pd=20 t=10 dec=16 tr=4 om=6 inc=3 aut=1 fq=0 fc=0 u=0 le=0 sm=10 sa=5 op=670 oc=418 near=66 td=10 cap=0"
        )
        if (got != expected) DecisionProbe.write("travados-divergentes.txt", got.entries.joinToString("\n") { "\"${it.key}\" to \"${it.value}\"," })
        assertEquals(expected, got)
    }

    @Test
    fun optInBattery() {
        assumeTrue("sonda de decisões é opt-in: defina ${DecisionProbe.ENV}=1", System.getenv(DecisionProbe.ENV) == "1")
        DecisionProbe.runBattery()
    }

    /** Leitura humana: as jogadas de cada ponto de decisão de uma luta (`DECISION_PROBE_EXPLAIN=vila:1:J.4`). */
    @Test
    fun optInExplain() {
        val arg = System.getenv("DECISION_PROBE_EXPLAIN")
        assumeTrue("explicação é opt-in: defina DECISION_PROBE_EXPLAIN=<luta>:<semente>:<J.4|J.5>", arg != null)
        for (one in arg!!.split(",")) {
            val (key, seed, rs) = one.split(":")
            val cfg = if (rs == "J.5") DuoBreakMeasure.j5 else DuoBreakMeasure.j4
            DecisionProbe.write("explicacao-${key}-${seed}-${rs}.txt", DecisionProbe.probeFight(DecisionProbe.spec(key), seed.toLong(), cfg, explain = true).joinToString("") { it.detail })
        }
    }
}

internal object DecisionProbe {
    const val ENV = "DECISION_PROBE"

    /** Faixa de quase-empate: 10% do valor do turno. */
    const val NEAR_PCT = 10L

    /** Dominância: a 2ª jogada perde ⅓ do valor do turno, o peso de uma das três ações pagas. */
    const val DOMINANT_PCT = 33L

    /**
     * Piso do valor do turno: 10 × a margem de histerese do bot. Com ele, a faixa de quase-empate nunca é mais estreita que o empate do
     * próprio bot ([BotUtilityCatalogue.HYSTERESIS_MARGIN]), e um turno sem nada a ganhar não vira "margem infinita".
     */
    val VALUE_FLOOR: Long = BotUtilityCatalogue.HYSTERESIS_MARGIN * 10

    val lockedCases: List<Pair<String, RulesetConfig>> =
        listOf("vila", "caravana", "rastros", "ravinas", "sentinela", "kael").map { it to DuoBreakMeasure.j4 } + ("caravana" to DuoBreakMeasure.j5)

    fun spec(key: String): DuoBreakMeasure.FightSpec = DuoBreakMeasure.fights.first { it.key == key }
    fun rulesetLabel(cfg: RulesetConfig): String = if (cfg.duoBreak != null) "J.5" else "J.4"

    enum class Kind { DECISAO, INCLINADO, AUTOMATICO }
    enum class Forced { NAO, QUEDA, COORDENACAO, UNICO }

    data class Point(
        val combat: String, val seed: Long, val turn: Int, val hero: HeroId, val order: Int,
        /** Resultados distintos entre todos os planos avaliados / na classe do escolhido. */
        val options: Int, val optionsInClass: Int,
        /** Resultados da classe a até [NEAR_PCT]% de D do melhor (inclui o melhor). */
        val near: Int,
        /** Como [near], com a faixa pela metade ([NEAR_PCT] ÷ 2): sensibilidade do limiar. */
        val nearHalf: Int,
        /** Margem U1 − U2 em milésimos de D; null quando a classe tem um só resultado. */
        val marginPermille: Long?,
        val kind: Kind,
        /** Decisão em que uma alternativa do quase-empate troca um grupo por outro (ganha ≥ a faixa num e perde ≥ a faixa noutro). */
        val tradeOff: Boolean,
        /** As ordens possíveis das cartas da jogada escolhida diferem em ≥ a faixa de quase-empate: sequenciar é uma escolha. */
        val orderMatters: Boolean,
        val forced: Forced,
        /** Algum plano avaliado derruba mais heróis que o escolhido: o turno tinha uma ameaça letal evitável. */
        val fallAvoided: Boolean,
        val sensMasked: Boolean, val sensRetarget: Boolean,
        val capped: Boolean,
        /** Só com `explain`: as 5 melhores jogadas da classe, para leitura humana. */
        val detail: String = ""
    )

    // ------------------------------------------------------------------ sonda

    /** Joga a luta `bot+bot` (a do [DuoBreakMeasure]) e sonda cada turno antes de ele resolver. */
    fun probeFight(spec: DuoBreakMeasure.FightSpec, seed: Long, config: RulesetConfig, explain: Boolean = false): List<Point> {
        val (_, fightConfig) = DuoBreakMeasure.start(spec, seed, config)
        val states = mutableListOf<CombatState>()
        DuoBreakMeasure.play(spec, Profile.BOT_UTILITY to Profile.BOT_UTILITY, seed, config, states)
        return states.flatMap { probeTurn(it, fightConfig, seed, explain) }
    }

    fun probeTurn(state: CombatState, config: RulesetConfig, seed: Long, explain: Boolean = false): List<Point> {
        val variant = if (config.duoBreak != null) UtilityBotPlanner.Variant.BRIDGE_9 else UtilityBotPlanner.Variant.BRIDGE_8
        val first = state.initiative
        var s = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
        val out = mutableListOf<Point>()
        if (!s.hero(first).isFallen) {
            val (point, plan) = probeHero(s, first, 1, config, variant, seed, explain)
            out += point
            s = s.updatePlan(first) { HeroTurnPlan(first, pings = plan.pings, promotionRequest = plan.promotionRequest, isConfirmed = true) }
        } else {
            s = s.updatePlan(first) { HeroTurnPlan(first, isConfirmed = true) }
        }
        val second = first.partner()
        if (!s.hero(second).isFallen) out += probeHero(s, second, 2, config, variant, seed, explain).first
        return out
    }

    /**
     * Rodada 3 (MOB-2, `bridge-10`): sonda um só assento, [hero], no estado [s] tal como ele está: os sinais e o pedido públicos do parceiro
     * já no plano dele (o anúncio do bot, ou nada). É o mesmo [probeHero] da linha de base, com a política do ruleset; nada da linha travada
     * muda. O "parceiro que anuncia" entra só pelo plano público do parceiro em [s].
     */
    fun probeSeat(s: CombatState, hero: HeroId, order: Int, config: RulesetConfig, seed: Long): Point {
        val variant = if (config.duoBreak != null) UtilityBotPlanner.Variant.BRIDGE_9 else UtilityBotPlanner.Variant.BRIDGE_8
        return probeHero(s, hero, order, config, variant, seed, explain = false).first
    }

    private data class Key(val cls: List<Int>, val values: List<Long>)

    private fun cls(p: UtilityBotPlanner.PlanSummary) = listOf(p.falls, p.coordinationMissing, p.breakShortfall, p.promotionDelay)
    private val classOrder: Comparator<List<Int>> = Comparator { a, b ->
        for (i in a.indices) { val c = a[i].compareTo(b[i]); if (c != 0) return@Comparator c }
        0
    }

    private fun key(p: UtilityBotPlanner.PlanSummary) =
        Key(cls(p), Consideration.entries.filter { it != Consideration.FOCUS }.map { p.value(it) })

    private fun probeHero(
        s: CombatState, hero: HeroId, order: Int, config: RulesetConfig, variant: UtilityBotPlanner.Variant, seed: Long, explain: Boolean
    ): Pair<Point, HeroTurnPlan> {
        val r = UtilityBotPlanner.planDetailed(s, hero, config = config, variant = variant)
        val chosen = requireNotNull(r.chosen) { "herói de pé sem plano" }
        val chosenCls = cls(chosen)
        // Resultados distintos entre todos os planos avaliados (no empate de utilidade, o primeiro avaliado: ordem determinística).
        val byKey = LinkedHashMap<Key, UtilityBotPlanner.PlanSummary>()
        for (p in r.evaluated) { val k = key(p); val cur = byKey[k]; if (cur == null || p.utility > cur.utility) byKey[k] = p }
        // Jogadas da classe: 1) a melhor ordem de cada multiconjunto de ações (a mesma jogada em outra ordem não é outra jogada);
        // 2) jogadas diferentes com o mesmo resultado viram uma (carta trocada por outra de efeito igual, alvo simétrico).
        fun sigOf(p: UtilityBotPlanner.PlanSummary) = signature(s, hero, HeroTurnPlan(hero, paidActions = p.paidActions))
        val classPlans = r.evaluated.filter { cls(it) == chosenCls }
        val bestOrder = classPlans.groupBy(::sigOf).values.map { g -> g.maxBy { it.utility } }
        val inClassPlans = bestOrder.groupBy(::key).values.map { g -> g.maxBy { it.utility } }.sortedByDescending { it.utility }
        val inClass = inClassPlans.map { it.utility }
        val chosenOrders = classPlans.filter { sigOf(it) == signature(s, hero, r.plan) }.map { it.utility }
        val u1 = inClass.first()
        val passUtility = r.evaluated.first().utility // o nó-raiz: todas as ações passadas (depois do movimento livre)
        val d = maxOf(u1 - passUtility, VALUE_FLOOR)
        val nearPlans = inClassPlans.filter { (u1 - it.utility) * 100 <= NEAR_PCT * d }
        val near = nearPlans.size
        val tradeBand = NEAR_PCT * d / 100
        val tradeOff = nearPlans.drop(1).any { alt ->
            val deltas = GROUPS.map { g -> groupValue(alt, g) - groupValue(inClassPlans.first(), g) }
            deltas.any { it >= tradeBand } && deltas.any { it <= -tradeBand }
        }
        val margin = if (inClass.size >= 2) (u1 - inClass[1]) * 1000 / d else null
        // A ordem da jogada escolhida pesa: as ordens das mesmas cartas diferem em ≥ a faixa de quase-empate.
        val orderMatters = chosenOrders.size >= 2 && chosenOrders.max() - chosenOrders.min() >= tradeBand
        val chosenKey = key(chosen)
        val forced = when {
            inClass.size >= 2 -> Forced.NAO
            byKey.size == 1 -> Forced.UNICO
            else -> {
                val alt = byKey.keys.filter { it != chosenKey }.minWith(Comparator { a, b -> classOrder.compare(a.cls, b.cls) })
                if (alt.cls[0] > chosenCls[0]) Forced.QUEDA else Forced.COORDENACAO
            }
        }
        val kind = when {
            near >= 2 -> Kind.DECISAO
            margin == null || margin * 100 >= DOMINANT_PCT * 1000 -> Kind.AUTOMATICO
            else -> Kind.INCLINADO
        }
        val signature = signature(s, hero, r.plan)
        val masked = UtilityBotPlanner.planDetailed(mask(s), hero, config = config, variant = variant).plan
        val retargeted = UtilityBotPlanner.planDetailed(retarget(s), hero, config = config, variant = variant).plan
        val point = Point(
            combat = s.combatId, seed = seed, turn = s.turnNumber, hero = hero, order = order,
            options = byKey.size, optionsInClass = inClass.size, near = near, nearHalf = inClass.count { (u1 - it) * 200 <= NEAR_PCT * d }, marginPermille = margin,
            kind = kind, tradeOff = kind == Kind.DECISAO && tradeOff, orderMatters = orderMatters, forced = forced,
            fallAvoided = r.evaluated.any { it.falls > chosen.falls },
            sensMasked = signature(s, hero, masked) != signature,
            sensRetarget = signature(s, hero, retargeted) != signature,
            capped = r.capped,
            detail = if (!explain) "" else buildString {
                append("T${s.turnNumber} ${hero.name}#$order ${kind.name}${if (kind == Kind.DECISAO && tradeOff) "+troca" else ""} forçado=$forced D=$d pass=$passUtility ")
                append("escolhido=${signature(s, hero, r.plan)} | M=${signature(s, hero, masked)} | A=${signature(s, hero, retargeted)}\n")
                for (p in inClassPlans.take(5)) {
                    val sig = signature(s, hero, HeroTurnPlan(hero, paidActions = p.paidActions))
                    append("    U=${p.utility} Δ=${(u1 - p.utility) * 1000 / d}‰ grupos=${GROUPS.map { groupValue(p, it) }} $sig\n")
                }
            }
        )
        return point to r.plan
    }

    /** Grupos de considerações para a "troca": dano (a, b, e, f, h), proteção (c, d) e apoio ao parceiro (e'). O foco (g) fica fora. */
    private val GROUPS: List<Set<Consideration>> = listOf(
        setOf(Consideration.KILL_PROGRESS, Consideration.TARGET_PRIORITY, Consideration.LEFTOVER, Consideration.WASTE, Consideration.SYNC),
        setOf(Consideration.SAFETY_LOSS, Consideration.BOSS_CHARGE),
        setOf(Consideration.PARTNER_BONUS)
    )

    private fun groupValue(p: UtilityBotPlanner.PlanSummary, g: Set<Consideration>): Long = g.sumOf { p.weighted(it) }

    /** O plano como jogada: verbo × habilidade × grau × alvo das ações pagas, sem passes nem ordem. */
    private fun signature(s: CombatState, hero: HeroId, plan: HeroTurnPlan): List<String> =
        plan.paidActions.filter { it.verb != ActionVerb.PASS }.map { a ->
            val stack = a.originPhysicalCardId?.let { s.hero(hero).findStackByPhysicalId(it) }
            val target = when (val t = a.target) {
                is ActionTarget.EnemyTarget -> "e:" + t.enemyInstanceId
                is ActionTarget.HeroTarget -> "h:" + t.heroId.name
                is ActionTarget.PromotionTargets -> "p:" + t.targetPhysicalCardIds.size
                else -> "-"
            }
            "${a.verb}/${stack?.abilityId?.code ?: a.originPhysicalCardId}/${stack?.rank}/$target"
        }.sorted()

    /** (M) Toda intenção de inimigo vivo cancelada: o bot planeja sem ameaça anunciada. */
    fun mask(s: CombatState): CombatState = s.copy(enemies = s.enemies.map {
        if (it.isAlive) it.copy(currentIntention = it.currentIntention.copy(isCancelled = true)) else it
    })

    /** (A) Cada golpe anunciado muda para o outro herói, se ele estiver de pé. */
    fun retarget(s: CombatState): CombatState = s.copy(enemies = s.enemies.map { e ->
        if (!e.isAlive) e else e.copy(currentIntention = e.currentIntention.copy(damageComponents = e.currentIntention.damageComponents.map { c ->
            val other = c.targetHeroId.partner()
            if (s.hero(other).isFallen) c else c.copy(targetHeroId = other)
        }))
    })

    // ------------------------------------------------------------------ resumo

    class Summary(val points: List<Point>) {
        val n = points.size
        val turns: Int = points.map { it.combat to it.turn }.distinct().size
        fun count(p: (Point) -> Boolean) = points.count(p)
        val decision = count { it.kind == Kind.DECISAO }
        val trade = count { it.tradeOff }
        val order = count { it.orderMatters }
        val leaning = count { it.kind == Kind.INCLINADO }
        val automatic = count { it.kind == Kind.AUTOMATICO }
        val forcedFall = count { it.forced == Forced.QUEDA }
        val forcedCoord = count { it.forced == Forced.COORDENACAO }
        val single = count { it.forced == Forced.UNICO }
        val fallAvoided = count { it.fallAvoided }
        val sensMasked = count { it.sensMasked }
        val sensRetarget = count { it.sensRetarget }
        val capped = count { it.capped }
        val optionsSum = points.sumOf { it.options }
        val inClassSum = points.sumOf { it.optionsInClass }
        val nearSum = points.sumOf { it.near }
        val decisionHalf = count { it.nearHalf >= 2 }
        /** Turnos (semente × número) com ao menos um herói em "decisão", e decisões por turno. */
        val turnsWithDecision: Int = points.groupBy { it.combat to it.turn }.count { (_, ps) -> ps.any { it.kind == Kind.DECISAO } }
        val medianMargin: Long? = points.mapNotNull { it.marginPermille }.sorted().let { if (it.isEmpty()) null else it[(it.size - 1) / 2] }

        /** A linha travada do teste: só inteiros. */
        fun locked(): String = "pd=$n t=$turns dec=$decision tr=$trade om=$order inc=$leaning aut=$automatic fq=$forcedFall fc=$forcedCoord u=$single " +
            "le=$fallAvoided sm=$sensMasked sa=$sensRetarget op=$optionsSum oc=$inClassSum near=$nearSum td=$turnsWithDecision cap=$capped"

        companion object { fun of(points: List<Point>) = Summary(points) }
    }

    // ------------------------------------------------------------------ bateria opt-in

    private fun f(x: Double, d: Int = 1): String = if (x.isNaN()) "—" else "%.${d}f".format(Locale.ROOT, x).replace('.', ',')
    private fun pct(k: Int, n: Int): String = if (n == 0) "—" else f(100.0 * k / n) + "%"
    private fun mean(k: Int, n: Int, d: Int = 2): String = if (n == 0) "—" else f(k.toDouble() / n, d)

    fun runBattery() {
        val n = System.getenv("DECISION_PROBE_SEEDS")?.toIntOrNull() ?: 200
        val keys = listOf("vila", "caravana", "rastros", "ravinas", "sentinela", "kael")
        val t0 = System.nanoTime()
        val perFight = linkedMapOf<String, Pair<List<List<Point>>, List<List<Point>>>>()
        for (k in keys) {
            val sp = spec(k)
            val rows = DuoBreakMeasure.parallel((1L..n).toList()) { seed -> probeFight(sp, seed, DuoBreakMeasure.j4) to probeFight(sp, seed, DuoBreakMeasure.j5) }
            perFight[k] = rows.map { it.first } to rows.map { it.second }
        }
        val seconds = (System.nanoTime() - t0) / 1e9
        write("sonda-de-decisoes.md", render(n, perFight, seconds))
    }

    /** Grava [name] em `android/core/build/reports/decision-probe/` (pasta de build, ignorada pelo git). */
    fun write(name: String, text: String) {
        val out = File(SidegradeParity.projectRoot(), "android/core/build/reports/decision-probe/$name")
        out.parentFile.mkdirs()
        out.writeText(text)
    }

    private fun row(label: String, s: Summary): String =
        "| $label | ${s.n} | ${s.turns} | ${mean(s.optionsSum, s.n, 1)} | ${mean(s.inClassSum, s.n, 1)} | ${mean(s.nearSum, s.n)} | " +
            "**${pct(s.decision, s.n)}** | ${pct(s.decisionHalf, s.n)} | ${pct(s.trade, s.n)} | ${pct(s.order, s.n)} | ${pct(s.leaning, s.n)} | ${pct(s.automatic, s.n)} | ${pct(s.forcedFall, s.n)} | ${pct(s.forcedCoord, s.n)} | " +
            "${pct(s.single, s.n)} | ${s.medianMargin?.let { f(it / 10.0) + "%" } ?: "—"} | ${pct(s.fallAvoided, s.n)} | ${pct(s.sensMasked, s.n)} | " +
            "${pct(s.sensRetarget, s.n)} | ${mean(s.decision, s.turns)} | ${pct(s.turnsWithDecision, s.turns)} | ${s.capped} |"

    private const val HEADER =
        "| Luta | Pontos | Turnos | Opções | Jogadas na classe | Quase-empate | Decisão | Decisão (faixa 5%) | Decisão com troca | Ordem pesa | Inclinado | Automático | Forçado: queda | Forçado: coordenação | " +
            "Único resultado | Margem mediana | Queda evitável | Sensível (M) | Sensível (A) | Decisões por turno | Turnos com decisão | Teto |"
    private const val RULE = "|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|"

    private fun render(n: Int, perFight: Map<String, Pair<List<List<Point>>, List<List<Point>>>>, seconds: Double): String = buildString {
        appendLine("# Sonda de decisões — linha de base (simulação `bot+bot`, $n sementes por luta)")
        appendLine()
        appendLine("Gerado por `DecisionProbeTest.optInBattery` (`$ENV=1`). Limiares: quase-empate ≤ $NEAR_PCT% do valor do turno; automático ≥ $DOMINANT_PCT%; piso $VALUE_FLOOR.")
        appendLine()
        for ((label, pick) in listOf<Pair<String, (Pair<List<List<Point>>, List<List<Point>>>) -> List<List<Point>>>>("5.0-J.4" to { it.first }, "5.0-J.5" to { it.second })) {
            appendLine("## $label")
            appendLine()
            appendLine(HEADER); appendLine(RULE)
            for ((k, arms) in perFight) appendLine(row(k, Summary(pick(arms).flatten())))
            appendLine(row("**todas**", Summary(perFight.values.flatMap { pick(it).flatten() })))
            appendLine()
            appendLine("Por herói (todas as lutas): ")
            appendLine()
            appendLine(HEADER); appendLine(RULE)
            for (h in HeroId.entries) appendLine(row(h.displayName, Summary(perFight.values.flatMap { pick(it).flatten() }.filter { it.hero == h })))
            for (o in 1..2) appendLine(row("planeja ${if (o == 1) "1º" else "2º"}", Summary(perFight.values.flatMap { pick(it).flatten() }.filter { it.order == o })))
            appendLine()
        }
        appendLine("## J.5 × J.4, por luta (diferença pareada por semente da taxa de decisão por luta, IC95)")
        appendLine()
        appendLine("| Luta | Decisão J.4 → J.5 | Δ decisão pp [IC95] | Com troca J.4 → J.5 | Δ com troca pp [IC95] | Automático J.4 → J.5 | Decisões por turno J.4 → J.5 | Sensível (M) J.4 → J.5 | Sensível (A) J.4 → J.5 |")
        appendLine("|---|---|---|---|---|---|---|---|---|")
        for ((k, arms) in perFight) {
            val a = Summary(arms.first.flatten()); val b = Summary(arms.second.flatten())
            fun paired(p: (Point) -> Boolean) = DuoBreakMeasure.diff(arms.first.indices.mapNotNull { i ->
                val x = arms.first[i]; val y = arms.second[i]
                if (x.isEmpty() || y.isEmpty()) null else 100.0 * (y.count(p).toDouble() / y.size - x.count(p).toDouble() / x.size)
            })
            appendLine("| $k | ${pct(a.decision, a.n)} → ${pct(b.decision, b.n)} | ${DuoBreakMeasure.fmt(paired { it.kind == Kind.DECISAO }, " pp")} | " +
                "${pct(a.trade, a.n)} → ${pct(b.trade, b.n)} | ${DuoBreakMeasure.fmt(paired { it.tradeOff }, " pp")} | " +
                "${pct(a.automatic, a.n)} → ${pct(b.automatic, b.n)} | ${mean(a.decision, a.turns)} → ${mean(b.decision, b.turns)} | " +
                "${pct(a.sensMasked, a.n)} → ${pct(b.sensMasked, b.n)} | ${pct(a.sensRetarget, a.n)} → ${pct(b.sensRetarget, b.n)} |")
        }
        appendLine()
        appendLine("Tempo: ${f(seconds)} s.")
    }
}
