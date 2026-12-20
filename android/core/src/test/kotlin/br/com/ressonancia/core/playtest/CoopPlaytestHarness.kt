package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.content.RhenImpetoMode
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.EnemyRules
import br.com.ressonancia.core.rules.GameEngine
import java.io.File
import java.util.Random
import java.util.concurrent.Callable
import java.util.concurrent.Executors

/**
 * PT3 — harness de playtest de experiência/balanceamento coop (restaurado do T2-PT3 para o repositório).
 * Substitutos heurísticos de jogadores; NUNCA equivale a teste com humanos.
 *
 * Opt-in: não roda no :core:test normal. Roda pela task `./gradlew :core:pt3Playtest` ou, com PT3_PLAYTEST=1,
 * por [CoopPlaytestHarnessTest]. Toda variante é uma cópia do RulesetConfig do catálogo (`rulesetT2.copy(...)` ou o candidato
 * `rulesetT3Cand`/`rulesetT3Cand2`/`rulesetT3Cand3`); não há override de runtime (a escala de dano por fator do PT3 original foi removida).
 */
object CoopPlaytestHarness {
    const val MAX_ATTEMPTS = 4      // 1 tentativa + até 3 "Repetir com Vida cheia"
    const val TURN_CAP = 40

    /** Experimento = cópia do RulesetConfig. [note] só rotula o braço no relatório. */
    data class Variant(val config: RulesetConfig, val note: String = "")

    private val t1 = RulesetCatalogue.rulesetT1
    private val t2 = RulesetCatalogue.rulesetT2
    private val t3 = RulesetCatalogue.rulesetT3Cand
    private val v2 = RulesetCatalogue.rulesetT3Cand2
    private val v3 = RulesetCatalogue.rulesetT3Cand3
    private val v4 = RulesetCatalogue.rulesetT3Cand4
    private val eloOverride = CardAbilityId.ELO_INSPIRACAO
    private val investidaOverride = CardAbilityId.INVESTIDA_RUBRA

    // ---- pacotes de mudança do T.3-mínimo (D1 §4), cada um copia os números do candidato registrado ----
    private fun m1(c: RulesetConfig) = c.copy(ecoLoboMaxHp = t3.ecoLoboMaxHp, ecoLoboSecondWolfCycleOffset = t3.ecoLoboSecondWolfCycleOffset)
    private fun m2(c: RulesetConfig) = c.copy(
        furiaDamagePerTurn = t3.furiaDamagePerTurn,
        kaelJudgmentPrimaryDamage = t3.kaelJudgmentPrimaryDamage, kaelJudgmentPrimaryDamagePhase2 = t3.kaelJudgmentPrimaryDamagePhase2,
        kaelJudgmentSecondaryDamage = t3.kaelJudgmentSecondaryDamage, kaelJudgmentSecondaryDamagePhase2 = t3.kaelJudgmentSecondaryDamagePhase2,
        kaelBladeDamage = t3.kaelBladeDamage, kaelBladeDamagePhase2 = t3.kaelBladeDamagePhase2,
        kaelSweepDamage = t3.kaelSweepDamage, kaelSweepDamagePhase2 = t3.kaelSweepDamagePhase2,
        kaelWallDamagePhase2 = t3.kaelWallDamagePhase2,
        kaelColdEmberDamage = t3.kaelColdEmberDamage, kaelColdEmberDamagePhase2 = t3.kaelColdEmberDamagePhase2,
        kaelDoubleChargeDamage = t3.kaelDoubleChargeDamage, kaelDoubleChargeDamagePhase2 = t3.kaelDoubleChargeDamagePhase2)
    private fun m3(c: RulesetConfig) = c.copy(furiaStartTurn = t3.furiaStartTurn)
    private fun m4(c: RulesetConfig) = c.copy(resonanceFixedDamage = t3.resonanceFixedDamage)
    private fun m5(c: RulesetConfig) = c.copy(resistanceFutureTurnsAfterApplication = t3.resistanceFutureTurnsAfterApplication)
    private fun m6(c: RulesetConfig) = c.copy(kaelBladeTargetRulePhase2 = t3.kaelBladeTargetRulePhase2, sentinelaSecondStrikeTargetRule = t3.sentinelaSecondStrikeTargetRule)
    private fun m7(c: RulesetConfig) = c.copy(kaelOpeningChargeRastros = t3.kaelOpeningChargeRastros, kaelOpeningChargeVila = t3.kaelOpeningChargeVila)
    private fun m8ab(c: RulesetConfig) = c.copy(campfirePrepareHealAmount = t3.campfirePrepareHealAmount, campfirePrepareBridgeBonusFixed = t3.campfirePrepareBridgeBonusFixed)
    private fun m8c(c: RulesetConfig) = c.copy(campfireRestOpeningSparks = t3.campfireRestOpeningSparks)

