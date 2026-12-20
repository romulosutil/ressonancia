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
    }

    /** B8.12: título da seção do rastro das decisões do bot no Markdown do relatório. */
    const val BOT_DECISIONS_SECTION_TITLE_PT = "Decisões do bot"
}
