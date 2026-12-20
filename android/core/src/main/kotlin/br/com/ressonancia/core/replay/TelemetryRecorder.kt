package br.com.ressonancia.core.replay

import br.com.ressonancia.core.chronicle.EchoRules
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.OverloadCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.content.ThreatCatalogue
import br.com.ressonancia.core.content.withEncounters
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.narrator.NarratorContext
import br.com.ressonancia.core.narrator.NarratorDecisionKind
import br.com.ressonancia.core.narrator.NarratorDecisionRecord
import br.com.ressonancia.core.narrator.NarratorProviderId
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object TelemetryRecorder {
    private val jsonFormatter = Json {
        prettyPrint = true
        encodeDefaults = true
    }

    /** Shared Ressonância has no individual owner; count it once, outside both hero totals. */
    fun recordSharedTurnDamage(result: TurnResolutionResult): SharedTurnDamageTelemetry {
        val hits = result.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>()
            .filter { it.sourceHeroId == null }
        return SharedTurnDamageTelemetry(result.turnNumber, hits.sumOf { it.hpLost },
            hits.sumOf { it.absorbedByGuard }, hits.sumOf { it.overkillDamage },
            if (hits.any { it.damageAccountingVersion < DamageAccounting.CURRENT_VERSION })
                DamageAccounting.LEGACY_VERSION else DamageAccounting.CURRENT_VERSION)
    }

    /**
     * The Rede and the Sobrecarga of [result] ([OverloadTurnTelemetry]), or null for a fight without the era rule (no Rede in its state).
     * Read from the confirmed result only: the state the turn started from, its events and the state it ended in.
     */
    fun recordOverloadTurn(result: TurnResolutionResult): OverloadTurnTelemetry? {
        val after = result.nextState.gridMeter ?: return null
        val reductions = result.events.filterIsInstance<CombatDomainEvent.GuardReducedByOverload>()
            .map { "${it.heroId.displayName} ${it.gainBefore}→${it.gainAfter} (${it.sourcePt})" }
        val overloadTurn = result.presentationStartState?.overloadThisTurn == true || reductions.isNotEmpty()
        return OverloadTurnTelemetry(result.turnNumber, overloadTurn, after, result.nextState.overloadThisTurn, reductions)
    }

    /** "T3 Rede 3, próximo em Sobrecarga · T4 em Sobrecarga, Rede 0 (Guarda: Ilsa 12→8 (Véu Espelhado))". */
    fun summarizeOverload(att: CombatAttemptReport): String = att.overloadLogs.joinToString(" · ") { o ->
        buildString {
            append("T${o.turnNumber}")
            if (o.overloadTurn) append(" em Sobrecarga,")
            append(" Rede ${o.gridMeterAfter}")
            if (o.nextTurnOverload) append(", próximo em Sobrecarga")
            if (o.guardReductionsPt.isNotEmpty()) append(" (Guarda: ${o.guardReductionsPt.joinToString("; ")})")
        }
    }

    fun recordTurnTelemetry(
        preTurnState: CombatState,
        postTurnResult: TurnResolutionResult,
        rhenPlanningMs: Long = 0L,
        ilsaPlanningMs: Long = 0L,
        config: RulesetConfig = RulesetCatalogue.configFor(preTurnState),
        botHeroId: HeroId? = null,
        botPolicyVersion: String? = null
    ): List<HeroTurnTelemetry> {
        val turn = preTurnState.turnNumber
        // A result also contains the opening of T+1. Its Calmaria belongs to T+1,
        // and is present in that turn's starting snapshot, not in T's gains.
        val events = postTurnResult.events.takeWhile { it !is CombatDomainEvent.TurnStarted || it.turnNumber <= turn }

        return listOf(HeroId.RHEN, HeroId.ILSA).map { heroId ->
            val preHero = preTurnState.hero(heroId)

            // GDD §14: "Contar turno elegível para a meta de +2 apenas quando o herói está de pé, U apagado e medidor abaixo do limiar no início."
            val eligibleForTwoSparks = !preHero.isFallen &&
                preHero.ultimateState == UltimateState.INACTIVE &&
                preHero.sparks - preHero.sparksGainedThisTurn < config.sparkMeterMax

            val actionSparks = events.filterIsInstance<CombatDomainEvent.SparkGained>()
                .filter { it.heroId == heroId }
                .map { it.sourcePt }
            // Sparks already in the start-of-turn snapshot came from the opening passive: Ilsa's Calmaria, or Rhen's Ímpeto (T.3-cand2).
            val openingPassive = if (heroId == HeroId.RHEN) "Ímpeto" else "Calmaria"
            val sparksGained = List(preHero.sparksGainedThisTurn) { openingPassive } + actionSparks
            val careerAtEnd = preHero.careerSparksGained + actionSparks.size

            val sparksRefusedCap = events.filterIsInstance<CombatDomainEvent.SparkGainRefused>()
                .count { it.heroId == heroId && it.refusedByTurnCap }

            val cardsPlayed = events.filterIsInstance<CombatDomainEvent.ActionExecuted>()
                .filter { it.heroId == heroId && it.verb == ActionVerb.PLAY && it.abilityId != null }
                .map { "${it.abilityId!!.code}:${it.resolvedRank?.name ?: "-"}" }

            val bridgeSent = events.filterIsInstance<CombatDomainEvent.ActionExecuted>()
                .any { it.heroId == heroId && it.verb == ActionVerb.BRIDGE }

            val promoValid = if (heroId == HeroId.ILSA) {
                events.filterIsInstance<CombatDomainEvent.CardPromoted>().size
            } else {
                0
            }
            val promoInvalid = if (heroId == HeroId.ILSA) {
                events.filterIsInstance<CombatDomainEvent.PromotionInvalid>().size
            } else {
                0
            }

            val exiledCount = events.filterIsInstance<CombatDomainEvent.StackExiled>()
                .filter { it.heroId == heroId }
                .sumOf { it.memberIds.size }

            val dmgToEnemyHp = events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>()
                .filter { it.sourceHeroId == heroId }
                .sumOf { it.hpLost }
            val dmgToEnemyGuard = events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>()
                .filter { it.sourceHeroId == heroId }
                .sumOf { it.absorbedByGuard }

            val dmgTakenHp = events.filterIsInstance<CombatDomainEvent.DamageDealtToHero>()
                .filter { it.targetHeroId == heroId }
                .sumOf { it.hpLost }
            val dmgAbsorbedGuard = events.filterIsInstance<CombatDomainEvent.DamageDealtToHero>()
                .filter { it.targetHeroId == heroId }
                .sumOf { it.absorbedByGuard }

            val failedActions = events.filterIsInstance<CombatDomainEvent.ActionFailed>()
                .filter { it.heroId == heroId }
                .map { "${it.slotLabel}:${it.verb.name}:${it.reason.name}" }

            val resonanceTriggered = events.any { it is CombatDomainEvent.DoubleResonanceTriggered }
            val ultUsed = events.filterIsInstance<CombatDomainEvent.ActionExecuted>()
                .any { it.heroId == heroId && it.verb == ActionVerb.ULTIMATE }

            HeroTurnTelemetry(
                turnNumber = turn,
                heroId = heroId,
                botPolicyVersion = if (heroId == botHeroId) botPolicyVersion else null,
                eligibleForTwoSparksMeta = eligibleForTwoSparks,
                sparksGainedBySource = sparksGained,
                sparksRefusedByTurnCap = sparksRefusedCap,
                careerSparksAfterTurn = careerAtEnd,
                rhenBrasaPctAfterTurn = if (heroId == HeroId.RHEN)
                    minOf(config.rhenBrasaMaxPct, careerAtEnd * config.rhenBrasaPctPerSpark) else 0,
                ultimateReadyAtStart = preHero.ultimateState == UltimateState.READY,
                ultimateUsed = ultUsed,
                resonanceTriggeredInTurn = resonanceTriggered,
                cardsPlayedWithRank = cardsPlayed,
                bridgeSent = bridgeSent,
                promotionsAttempted = promoValid + promoInvalid,
                promotionsValid = promoValid,
                promotionsInvalid = promoInvalid,
                exiledCardsCount = exiledCount,
                damageDealtToEnemyHp = dmgToEnemyHp,
                damageDealtToEnemyGuard = dmgToEnemyGuard,
                damageTakenHp = dmgTakenHp,
                damageAbsorbedByOwnGuard = dmgAbsorbedGuard,
                overkillDamageToEnemy = events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>()
                    .filter { it.sourceHeroId == heroId }.sumOf { it.overkillDamage },
                overkillDamageTaken = events.filterIsInstance<CombatDomainEvent.DamageDealtToHero>()
                    .filter { it.targetHeroId == heroId }.sumOf { it.overkillDamage },
                damageAccountingVersion = if (events.any {
                        (it is CombatDomainEvent.DamageDealtToEnemy && it.damageAccountingVersion < DamageAccounting.CURRENT_VERSION) ||
                        (it is CombatDomainEvent.DamageDealtToHero && it.damageAccountingVersion < DamageAccounting.CURRENT_VERSION)
                    }) DamageAccounting.LEGACY_VERSION else DamageAccounting.CURRENT_VERSION,
                failedActionsWithReasons = failedActions,
                planningDurationMs = when (heroId) { HeroId.RHEN -> rhenPlanningMs; HeroId.ILSA -> ilsaPlanningMs }
            )
        }
    }

    fun summarizeAttemptContribution(att: CombatAttemptReport): String {
        val heroes = listOf(HeroId.RHEN, HeroId.ILSA).joinToString(" · ") { heroId ->
            val logs = att.heroTurnLogs.filter { it.heroId == heroId }
            val current = logs.filter { it.damageAccountingVersion >= DamageAccounting.CURRENT_VERSION }
            val legacy = logs.filter { it.damageAccountingVersion < DamageAccounting.CURRENT_VERSION }
            buildString {
                append("${heroId.displayName} (${logs.sumOf { it.cardsPlayedWithRank.size }} cartas")
                if (current.isNotEmpty() || legacy.isEmpty()) {
                    append(", ${current.sumOf { it.damageDealtToEnemyHp }} dano efetivo em Vida")
                    append(", ${current.sumOf { it.overkillDamageToEnemy }} excesso")
                }
                if (legacy.isNotEmpty()) append(", ${legacy.sumOf { it.damageDealtToEnemyHp }} dano em Vida legado (inclui excesso não separável)")
                append(", ${logs.sumOf { it.damageDealtToEnemyGuard }} dano na Guarda inimiga")
                append(", ${logs.sumOf { it.damageAbsorbedByOwnGuard }} absorvido pela própria Guarda)")
            }
        }
        val shared = att.sharedTurnDamageLogs
        return heroes + if (shared.any { it.damageToEnemyHp + it.damageToEnemyGuard + it.overkillDamage > 0 }) {
            " · Dupla/Ressonância (${shared.sumOf { it.damageToEnemyHp }} Vida, ${shared.sumOf { it.damageToEnemyGuard }} Guarda inimiga, ${shared.sumOf { it.overkillDamage }} excesso)"
        } else ""
    }

    /** Title of the report section with the decisions of the journey's prepared scenes (B7.12). */
    const val NARRATOR_SECTION_TITLE_PT = "Decisões do mestre (cenas preparadas)"

    /**
     * How the report names the provider of a decision. The offline one is "cenas preparadas": no text of the report calls a local decision
     * "Narrador" or "IA" (GDD §3.2; those names belong to the F product).
     */
    fun providerLabelPt(provider: NarratorProviderId): String =
        if (provider == NarratorProviderId.OFFLINE) "cenas preparadas" else "provedor remoto"

    /**
     * Threat of each encounter id authored in act [actIndex] of the journey of [contentVersion] (`{ruleset}/{definitionId}`): the options of
     * the definition and of every echo of the act, with the branches of their Provas, priced by [ThreatCatalogue]. Report only; empty for a
     * definition outside the catalogue.
     */
    private fun encounterCostsOf(contentVersion: String, actIndex: Int): Map<String, Int> {
        val definition = JourneyCatalogue.definitionOrNull(contentVersion.substringAfterLast('/')) ?: return emptyMap()
        if (actIndex !in definition.acts.indices) return emptyMap()
        val options = definition.act(actIndex).options + EchoRules.echoesAt(definition, actIndex).mapNotNull { it.option }
        // The fights of the ruleset the record was written under (5.0-J.5 replaces some); an unknown ruleset keeps the definition's.
        val version = contentVersion.substringBeforeLast('/')
        val encounters = (RulesetCatalogue.supportedRulesets[version] ?: RulesetCatalogue.candidateRulesets[version])?.duoBreak?.encounters.orEmpty()
        return options.flatMap { o -> NarratorContext.authoredCombatsOf(o.withEncounters(encounters), provaPlayed = true) }
            .associate { NarratorContext.encounterIdOf(it) to ThreatCatalogue.encounterCost(it.enemies) }
    }

    /**
     * One line of [NARRATOR_SECTION_TITLE_PT] (B7.12): act, kind, provider, scene, options with their encounter and threat (with the
     * Rede's cost), Sobrecarga variant, Prova layouts, blessings offered and the fallback reason when there was one. Read from the record
     * only (no provider is called); ids of the catalogue, nothing personal.
     */
    fun summarizeNarratorDecision(record: NarratorDecisionRecord): String = buildString {
        val kindPt = when (record.kind) {
            NarratorDecisionKind.SCENE -> "cena"
            NarratorDecisionKind.PERK_OFFER -> "oferta de bênçãos"
        }
        append("- **Ato ${record.actIndex + 1} · $kindPt** (${providerLabelPt(record.provider)}) · cena `${record.sceneId}`")
        if (record.kind == NarratorDecisionKind.SCENE) {
            val costs = encounterCostsOf(record.contentVersion, record.actIndex)
            val modifierCost = ThreatCatalogue.modifierCostOrNull(record.modifierId) ?: 0
            val options = record.optionIds.joinToString(", ") { optionId ->
                val encounter = record.encounters[optionId]
                when {
                    encounter == null -> "`$optionId` (sem luta)"
                    else -> "`$optionId` (encontro `$encounter`" + (costs[encounter]?.let { ", custo ${it + modifierCost}" } ?: "") + ")"
                }
            }
            append(" · opções: ${options.ifEmpty { "nenhuma" }}")
            append(" · custo máximo ${record.threatCost}")
            val modifier = record.modifierId
            append(" · Rede: " + if (modifier == null) "sem variante" else "${runCatching { OverloadCatalogue.namePt(modifier) }.getOrDefault(modifier)} (`$modifier`)")
            val layouts = record.provaLayouts.entries.joinToString(", ") { (optionId, layoutId) -> "`$optionId` → `$layoutId`" }
            append(" · layouts: ${layouts.ifEmpty { "nenhum" }}")
        }
        if (record.kind == NarratorDecisionKind.PERK_OFFER || record.perkOffer.isNotEmpty()) {
            append(" · bênçãos ofertadas: ${record.perkOffer.joinToString(", ") { "`${it.code}`" }.ifEmpty { "nenhuma" }}")
        }
        record.fallbackReason?.let { append(" · motivo do fallback: `$it`") }
    }

    fun exportReportAsJson(report: PlaytestReport): String =
        jsonFormatter.encodeToString(report)

    fun exportReportAsMarkdownSummary(report: PlaytestReport): String = buildString {
        appendLine("# Relatório de Teste — Projeto Ressonância")
        appendLine()
        appendLine("- **Versão do App:** ${report.appVersion}")
        appendLine("- **Ruleset:** ${report.rulesetVersion} · **Conteúdo:** ${report.contentVersion}")
        appendLine("- **Sessão:** `${report.sessionId}` · **Aventura:** `${report.adventureId}`")
        appendLine("- **Seed:** `${report.adventureSeed}`")
        val soloHeroSuffix = if (report.mode == GameMode.SOLO_BOT) " (Herói humano no solo: ${report.humanHero.displayName})" else ""
        appendLine("- **Modo:** ${report.mode.displayName}$soloHeroSuffix")
        appendLine("- **Rota confirmada:** ${report.chosenRoute ?: "Nenhuma"}")
        appendLine("- **Preparação na fogueira:** ${report.chosenCampfire ?: "Nenhuma"}")
        appendLine()
        appendLine("## Partidas Naturais da Aventura (${report.naturalAttempts.size})")
        if (report.naturalAttempts.isEmpty()) {
            appendLine("Nenhuma tentativa natural registrada.")
        } else {
            for (att in report.naturalAttempts) {
                appendLine("- **${att.combatId}** (`${att.attemptId}`, seed `${att.combatSeed}`): **${att.outcome}** em ${att.totalTurns} turno(s) · Ressonância: ${if (att.resonanceTriggered) "Sim" else "Não"}")
                appendLine("  - Contribuição: ${summarizeAttemptContribution(att)}")
                if (att.overloadLogs.isNotEmpty()) appendLine("  - Rede e Sobrecarga: ${summarizeOverload(att)}")
            }
        }
        appendLine()
        appendLine("## Cenários de Referência / Ferramentas de Teste (${report.referenceScenarioAttempts.size})")
        if (report.referenceScenarioAttempts.isEmpty()) {
            appendLine("Nenhum cenário de referência executado.")
        } else {
            for (att in report.referenceScenarioAttempts) {
                appendLine("- **${att.scenarioName ?: att.combatId}** (`${att.attemptId}`): **${att.outcome}** em ${att.totalTurns} turno(s) · Ressonância: ${if (att.resonanceTriggered) "Sim" else "Não"}")
                appendLine("  - Contribuição: ${summarizeAttemptContribution(att)}")
            }
        }
        // B7.12: só uma jornada com decisões gravadas tem esta seção; os outros relatórios ficam com o texto de hoje.
        if (report.narratorDecisions.isNotEmpty()) {
            appendLine()
            appendLine("## $NARRATOR_SECTION_TITLE_PT")
            for (record in report.narratorDecisions) appendLine(summarizeNarratorDecision(record))
        }
        // B8.12: só um relatório com rastro do bot (bridge-8) tem esta seção; os outros ficam com o texto de hoje.
        if (report.botDecisions.isNotEmpty()) {
            appendLine()
            appendLine("## $BOT_DECISIONS_SECTION_TITLE_PT")
            for (trace in report.botDecisions) appendLine("- ${trace.linePt()}")
        }
        // L1-4: só o relatório exportado com o registro de produto tem esta seção; os outros ficam com o texto de hoje.
        report.productTelemetry?.let {
            appendLine()
            appendLine("## $PRODUCT_SECTION_TITLE_PT")
            append(summarizeProductPt(it))
        }
    }

    /** B8.12: título da seção do rastro das decisões do bot no Markdown do relatório. */
    const val BOT_DECISIONS_SECTION_TITLE_PT = "Decisões do bot"

    // --- L1-4 (MOB-1 ≡ PR-1): ritmo e retenção locais. Só leitura do registro de produto; nada aqui alimenta regra, RNG, bot ou prévia. ---

    const val PRODUCT_SECTION_TITLE_PT = "Ritmo e retenção (registro local deste aparelho)"

    /**
     * Retorno clássico no dia N: RETURNED se houve sessão no dia [firstDay] + [n]; PENDING enquanto esse dia não terminou ([today] ≤
     * firstDay + n) ou sem primeira abertura; NOT_RETURNED depois. Dias são epoch days locais, calculados por quem grava.
     */
    fun retentionMark(firstDay: Long?, activeDays: Collection<Long>, today: Long, n: Int): RetentionMark = when {
        firstDay == null -> RetentionMark.PENDING
        (firstDay + n) in activeDays -> RetentionMark.RETURNED
        today <= firstDay + n -> RetentionMark.PENDING
        else -> RetentionMark.NOT_RETURNED
    }

    fun isoDateOf(epochDay: Long): String = java.time.LocalDate.ofEpochDay(epochDay).toString()

    private fun medianOf(values: List<Long>): Long? {
        if (values.isEmpty()) return null
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2
    }

    /** "ato 2 · COMBAT" (jornada) ou "portao_de_cinzas · COMBAT" (aventura clássica). */
    fun abandonPointOf(journey: ProductJourneyRecord): String = "${journey.stage} · ${journey.lastScreen}"

    /**
     * Resumo de [log] em [nowEpochMs] ([today]: o epoch day local de agora). Jornada STARTED sem atividade há
     * [ProductTelemetryCatalogue.INACTIVE_ABANDON_MS] conta como abandonada (inativa) no ponto em que parou; o registro não muda.
     */
    fun summarizeProduct(log: ProductTelemetryLog, nowEpochMs: Long, today: Long): ProductTelemetrySummary {
        val activeDays = log.activeDays.toSortedSet()
        val marks = ProductTelemetryCatalogue.RETENTION_DAYS.associateWith { retentionMark(log.firstOpenDay, activeDays, today, it) }
        val inactive = log.journeys.filter {
            it.status == ProductJourneyStatus.STARTED && nowEpochMs - it.lastActivityEpochMs >= ProductTelemetryCatalogue.INACTIVE_ABANDON_MS
        }
        val abandoned = log.journeys.filter { it.status == ProductJourneyStatus.ABANDONED }
        val turns = log.fights.flatMap { it.turns }
        // O tempo de tela medido pelo registro; sem ele (turno retomado depois de fechar o app), a soma do relatório.
        val planning = turns.mapNotNull { t ->
            t.planningWallMs ?: listOfNotNull(t.rhenPlanningMs, t.ilsaPlanningMs).takeIf { it.isNotEmpty() }?.sum()
        }
        val replays = turns.filter { it.replayWallMs != null }
        val skipped = replays.count { it.replaySkipped }
        val passWaits = log.journeys.flatMap { it.devicePassWaitsMs }
        return ProductTelemetrySummary(
            computedAtEpochMs = nowEpochMs,
            firstOpenDate = log.firstOpenDay?.let(::isoDateOf),
            activeDates = activeDays.map(::isoDateOf),
            sessionCount = log.sessionCount,
            medianSessionMs = medianOf(log.sessions.map { it.foregroundMs }),
            totalForegroundMs = log.sessions.sumOf { it.foregroundMs },
            d1 = marks.getValue(1),
            d3 = marks.getValue(3),
            d7 = marks.getValue(7),
            journeysStarted = log.journeys.size,
            journeysCompleted = log.journeys.count { it.status == ProductJourneyStatus.COMPLETED },
            journeysAbandoned = abandoned.size,
            journeysInactive24h = inactive.size,
            journeysInProgress = log.journeys.count { it.status == ProductJourneyStatus.STARTED } - inactive.size,
            abandonedAt = (abandoned + inactive).groupingBy(::abandonPointOf).eachCount().toSortedMap(),
            journeysByMode = log.journeys.groupingBy { it.mode.name }.eachCount().toSortedMap(),
            fightsStarted = log.fights.size,
            fightsWon = log.fights.count { it.outcome == ProductFightOutcome.VICTORY },
            fightsLost = log.fights.count { it.outcome == ProductFightOutcome.DEFEAT },
            fightsAbandoned = log.fights.count { it.outcome == ProductFightOutcome.ABANDONED },
            turnsMeasured = turns.size,
            medianPlanningMs = medianOf(planning),
            replaysMeasured = replays.size,
            replaysSkipped = skipped,
            replaySkipRatePct = if (replays.isEmpty()) null else skipped * 100 / replays.size,
            medianReplayWallMs = medianOf(replays.mapNotNull { it.replayWallMs }),
            devicePasses = passWaits.size,
            medianDevicePassWaitMs = medianOf(passWaits),
            log = exportWindowOf(log),
            rawSessionsOmitted = maxOf(0, log.sessions.size - ProductTelemetryCatalogue.EXPORT_MAX_SESSIONS),
            rawJourneysOmitted = maxOf(0, log.journeys.size - ProductTelemetryCatalogue.EXPORT_MAX_JOURNEYS),
            rawFightsOmitted = maxOf(0, log.fights.size - ProductTelemetryCatalogue.EXPORT_MAX_FIGHTS)
        )
    }

    /**
     * C-1: o registro bruto que vai no texto exportado: as sessões, jornadas e lutas mais recentes, e os turnos e esperas mais recentes de
     * cada uma, nos tetos de [ProductTelemetryCatalogue] (EXPORT_*). Mantém o texto compartilhado limitado mesmo com o arquivo cheio.
     */
    fun exportWindowOf(log: ProductTelemetryLog): ProductTelemetryLog = log.copy(
        sessions = log.sessions.takeLast(ProductTelemetryCatalogue.EXPORT_MAX_SESSIONS),
        journeys = log.journeys.takeLast(ProductTelemetryCatalogue.EXPORT_MAX_JOURNEYS).map {
            it.copy(devicePassWaitsMs = it.devicePassWaitsMs.takeLast(ProductTelemetryCatalogue.EXPORT_MAX_PASS_WAITS_PER_JOURNEY))
        },
        fights = log.fights.takeLast(ProductTelemetryCatalogue.EXPORT_MAX_FIGHTS).map {
            it.copy(turns = it.turns.takeLast(ProductTelemetryCatalogue.EXPORT_MAX_TURNS_PER_FIGHT))
        }
    )

    private fun secondsPt(ms: Long?): String = if (ms == null) "—" else "%.1f s".format(java.util.Locale.ROOT, ms / 1000.0)

    private fun markPt(mark: RetentionMark): String = when (mark) {
        RetentionMark.RETURNED -> "voltou"
        RetentionMark.NOT_RETURNED -> "não voltou"
        RetentionMark.PENDING -> "pendente"
    }

    /** Seção Markdown de [summary] (só aparece no relatório exportado que a recebeu). */
    fun summarizeProductPt(summary: ProductTelemetrySummary): String = buildString {
        appendLine("- **Primeira abertura:** ${summary.firstOpenDate ?: "—"} · **Dias ativos:** ${summary.activeDates.size} (${summary.activeDates.joinToString(", ").ifEmpty { "—" }})")
        appendLine("- **Retorno:** D1 ${markPt(summary.d1)} · D3 ${markPt(summary.d3)} · D7 ${markPt(summary.d7)}")
        appendLine("- **Sessões:** ${summary.sessionCount} · mediana ${secondsPt(summary.medianSessionMs)} · total ${secondsPt(summary.totalForegroundMs)}")
        appendLine("- **Jornadas:** ${summary.journeysStarted} iniciadas · ${summary.journeysCompleted} concluídas · ${summary.journeysAbandoned} substituídas · ${summary.journeysInactive24h} paradas há 24 h ou mais · ${summary.journeysInProgress} em curso")
        if (summary.abandonedAt.isNotEmpty()) {
            appendLine("- **Onde pararam:** ${summary.abandonedAt.entries.joinToString(" · ") { "${it.key}: ${it.value}" }}")
        }
        if (summary.journeysByMode.isNotEmpty()) {
            appendLine("- **Modo:** ${summary.journeysByMode.entries.joinToString(" · ") { (mode, n) -> "${runCatching { GameMode.valueOf(mode).displayName }.getOrDefault(mode)}: $n" }}")
        }
        appendLine("- **Lutas:** ${summary.fightsStarted} · ${summary.fightsWon} vitórias · ${summary.fightsLost} derrotas · ${summary.fightsAbandoned} abandonadas")
        appendLine("- **Turnos:** ${summary.turnsMeasured} · planejamento mediano ${secondsPt(summary.medianPlanningMs)}")
        appendLine("- **Reprodução:** ${summary.replaysMeasured} medidas · mediana ${secondsPt(summary.medianReplayWallMs)} · puladas ${summary.replaysSkipped}" +
            (summary.replaySkipRatePct?.let { " ($it%)" } ?: ""))
        if (summary.devicePasses > 0) {
            appendLine("- **Passes do aparelho (dupla):** ${summary.devicePasses} · espera mediana ${secondsPt(summary.medianDevicePassWaitMs)}")
        }
        if (summary.rawFightsOmitted + summary.rawJourneysOmitted + summary.rawSessionsOmitted > 0) {
            appendLine("- **Registro bruto no JSON:** só os mais recentes (fora: ${summary.rawFightsOmitted} lutas, ${summary.rawJourneysOmitted} jornadas, ${summary.rawSessionsOmitted} sessões)")
        }
    }
}
