package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.bot.utility.UtilityBotPlanner
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.DeckPolicy
import br.com.ressonancia.core.playtest.JourneyPlaytestHarness.OwnedPolicy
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
 * 0.7.0 Etapa 1, Passo 4 (B13 / §12): medição pareada do 5.0-J.4 (kit base novo) contra o 5.0-J.2 em `nov+bot` (duas orientações) e `bot+bot`,
 * com ≥ 1.000 pares por luta, mais o estudo isolado do Clamor no lugar da Investida e o estudo CE-8 do Exílio da Troca Equivalente Ouro.
 *
 * Opt-in: execute com `J4_MEASURE=1`. Escreve `<raiz>/entregas/evidencias-0.7.0/etapa-1-medicao.md`.
 * É SIMULAÇÃO (perfis heurísticos e bot `bridge-8-utilidade`), não partida com pessoas.
 */
class J4MeasurementHarness {
    @Test
    fun runJ4BaselineAndStudies() {
        assumeTrue("Medição J.4 é opt-in: defina ${J4Measure.ENV}=1", System.getenv(J4Measure.ENV) == "1")
        J4Measure.runAll()
    }
}

private object J4Measure {
    const val ENV = "J4_MEASURE"
    private val j2 = RulesetCatalogue.rulesetJ2
    private val j4 = RulesetCatalogue.rulesetJ4
    private val threads = Runtime.getRuntime().availableProcessors().coerceIn(1, 8)

    private data class EncounterSpec(
        val key: String,
        val kindPt: String,
        val targetPt: String,
        val targetLo: Double,
        val targetHi: Double,
        val enemies: List<EnemyKind>,
        val level: Int,
        val bossCharge: Int
    )

