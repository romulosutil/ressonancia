package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.DeckSelection
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.OverloadCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.playtest.SidegradeParity.Duo
import br.com.ressonancia.core.playtest.SidegradeParity.Era
import br.com.ressonancia.core.playtest.SidegradeParity.f
import br.com.ressonancia.core.rules.ComputedHit
import br.com.ressonancia.core.rules.GameEngine
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.util.concurrent.Callable
import java.util.concurrent.Executors

/**
 * 0.6.0 Etapa 9, Passo 2 (B9.11): os casos-limite da §7.1 que existem no primeiro lote de Voltéria, num braço próprio fora dos pares.
 * Opt-in: `SIDEGRADE_LIMIT=1` (sementes em `SIDEGRADE_LIMIT_SEEDS`, padrão 3.000 por dupla; `SIDEGRADE_THREADS`). Grava
 * `entregas/evidencias-0.6.0/etapa-9-medicao/casos-limite.md`.
 *
 * Regra de ouro 3: o teórico NÃO é uma conta escrita aqui. Ele sai de [GameEngine.previewCardHitAgainstEnemy] (a mesma função da
 * resolução) num estado montado no teste, com cada modificador no máximo que a jornada permite; os números do catálogo aparecem ao lado só
 * para leitura. O observado é lido dos eventos e do estado do motor ao longo de jornadas reais de Voltéria (sem Provas, Crônica vazia).
 */
class SidegradeLimitCasesHarness {
    @Test
    fun limitCases() {
        assumeTrue("casos-limite são opt-in: defina SIDEGRADE_LIMIT=1", System.getenv("SIDEGRADE_LIMIT") == "1")
        val seeds = System.getenv("SIDEGRADE_LIMIT_SEEDS")?.toIntOrNull() ?: 3000
        val threads = System.getenv("SIDEGRADE_THREADS")?.toIntOrNull() ?: Runtime.getRuntime().availableProcessors()
        val result = SidegradeLimitCases.observe(seeds, threads)
        SidegradeLimitCases.write(result)
        check(result.violations.isEmpty()) { "violações: ${result.violations.take(3)}" }
        check(result.loans.isEmpty()) { "empréstimos no braço dos casos-limite: ${result.loans.take(3)}" }
    }
}

object SidegradeLimitCases {
    private val j2: RulesetConfig get() = SidegradeParity.config

    /** O deck montado para o combo: Rhen com Canhão + Fornalha; Ilsa com Fio + Sentença + Prisão (as três fontes de Estilhaçar); a Alvorada. */
    val comboDeck = DeckSelection(
        mapOf(
            HeroId.RHEN to listOf(CardAbilityId.CANHAO_DE_FORJA, CardAbilityId.FORNALHA_AZUL, CardAbilityId.INVESTIDA_RUBRA),
            HeroId.ILSA to listOf(CardAbilityId.PRISAO_CRISTAL, CardAbilityId.FIO_CONDUTOR, CardAbilityId.SENTENCA_EM_CONTAGEM)
        ),
        CardAbilityId.ALVORADA_DUPLA
    )

    /** As bênçãos que tocam o pico (B9.11). Uma jornada escolhe uma bênção em cada um dos 4 níveis antes do ato 5: as 4 cabem juntas. */
    val damagePerks = listOf(JourneyPerkId.DANO_RHEN, JourneyPerkId.DANO_DUPLA, JourneyPerkId.ESTILHACAR_FORTE, JourneyPerkId.DUPLA_GELO_E_BRASA)

    // ------------------------------------------------------------------ teórico (função de dano do motor)

    data class Mods(
        val fornalha: Boolean = false, val fio: Boolean = false, val shatter: Boolean = false, val brasa: Boolean = false,
        val overload: Boolean = false, val perks: Set<JourneyPerkId> = emptySet()
    ) {
        fun labelPt(): String = listOfNotNull(
            "Fornalha Ouro".takeIf { fornalha }, "Fio Ouro".takeIf { fio }, "Estilhaçar".takeIf { shatter },
            "Brasa Crescente no máximo".takeIf { brasa }, "Sobrecarga".takeIf { overload }
        ).plus(perks.sortedBy { it.ordinal }.map { "bênção ${it.code}" }).joinToString(" + ").ifEmpty { "nenhum" }
    }

