package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.bot.utility.UtilityBotPlanner
import br.com.ressonancia.core.bot.utility.UtilityWeights
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.util.Random

/**
 * Rodada 3, trilha B1 (Lote 2, BE-3): perfis DERIVADOS do bot. `coop-u` e `ego-u` são o [UtilityBotPlanner] (bridge-8; bridge-9 onde há
 * Quebra em Dupla) com pesos variantes ([UtilityWeightVariants]), ruído determinístico de erro e a opção de ler ou não os sinais do
 * parceiro. O `nov` heurístico ([Profile.NOVATO]) fica como piso. Ficam AO LADO dos perfis de [PlayerProfiles]: nenhum golden, medição
 * travada ou harness antigo usa estes (o enum [Profile] não muda).
 *
 * - Ruído: em cada plano, com probabilidade [DerivedProfile.noise], o perfil troca o plano escolhido por um dos [SLIP_CHOICES] melhores
 *   OUTROS planos da mesma classe (sem queda nem coordenação a mais), sorteado pelo `Random` semeado do harness: um erro de avaliação
 *   plausível, nunca uma jogada ilegal. Um sorteio por plano, sempre (a sequência do `Random` não depende do estado).
 * - Não ler sinais: o perfil planeja vendo o parceiro sem sinais nem pedido de promoção. Não sinalizar: o plano sai sem sinais nem pedido.
 *
 * É SIMULAÇÃO com perfis, não partida com pessoas.
 */
enum class DerivedProfile(
    val code: String, val readsSignals: Boolean, val sendsSignals: Boolean, val noise: Double, val ignoresPartner: Boolean = false
) {
    /** Cooperativo derivado: os pesos do catálogo (o bot do app), lê e envia sinais, erra pouco. */
    COOP_U("coop-u", readsSignals = true, sendsSignals = true, noise = 0.10),
    /**
     * Egoísta derivado: pesos [UtilityWeightVariants.EGO]; não lê nem envia sinais e não olha a mão pública do parceiro (logo não envia a
     * Ponte nem promove para ele, como o `ego` heurístico); erra como o cooperativo.
     */
    EGO_U("ego-u", readsSignals = false, sendsSignals = false, noise = 0.10, ignoresPartner = true),
    /** Piso: o novato heurístico de sempre ([Profile.NOVATO]). */
    NOV("nov", readsSignals = false, sendsSignals = false, noise = Profile.NOVATO.noise);

    internal val weights: UtilityWeights? get() = when (this) {
        COOP_U -> UtilityWeights.CATALOGUE
        EGO_U -> UtilityWeightVariants.EGO
        NOV -> null
    }
}

internal object DerivedProfiles {
    /** Quantos dos melhores outros planos da classe entram no sorteio do erro. Número de medição (src/test), não de produção. */
    const val SLIP_CHOICES = 3

    fun plan(profile: DerivedProfile, state: CombatState, hero: HeroId, config: RulesetConfig, rnd: Random): HeroTurnPlan {
        val weights = profile.weights ?: return PlayerProfiles.plan(Profile.NOVATO, state, hero, config, rnd)
        if (state.hero(hero).isFallen) return HeroTurnPlan(hero, isConfirmed = true)
        val seen = state.publicPartnerStateFor(hero).let {
            when {
                profile.readsSignals -> it
                // O egoísta não olha o parceiro: nem sinais, nem pedido, nem a mão pública (sem envio da Ponte e sem promover para ele).
                profile.ignoresPartner -> it.copy(pings = emptyList(), promotionRequest = null, handView = emptyList())
                else -> it.copy(pings = emptyList(), promotionRequest = null)
            }
        }
        val variant = if (config.duoBreak != null) UtilityBotPlanner.Variant.BRIDGE_9 else UtilityBotPlanner.Variant.BRIDGE_8
        val r = UtilityBotPlanner.planDetailedWithWeights(state, hero, seen, config, weights, variant)
        val plan = if (rnd.nextDouble() < profile.noise) slip(r, rnd) else r.plan
        return if (profile.sendsSignals) plan.copy(botPolicyVersion = null)
        else plan.copy(pings = emptyList(), promotionRequest = null, botPolicyVersion = null)
    }