    /** Braços do D1 §7 P2 e a escada de reversão (D1 §4). Os rótulos são os nomes de arquivo (combats_<rótulo>.csv). */
    val allVariants: Map<String, Variant> = linkedMapOf(
        "T1" to Variant(t1, "5.0-T.1 do catálogo"),
        "T2" to Variant(t2, "linha de base 5.0-T.2 do catálogo"),
        "T3-MIN" to Variant(t3, "candidato 5.0-T.3-cand do catálogo (M1-M8)"),
        "OAT-M1" to Variant(m1(t2), "T.2 + M1 (lobo 65, dessincronia)"),
        "OAT-M1a" to Variant(t2.copy(ecoLoboMaxHp = t3.ecoLoboMaxHp), "T.2 + M1a (so lobo 65)"),
        "OAT-M1b" to Variant(t2.copy(ecoLoboSecondWolfCycleOffset = t3.ecoLoboSecondWolfCycleOffset), "T.2 + M1b (so dessincronia dos lobos)"),
        "OAT-M2" to Variant(m2(t2), "T.2 + M2 (Kael x1,75)"),
        "OAT-M3" to Variant(m3(t2), "T.2 + M3 (Fúria no T7)"),
        "OAT-M4" to Variant(m4(t2), "T.2 + M4 (Ressonância 130)"),
        "OAT-M5" to Variant(m5(t2), "T.2 + M5 (Resistência T+3)"),
        "OAT-M6" to Variant(m6(t2), "T.2 + M6 (alvos LOWEST_HP)"),
        "OAT-M7" to Variant(m7(t2), "T.2 + M7 (Carga 1 nos rastros)"),
        "OAT-M8ab" to Variant(m8ab(t2), "T.2 + M8a/b (cura 10, bônus da Ponte 2)"),
        "OAT-M8c" to Variant(m8c(t2), "T.2 + M8c (Descansar: 1 Centelha)"),
        "OAT-M8" to Variant(m8c(m8ab(t2)), "T.2 + M8a/b/c"),
        "ACUM-1" to Variant(m3(m2(m1(t2))), "M1+M2+M3"),
        "ACUM-2" to Variant(m5(m4(m3(m2(m1(t2))))), "M1..M5"),
        "ACUM-3" to Variant(m6(m5(m4(m3(m2(m1(t2)))))), "M1..M6"),
        "RES-120" to Variant(t3.copy(resonanceFixedDamage = 120), "T3-MIN com Ressonância 120"),
        "RES-140" to Variant(t3.copy(resonanceFixedDamage = 140), "T3-MIN com Ressonância 140"),
        "RES-150" to Variant(t3.copy(resonanceFixedDamage = 150), "T3-MIN com Ressonância 150"),
        // Escada de reversão do D1 (cada degrau mantém os anteriores retirados): (1) M7 (2) M6a (3) M3 de 7 para 8 (4) M2 volta ao T.2
        "LAD-1" to Variant(t3.copy(kaelOpeningChargeRastros = 0), "T3-MIN sem M7"),
        "LAD-2" to Variant(t3.copy(kaelOpeningChargeRastros = 0, kaelBladeTargetRulePhase2 = IntentionTargetRule.HIGHEST_HP), "T3-MIN sem M7 e sem M6a"),
        "LAD-3" to Variant(t3.copy(kaelOpeningChargeRastros = 0, kaelBladeTargetRulePhase2 = IntentionTargetRule.HIGHEST_HP, furiaStartTurn = 8), "LAD-2 com Fúria no T8"),
        // ---- T3V2 = candidato registrado 5.0-T.3-cand2 (M1a, M2, M3 no T8, M4, M5, M7 Carga 2, M8 ajustado + R1 + E1 + E2 + E3) e ablações dele ----
        "T3V2" to Variant(v2, "candidato 5.0-T.3-cand2 do catálogo"),
        "V2-noR1" to Variant(v2.copy(retryVariesSeed = false), "T3V2 sem R1 (repetição com a mesma seed)"),
        "V2-noE1" to Variant(v2.copy(rhenImpetoMode = RhenImpetoMode.OFF), "T3V2 sem E1 (sem Ímpeto)"),
        "V2-E1strong" to Variant(v2.copy(rhenImpetoMode = RhenImpetoMode.EVERY_TURN), "T3V2 com Ímpeto todo turno (forte)"),
        "V2-noE2" to Variant(v2.copy(cardOverrides = v2.cardOverrides - eloOverride), "T3V2 sem E2 (Elo original)"),
        "V2-noE3" to Variant(v2.copy(cardOverrides = v2.cardOverrides - investidaOverride), "T3V2 sem E3 (Investida original)"),
        "V2-noE" to Variant(v2.copy(rhenImpetoMode = RhenImpetoMode.OFF, cardOverrides = emptyMap()), "T3V2 sem E1, E2 e E3"),
        "V2-F7" to Variant(v2.copy(furiaStartTurn = 7), "T3V2 com Fúria no T7"),
        "V2-C1" to Variant(v2.copy(kaelOpeningChargeRastros = 1), "T3V2 com Carga 1 nos rastros"),
        "V2-M8b" to Variant(v2.copy(campfirePrepareBridgeBonusFixed = 2, campfireRestOpeningSparks = 0), "T3V2 com bônus da Ponte 2 e sem M8c"),
        "V2-R140" to Variant(v2.copy(resonanceFixedDamage = 140), "T3V2 com Ressonância 140"),
        // Escada M2 (guiada pelos dados do 150): degrau 1 = V2-noE (único braço sem guarda violada); degrau 2 = V2-noE + Ressonância 140 (devolve C1-C3 sem o Ímpeto)
        "V2-L2" to Variant(v2.copy(rhenImpetoMode = RhenImpetoMode.OFF, cardOverrides = emptyMap(), resonanceFixedDamage = 140), "T3V2 sem E1, E2 e E3, com Ressonância 140 (degrau 2 da escada M2)"),
        // ---- T3V3 = candidato registrado 5.0-T.3-cand3 (v2 sem Ímpeto e sem Investida nova; Elo +8 mantido; Kael 570/285; Eco-Lobo 70) e braços dele ----
        "T3V3" to Variant(v3, "candidato 5.0-T.3-cand3 do catálogo"),
        "V3-K567" to Variant(v3.copy(kaelMaxHp = 567, kaelPhase2ThresholdHp = 283), "T3V3 com Kael 567 (+5,0%), limiar 283"),
        "V3-K583" to Variant(v3.copy(kaelMaxHp = 583, kaelPhase2ThresholdHp = 291), "T3V3 com Kael 583 (+8,0%), limiar 291"),
        // O motor decide a Fase 2 por maxHp/2 (EnemyCombatState.isPhase2); kaelPhase2ThresholdHp só alimenta texto e evento. Este braço deve sair idêntico ao T3V3.
        "V3-th270" to Variant(v3.copy(kaelPhase2ThresholdHp = 270), "T3V3 com Kael 570 e limiar 270 (campo só de texto/evento: o motor usa maxHp/2)"),
        "V3-L65" to Variant(v3.copy(ecoLoboMaxHp = 65), "T3V3 com Eco-Lobo 65"),
        "V3-noE2" to Variant(v3.copy(cardOverrides = emptyMap()), "T3V3 sem E2 (Elo original)"),
        "V3-R140" to Variant(v3.copy(resonanceFixedDamage = 140), "T3V3 com Ressonância 140"),
        "V3-F7" to Variant(v3.copy(furiaStartTurn = 7), "T3V3 com Fúria no T7"),
        // ---- T3V4 = candidato registrado 5.0-T.3-cand4 (v3 + Carga 3 nos rastros + Ressonância 140) e as duas metades isoladas ----
        "T3V4" to Variant(v4, "candidato 5.0-T.3-cand4 do catálogo"),
        "V4-onlyC3" to Variant(v3.copy(kaelOpeningChargeRastros = 3), "T3V3 + só Carga 3 nos rastros (Ressonância 130)"),
        "V4-onlyR140" to Variant(v3.copy(resonanceFixedDamage = 140), "T3V3 + só Ressonância 140 (Carga 2 nos rastros); mesma config do V3-R140"),
    )