    /**
     * O golpe do Canhão de Forja Ouro de Rhen na Aurora Perpétua (ato 5 de Voltéria, nível 5, com 20 de Guarda) com [m], calculado por
     * [GameEngine.previewCardHitAgainstEnemy]. O estado só arma o que cada modificador pede (o bônus da Fornalha e do Fio no herói, o
     * Estilhaçar no alvo, as Centelhas da Brasa, o turno de Sobrecarga e os gatilhos das bênçãos); a conta é a do motor.
     */
    fun theoreticalHit(m: Mods): ComputedHit {
        val mods = JourneyBalance.modifiersFor(5, m.perks, 999, 999, eraId = EraCatalogue.FUTURO_VOLTERIA)
        val cfg = JourneyBalance.deriveConfig(j2, mods)
        val canhao = RulesetCatalogue.cardDefinition(CardAbilityId.CANHAO_DE_FORJA, cfg)
        val card = PhysicalCard("rhen_canhao_limite", HeroId.RHEN, CardAbilityId.CANHAO_DE_FORJA, canhao.cardType)
        val stack = HandStack(CardAbilityId.CANHAO_DE_FORJA, canhao.cardType, CardRank.GOLD, listOf(card))
        val base = GameEngine.setupCombat("limite", "a1", 7L, listOf(EnemyKind.AURORA_PERPETUA), config = cfg, deck = comboDeck)
        val aurora = base.enemies.single().copy(
            guard = 20, hasShatter = m.shatter,
            followupArmed = JourneyPerkId.DUPLA_GELO_E_BRASA in m.perks
        )
        val sparks = cfg.rhenBrasaMaxPct / maxOf(1, cfg.rhenBrasaPctPerSpark)
        val state = base.copy(
            modifiers = mods,
            overloadThisTurn = m.overload,
            rhen = base.rhen.copy(
                hand = listOf(stack), careerSparksGained = if (m.brasa) sparks else 0,
                nextAttackBonusFixed = if (m.fio) RulesetCatalogue.cardDefinition(CardAbilityId.FIO_CONDUTOR, cfg).spec(CardRank.GOLD).rhenNextAttackBonusFixed else 0
            ),
            selfNextAttackBonusFixed = if (m.fornalha)
                mapOf(HeroId.RHEN to RulesetCatalogue.cardDefinition(CardAbilityId.FORNALHA_AZUL, cfg).spec(CardRank.GOLD).selfNextAttackBonusFixed) else emptyMap(),
            perkTriggers = base.perkTriggers.copy(
                grudgeArmed = JourneyPerkId.DANO_RHEN in m.perks,
                hitsTurn = base.turnNumber,
                firstHitterByEnemy = if (JourneyPerkId.DANO_DUPLA in m.perks) mapOf(aurora.instanceId to HeroId.ILSA) else emptyMap()
            ),
            enemies = listOf(aurora)
        )
        return GameEngine.previewCardHitAgainstEnemy(state, HeroId.RHEN, stack, aurora, RulesetCatalogue.configFor(state))
            ?: error("o Canhão Ouro não deu golpe na prévia")
    }

    /** A escada (a) da §7.1: cada modificador somado ao anterior. */
    fun ladder(): List<Mods> {
        var m = Mods()
        val out = mutableListOf(m)
        m = m.copy(fornalha = true); out += m
        m = m.copy(fio = true); out += m
        m = m.copy(shatter = true); out += m
        m = m.copy(brasa = true); out += m
        m = m.copy(overload = true); out += m
        m = m.copy(perks = damagePerks.toSet()); out += m
        return out
    }

    /** Todos os subconjuntos das 4 bênçãos, com e sem a Brasa no máximo (o resto no máximo): o melhor conjunto sai da função do motor. */
    fun perkSubsets(brasa: Boolean): List<Pair<Mods, ComputedHit>> = (0 until (1 shl damagePerks.size)).map { mask ->
        val perks = damagePerks.filterIndexed { i, _ -> mask and (1 shl i) != 0 }.toSet()
        val m = Mods(fornalha = true, fio = true, shatter = true, brasa = brasa, overload = true, perks = perks)
        m to theoreticalHit(m)
    }

    // ------------------------------------------------------------------ observado (jornadas reais)