    private fun cls(p: UtilityBotPlanner.PlanSummary) = listOf(p.falls, p.coordinationMissing, p.breakShortfall, p.promotionDelay)

    /** Um dos [SLIP_CHOICES] melhores outros planos da classe do escolhido; o escolhido quando não há outro. */
    private fun slip(r: UtilityBotPlanner.Result, rnd: Random): HeroTurnPlan {
        val chosen = r.chosen ?: return r.plan
        val others = r.evaluated.filter { cls(it) == cls(chosen) && it.paidActions != r.plan.paidActions }
            .sortedByDescending { it.utility }.map { it.paidActions }.distinct().take(SLIP_CHOICES)
        if (others.isEmpty()) return r.plan
        val alt = others[rnd.nextInt(others.size)]
        val playsSomething = alt.any { it.verb == ActionVerb.PLAY || it.verb == ActionVerb.BRIDGE || it.verb == ActionVerb.ULTIMATE }
        val request = r.plan.promotionRequest?.takeIf { req -> alt.getOrNull(req.actionSlotNumber - 1) == r.plan.paidActions.getOrNull(req.actionSlotNumber - 1) }
        return r.plan.copy(paidActions = alt, freeDiscardPhysicalCardId = if (playsSomething) null else r.plan.freeDiscardPhysicalCardId, promotionRequest = request)
    }

    /** Um turno da dupla: quem tem a Iniciativa planeja primeiro; o outro vê os sinais e o pedido dele (como [CoopPlaytestHarness.planTurn]). */
    fun planner(pair: Pair<DerivedProfile, DerivedProfile>): (CombatState, RulesetConfig, Random) -> Pair<HeroTurnPlan, HeroTurnPlan> = { state, cfg, rnd ->
        val prof = mapOf(HeroId.RHEN to pair.first, HeroId.ILSA to pair.second)
        val first = state.initiative
        val second = first.partner()
        var s = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
        val p1 = plan(prof.getValue(first), s, first, cfg, rnd)
        s = s.updatePlan(first) { HeroTurnPlan(first, pings = p1.pings, promotionRequest = p1.promotionRequest, isConfirmed = true) }
        val p2 = plan(prof.getValue(second), s, second, cfg, rnd)
        if (first == HeroId.RHEN) p1 to p2 else p2 to p1
    }

    fun play(spec: DuoBreakMeasure.FightSpec, profile: DerivedProfile, seed: Long, config: RulesetConfig): DuoBreakMeasure.Row =
        DuoBreakMeasure.play(spec, Profile.NOVATO to Profile.NOVATO, seed, config, planner = planner(profile to profile))

    /** Média por luta da Vida perdida (%), das derrotas (%) e a mediana de turnos, em [seeds] sementes de cada uma das 6 lutas. */
    class Result(val profile: DerivedProfile, val perFight: Map<String, List<DuoBreakMeasure.Row>>) {
        val all: List<DuoBreakMeasure.Row> get() = perFight.values.flatten()
        val loss: Double get() = DuoBreakMeasure.lossOf(all)
        val defeatPct: Double get() = DuoBreakMeasure.share(all.count { it.defeat }, all.size)
    }

    fun measure(profile: DerivedProfile, seeds: LongRange, config: RulesetConfig): Result =
        Result(profile, DuoBreakMeasure.fights.associate { spec -> spec.key to DuoBreakMeasure.parallel(seeds.toList()) { play(spec, profile, it, config) } })
}