    private fun registered(config: RulesetConfig) =
        runCatching { RulesetCatalogue.configForVersion(config.rulesetVersion) == config }.getOrDefault(false)

    /** Linha de comando: <saída> <braços> <seeds> <seedInicial> <pares> [fogueiras] [ruído|default] [threads]. */
    @JvmStatic
    fun main(args: Array<String>) {
        run(File(args[0]), args[1].split(','), args[2].toInt(), args[3].toLong(),
            args[4].split(',').map { p -> p.split('+').let { Profile.of(it[0]) to Profile.of(it[1]) } },
            args.getOrNull(5)?.split(',') ?: listOf("descansar", "ponte"),
            args.getOrNull(6)?.takeIf { it != "default" }?.toDouble(),
            args.getOrNull(7)?.toInt() ?: Runtime.getRuntime().availableProcessors())
    }

    fun run(outDir: File, variantNames: List<String>, seeds: Int, seedStart: Long, pairs: List<Pair<Profile, Profile>>,
            camps: List<String>, noise: Double?, threads: Int) {
        val out = outDir.apply { mkdirs() }
        Profile.noiseOverride = noise
        val tag = noise?.let { "_noise$it" } ?: ""
        // O candidato nunca é suportado nem default (nenhum caminho do app/servidor o escolhe).
        check(listOf("5.0-T.3-cand", "5.0-T.3-cand2", "5.0-T.3-cand3", "5.0-T.3-cand4").none { it in RulesetCatalogue.supportedRulesets }) { "candidatos não podem estar em supportedRulesets" }
        check(RulesetCatalogue.defaultRuleset == RulesetCatalogue.rulesetT2) { "defaultRuleset mudou" }
        for (vn in variantNames) {
            val variant = allVariants[vn] ?: error("Braço desconhecido: $vn (${allVariants.keys})")
            val config = variant.config
            println("[$vn] rulesetVersion=${config.rulesetVersion} registered=${registered(config)} ${variant.note}")
            val combats = ArrayList<CombatRec>()
            val advs = ArrayList<AdvRec>()
            val t0 = System.currentTimeMillis()
            val pool = Executors.newFixedThreadPool(maxOf(1, minOf(threads, pairs.size)))
            try {
                val jobs = pairs.mapIndexed { pi, pair ->
                    pool.submit(Callable {
                        val a = ArrayList<AdvRec>(); val c = ArrayList<CombatRec>()
                        for (seed in seedStart until seedStart + seeds) for (route in listOf("vila", "rastros")) for (camp in camps) {
                            val (ar, cr) = runAdventure(pair, pi, seed, route, camp, config)
                            a += ar; c += cr
                        }
                        println("[$vn] ${pair.first.code}+${pair.second.code} done (${(System.currentTimeMillis() - t0) / 1000}s)")
                        a to c
                    })
                }
                for (j in jobs) { val (a, c) = j.get(); advs += a; combats += c } // ordem dos pares fixa: saída determinística
            } finally { pool.shutdown() }
            File(out, "combats_$vn$tag.csv").writeText(CombatRec.HEADER + "\n" + combats.joinToString("\n") { it.csv() } + "\n")
            File(out, "adventures_$vn$tag.csv").writeText(AdvRec.HEADER + "\n" + advs.joinToString("\n") { it.csv() } + "\n")
            File(out, "summary_$vn$tag.md").writeText(Summaries.render(vn + tag, advs, combats))
            println("[$vn] wrote ${advs.size} adventures / ${combats.size} combat attempts in ${(System.currentTimeMillis() - t0) / 1000}s")
        }
    }