    data class Pending(val source: String, val turn: Int)

    class Observer {
        var turns = 0L; var canhaoGoldPlays = 0L; var canhaoGoldHits = 0L
        var peakRaw = 0; var peakReceived = 0; var peakApplied = 0
        val rawHistogram = sortedMapOf<Int, Long>()
        /** (b) por fonte do Estilhaçar: aplicados, golpes do Canhão Ouro com ele (mesmo turno / turno seguinte ou depois), pico e histograma. */
        val applied = sortedMapOf<String, Long>()
        val comboHits = sortedMapOf<String, Long>()
        val comboSameTurn = sortedMapOf<String, Long>()
        val comboPeakRaw = sortedMapOf<String, Int>()
        val comboPeakReceived = sortedMapOf<String, Int>()
        val comboPeakApplied = sortedMapOf<String, Int>()
        val comboHistogram = sortedMapOf<String, java.util.TreeMap<Int, Long>>()
        /** Divergências entre o Estilhaçar pendente que o observador acompanha e o do estado do motor no início do turno (esperado 0). */
        var syncMismatches = 0L

        fun merge(o: Observer) {
            turns += o.turns; canhaoGoldPlays += o.canhaoGoldPlays; canhaoGoldHits += o.canhaoGoldHits
            peakRaw = maxOf(peakRaw, o.peakRaw); peakReceived = maxOf(peakReceived, o.peakReceived); peakApplied = maxOf(peakApplied, o.peakApplied)
            o.rawHistogram.forEach { (k, v) -> rawHistogram.merge(k, v, Long::plus) }
            o.applied.forEach { (k, v) -> applied.merge(k, v, Long::plus) }
            o.comboHits.forEach { (k, v) -> comboHits.merge(k, v, Long::plus) }
            o.comboSameTurn.forEach { (k, v) -> comboSameTurn.merge(k, v, Long::plus) }
            o.comboPeakRaw.forEach { (k, v) -> comboPeakRaw.merge(k, v) { a, b -> maxOf(a, b) } }
            o.comboPeakReceived.forEach { (k, v) -> comboPeakReceived.merge(k, v) { a, b -> maxOf(a, b) } }
            o.comboPeakApplied.forEach { (k, v) -> comboPeakApplied.merge(k, v) { a, b -> maxOf(a, b) } }
            o.comboHistogram.forEach { (k, h) -> val t = comboHistogram.getOrPut(k) { java.util.TreeMap() }; h.forEach { (x, n) -> t.merge(x, n, Long::plus) } }
            syncMismatches += o.syncMismatches
        }

        private fun label(ability: CardAbilityId?, rank: CardRank?): String =
            "${ability?.let { RulesetCatalogue.cardDefinitionOrNull(it)?.namePt } ?: "?"} ${rank?.displayName ?: "?"}"