class DerivedProfilesTest {
    /**
     * BE-3, teste que prova: no J.4, `coop-u` < `ego-u` < `nov` em Vida perdida média das 6 lutas (menos é melhor), com folga mínima de
     * [GAP] pontos entre vizinhos, nas sementes 1..[SEEDS]. As heurísticas de hoje dão a ordem invertida entre `coop` e `ego` (DQ-2).
     */
    @Test
    fun orderCoopEgoNovOnJ4() {
        val r = DerivedProfile.entries.associateWith { DerivedProfiles.measure(it, 1L..SEEDS, DuoBreakMeasure.j4) }
        println("BE-3 J.4 ($SEEDS sementes × 6 lutas): " + r.values.joinToString("; ") { "${it.profile.code} Vida ${DuoBreakMeasure.f(it.loss)}% derrota ${DuoBreakMeasure.f(it.defeatPct)}%" })
        val coop = r.getValue(DerivedProfile.COOP_U).loss
        val ego = r.getValue(DerivedProfile.EGO_U).loss
        val nov = r.getValue(DerivedProfile.NOV).loss
        assertTrue("coop-u ($coop) < ego-u ($ego) com folga de $GAP", coop + GAP <= ego)
        assertTrue("ego-u ($ego) < nov ($nov) com folga de $GAP", ego + GAP <= nov)
    }

    /** Bateria opt-in (`BE3_MEASURE=1`, `BE3_SEEDS`, padrão 300): J.4 e J.5, por luta, em `android/core/build/reports/be3/perfis-derivados.md`. */
    @Test
    fun optInBattery() {
        assumeTrue("BE-3 é opt-in: defina BE3_MEASURE=1", System.getenv("BE3_MEASURE") == "1")
        val n = System.getenv("BE3_SEEDS")?.toLongOrNull() ?: 300L
        val text = buildString {
            appendLine("# BE-3 · perfis derivados do bot ($n sementes por luta)")
            appendLine()
            appendLine("Gerado por `DerivedProfilesTest.optInBattery`. Simulação, não partida com pessoas. Duplas homogêneas (`x+x`). Heurísticos de hoje para comparação.")
            for (cfg in listOf(DuoBreakMeasure.j4, DuoBreakMeasure.j5)) {
                appendLine()
                appendLine("## ${DecisionProbe.rulesetLabel(cfg)}")
                appendLine()
                appendLine("| Perfil | " + DuoBreakMeasure.fights.joinToString(" | ") { it.key } + " | Média | Derrota | Taxa de quebra |")
                appendLine("|---|" + DuoBreakMeasure.fights.joinToString("") { "---|" } + "---|---|---|")
                for (p in DerivedProfile.entries) {
                    val res = DerivedProfiles.measure(p, 1L..n, cfg)
                    appendLine("| `${p.code}` | " + DuoBreakMeasure.fights.joinToString(" | ") { DuoBreakMeasure.f(DuoBreakMeasure.lossOf(res.perFight.getValue(it.key))) + "%" } +
                        " | ${DuoBreakMeasure.f(res.loss)}% | ${DuoBreakMeasure.f(res.defeatPct)}% | ${DuoBreakMeasure.f(DuoBreakMeasure.breakRate(res.all))}% |")
                }
                for ((label, pr) in listOf("coop (heurístico)" to Profile.COOP, "ego (heurístico)" to Profile.EGO)) {
                    val rows = DuoBreakMeasure.fights.associate { spec -> spec.key to DuoBreakMeasure.parallel((1L..n).toList()) { DuoBreakMeasure.play(spec, pr to pr, it, cfg) } }
                    val all = rows.values.flatten()
                    appendLine("| $label | " + DuoBreakMeasure.fights.joinToString(" | ") { DuoBreakMeasure.f(DuoBreakMeasure.lossOf(rows.getValue(it.key))) + "%" } +
                        " | ${DuoBreakMeasure.f(DuoBreakMeasure.lossOf(all))}% | ${DuoBreakMeasure.f(DuoBreakMeasure.share(all.count { it.defeat }, all.size))}% | ${DuoBreakMeasure.f(DuoBreakMeasure.breakRate(all))}% |")
                }
            }
        }
        File(SidegradeParity.projectRoot(), "android/core/build/reports/be3/perfis-derivados.md").apply { parentFile.mkdirs() }.writeText(text)
        println(text)
    }

    private companion object {
        const val SEEDS = 12L
        const val GAP = 1.0
    }
}