    fun runAdventure(pair: Pair<Profile, Profile>, pairIdx: Int, seed: Long, route: String, camp: String, config: RulesetConfig): Pair<AdvRec, List<CombatRec>> {
        val pc = "${pair.first.code}+${pair.second.code}"
        val recs = mutableListOf<CombatRec>()
        var adv = AdventureEngine.createNewAdventure("pt3", "pt3", seed, GameMode.SOLO_BOT, HeroId.ILSA, config)
        check(adv.rulesetVersion == config.rulesetVersion)
        val isRegistered = registered(config)
        adv = AdventureEngine.commitChoice(adv, "opt_rota_$route", "route", config = config)
        // A aventura roda na versão do braço e, quando o braço é o config registrado (T.1, T.2, 5.0-T.3-cand), configFor(estado) devolve exatamente ele.
        if (isRegistered) check(RulesetCatalogue.configFor(adv.activeCombat!!) == config && RulesetCatalogue.configFor(adv) == config)
        var encAttempts = 0
        var kaelAttempts = 0
        var totalTurns = 0
        // Encounter
        var won = false
        while (encAttempts < MAX_ATTEMPTS) {
            encAttempts++
            val rnd = Random(seed * 1_000_003L + encAttempts * 7919L + pairIdx * 104729L + route.hashCode() + camp.hashCode() * 31L)
            val f = fight(adv.activeCombat!!, pair, config, rnd)
            recs += f.rec(pc, seed, route, camp, "enc", encAttempts)
            totalTurns += f.turns
            adv = adv.copy(activeCombat = f.state)
            if (f.state.phase == CombatPhase.VICTORY) { won = true; break }
            adv = AdventureEngine.retryCurrentCombatWithFullHp(adv, "retry_enc_$encAttempts", config)
        }
        if (!won) return AdvRec(pc, seed, route, camp, false, encAttempts, 0, totalTurns, -1, -1) to recs
        adv = AdventureEngine.confirmCombatVictoryAndAdvance(adv, "win_enc", config)
        val hpR = adv.rhenHp; val hpI = adv.ilsaHp
        adv = AdventureEngine.commitChoice(adv, "opt_fogueira_$camp", "camp", config = config)
        adv = AdventureEngine.commitChoice(adv, "opt_iniciar_kael", "kael", config = config)
        // Abertura de Kael vinda do helper único: a rota/fogueira entram no estado inicial e não se perdem na repetição.
        val opening = AdventureEngine.kaelOpeningFor(adv, config)
        check(adv.activeCombat!!.enemies.single().charge == opening.bossCharge) { "Carga de abertura de Kael ≠ helper" }
        check(adv.activeCombat!!.rhen.sparks == opening.heroSparks && adv.activeCombat!!.ilsa.sparks == opening.heroSparks) { "Centelhas de abertura ≠ helper" }
        won = false
        while (kaelAttempts < MAX_ATTEMPTS) {
            kaelAttempts++
            val rnd = Random(seed * 2_000_003L + kaelAttempts * 7919L + pairIdx * 104729L + route.hashCode() + camp.hashCode() * 31L)
            val f = fight(adv.activeCombat!!, pair, config, rnd)
            recs += f.rec(pc, seed, route, camp, "kael", kaelAttempts)
            totalTurns += f.turns
            adv = adv.copy(activeCombat = f.state)
            if (f.state.phase == CombatPhase.VICTORY) { won = true; break }
            adv = AdventureEngine.retryCurrentCombatWithFullHp(adv, "retry_kael_$kaelAttempts", config)
            check(adv.activeCombat!!.enemies.single().charge == opening.bossCharge) { "Retry de Kael perdeu a Carga de abertura" }
        }
        return AdvRec(pc, seed, route, camp, won, encAttempts, kaelAttempts, totalTurns, hpR, hpI) to recs
    }