        /**
         * Um turno de uma luta: [pending] é o Estilhaçar pendente por inimigo daquela luta (atravessa os turnos: o da Sentença nasce no fim
         * do turno e vale no seguinte). No início do turno ele é conferido contra o estado do motor ([before]).
         */
        fun observe(pending: MutableMap<String, Pending>, before: CombatState, ev: List<CombatDomainEvent>) {
            turns++
            for (e in before.enemies) {
                if (e.hasShatter && e.instanceId !in pending) { syncMismatches++; pending[e.instanceId] = Pending("anterior (fonte não vista)", before.turnNumber - 1) }
                if (!e.hasShatter && pending.remove(e.instanceId) != null) syncMismatches++
            }
            var lastSource = "?"
            var play: CombatDomainEvent.ActionExecuted? = null
            var playIsAttack = false
            var awaitingFirst = false
            for (e in ev) when (e) {
                is CombatDomainEvent.ActionExecuted -> {
                    play = e.takeIf { it.verb == ActionVerb.PLAY }
                    awaitingFirst = play != null
                    playIsAttack = play?.abilityId?.let { RulesetCatalogue.cardDefinitionOrNull(it)?.cardType } == CardType.ATTACK
                    if (play != null) lastSource = label(play.abilityId, play.resolvedRank)
                    if (play?.abilityId == CardAbilityId.CANHAO_DE_FORJA && play.resolvedRank == CardRank.GOLD) canhaoGoldPlays++
                }
                is CombatDomainEvent.DelayedStrikeDetonated -> {
                    play = null; awaitingFirst = false; playIsAttack = false
                    lastSource = "golpe adiado: ${e.sourceLabelPt}"
                }
                is CombatDomainEvent.StatusAppliedToEnemy -> if (e.statusNamePt == "Estilhaçar") {
                    applied.merge(lastSource, 1L, Long::plus)
                    pending[e.enemyId] = Pending(lastSource, before.turnNumber)
                }
                is CombatDomainEvent.DamageDealtToEnemy -> if (!e.isReaction && !e.isResonance && play != null) {
                    val p = play
                    if (awaitingFirst && p.abilityId == CardAbilityId.CANHAO_DE_FORJA && p.resolvedRank == CardRank.GOLD) {
                        canhaoGoldHits++
                        rawHistogram.merge(e.rawDamage, 1L, Long::plus)
                        val appliedDmg = e.hpLost + e.absorbedByGuard
                        peakRaw = maxOf(peakRaw, e.rawDamage); peakReceived = maxOf(peakReceived, e.receivedDamage); peakApplied = maxOf(peakApplied, appliedDmg)
                        pending[e.targetEnemyId]?.let { pd ->
                            comboHits.merge(pd.source, 1L, Long::plus)
                            if (pd.turn == before.turnNumber) comboSameTurn.merge(pd.source, 1L, Long::plus)
                            comboPeakRaw.merge(pd.source, e.rawDamage) { a, b -> maxOf(a, b) }
                            comboPeakReceived.merge(pd.source, e.receivedDamage) { a, b -> maxOf(a, b) }
                            comboPeakApplied.merge(pd.source, appliedDmg) { a, b -> maxOf(a, b) }
                            comboHistogram.getOrPut(pd.source) { java.util.TreeMap() }.merge(e.rawDamage, 1L, Long::plus)
                        }
                    }
                    awaitingFirst = false
                    // O Estilhaçar vale para a próxima carta de Ataque no alvo: todo golpe de uma carta de Ataque o consome (regra do motor).
                    if (playIsAttack) pending.remove(e.targetEnemyId)
                }
                else -> Unit
            }
        }
    }

    class Result(val seeds: Int, val byDuo: Map<Duo, Observer>, val journeys: Int, val violations: List<String>, val loans: List<String>, val millis: Long)

    private fun runBlock(duo: Duo, start: Long, size: Int): Triple<Observer, List<String>, List<String>> {
        val settings = SidegradeParity.Settings(era = Era.VOLTERIA, duos = listOf(duo))
        val scenario = JourneyPlaytestHarness.Scenario(
            settings.pairOf(duo), duo.mode, JourneyPlaytestHarness.DeckPolicy.DEFAULT, JourneyPlaytestHarness.OwnedPolicy.BASE,
            deckOverride = comboDeck, ownedOverride = SidegradeParity.ownedFor(SidegradeParity.collectionPairs(Era.VOLTERIA)),
            seedLabel = "etapa9/limite/${duo.code}", forcedHumanHero = duo.humanHero
        )
        val obs = Observer()
        val violations = mutableListOf<String>()
        val loans = mutableListOf<String>()
        for (seed in start until start + size) {
            val pendingByFight = HashMap<String, MutableMap<String, Pending>>()
            val r = JourneyPlaytestHarness.runJourney(
                seed, scenario, definition = Era.VOLTERIA.definition, config = j2,
                onTurn = { act, key, attempt, before, ev -> obs.observe(pendingByFight.getOrPut("$act/$key/$attempt") { HashMap() }, before, ev) }
            )
            violations += r.violations
            r.finalAdventure.journey?.let { j ->
                val lent = HeroId.entries.flatMap { h -> j.loanedFor(h).map { "${h.name}:${it.code}" } } + j.loanedBridges.map { "ponte:${it.code}" }
                if (lent.isNotEmpty()) loans += "${duo.code}/seed=$seed: ${lent.joinToString(",")}"
            }
        }
        return Triple(obs, violations, loans)
    }