    private val encounters = listOf(
        EncounterSpec("vila", "Comum (Vila)", "3–5", 3.0, 5.0, listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), 1, 0),
        EncounterSpec("rastros", "Comum (Rastros)", "3–5", 3.0, 5.0, listOf(EnemyKind.SENTINELA_LASCA, EnemyKind.ECO_LOBO), 1, 0),
        EncounterSpec("caravana", "Comum (Caravana)", "3–5", 3.0, 5.0, listOf(EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO, EnemyKind.ECO_LOBO), 2, 0),
        EncounterSpec("sentinela", "Elite (Sentinela Ancestral)", "4–6", 4.0, 6.0, listOf(EnemyKind.SENTINELA_ANCESTRAL, EnemyKind.ECO_LOBO), 4, 1),
        EncounterSpec("kael", "Chefe (Kael)", "6–8", 6.0, 8.0, listOf(EnemyKind.KAEL), 5, JourneyBalance.KAEL_BASE_OPENING_CHARGE)
    )

    private val duos: List<Pair<String, Pair<Profile, Profile>>> = listOf(
        "bot+bot" to (Profile.BOT_UTILITY to Profile.BOT_UTILITY),
        "nov(R)+bot(I)" to (Profile.NOVATO to Profile.BOT_UTILITY),
        "bot(R)+nov(I)" to (Profile.BOT_UTILITY to Profile.NOVATO)
    )

    private data class FightStat(
        val turns: Int,
        val defeat: Boolean,
        val victory: Boolean,
        val hpLossPct: Double,
        val rhenDmg: Int,
        val ilsaDmg: Int,
        val resDmg: Int,
        val exiledTrocaGold: Int,
        val playedTrocaGold: Int
    )

    private data class Ci(val mean: Double, val lo: Double, val hi: Double) {
        fun fmt(d: Int = 2) = "${f(mean, d)} [${f(lo, d)}; ${f(hi, d)}]"
    }

    private fun f(x: Double, d: Int = 2): String = "%.${d}f".format(Locale.ROOT, x).replace('.', ',')
    private fun pct(num: Int, den: Int, d: Int = 1): String = "${f(100.0 * num / den.coerceAtLeast(1), d)}% ($num/$den)"

    private fun ci(d: DoubleArray): Ci {
        val mean = d.average()
        val sd = if (d.size > 1) sqrt(d.sumOf { (it - mean) * (it - mean) } / (d.size - 1)) else 0.0
        val se = sd / sqrt(d.size.toDouble())
        return Ci(mean, mean - 1.96 * se, mean + 1.96 * se)
    }

    private fun planOne(profile: Profile, state: CombatState, hero: HeroId, config: RulesetConfig, rnd: Random): HeroTurnPlan =
        if (profile == Profile.BOT_UTILITY && !state.hero(hero).isFallen) UtilityBotPlanner.plan(state, hero, config = config)
        else PlayerProfiles.plan(profile, state, hero, config, rnd)

    private fun planTurn(state: CombatState, pair: Pair<Profile, Profile>, config: RulesetConfig, rnd: Random): Pair<HeroTurnPlan, HeroTurnPlan> {
        val prof = mapOf(HeroId.RHEN to pair.first, HeroId.ILSA to pair.second)
        val bots = prof.filterValues { it.isBot }.keys
        val first = if (bots.size == 1) bots.first().partner() else state.initiative
        val second = first.partner()
        var s = state.copy(planRhen = HeroTurnPlan(HeroId.RHEN), planIlsa = HeroTurnPlan(HeroId.ILSA))
        val p1 = planOne(prof.getValue(first), s, first, config, rnd)
        s = s.updatePlan(first) { HeroTurnPlan(first, pings = p1.pings, promotionRequest = p1.promotionRequest, isConfirmed = true) }
        val p2 = planOne(prof.getValue(second), s, second, config, rnd)
        return if (first == HeroId.RHEN) p1 to p2 else p2 to p1
    }

    private fun setupEncounter(enc: EncounterSpec, seed: Long, config: RulesetConfig, deck: DeckSelection): CombatState {
        val rhenMax = 80 + (enc.level - 1) * JourneyBalance.RHEN_HP_PER_LEVEL
        val ilsaMax = 60 + (enc.level - 1) * JourneyBalance.ILSA_HP_PER_LEVEL
        val mods = JourneyBalance.modifiersFor(enc.level, emptyList(), rhenMax, ilsaMax, eraId = EraCatalogue.PRESENTE)
        val cfg = JourneyBalance.deriveConfig(config, mods)
        return GameEngine.setupCombat(
            combatId = "m_${enc.key}_$seed",
            attemptId = "a1",
            seed = seed,
            enemiesToSpawn = enc.enemies,
            bossOpeningCharge = enc.bossCharge,
            config = cfg,
            deck = deck
        ).copy(modifiers = mods)
    }

    private fun runFight(start: CombatState, pair: Pair<Profile, Profile>, seed: Long): FightStat {
        val cfg = RulesetCatalogue.configFor(start)
        val rnd = Random(seed)
        var state = start
        var turns = 0
        var rhenDmg = 0
        var ilsaDmg = 0
        var resDmg = 0
        var exiledTrocaGold = 0
        var playedTrocaGold = 0
        while (state.phase == CombatPhase.PLANNING && turns < CoopPlaytestHarness.TURN_CAP) {
            val (pr, pi) = planTurn(state, pair, cfg, rnd)
            val res = GameEngine.resolveTurn(
                state, pr, pi, "meas_${start.combatId}_${turns}",
                autoDiscardExcessForHeroes = setOf(HeroId.RHEN, HeroId.ILSA), config = cfg
            )
            turns++
            for (e in res.events) {
                if (e is CombatDomainEvent.DamageDealtToEnemy) {
                    val raw = e.hpLost + e.absorbedByGuard
                    when {
                        e.isResonance -> resDmg += raw
                        e.sourceHeroId == HeroId.RHEN -> rhenDmg += raw
                        e.sourceHeroId == HeroId.ILSA -> ilsaDmg += raw
                    }
                }
                if (e is CombatDomainEvent.ActionExecuted && e.verb == ActionVerb.PLAY &&
                    e.abilityId == CardAbilityId.TROCA_EQUIVALENTE && e.resolvedRank == CardRank.GOLD
                ) playedTrocaGold++
                if (e is CombatDomainEvent.StackExiled && e.abilityId == CardAbilityId.TROCA_EQUIVALENTE) exiledTrocaGold++
            }
            state = res.nextState
        }
        val maxTotal = (start.rhen.maxHp + start.ilsa.maxHp).toDouble()
        val hpLoss = ((start.rhen.hp - state.rhen.hp).coerceAtLeast(0) + (start.ilsa.hp - state.ilsa.hp).coerceAtLeast(0)) * 100.0 / maxTotal
        return FightStat(
            turns = turns,
            defeat = state.phase == CombatPhase.DEFEAT,
            victory = state.phase == CombatPhase.VICTORY,
            hpLossPct = hpLoss,
            rhenDmg = rhenDmg,
            ilsaDmg = ilsaDmg,
            resDmg = resDmg,
            exiledTrocaGold = exiledTrocaGold,
            playedTrocaGold = playedTrocaGold
        )
    }

    private fun runBatch(
        pairs: Int,
        enc: EncounterSpec,
        duo: Pair<Profile, Profile>,
        armAConfig: RulesetConfig,
        armADeck: DeckSelection,
        armBConfig: RulesetConfig,
        armBDeck: DeckSelection,
        mutateState: ((CombatState) -> CombatState)? = null
    ): List<Pair<FightStat, FightStat>> {
        val pool = Executors.newFixedThreadPool(threads)
        try {
            val chunk = ((pairs + threads - 1) / threads).coerceAtLeast(1)
            val ranges = (1..pairs).chunked(chunk)
            val futures = ranges.map { slice ->
                pool.submit(Callable {
                    slice.map { s ->
                        val seed = s.toLong()
                        var stA = setupEncounter(enc, seed, armAConfig, armADeck)
                        var stB = setupEncounter(enc, seed, armBConfig, armBDeck)
                        if (mutateState != null) {
                            stA = mutateState(stA)
                            stB = mutateState(stB)
                        }
                        runFight(stA, duo, seed) to runFight(stB, duo, seed)
                    }
                })
            }
            return futures.flatMap { it.get() }
        } finally {
            pool.shutdown()
        }
    }

    fun projectRoot(): File {
        var dir: File? = File(J4Measure::class.java.protectionDomain.codeSource.location.toURI()).absoluteFile
        while (dir != null) {
            if (File(dir, "AGENTS.md").isFile && File(dir, "android").isDirectory) return dir
            dir = dir.parentFile
        }
        error("raiz do projeto não encontrada")
    }

    fun runAll() {
        val n = System.getenv("J4_MEASURE_SEEDS")?.toIntOrNull() ?: 1000
        require(n >= 1000) { "O contrato exige >= 1.000 pares por luta (recebido: $n)" }

        val outFile = File(projectRoot(), "entregas/evidencias-0.7.0/etapa-1-medicao.md").apply { parentFile.mkdirs() }
        val md = StringBuilder()
        val tStart = System.nanoTime()

        md.appendLine("# Medição do ruleset 5.0-J.4 — Etapa 1 (0.7.0)")
        md.appendLine()
        md.appendLine("- Natureza: **simulação pareada** com perfis heurísticos (`PlayerProfiles.NOVATO`, bot `bridge-8-utilidade`); não equivale a playtest humano.")
        md.appendLine("- Escala: **$n pares por luta** (mesma semente e estado inicial por par entre os braços).")
        md.appendLine("- Metas do projeto (contrato Etapa 1): comuns **3–5** turnos, elite **4–6** turnos, Kael **6–8** turnos.")
        md.appendLine()

        // 1) J.4 kit base vs J.2 kit base
        md.appendLine("## 1. Kit base 5.0-J.4 contra 5.0-J.2 ($n pares por luta)")
        md.appendLine()
        val deckJ2 = DeckSelection.default()
        val deckJ4 = DeckSelection.defaultFor(j4)

        var anyOutsideTarget = false
        for ((duoName, duoPair) in duos) {
            md.appendLine("### Dupla `$duoName`")
            md.appendLine()
            md.appendLine("| Luta | Meta | Turnos J.2 | Turnos J.4 | Δ Turnos [IC95] | Derrota J.2 | Derrota J.4 | Δ Derrota pp [IC95] | Dano Rhen (J.2 → J.4) | Dano Ilsa (J.2 → J.4) | Na meta? |")
            md.appendLine("|---|---|---|---|---|---|---|---|---|---|---|")
            for (enc in encounters) {
                val res = runBatch(n, enc, duoPair, j2, deckJ2, j4, deckJ4)
                val t2 = res.map { it.first.turns.toDouble() }.average()
                val t4 = res.map { it.second.turns.toDouble() }.average()
                val dT = ci(DoubleArray(res.size) { (res[it].second.turns - res[it].first.turns).toDouble() })
                val def2 = res.count { it.first.defeat }
                val def4 = res.count { it.second.defeat }
                val dDef = ci(DoubleArray(res.size) { 100.0 * ((if (res[it].second.defeat) 1 else 0) - (if (res[it].first.defeat) 1 else 0)) })
                val rhen2 = res.map { it.first.rhenDmg.toDouble() }.average()
                val rhen4 = res.map { it.second.rhenDmg.toDouble() }.average()
                val ilsa2 = res.map { it.first.ilsaDmg.toDouble() }.average()
                val ilsa4 = res.map { it.second.ilsaDmg.toDouble() }.average()
                val inTarget = t4 in enc.targetLo..enc.targetHi
                if (duoName == "bot+bot" && !inTarget) anyOutsideTarget = true
                val targetMark = if (inTarget) "SIM" else "FORA (${f(t4, 2)})"
                md.appendLine(
                    "| ${enc.kindPt} | ${enc.targetPt} | ${f(t2)} | ${f(t4)} | ${dT.fmt(2)} | ${pct(def2, n)} | ${pct(def4, n)} | ${dDef.fmt(1)} | " +
                        "${f(rhen2, 1)} → ${f(rhen4, 1)} | ${f(ilsa2, 1)} → ${f(ilsa4, 1)} | $targetMark |"
                )
            }
            md.appendLine()
        }

        // 2) Isolamento: Clamor da Forja no lugar da Investida Rubra (ambos dentro do 5.0-J.4)
        md.appendLine("## 2. Clamor da Forja no lugar da Investida Rubra (efeito isolado em 5.0-J.4, $n pares por luta)")
        md.appendLine()
        val deckJ4WithInvestida = deckJ4.with(HeroId.RHEN, listOf(CardAbilityId.GOLPE_DE_FORJA, CardAbilityId.MURALHA_RUBRA, CardAbilityId.INVESTIDA_RUBRA))
        for ((duoName, duoPair) in duos) {
            md.appendLine("### `$duoName` — J.4 com `investida_rubra` (controle) vs J.4 com `clamor_da_forja` (kit base)")
            md.appendLine()
            md.appendLine("| Luta | Dano Rhen (Investida → Clamor) | Δ Rhen [IC95] | Dano Ilsa (Investida → Clamor) | Δ Parceiro [IC95] | Δ Turnos [IC95] | Derrota (Inv → Clamor) |")
            md.appendLine("|---|---|---|---|---|---|---|")
            for (enc in encounters) {
                val res = runBatch(n, enc, duoPair, j4, deckJ4WithInvestida, j4, deckJ4)
                val rA = res.map { it.first.rhenDmg.toDouble() }.average()
                val rB = res.map { it.second.rhenDmg.toDouble() }.average()
                val dR = ci(DoubleArray(res.size) { (res[it].second.rhenDmg - res[it].first.rhenDmg).toDouble() })
                val iA = res.map { it.first.ilsaDmg.toDouble() }.average()
                val iB = res.map { it.second.ilsaDmg.toDouble() }.average()
                val dI = ci(DoubleArray(res.size) { (res[it].second.ilsaDmg - res[it].first.ilsaDmg).toDouble() })
                val dT = ci(DoubleArray(res.size) { (res[it].second.turns - res[it].first.turns).toDouble() })
                val defA = res.count { it.first.defeat }
                val defB = res.count { it.second.defeat }
                md.appendLine(
                    "| ${enc.kindPt} | ${f(rA, 1)} → ${f(rB, 1)} | ${dR.fmt(1)} | ${f(iA, 1)} → ${f(iB, 1)} | ${dI.fmt(1)} | ${dT.fmt(2)} | ${pct(defA, n)} → ${pct(defB, n)} |"
                )
            }
            md.appendLine()
        }

        // 3) Estudo CE-8: Exílio da Troca Equivalente Ouro
        md.appendLine("## 3. Estudo CE-8: Exílio da Troca Equivalente Ouro ($n pares com `troca_equivalente` no deck)")
        md.appendLine()
        val deckTroca = deckJ4.with(HeroId.ILSA, listOf(CardAbilityId.AGULHA_DE_CRISTAL, CardAbilityId.TROCA_EQUIVALENTE, CardAbilityId.VEU_ESPELHADO))
        val noExileTrocaDef = RulesetCatalogue.cardDefinition(CardAbilityId.TROCA_EQUIVALENTE, j4).let { d ->
            d.copy(ranks = d.ranks + (CardRank.GOLD to d.spec(CardRank.GOLD).copy(exilesEntireStackOnPlay = false)))
        }
        val j4TrocaNoExile = j4.copy(cardOverrides = j4.cardOverrides + (CardAbilityId.TROCA_EQUIVALENTE to noExileTrocaDef))

        // Arm 3a: jornadas/lutas naturais (sentinela e kael a partir da pilha inicial Bronze)
        // Arm 3b: condição focada de Ouro na mão inicial da Ilsa (troca 3 cópias de troca_equivalente por 1 pilha Ouro na mão inicial)
        fun seedGoldTrocaInHand(s: CombatState): CombatState {
            val allCards = (s.ilsa.hand.flatMap { it.members } + s.ilsa.drawPile)
                .filter { it.abilityId == CardAbilityId.TROCA_EQUIVALENTE }
                .take(3)
            if (allCards.size < 3) return s
            val goldStack = HandStack(CardAbilityId.TROCA_EQUIVALENTE, CardType.INSPIRATION, CardRank.GOLD, allCards)
            val pickedIds = allCards.map { it.id }.toSet()
            val cleanedHand = s.ilsa.hand.mapNotNull { st ->
                val rem = st.members.filterNot { it.id in pickedIds }
                when {
                    rem.isEmpty() -> null
                    rem.size == st.members.size -> st
                    else -> st.copy(rank = if (rem.size == 1) CardRank.BRONZE else CardRank.SILVER, members = rem)
                }
            }
            val cleanedDraw = s.ilsa.drawPile.filterNot { it.id in pickedIds }
            val nextHand = (listOf(goldStack) + cleanedHand).take(s.ilsa.hand.size.coerceAtLeast(1))
            val overflowToDraw = (listOf(goldStack) + cleanedHand).drop(nextHand.size).flatMap { it.members }
            return s.copy(ilsa = s.ilsa.copy(hand = nextHand, drawPile = overflowToDraw + cleanedDraw))
        }

        md.appendLine("| Cenário (`bot+bot`) | Exílios Ouro (com Exílio) | Sem Exílio (turnos) | Com Exílio (turnos) | Δ Turnos [IC95] | Sem Exílio (derrota) | Com Exílio (derrota) | Δ Derrota pp [IC95] |")
        md.appendLine("|---|---|---|---|---|---|---|---|")
        val ce8Cases: List<Triple<String, EncounterSpec, ((CombatState) -> CombatState)?>> = listOf(
            Triple("Natural — Elite (Sentinela)", encounters[3], null),
            Triple("Natural — Chefe (Kael)", encounters[4], null),
            Triple("Foco Ouro na mão inicial — Elite (Sentinela)", encounters[3], ::seedGoldTrocaInHand),
            Triple("Foco Ouro na mão inicial — Chefe (Kael)", encounters[4], ::seedGoldTrocaInHand)
        )
        for ((label, enc, mutator) in ce8Cases) {
            val res = runBatch(n, enc, Profile.BOT_UTILITY to Profile.BOT_UTILITY, j4TrocaNoExile, deckTroca, j4, deckTroca, mutator)
            val exiles = res.sumOf { it.second.exiledTrocaGold }
            val playsA = res.sumOf { it.first.playedTrocaGold }
            val tA = res.map { it.first.turns.toDouble() }.average()
            val tB = res.map { it.second.turns.toDouble() }.average()
            val dT = ci(DoubleArray(res.size) { (res[it].second.turns - res[it].first.turns).toDouble() })
            val defA = res.count { it.first.defeat }
            val defB = res.count { it.second.defeat }
            val dDef = ci(DoubleArray(res.size) { 100.0 * ((if (res[it].second.defeat) 1 else 0) - (if (res[it].first.defeat) 1 else 0)) })
            md.appendLine(
                "| $label | $exiles (controle jogou Ouro $playsA×) | ${f(tA)} | ${f(tB)} | ${dT.fmt(3)} | ${pct(defA, n)} | ${pct(defB, n)} | ${dDef.fmt(2)} |"
            )
        }
        md.appendLine()

        // 4) Jornadas completas World 1 J.2 vs J.4 (bot+bot, Provas ligadas)
        md.appendLine("## 4. Jornadas completas do Primeiro Mundo (Provas on, `bot+bot`, $n sementes pareadas)")
        md.appendLine()
        val journeySeeds = 1L..n
        fun runWorldJourneys(cfg: RulesetConfig): List<Pair<JourneyPlaytestHarness.JourneyResult, Map<String, Pair<Int, Int>>>> {
            val sc = JourneyPlaytestHarness.Scenario(
                Profile.BOT_UTILITY to Profile.BOT_UTILITY,
                GameMode.SOLO_BOT,
                DeckPolicy.DEFAULT,
                OwnedPolicy.BASE,
                seedLabel = "j4_measure_world1"
            )
            val pool = Executors.newFixedThreadPool(threads)
            try {
                return journeySeeds.chunked(((n + threads - 1) / threads).coerceAtLeast(1)).map { slice ->
                    pool.submit(Callable {
                        slice.map { seed ->
                            val dmg = mutableMapOf<String, Pair<Int, Int>>()
                            val r = JourneyPlaytestHarness.runJourney(
                                seed = seed,
                                scenario = sc,
                                definition = JourneyCatalogue.world1,
                                provas = true,
                                config = cfg,
                                onTurn = { act, key, attempt, _, ev ->
                                    val k = "$act/$key/$attempt"
                                    val cur = dmg[k] ?: (0 to 0)
                                    var dr = 0; var di = 0
                                    for (e in ev) if (e is CombatDomainEvent.DamageDealtToEnemy && !e.isResonance) {
                                        if (e.sourceHeroId == HeroId.RHEN) dr += e.hpLost + e.absorbedByGuard
                                        else if (e.sourceHeroId == HeroId.ILSA) di += e.hpLost + e.absorbedByGuard
                                    }
                                    dmg[k] = (cur.first + dr) to (cur.second + di)
                                }
                            )
                            r to dmg
                        }
                    })
                }.flatMap { it.get() }
            } finally {
                pool.shutdown()
            }
        }
        val j2World = runWorldJourneys(j2)
        val j4World = runWorldJourneys(j4)
        val c2 = j2World.count { it.first.completed }
        val c4 = j4World.count { it.first.completed }
        val turnsJ2 = j2World.map { it.first.combats.sumOf { c -> c.turns }.toDouble() }.average()
        val turnsJ4 = j4World.map { it.first.combats.sumOf { c -> c.turns }.toDouble() }.average()
        val viol2 = j2World.sumOf { it.first.violations.size }
        val viol4 = j4World.sumOf { it.first.violations.size }
        md.appendLine("- Conclusão da jornada ($n sementes): J.2 = ${pct(c2, n)} | J.4 = ${pct(c4, n)}.")
        md.appendLine("- Turnos médios acumulados por jornada: J.2 = ${f(turnsJ2)} | J.4 = ${f(turnsJ4)}.")
        md.appendLine("- Violações de invariante: J.2 = $viol2 | J.4 = $viol4.")
        md.appendLine()
        md.appendLine("Tempo total da medição: ${f((System.nanoTime() - tStart) / 1e9, 1)} s.")
        md.appendLine("Nota: `bot+bot` fora de alguma meta? **$anyOutsideTarget**.")
        outFile.writeText(md.toString())
        println(md)
    }
}