    /**
     * Planning order: solo (exactly one BOT) = human first; otherwise initiative first (dupla local).
     * Só a ablação da Quebra em Dupla usa os dois últimos: [coopBreaks] ([PlayerProfiles.plan]) e [standingPings], os sinais que cada herói
     * já vê no plano público do parceiro antes de planejar (dentro do limite de dois).
     */
    fun planTurn(
        state: CombatState, pair: Pair<Profile, Profile>, config: RulesetConfig, rnd: Random,
        coopBreaks: Boolean = true, standingPings: List<PingType> = emptyList()
    ): Pair<HeroTurnPlan, HeroTurnPlan> {
        val prof = mapOf(HeroId.RHEN to pair.first, HeroId.ILSA to pair.second)
        val bots = prof.filterValues { it.isBot }.keys
        val first = if (bots.size == 1) bots.first().partner() else state.initiative
        val second = first.partner()
        var s = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN, pings = standingPings), planIlsa = HeroTurnPlan(HeroId.ILSA, pings = standingPings))
        val p1 = PlayerProfiles.plan(prof.getValue(first), s, first, config, rnd, coopBreaks = coopBreaks)
        val publicPings = if (standingPings.isEmpty()) p1.pings else (standingPings + p1.pings).distinct().take(2)
        s = s.updatePlan(first) { HeroTurnPlan(first, pings = publicPings, promotionRequest = p1.promotionRequest, isConfirmed = true) }
        val p2 = PlayerProfiles.plan(prof.getValue(second), s, second, config, rnd, coopBreaks = coopBreaks)
        return if (first == HeroId.RHEN) p1 to p2 else p2 to p1
    }

    class Fight(val state: CombatState, val turns: Int, val m: Metrics) {
        fun rec(pair: String, seed: Long, route: String, camp: String, node: String, attempt: Int) =
            CombatRec(pair, seed, route, camp, node, attempt, when (state.phase) { CombatPhase.VICTORY -> "V"; CombatPhase.DEFEAT -> "D"; else -> "T" }, turns, m, EndInfo.of(state))
    }

    class Metrics {
        val hpLoss = IntArray(2); val dmg = IntArray(2); var resDmg = 0
        val sends = IntArray(2); var bridgeMerges = 0; val bridgePlayedDmg = IntArray(2)
        val sparkMove = IntArray(2); val sparkBridge = IntArray(2); val sparkCalm = IntArray(2); val sparkOther = IntArray(2); val sparkRefused = IntArray(2)
        val uUsed = IntArray(2); var elo = 0; var promos = 0; var promoInvalid = 0; var postura = 0; var veu = 0; var ilsaCancels = 0; var rhenStuns = 0
        val failed = IntArray(2); val passes = IntArray(2); val idle = IntArray(2); val heroTurns = IntArray(2); val noDmgHand = IntArray(2)
        val excess = IntArray(2); val soot = IntArray(2); var sootStreak2 = 0; var falls = 0; var sudden = 0
        val promoReasons = mutableMapOf<String, Int>(); val failReasons = mutableMapOf<String, Int>()
        var bossCancels = 0; var bossLockMax = 0; var ilsaGuardGiven = 0; var guardAbsorbedR = 0; var guardAbsorbedI = 0
        // ---- D1 §7 P0.3: instrumentação do T.3 (só teste) ----
        var juizoAnnounced = 0; var juizoExecuted = 0; var juizoCancelled = 0   // Juízo das Cinzas anunciado / executado / cancelado por controle
        var t1Alive = 0; var t1NoDmg = 0; var t4Alive = 0; var t4NoDmg = 0     // luta chegou ao T1/T4 com inimigo vivo / sem nenhum dano inimigo no turno
        var kaelP1Exec = 0; var kaelP2Exec = 0                                // intenções de Kael executadas por fase (fase pelo estado antes do turno)
        var furiaExec = 0                                                     // golpes de Kael executados em turno com bônus de Fúria > 0
        val rawRecv = IntArray(2)                                             // dano bruto recebido por herói (parcela por herói)
        var tgtRepeat = 0; var tgtPairs = 0                                   // alvo do golpe mais forte do turno repete o do turno anterior
        // ---- instrumentação do T.3-cand2 (E1/E2/E3) ----
        var impetoR = 0                                                       // Centelhas de Ímpeto concedidas ao Rhen (E1)
        var promoFromSilver = 0                                               // promoções Prata -> Ouro feitas pelo Elo Prata (E2: só possível com o Elo Prata do v2)
        var guardRemoved = 0                                                  // Guardas inimigas removidas antes do golpe (Investida Prata/Ouro do v2, Supremo, Corte Ouro)
        var investidaPlayed = 0                                               // Investida Rubra jogada (0 no perfil coopni)
        // ---- 0.6.0: goldens de jornada (só leitura de eventos; não muda nenhum digest existente) ----
        val playedByAbility = sortedMapOf<String, Int>()                      // ActionExecuted PLAY por abilityId.code
        val perkTriggered = sortedMapOf<String, Int>()                        // PerkTriggered por perkId.code (só jornadas com Provas)
        private val eventsSha = java.security.MessageDigest.getInstance("SHA-256") // todos os eventos da luta, em ordem
        fun addEvents(ev: List<CombatDomainEvent>) { for (e in ev) eventsSha.update((e.toString() + '\u000A').toByteArray()) }
        fun eventsShaHex(): String = eventsSha.clone().let { it as java.security.MessageDigest }.digest().joinToString("") { "%02x".format(it) }
    }

    private fun idx(h: HeroId) = if (h == HeroId.RHEN) 0 else 1

    /**
     * [onTurn] (opcional, só leitura): recebe o estado antes de cada turno e os eventos do turno, em ordem. Não muda nada da luta
     * (nenhum sorteio, nenhum estado); o harness de paridade de sidegrade o usa para medir casos-limite.
     * [planner] (opcional): quem planeja cada turno no lugar de [planTurn] (as ablações da Quebra em Dupla).
     */
    fun fight(
        initial: CombatState, pair: Pair<Profile, Profile>, config: RulesetConfig, rnd: Random,
        planner: ((state: CombatState, config: RulesetConfig, rnd: Random) -> Pair<HeroTurnPlan, HeroTurnPlan>)? = null,
        onTurn: ((before: CombatState, events: List<CombatDomainEvent>) -> Unit)? = null
    ): Fight {
        var state = initial
        var turns = 0
        val m = Metrics()
        var lockStreak = 0
        val sootRun = IntArray(2)
        var prevTopTarget: HeroId? = null
        while (state.phase == CombatPhase.PLANNING && turns < TURN_CAP) {
            val (pr, pi) = planner?.invoke(state, config, rnd) ?: planTurn(state, pair, config, rnd)
            for (h in HeroId.entries) {
                val hs = state.hero(h)
                if (hs.isFallen) continue
                m.heroTurns[idx(h)]++
                val plan = if (h == HeroId.RHEN) pr else pi
                m.passes[idx(h)] += plan.normalizedPaidActions().count { it.verb == ActionVerb.PASS }
                val hasDmg = hs.hand.any { !it.inTransit && PlayerProfiles.printedDamage(it, config) > 0 } || hs.ultimateState == UltimateState.READY
                if (!hasDmg) m.noDmgHand[idx(h)]++
            }
            val hpBefore = intArrayOf(state.rhen.hp, state.ilsa.hp)
            val maxHp = intArrayOf(state.rhen.maxHp, state.ilsa.maxHp)
            val r = GameEngine.resolveTurn(state, pr, pi, "pt3_${state.combatId}_${state.attemptId}_${turns}",
                autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA), config = config)
            turns++
            val ev = r.events
            m.addEvents(ev)
            onTurn?.invoke(state, ev)
            for (e in ev) if (e is CombatDomainEvent.ActionExecuted && e.verb == ActionVerb.PLAY) e.abilityId?.let { m.playedByAbility.merge(it.code, 1, Int::plus) }
            for (e in ev) if (e is CombatDomainEvent.PerkTriggered) m.perkTriggered.merge(e.perkId.code, 1, Int::plus)
            val bossIds = state.enemies.filter { it.kind.isBossOrElite }.map { it.instanceId }.toSet()
            for (h in HeroId.entries) {
                val i = idx(h)
                if (!state.hero(h).isFallen) {
                    val exec = ev.count { it is CombatDomainEvent.ActionExecuted && it.heroId == h && it.slotLabel != "M" }
                    if (exec == 0) m.idle[i]++
                }
                m.failed[i] += ev.count { it is CombatDomainEvent.ActionFailed && it.heroId == h && it.costSpent && it.slotLabel != "M" }
                m.dmg[i] += ev.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().filter { it.sourceHeroId == h && !it.isResonance }.sumOf { it.hpLost + it.absorbedByGuard }
                m.sends[i] += ev.count { it is CombatDomainEvent.BridgeTransferred && it.fromHero == h }
                m.bridgePlayedDmg[i] += ev.count { it is CombatDomainEvent.ActionExecuted && it.heroId == h && it.verb == ActionVerb.PLAY && it.abilityId == CardAbilityId.PONTE_FLAMEJANTE }
                for (sg in ev.filterIsInstance<CombatDomainEvent.SparkGained>().filter { it.heroId == h }) when {
                    sg.sourcePt == "Fusão por movimento" -> m.sparkMove[i]++
                    sg.sourcePt.startsWith("Fusão de Ponte") || sg.sourcePt == "Fusão na mão receptora" -> m.sparkBridge[i]++
                    sg.sourcePt == "Calmaria" -> m.sparkCalm[i]++
                    else -> m.sparkOther[i]++
                }
                m.sparkRefused[i] += ev.count { it is CombatDomainEvent.SparkGainRefused && it.heroId == h }
                m.uUsed[i] += ev.count { it is CombatDomainEvent.ActionExecuted && it.heroId == h && it.verb == ActionVerb.ULTIMATE }
                m.excess[i] += ev.count { it is CombatDomainEvent.CardDiscarded && it.heroId == h && it.isExcessDiscard }
                val sooted = ev.any { it is CombatDomainEvent.DebuffAppliedOrBlockedOnHero && it.heroId == h && it.debuffNamePt.contains("Fuligem") && !it.blockedByImmunity && !it.blockedByVeilProtection }
                if (sooted) { m.soot[i]++; sootRun[i]++; if (sootRun[i] == 2) m.sootStreak2++ } else sootRun[i] = 0
                val fell = ev.any { it is CombatDomainEvent.HeroFallen && it.heroId == h }
                if (fell) { m.falls++; if (hpBefore[i] * 2 >= maxHp[i]) m.sudden++ }
                m.hpLoss[i] += ev.filterIsInstance<CombatDomainEvent.DamageDealtToHero>().filter { it.targetHeroId == h }.sumOf { it.hpLost }
                m.rawRecv[i] += ev.filterIsInstance<CombatDomainEvent.DamageDealtToHero>().filter { it.targetHeroId == h }.sumOf { it.rawDamage }
            }
            m.guardAbsorbedR += ev.filterIsInstance<CombatDomainEvent.DamageDealtToHero>().filter { it.targetHeroId == HeroId.RHEN }.sumOf { it.absorbedByGuard }
            m.guardAbsorbedI += ev.filterIsInstance<CombatDomainEvent.DamageDealtToHero>().filter { it.targetHeroId == HeroId.ILSA }.sumOf { it.absorbedByGuard }
            m.resDmg += ev.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().filter { it.isResonance }.sumOf { it.hpLost + it.absorbedByGuard }
            m.bridgeMerges += ev.count { it is CombatDomainEvent.BridgeTransferred && it.mergedWithReceiverBridge }
            m.elo += ev.count { it is CombatDomainEvent.ActionExecuted && it.abilityId == CardAbilityId.ELO_INSPIRACAO }
            m.promos += ev.count { it is CombatDomainEvent.CardPromoted }
            m.impetoR += ev.count { it is CombatDomainEvent.SparkGained && it.heroId == HeroId.RHEN && it.sourcePt == "Ímpeto" }
            // Prata -> Ouro feito pelo Elo PRATA (o Elo Ouro promove Prata em todos os rulesets; só o Prata do v2 é novo). 1 Elo por turno.
            if (ev.any { it is CombatDomainEvent.ActionExecuted && it.verb == ActionVerb.PLAY && it.abilityId == CardAbilityId.ELO_INSPIRACAO && it.resolvedRank == CardRank.SILVER })
                m.promoFromSilver += ev.count { it is CombatDomainEvent.CardPromoted && it.fromRank == CardRank.SILVER }
            m.guardRemoved += ev.count { it is CombatDomainEvent.GuardRemovedBeforeHit }
            m.investidaPlayed += ev.count { it is CombatDomainEvent.ActionExecuted && it.verb == ActionVerb.PLAY && it.abilityId == CardAbilityId.INVESTIDA_RUBRA }
            m.promoInvalid += ev.count { it is CombatDomainEvent.PromotionInvalid }
            m.postura += ev.count { it is CombatDomainEvent.ActionExecuted && it.abilityId == CardAbilityId.POSTURA_LEAO }
            m.veu += ev.count { it is CombatDomainEvent.ActionExecuted && it.abilityId == CardAbilityId.VEU_ESPELHADO }
            m.ilsaGuardGiven += ev.filterIsInstance<CombatDomainEvent.GuardGainedByHero>().filter { it.sourcePt.contains("Véu") || it.sourcePt.contains("Reescrever") }.sumOf { it.amount }
            val controls = ev.filterIsInstance<CombatDomainEvent.StatusAppliedToEnemy>().filter { it.statusNamePt.startsWith("Congelar") || it.statusNamePt.startsWith("Atordoar") }
            m.ilsaCancels += controls.count { it.statusNamePt == "Congelar" }
            m.rhenStuns += controls.count { it.statusNamePt == "Atordoar" }
            val bossCancelled = controls.any { it.enemyId in bossIds }
            if (bossCancelled) { m.bossCancels++; lockStreak++; m.bossLockMax = maxOf(m.bossLockMax, lockStreak) } else lockStreak = 0
            for (pi2 in ev.filterIsInstance<CombatDomainEvent.PromotionInvalid>()) m.promoReasons.merge(pi2.reason.name, 1, Int::plus)
            for (fa in ev.filterIsInstance<CombatDomainEvent.ActionFailed>().filter { it.costSpent }) m.failReasons.merge(fa.reason.name, 1, Int::plus)

            // ---- instrumentação T.3 (lê só eventos e o estado antes do turno) ----
            val enemyHits = ev.filterIsInstance<CombatDomainEvent.DamageDealtToHero>()
            val anyEnemyAlive = state.enemies.any { it.isAlive }
            if (state.turnNumber == 1 && anyEnemyAlive) { m.t1Alive++; if (enemyHits.isEmpty()) m.t1NoDmg++ }
            if (state.turnNumber == 4 && anyEnemyAlive) { m.t4Alive++; if (enemyHits.isEmpty()) m.t4NoDmg++ }
            val kael = state.enemies.firstOrNull { it.kind == EnemyKind.KAEL && it.isAlive }
            if (kael != null) {
                val kaelHits = enemyHits.filter { it.sourceEnemyId == kael.instanceId }
                val cancelled = controls.any { it.enemyId == kael.instanceId }
                val gained = ev.any { it is CombatDomainEvent.GuardGainedByEnemy && it.enemyId == kael.instanceId }
                val executed = !cancelled && (kaelHits.isNotEmpty() || gained)
                val isJudgment = kael.currentIntention.intentionId == "kael_juizo"
                if (isJudgment) { m.juizoAnnounced++; if (executed) m.juizoExecuted++ else if (cancelled) m.juizoCancelled++ }
                if (executed) { if (kael.isPhase2) m.kaelP2Exec++ else m.kaelP1Exec++ }
                if (kaelHits.isNotEmpty() && EnemyRules.furiaBonusForTurn(state.turnNumber, config) > 0) m.furiaExec++
            }
            val top = enemyHits.maxByOrNull { it.rawDamage }?.targetHeroId
            if (top != null) { if (prevTopTarget != null) { m.tgtPairs++; if (top == prevTopTarget) m.tgtRepeat++ }; prevTopTarget = top }
            state = r.nextState
        }
        return Fight(state, turns, m)
    }
}