    fun observe(seeds: Int, threads: Int, duos: List<Duo> = listOf(Duo.NOV, Duo.COMP)): Result {
        val t0 = System.currentTimeMillis()
        val pool = Executors.newFixedThreadPool(maxOf(1, threads))
        try {
            val tasks = mutableListOf<Pair<Duo, Callable<Triple<Observer, List<String>, List<String>>>>>()
            for (duo in duos) {
                var s = 1L
                while (s <= seeds) {
                    val size = minOf(50L, seeds - s + 1).toInt(); val start = s
                    tasks += duo to Callable { runBlock(duo, start, size) }
                    s += size
                }
            }
            val futures = pool.invokeAll(tasks.map { it.second })
            val byDuo = linkedMapOf<Duo, Observer>()
            val violations = mutableListOf<String>(); val loans = mutableListOf<String>()
            for ((i, fut) in futures.withIndex()) {
                val (o, v, l) = fut.get()
                byDuo.getOrPut(tasks[i].first) { Observer() }.merge(o)
                violations += v; loans += l
            }
            return Result(seeds, byDuo, seeds * duos.size, violations, loans, System.currentTimeMillis() - t0)
        } finally {
            pool.shutdown()
        }
    }

    // ------------------------------------------------------------------ relatório

    private fun hitRow(m: Mods, h: ComputedHit) =
        "| ${m.labelPt()} | ${h.fixedBonusApplied} | ${h.offensivePctApplied}% | **${h.rawDamage}** | ${h.receivedDamage} | ${h.absorbedByGuard} | ${h.breakdownPt.joinToString("; ")} |"