/** Fim de luta em primitivos: o estado inteiro não fica retido (33.600 aventuras por braço no P3). */
class HeroEnd(val hp: Int, val ultimateExpiredCount: Int, val firstUltimateReadyTurn: Int?, val firstUltimateUsedTurn: Int?)
class EndInfo(val rhen: HeroEnd, val ilsa: HeroEnd, val resonanceTriggeredThisCombat: Boolean) {
    companion object {
        fun of(s: CombatState) = EndInfo(h(s.rhen), h(s.ilsa), s.resonanceTriggeredThisCombat)
        private fun h(x: HeroCombatState) = HeroEnd(x.hp, x.ultimateExpiredCount, x.firstUltimateReadyTurn, x.firstUltimateUsedTurn)
    }
}

data class CombatRec(val pair: String, val seed: Long, val route: String, val camp: String, val node: String, val attempt: Int,
                     val outcome: String, val turns: Int, val m: CoopPlaytestHarness.Metrics, val end: EndInfo) {
    val rhenFirstReady get() = end.rhen.firstUltimateReadyTurn
    val ilsaFirstReady get() = end.ilsa.firstUltimateReadyTurn
    val rhenFirstUsed get() = end.rhen.firstUltimateUsedTurn
    val ilsaFirstUsed get() = end.ilsa.firstUltimateUsedTurn
    val resonance get() = end.resonanceTriggeredThisCombat
    companion object {
        // As colunas até endHpI são as do PT3/T2-PT3 (mesma ordem); as novas (T.3) são só anexadas no fim.
        const val HEADER = "pair,seed,route,camp,node,attempt,outcome,turns,hpLossR,hpLossI,dmgR,dmgI,resDmg,sendsR,sendsI,bridgeMerges,bridgeDmgR,bridgeDmgI," +
            "sparkMoveR,sparkMoveI,sparkBridgeR,sparkBridgeI,sparkCalmI,sparkRefR,sparkRefI,uUsedR,uUsedI,uExpR,uExpI,firstReadyR,firstReadyI,firstUsedR,firstUsedI,resonance," +
            "elo,promos,promoInvalid,postura,veu,ilsaCancels,rhenStuns,failedR,failedI,passR,passI,idleR,idleI,heroTurnsR,heroTurnsI,noDmgHandR,noDmgHandI,excessR,excessI,sootR,sootI,sootStreak2,falls,sudden,bossCancels,bossLockMax,ilsaGuard,endHpR,endHpI," +
            "juizoAnn,juizoExec,juizoCan,t1Alive,t1NoDmg,t4Alive,t4NoDmg,kaelP1Exec,kaelP2Exec,furiaExec,rawRecvR,rawRecvI,tgtRepeat,tgtPairs," +
            "impetoR,promoFromSilver,guardRemoved,investidaPlayed"
    }
    fun csv() = listOf(pair, seed, route, camp, node, attempt, outcome, turns, m.hpLoss[0], m.hpLoss[1], m.dmg[0], m.dmg[1], m.resDmg, m.sends[0], m.sends[1], m.bridgeMerges,
        m.bridgePlayedDmg[0], m.bridgePlayedDmg[1], m.sparkMove[0], m.sparkMove[1], m.sparkBridge[0], m.sparkBridge[1], m.sparkCalm[1], m.sparkRefused[0], m.sparkRefused[1],
        m.uUsed[0], m.uUsed[1], end.rhen.ultimateExpiredCount, end.ilsa.ultimateExpiredCount, rhenFirstReady ?: "", ilsaFirstReady ?: "", rhenFirstUsed ?: "", ilsaFirstUsed ?: "", resonance,
        m.elo, m.promos, m.promoInvalid, m.postura, m.veu, m.ilsaCancels, m.rhenStuns, m.failed[0], m.failed[1], m.passes[0], m.passes[1], m.idle[0], m.idle[1],
        m.heroTurns[0], m.heroTurns[1], m.noDmgHand[0], m.noDmgHand[1], m.excess[0], m.excess[1], m.soot[0], m.soot[1], m.sootStreak2, m.falls, m.sudden, m.bossCancels, m.bossLockMax,
        m.ilsaGuardGiven, end.rhen.hp, end.ilsa.hp,
        m.juizoAnnounced, m.juizoExecuted, m.juizoCancelled, m.t1Alive, m.t1NoDmg, m.t4Alive, m.t4NoDmg, m.kaelP1Exec, m.kaelP2Exec, m.furiaExec, m.rawRecv[0], m.rawRecv[1],
        m.tgtRepeat, m.tgtPairs, m.impetoR, m.promoFromSilver, m.guardRemoved, m.investidaPlayed).joinToString(",")
}

data class AdvRec(val pair: String, val seed: Long, val route: String, val camp: String, val completed: Boolean, val encAttempts: Int,
                  val kaelAttempts: Int, val totalTurns: Int, val hpRAfterEnc: Int, val hpIAfterEnc: Int) {
    companion object { const val HEADER = "pair,seed,route,camp,completed,encAttempts,kaelAttempts,totalTurns,hpRAfterEnc,hpIAfterEnc" }
    fun csv() = listOf(pair, seed, route, camp, completed, encAttempts, kaelAttempts, totalTurns, hpRAfterEnc, hpIAfterEnc).joinToString(",")
}