    fun write(r: Result) {
        val root = SidegradeParity.projectRoot()
        val out = File(root, "entregas/evidencias-0.6.0/etapa-9-medicao").apply { mkdirs() }
        check(out.canonicalFile != SidegradeParityEvidence.legacyDir(root).canonicalFile)
        val cfg5 = JourneyBalance.deriveConfig(j2, JourneyBalance.modifiersFor(5, emptyList(), 999, 999, eraId = EraCatalogue.FUTURO_VOLTERIA))
        fun spec(c: CardAbilityId, rank: CardRank) = RulesetCatalogue.cardDefinition(c, cfg5).spec(rank)
        val canhao = spec(CardAbilityId.CANHAO_DE_FORJA, CardRank.GOLD)
        val sb = StringBuilder("# Casos-limite de Voltéria (B9.11)\n\n")
        sb.appendLine("Gerado em ${LocalDate.now()} por `SidegradeLimitCasesHarness` (`SIDEGRADE_LIMIT=1`). Ruleset `${j2.rulesetVersion}`. **Simulação, não partida com pessoas.** " +
            "O teórico sai da função de dano do motor (`GameEngine.previewCardHitAgainstEnemy`, a mesma da resolução) num estado montado no teste; nenhuma conta de dano foi escrita no harness (regra de ouro 3).")
        sb.appendLine()
        sb.appendLine("## 1 Números do catálogo (só para leitura)")
        sb.appendLine()
        sb.appendLine("- Canhão de Forja Ouro: `baseDamage` = ${canhao.baseDamage}, `removesGuardBeforeHit` = ${canhao.removesGuardBeforeHit}.")
        sb.appendLine("- Fornalha Azul Ouro: `selfNextAttackBonusFixed` = ${spec(CardAbilityId.FORNALHA_AZUL, CardRank.GOLD).selfNextAttackBonusFixed}. Fio Condutor Ouro: `rhenNextAttackBonusFixed` = ${spec(CardAbilityId.FIO_CONDUTOR, CardRank.GOLD).rhenNextAttackBonusFixed}.")
        sb.appendLine("- Tetos: `fixedBonusCap` = ${j2.fixedBonusCap}, `offensivePctCap` = ${j2.offensivePctCap}%.")
        sb.appendLine("- Estilhaçar: `shatterBonusPct` = ${j2.shatterBonusPct}% (com a bênção `estilhacar_forte`: ${JourneyBalance.PERK_SHATTER_BONUS_PCT}%).")
        sb.appendLine("- Brasa Crescente de Rhen: `rhenBrasaPctPerSpark` = ${j2.rhenBrasaPctPerSpark}% por Centelha ganha na luta, até `rhenBrasaMaxPct` = ${j2.rhenBrasaMaxPct}%.")
        sb.appendLine("- Sobrecarga (`rede_padrao`): +${OverloadCatalogue.STANDARD_ATTACK_BONUS_PCT}% no primeiro Ataque de cada herói no turno de Sobrecarga.")
        sb.appendLine("- Bênçãos de dano: `dano_rhen` +${JourneyBalance.PERK_GRUDGE_NEXT_ATTACK_PCT}% (Brasa Rancorosa, armada quando Rhen perde Vida); `dano_dupla` +${JourneyBalance.PERK_SECOND_HIT_SAME_TARGET_PCT}% (Martelo e Bigorna, segundo herói no mesmo alvo no turno); " +
            "`estilhacar_forte` (Estilhaçar ${JourneyBalance.PERK_SHATTER_BONUS_PCT}%); `dupla_gelo_e_brasa` +${JourneyBalance.PERK_FREEZE_FOLLOWUP_PCT}% (Ataque de Rhen num alvo que Ilsa congelou).")
        sb.appendLine()
        sb.appendLine("**O que é a \"Brasa 30%\" da §7.1.** Não é uma bênção (não há `JourneyPerkId` com esse nome): é a **Brasa Crescente** de Rhen, a passiva do herói, no máximo (`rhenBrasaMaxPct` = ${j2.rhenBrasaMaxPct}%, " +
            "${j2.rhenBrasaMaxPct / maxOf(1, j2.rhenBrasaPctPerSpark)} Centelhas ganhas na luta). Ela entra na mesma soma de % ofensivos (`DamageAndEffectsRules.addAttackerCardSources`). O teórico abaixo a usa.")
        sb.appendLine()
        sb.appendLine("## 2 (a) Pico teórico de uma ação do Canhão de Forja Ouro (Aurora Perpétua, ato 5, 20 de Guarda)")
        sb.appendLine()
        sb.appendLine("Escada: cada linha soma um modificador à anterior. Colunas = o que o motor devolveu (`ComputedHit`).")
        sb.appendLine()
        sb.appendLine("| modificadores | fixo aplicado | % aplicado | bruto | recebido | na Guarda | composição (motor) |")
        sb.appendLine("|---|---|---|---|---|---|---|")
        val ladder = ladder().map { it to theoreticalHit(it) }
        for ((m, h) in ladder) sb.appendLine(hitRow(m, h))
        sb.appendLine()
        val withBrasa = perkSubsets(true)
        val noBrasa = perkSubsets(false)
        val bestWith = withBrasa.maxOf { it.second.rawDamage }
        val bestNo = noBrasa.maxOf { it.second.rawDamage }
        val minimalNo = noBrasa.filter { it.second.rawDamage == bestNo }.minBy { it.first.perks.size }
        sb.appendLine("**Melhor conjunto de bênçãos** (os 16 subconjuntos de `dano_rhen`, `dano_dupla`, `estilhacar_forte`, `dupla_gelo_e_brasa`, todos pela função do motor, com Fornalha, Fio, Estilhaçar e Sobrecarga):")
        sb.appendLine()
        sb.appendLine("- Com a Brasa Crescente no máximo: o maior bruto é **$bestWith**, igual em ${withBrasa.count { it.second.rawDamage == bestWith }} de 16 conjuntos (inclusive nenhum): Brasa ${j2.rhenBrasaMaxPct}% + Estilhaçar ${j2.shatterBonusPct}% + Sobrecarga ${OverloadCatalogue.STANDARD_ATTACK_BONUS_PCT}% já passam do teto de ${j2.offensivePctCap}%, então nenhuma bênção sobe o pico.")
        sb.appendLine("- Sem a Brasa: o maior bruto é **$bestNo**; o menor conjunto que o alcança é ${minimalNo.first.perks.sortedBy { it.ordinal }.joinToString(", ") { "`${it.code}`" }.ifEmpty { "nenhum" }}. Por subconjunto: " +
            noBrasa.joinToString("; ") { (m, h) -> "{${m.perks.sortedBy { it.ordinal }.joinToString(",") { it.code }.ifEmpty { "—" }}} ${h.rawDamage}" } + ".")
        sb.appendLine("- As 4 bênçãos cabem na mesma jornada (uma por nível antes do ato 5, sorteadas de 3 em 3 entre as que faltam). A `dupla_gelo_e_brasa` contra a Aurora depende de Ilsa congelar o chefe; aqui o estado a arma só para o teto teórico.")
        sb.appendLine()
        sb.appendLine("O documento (§7.1) diz \"hoje teórico em `(32+15) × 2 = 94`\". Pela função do motor, com o catálogo vigente: **${ladder.last().second.rawDamage}** de bruto (recebido ${ladder.last().second.receivedDamage}; a Guarda sai antes do golpe).")
        sb.appendLine()
        sb.appendLine("## 3 Observado em jornadas de Voltéria (deck do combo)")
        sb.appendLine()
        sb.appendLine("Braço próprio, fora dos pares: Rhen com Canhão de Forja, Fornalha Azul e Investida Rubra; Ilsa com Prisão de Cristal, Fio Condutor e Sentença em Contagem; Ponte = Alvorada Dupla. " +
            "Coleção = a da rodada principal de Voltéria (sem empréstimos: ${r.loans.size}). ${r.seeds} jornadas por dupla, sem Provas, Crônica vazia, todas as lutas e tentativas; rótulo de seeds `etapa9/limite/<dupla>`. " +
            "Total ${r.journeys} jornadas em ${r.millis / 1000} s. Violações de invariante: ${r.violations.size}.")
        sb.appendLine()
        val theory = ladder.last().second.rawDamage
        sb.appendLine("### (a) Canhão de Forja Ouro")
        sb.appendLine()
        sb.appendLine("| dupla | turnos | Canhão Ouro jogado | golpes | pico bruto | pico recebido | pico aplicado (Vida + Guarda) | golpes no teórico ($theory) | acima do teórico |")
        sb.appendLine("|---|---|---|---|---|---|---|---|---|")
        for ((d, o) in r.byDuo) sb.appendLine("| ${d.code} | ${o.turns} | ${o.canhaoGoldPlays} | ${o.canhaoGoldHits} | ${o.peakRaw} | ${o.peakReceived} | ${o.peakApplied} | ${o.rawHistogram[theory] ?: 0} | ${o.rawHistogram.filterKeys { it > theory }.values.sum()} |")
        sb.appendLine()
        for ((d, o) in r.byDuo) sb.appendLine("- Distribuição do bruto, ${d.code} (dano: golpes): " + o.rawHistogram.entries.joinToString(", ") { "${it.key}: ${it.value}" } + ".")
        sb.appendLine()
        sb.appendLine("### (b) Estilhaçar + Canhão Ouro no mesmo alvo, por fonte do Estilhaçar")
        sb.appendLine()
        sb.appendLine("O observador acompanha o Estilhaçar pendente de cada inimigo de um turno para o outro (o da Sentença nasce no fim do turno e vale no seguinte) e o confere com o estado do motor no início de cada turno " +
            "(divergências: " + r.byDuo.entries.joinToString(", ") { "${it.key.code} ${it.value.syncMismatches}" } + "; esperado 0). Consumo: todo golpe de carta de Ataque no alvo (a regra do motor).")
        sb.appendLine()
        sb.appendLine("| dupla | fonte | Estilhaçar aplicados | Canhão Ouro com ele | no mesmo turno | turno seguinte ou depois | pico bruto | recebido | aplicado | distribuição do bruto |")
        sb.appendLine("|---|---|---|---|---|---|---|---|---|---|")
        for ((d, o) in r.byDuo) for (src in (o.applied.keys + o.comboHits.keys).toSortedSet()) {
            val hits = o.comboHits[src] ?: 0L; val same = o.comboSameTurn[src] ?: 0L
            sb.appendLine("| ${d.code} | $src | ${o.applied[src] ?: 0} | $hits | $same | ${hits - same} | ${o.comboPeakRaw[src] ?: "—"} | ${o.comboPeakReceived[src] ?: "—"} | ${o.comboPeakApplied[src] ?: "—"} | " +
                (o.comboHistogram[src]?.entries?.joinToString(", ") { "${it.key}: ${it.value}" } ?: "—") + " |")
        }
        sb.appendLine()
        sb.appendLine("Os casos da cura (OP-5), do transbordo (OP-2) e do Enfraquecer (OP-6) não se aplicam: são de Teo e Maia (F nesta versão).")
        File(out, "casos-limite.md").writeText(sb.toString())
        println(sb)
    }
}
