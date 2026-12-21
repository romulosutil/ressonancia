package br.com.ressonancia.core.rules

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
/**
 * Player-facing copy of a confirmed promotion (Elo de Inspiração, Ignição Compartilhada). Names come from the central catalogue;
 * no physical IDs. A promotion is not a fusion: the copy says who promoted which card, so a card that rises right after a
 * move is not read as "it evolved by moving" (author report, 0.6.0-dev.7). Events saved before the names existed fall back
 * to the heroes only.
 */
object PromotionTextPt {
    private fun promoter(ev: CombatDomainEvent.CardPromoted) = ev.targetHeroId.partner().displayName
    private fun ofPromoter(ev: CombatDomainEvent.CardPromoted) =
        (if (ev.targetHeroId.partner() == HeroId.ILSA) "da " else "do ") + promoter(ev)
    private fun sourceName(ev: CombatDomainEvent.CardPromoted, config: RulesetConfig) =
        ev.sourceAbilityId?.let { RulesetCatalogue.cardDefinition(it, config).namePt }
    fun cardName(ev: CombatDomainEvent.CardPromoted, config: RulesetConfig) =
        ev.abilityId?.let { RulesetCatalogue.cardDefinition(it, config).namePt }

    /** "Elo de Inspiração → Rhen". */
    fun playbackTitle(ev: CombatDomainEvent.CardPromoted, config: RulesetConfig): String =
        "${sourceName(ev, config) ?: "Promoção"} → ${ev.targetHeroId.displayName}"

    /** "Elo de Inspiração da Ilsa promoveu Ponte Flamejante de Rhen: Bronze → Prata (Inspirada; não funde neste turno)." */
    fun playbackSummary(ev: CombatDomainEvent.CardPromoted, config: RulesetConfig): String {
        val who = sourceName(ev, config)?.let { "$it ${ofPromoter(ev)}" } ?: promoter(ev)
        val what = cardName(ev, config) ?: "uma carta"
        return "$who promoveu $what de ${ev.targetHeroId.displayName}: ${ev.fromRank.displayName} → ${ev.toRank.displayName} " +
            "(Inspirada; não funde neste turno)."
    }

    /** Arena headline: "Ilsa → Rhen · Ponte Flamejante vira Prata"; without the name when the card is hidden from the viewer. */
    fun arenaTitle(ev: CombatDomainEvent.CardPromoted, config: RulesetConfig, revealName: Boolean = true): String =
        "${promoter(ev)} → ${ev.targetHeroId.displayName} · " +
            "${(if (revealName) cardName(ev, config) else null) ?: "carta"} vira ${ev.toRank.displayName}"

    /** Arena line under the headline: "Promovida por Ilsa com Elo de Inspiração, não é fusão. Já vale Prata se for jogada depois." */
    fun arenaHint(ev: CombatDomainEvent.CardPromoted, config: RulesetConfig): String =
        "Promovida por ${promoter(ev)}${sourceName(ev, config)?.let { " com $it" } ?: ""}, não é fusão. " +
            "Já vale ${ev.toRank.displayName} se for jogada depois."
}

object TurnPlaybackBuilder {

    /** Presentation causality can differ from the engine's confirmed event emission order. */
    private fun presentationOrder(events: List<CombatDomainEvent>): List<CombatDomainEvent> {
        val ordered = mutableListOf<CombatDomainEvent>()
        for (event in events) {
            val precedingEffects = when (event) {
                is CombatDomainEvent.CardDrawn -> event.mergesTriggered
                is CombatDomainEvent.BridgeTransferred -> event.senderMergesCount + event.receiverMergesCount
                is CombatDomainEvent.ActionExecuted -> if (
                    event.verb == ActionVerb.FREE_MOVE || event.verb == ActionVerb.PAID_MOVE
                ) event.precedingHandMergesCount else 0
                is CombatDomainEvent.ActionFailed -> event.precedingOutcomeEventsCount
                is CombatDomainEvent.PlayedStackDiscarded -> event.precedingOutcomeEventsCount
                else -> 0
            }
            val matchingEffects = if (precedingEffects > 0 && precedingEffects <= ordered.size) {
                ordered.takeLast(precedingEffects).all { previous ->
                    when (event) {
                        is CombatDomainEvent.ActionFailed -> when (previous) {
                            is CombatDomainEvent.HandMerged -> previous.heroId == event.heroId && !previous.fromDrawOrUninspire
                            is CombatDomainEvent.SparkGained -> previous.heroId == event.heroId
                            is CombatDomainEvent.SparkGainRefused -> previous.heroId == event.heroId
                            else -> false
                        }
                        is CombatDomainEvent.PlayedStackDiscarded -> when (previous) {
                            is CombatDomainEvent.HandMerged -> previous.heroId == event.heroId && !previous.fromDrawOrUninspire
                            is CombatDomainEvent.SparkGained -> previous.heroId == event.heroId
                            is CombatDomainEvent.SparkGainRefused -> previous.heroId == event.heroId
                            else -> false
                        }
                        else -> previous is CombatDomainEvent.HandMerged && when (event) {
                            is CombatDomainEvent.CardDrawn -> previous.heroId == event.heroId && previous.fromDrawOrUninspire
                            is CombatDomainEvent.BridgeTransferred -> previous.heroId == event.fromHero || previous.heroId == event.toHero
                            is CombatDomainEvent.ActionExecuted -> previous.heroId == event.heroId && !previous.fromDrawOrUninspire
                            else -> false
                        }
                    }
                }
            } else false
            val insertionIndex = when {
                matchingEffects -> ordered.size - precedingEffects
                event is CombatDomainEvent.ActionExecuted &&
                    event.verb == ActionVerb.PLAY && event.abilityId == CardAbilityId.ELO_INSPIRACAO -> {
                    var index = ordered.size
                    while (index > 0 && (ordered[index - 1] is CombatDomainEvent.CardPromoted ||
                                ordered[index - 1] is CombatDomainEvent.PromotionInvalid)) {
                        index--
                    }
                    index
                }
                event is CombatDomainEvent.PlayedStackDiscarded -> {
                    val actionIndex = ordered.indexOfLast {
                        it is CombatDomainEvent.ActionExecuted && it.heroId == event.heroId &&
                            it.slotLabel == event.slotLabel && it.abilityId == event.abilityId
                    }
                    val combatEndIndex = ordered.indexOfLast { it is CombatDomainEvent.CombatEnded }
                    if (actionIndex >= 0 && combatEndIndex > actionIndex) combatEndIndex else ordered.size
                }
                else -> ordered.size
            }
            ordered.add(insertionIndex, event)
        }
        return ordered
    }

    /**
     * Presentation of a stored result rebuilt from its confirmed events, with this build's builder and the
     * result's own ruleset. Playbacks saved by 0.2.3 counted the Double Resonance hit twice; results built by
     * this builder come back unchanged (same instance). State, events and IDs are never touched. Results
     * without steps (saved before the step playback existed) keep their text history.
     */
    fun withRebuiltPresentation(result: TurnResolutionResult): TurnResolutionResult {
        if (result.events.isEmpty() || result.causeAndEffectSteps.isEmpty()) return result
        val steps = buildCauseAndEffectTimeline(result.events, RulesetCatalogue.configFor(result.nextState))
        val contribution = buildContributionSummary(result.events)
        return if (steps == result.causeAndEffectSteps && contribution == result.contributionSummary) result
        else result.copy(causeAndEffectSteps = steps, contributionSummary = contribution)
    }

    fun buildCauseAndEffectTimeline(events: List<CombatDomainEvent>, config: RulesetConfig): List<CauseAndEffectEntry> {
        val entries = mutableListOf<CauseAndEffectEntry>()
        var stepIdx = 0

        for (ev in presentationOrder(events)) {
            val previousSize = entries.size
            when (ev) {
                is CombatDomainEvent.ActionExecuted -> {
                    val cardName = ev.abilityId?.let { RulesetCatalogue.cardDefinition(it, config).namePt }
                    val rankLabel = ev.resolvedRank?.displayName
                    val title = when (ev.verb) {
                        ActionVerb.FREE_MOVE -> "${ev.heroId.displayName} [M] · Mover Grátis"
                        ActionVerb.PAID_MOVE -> "${ev.heroId.displayName} [${ev.slotLabel}] · Mover Pago"
                        ActionVerb.BRIDGE -> "${ev.heroId.displayName} [${ev.slotLabel}] · ${cardName ?: "Ponte"}"
                        ActionVerb.ULTIMATE -> "${ev.heroId.displayName} [${ev.slotLabel}] · Supremo"
                        ActionVerb.PLAY -> "${ev.heroId.displayName} [${ev.slotLabel}] · ${cardName ?: "Carta"}${rankLabel?.let { " ($it)" } ?: ""}"
                        ActionVerb.PASS -> "${ev.heroId.displayName} [${ev.slotLabel}] · Passar"
                    }
                    val movementKind = when (ev.verb) {
                        ActionVerb.FREE_MOVE, ActionVerb.PAID_MOVE -> CardMovementAnimationKind.MOVE
                        ActionVerb.BRIDGE -> CardMovementAnimationKind.NONE
                        ActionVerb.PLAY -> CardMovementAnimationKind.PLAY
                        ActionVerb.ULTIMATE, ActionVerb.PASS -> CardMovementAnimationKind.NONE
                    }
                    val cue = when (ev.verb) {
                        ActionVerb.FREE_MOVE, ActionVerb.PAID_MOVE -> PlaybackSoundCue.SELECT
                        ActionVerb.BRIDGE -> PlaybackSoundCue.BRIDGE
                        ActionVerb.ULTIMATE -> PlaybackSoundCue.ULTIMATE_RESONANCE
                        ActionVerb.PLAY -> when (ev.abilityId) {
                            CardAbilityId.POSTURA_LEAO, CardAbilityId.VEU_ESPELHADO, CardAbilityId.MURALHA_RUBRA -> PlaybackSoundCue.DEFENSE
                            CardAbilityId.PRISAO_CRISTAL -> PlaybackSoundCue.CONTROL
                            CardAbilityId.ELO_INSPIRACAO, CardAbilityId.ELO_DE_RESSONANCIA, CardAbilityId.CLAMOR_DA_FORJA -> PlaybackSoundCue.PROMOTE
                            else -> PlaybackSoundCue.ATTACK
                        }
                        ActionVerb.PASS -> PlaybackSoundCue.CONFIRM
                    }
                    entries.add(
                        CauseAndEffectEntry(
                            stepIndex = stepIdx++,
                            actorHeroId = ev.heroId,
                            slotLabel = ev.slotLabel,
                            causeTitlePt = title,
                            effectSummaryPt = ev.summaryPt,
                            physicalCardIds = listOfNotNull(ev.originPhysicalCardId),
                            soundCue = cue,
                            cardMovementKind = movementKind,
                            enemyAnimationState = EnemyVisualAnimationState.IDLE,
                            cardMotion = ev.cardMotion
                        )
                    )
                }

                is CombatDomainEvent.ActionFailed -> {
                    entries.add(
                        CauseAndEffectEntry(
                            stepIndex = stepIdx++,
                            actorHeroId = ev.heroId,
                            slotLabel = ev.slotLabel,
                            causeTitlePt = "${ev.heroId.displayName} [${ev.slotLabel}] · Ação não concluída",
                            effectSummaryPt = ev.reason.explanationPt + if (ev.costSpent) " (1 ação consumida)" else "",
                            physicalCardIds = listOfNotNull(ev.originPhysicalCardId),
                            soundCue = PlaybackSoundCue.SELECT,
                            cardMovementKind = CardMovementAnimationKind.NONE,
                            enemyAnimationState = EnemyVisualAnimationState.IDLE
                        )
                    )
                }

                is CombatDomainEvent.HandMerged -> {
                    val cardName = RulesetCatalogue.cardDefinition(ev.abilityId, config).namePt
                    val originTag = if (ev.fromDrawOrUninspire) "Compra / Fim de Inspiração (0 Centelhas)" else "Fusão na Mão"
                    entries.add(
                        CauseAndEffectEntry(
                            stepIndex = stepIdx++,
                            actorHeroId = ev.heroId,
                            causeTitlePt = "${ev.heroId.displayName} · Fusão → $cardName (${ev.resultingRank.displayName})",
                            effectSummaryPt = "$originTag uniu ${ev.memberIds.size} cartas físicas (${ev.memberIds.joinToString(", ")}) em ${ev.resultingRank.displayName}.",
                            physicalCardIds = ev.memberIds,
                            soundCue = PlaybackSoundCue.MERGE,
                            cardMovementKind = CardMovementAnimationKind.MERGE,
                            enemyAnimationState = EnemyVisualAnimationState.IDLE,
                            cardMotion = ev.cardMotion
                        )
                    )
                }

                is CombatDomainEvent.BridgeTransferred -> {
                    val sentIds = ev.cardMotion?.physicalCardIds ?: ev.memberIds
                    entries.add(
                        CauseAndEffectEntry(
                            stepIndex = stepIdx++,
                            actorHeroId = ev.fromHero,
                            targetHeroId = ev.toHero,
                            causeTitlePt = "Ponte: ${ev.fromHero.displayName} → ${ev.toHero.displayName}",
                            effectSummaryPt = "Carta(s) enviada(s) (${sentIds.joinToString(", ")}) chegaram à mão de ${ev.toHero.displayName} como Em trânsito.",
                            physicalCardIds = sentIds,
                            soundCue = PlaybackSoundCue.BRIDGE,
                            cardMovementKind = CardMovementAnimationKind.BRIDGE_SEND,
                            enemyAnimationState = EnemyVisualAnimationState.IDLE,
                            cardMotion = ev.cardMotion
                        )
                    )
                }

                is CombatDomainEvent.CardPromoted -> {
                    entries.add(
                        CauseAndEffectEntry(
                            stepIndex = stepIdx++,
                            actorHeroId = ev.targetHeroId.partner(),
                            targetHeroId = ev.targetHeroId,
                            causeTitlePt = PromotionTextPt.playbackTitle(ev, config),
                            effectSummaryPt = PromotionTextPt.playbackSummary(ev, config),
                            physicalCardIds = listOf(ev.targetPhysicalCardId),
                            soundCue = PlaybackSoundCue.PROMOTE,
                            cardMovementKind = CardMovementAnimationKind.PROMOTE,
                            enemyAnimationState = EnemyVisualAnimationState.IDLE
                        )
                    )
                }

                is CombatDomainEvent.PromotionInvalid -> {
                    entries.add(
                        CauseAndEffectEntry(
                            stepIndex = stepIdx++,
                            actorHeroId = HeroId.ILSA,
                            targetHeroId = ev.targetHeroId,
                            causeTitlePt = "Elo de Inspiração · Promoção sem alvo válido",
                            effectSummaryPt = "${ev.reason.explanationPt} (#${ev.targetPhysicalCardId}).",
                            physicalCardIds = listOf(ev.targetPhysicalCardId),
                            soundCue = PlaybackSoundCue.SELECT
                        )
                    )
                }

                is CombatDomainEvent.GuardRemovedBeforeHit -> {
                    entries.add(
                        CauseAndEffectEntry(
                            stepIndex = stepIdx++,
                            targetEnemyId = ev.targetEnemyId,
                            causeTitlePt = "Quebra de Guarda · ${ev.targetNamePt}",
                            effectSummaryPt = "O efeito removeu ${ev.removedGuard} de Guarda de ${ev.targetNamePt} antes do impacto!",
                            damageToGuard = ev.removedGuard,
                            soundCue = PlaybackSoundCue.ATTACK,
                            enemyAnimationState = EnemyVisualAnimationState.HIT_IMPACT
                        )
                    )
                }

                is CombatDomainEvent.DamageDealtToEnemy -> {
                    val causeActor = ev.sourceHeroId?.displayName ?: "Dupla"
                    val summary = buildString {
                        append("Esta ação (${ev.sourceLabelPt}) causou ${ev.receivedDamage} de dano a ${ev.targetNamePt}: ")
                        if (ev.absorbedByGuard > 0) {
                            append("a Guarda absorveu ${ev.absorbedByGuard} e a Vida perdeu ${ev.hpLost}")
                        } else {
                            append("${ev.hpLost} direto na Vida")
                        }
                        if (ev.overkillDamage > 0) append("; ${ev.overkillDamage} de excesso")
                        append(" (Vida restante: ${ev.remainingHp}).")
                    }
                    entries.add(
                        CauseAndEffectEntry(
                            stepIndex = stepIdx++,
                            actorHeroId = ev.sourceHeroId,
                            targetEnemyId = ev.targetEnemyId,
                            causeTitlePt = "$causeActor → ${ev.targetNamePt} (-${ev.receivedDamage})",
                            effectSummaryPt = summary,
                            damageToHp = ev.hpLost,
                            damageToGuard = ev.absorbedByGuard,
                            soundCue = if (ev.isResonance) PlaybackSoundCue.ULTIMATE_RESONANCE else PlaybackSoundCue.ATTACK,
                            cardMovementKind = CardMovementAnimationKind.NONE,
                            enemyAnimationState = EnemyVisualAnimationState.HIT_IMPACT
                        )
                    )
                }

                is CombatDomainEvent.BossPhase2Entered -> {
                    entries.add(
                        CauseAndEffectEntry(
                            stepIndex = stepIdx++,
                            targetEnemyId = ev.enemyId,
                            causeTitlePt = "${ev.enemyNamePt} · Transição para Fase 2!",
                            effectSummaryPt = "${ev.enemyNamePt} atingiu ${ev.currentHp} de Vida (≤ ${ev.thresholdHp}): a Lasca desperta para as próximas intenções!",
                            soundCue = PlaybackSoundCue.PHASE_2,
                            enemyAnimationState = EnemyVisualAnimationState.PHASE_2_TRANSITION
                        )
                    )
                }

                is CombatDomainEvent.StatusAppliedToEnemy -> {
                    val isControl = ev.statusNamePt.contains("Congelar") || ev.statusNamePt.contains("Atordoar")
                    entries.add(
                        CauseAndEffectEntry(
                            stepIndex = stepIdx++,
                            targetEnemyId = ev.enemyId,
                            causeTitlePt = "Estado em ${ev.enemyNamePt}: ${ev.statusNamePt}",
                            effectSummaryPt = if (isControl) {
                                "A intenção de ${ev.enemyNamePt} foi cancelada por ${ev.statusNamePt}! (${ev.detailPt})"
                            } else {
                                "${ev.enemyNamePt} recebeu ${ev.detailPt}."
                            },
                            cancelledIntention = isControl,
                            soundCue = if (isControl) PlaybackSoundCue.CONTROL else PlaybackSoundCue.ATTACK,
                            enemyAnimationState = if (isControl) EnemyVisualAnimationState.CONTROLLED else EnemyVisualAnimationState.PREPARE_INTENTION
                        )
                    )
                }

                is CombatDomainEvent.ControlBlockedByResistance -> {
                    entries.add(
                        CauseAndEffectEntry(
                            stepIndex = stepIdx++,
                            targetEnemyId = ev.enemyId,
                            causeTitlePt = "Resistência de ${ev.enemyNamePt}",
                            effectSummaryPt = "${ev.enemyNamePt} bloqueou o controle comum graças à Resistência ativa.",
                            soundCue = PlaybackSoundCue.DEFENSE,
                            enemyAnimationState = EnemyVisualAnimationState.GUARD_UP
                        )
                    )
                }

                is CombatDomainEvent.GuardGainedByHero -> {
                    entries.add(
                        CauseAndEffectEntry(
                            stepIndex = stepIdx++,
                            actorHeroId = ev.heroId,
                            targetHeroId = ev.heroId,
                            causeTitlePt = "${ev.heroId.displayName} · +${ev.amount} de Guarda",
                            effectSummaryPt = "${ev.sourcePt} concedeu +${ev.amount} de Guarda a ${ev.heroId.displayName} (total: ${ev.newGuard}).",
                            guardGained = ev.amount,
                            soundCue = PlaybackSoundCue.DEFENSE
                        )
                    )
                }

                is CombatDomainEvent.GuardGainedByEnemy -> {
                    entries.add(
                        CauseAndEffectEntry(
                            stepIndex = stepIdx++,
                            targetEnemyId = ev.enemyId,
                            causeTitlePt = "${ev.enemyNamePt} · +${ev.amount} de Guarda",
                            effectSummaryPt = "${ev.enemyNamePt} ergueu +${ev.amount} de Guarda (total: ${ev.newGuard}).",
                            guardGained = ev.amount,
                            soundCue = PlaybackSoundCue.DEFENSE,
                            enemyAnimationState = EnemyVisualAnimationState.GUARD_UP
                        )
                    )
                }

                is CombatDomainEvent.DoubleResonanceTriggered -> {
                    // The resonance hit has its own DamageDealtToEnemy step (real Vida/Guarda); never count it twice.
                    entries.add(
                        CauseAndEffectEntry(
                            stepIndex = stepIdx++,
                            targetEnemyId = ev.targetEnemyId,
                            causeTitlePt = "⚡ RESSONÂNCIA DUPLA → ${ev.targetNamePt}",
                            effectSummaryPt = "Os dois Supremos ecoaram juntos: ${ev.fixedDamage} de dano fixo em ${ev.targetNamePt}" +
                                if (ev.stunned) " e intenção cancelada por Atordoar!" else ".",
                            damageToHp = 0,
                            cancelledIntention = ev.stunned,
                            soundCue = PlaybackSoundCue.ULTIMATE_RESONANCE,
                            enemyAnimationState = EnemyVisualAnimationState.CONTROLLED
                        )
                    )
                }

                is CombatDomainEvent.DamageDealtToHero -> {
                    val summary = buildString {
                        append("${ev.sourceNamePt} atacou ${ev.targetHeroId.displayName} (${ev.receivedDamage} recebido): ")
                        if (ev.absorbedByGuard > 0) {
                            append("a Guarda absorveu ${ev.absorbedByGuard} e a Vida perdeu ${ev.hpLost}")
                        } else {
                            append("${ev.hpLost} na Vida")
                        }
                        if (ev.overkillDamage > 0) append("; ${ev.overkillDamage} de excesso")
                        append(" (Vida restante: ${ev.remainingHp}).")
                    }
                    entries.add(
                        CauseAndEffectEntry(
                            stepIndex = stepIdx++,
                            targetEnemyId = ev.sourceEnemyId,
                            targetHeroId = ev.targetHeroId,
                            causeTitlePt = "${ev.sourceNamePt} → ${ev.targetHeroId.displayName} (-${ev.receivedDamage})",
                            effectSummaryPt = summary,
                            damageToHp = ev.hpLost,
                            damageToGuard = ev.absorbedByGuard,
                            soundCue = if (ev.hpLost == 0 && ev.absorbedByGuard > 0) PlaybackSoundCue.DEFENSE else PlaybackSoundCue.ENEMY_HIT,
                            enemyAnimationState = EnemyVisualAnimationState.ATTACKING
                        )
                    )
                }

                is CombatDomainEvent.DebuffAppliedOrBlockedOnHero -> {
                    val summary = when {
                        ev.blockedByImmunity -> "${ev.heroId.displayName} bloqueou ${ev.debuffNamePt} com Imunidade da Postura Ouro!"
                        ev.blockedByVeilProtection -> "${ev.heroId.displayName} bloqueou ${ev.debuffNamePt} consumindo a proteção do Véu Ouro!"
                        else -> "${ev.heroId.displayName} recebeu ${ev.debuffNamePt}: Movimento Grátis (M) indisponível no próximo turno."
                    }
                    entries.add(
                        CauseAndEffectEntry(
                            stepIndex = stepIdx++,
                            targetHeroId = ev.heroId,
                            causeTitlePt = "${ev.debuffNamePt} → ${ev.heroId.displayName}",
                            effectSummaryPt = summary,
                            soundCue = if (ev.blockedByImmunity || ev.blockedByVeilProtection) PlaybackSoundCue.DEFENSE else PlaybackSoundCue.ENEMY_HIT
                        )
                    )
                }

                is CombatDomainEvent.SparkGained -> {
                    entries.add(
                        CauseAndEffectEntry(
                            stepIndex = stepIdx++,
                            actorHeroId = ev.heroId,
                            causeTitlePt = "${ev.heroId.displayName} · +1 Centelha (${ev.newSparks}/${config.sparkMeterMax})",
                            effectSummaryPt = "Fonte: ${ev.sourcePt}." +
                                if (ev.heroId == HeroId.RHEN) " Brasa Crescente: +${minOf(config.rhenBrasaMaxPct, ev.careerSparks * config.rhenBrasaPctPerSpark)}%." else "",
                            sparksGained = 1,
                            soundCue = PlaybackSoundCue.MERGE
                        )
                    )
                }

                is CombatDomainEvent.CardDiscarded -> {
                    val cardName = RulesetCatalogue.cardDefinition(ev.abilityId, config).namePt
                    val kindLabel = if (ev.isExcessDiscard) "Descarte de excesso (>6)" else "Descarte livre de fim de turno"
                    entries.add(
                        CauseAndEffectEntry(
                            stepIndex = stepIdx++,
                            actorHeroId = ev.heroId,
                            causeTitlePt = "${ev.heroId.displayName} · $kindLabel",
                            effectSummaryPt = "Descartou $cardName (${ev.rankBeforeDiscard.displayName}, IDs: ${ev.memberIds.joinToString(", ")}) sem gerar Centelhas.",
                            physicalCardIds = ev.memberIds,
                            soundCue = PlaybackSoundCue.SELECT,
                            cardMovementKind = CardMovementAnimationKind.DISCARD,
                            cardMotion = ev.cardMotion
                        )
                    )
                }

                is CombatDomainEvent.PlayedStackDiscarded -> {
                    val cardName = RulesetCatalogue.cardDefinition(ev.abilityId, config).namePt
                    entries.add(
                        CauseAndEffectEntry(
                            stepIndex = stepIdx++,
                            actorHeroId = ev.heroId,
                            slotLabel = ev.slotLabel,
                            causeTitlePt = "${ev.heroId.displayName} [${ev.slotLabel}] · Descarte de $cardName",
                            effectSummaryPt = "${ev.memberIds.size} carta(s) física(s) voltaram aos descartes dos donos: ${ev.memberIds.joinToString(", ")}.",
                            physicalCardIds = ev.memberIds,
                            soundCue = PlaybackSoundCue.SELECT,
                            cardMovementKind = CardMovementAnimationKind.DISCARD,
                            cardMotion = ev.cardMotion
                        )
                    )
                }

                is CombatDomainEvent.CardDrawn -> {
                    val cardName = RulesetCatalogue.cardDefinition(ev.abilityId, config).namePt
                    entries.add(
                        CauseAndEffectEntry(
                            stepIndex = stepIdx++,
                            actorHeroId = ev.heroId,
                            causeTitlePt = "${ev.heroId.displayName} · Compra de Carta",
                            effectSummaryPt = "Comprou $cardName (#${ev.physicalCardId})" +
                                if (ev.mergesTriggered > 0) " com ${ev.mergesTriggered} fusão(ões) automática(s) na compra." else ".",
                            physicalCardIds = listOf(ev.physicalCardId),
                            soundCue = PlaybackSoundCue.DRAW,
                            cardMovementKind = CardMovementAnimationKind.DRAW,
                            cardMotion = ev.cardMotion
                        )
                    )
                }

                is CombatDomainEvent.StackExiled -> {
                    entries.add(
                        CauseAndEffectEntry(
                            stepIndex = stepIdx++,
                            actorHeroId = ev.heroId,
                            causeTitlePt = "${ev.heroId.displayName} · Exílio",
                            effectSummaryPt = "${ev.memberIds.size} carta(s) física(s) foram exiladas: ${ev.memberIds.joinToString(", ")}.",
                            physicalCardIds = ev.memberIds,
                            soundCue = PlaybackSoundCue.SELECT,
                            cardMovementKind = CardMovementAnimationKind.EXILE,
                            cardMotion = ev.cardMotion
                        )
                    )
                }

                is CombatDomainEvent.BossChargeChanged -> {
                    entries.add(
                        CauseAndEffectEntry(
                            stepIndex = stepIdx++,
                            targetEnemyId = ev.enemyId,
                            causeTitlePt = "Carga de ${ev.enemyNamePt}: ${ev.oldCharge} → ${ev.newCharge}",
                            effectSummaryPt = ev.reasonPt +
                                if (ev.specialMitigationPoints > 0) " (Especial mitigado em -${EnemyRules.specialMitigationPctForPoints(ev.specialMitigationPoints, config)}%)." else ".",
                            soundCue = PlaybackSoundCue.CONFIRM,
                            enemyAnimationState = EnemyVisualAnimationState.PREPARE_INTENTION
                        )
                    )
                }

                is CombatDomainEvent.EnemyDefeated -> {
                    entries.add(
                        CauseAndEffectEntry(
                            stepIndex = stepIdx++,
                            targetEnemyId = ev.enemyId,
                            causeTitlePt = "${ev.enemyNamePt} derrotado!",
                            effectSummaryPt = "${ev.enemyNamePt} foi vencido pela dupla.",
                            soundCue = PlaybackSoundCue.VICTORY,
                            enemyAnimationState = EnemyVisualAnimationState.DEFEATED
                        )
                    )
                }

                is CombatDomainEvent.HeroFallen -> {
                    entries.add(
                        CauseAndEffectEntry(
                            stepIndex = stepIdx++,
                            targetHeroId = ev.heroId,
                            causeTitlePt = "${ev.heroId.displayName} caiu em combate!",
                            effectSummaryPt = "${ev.heroId.displayName} ficou Caído (0 de Vida) até o fim deste encontro.",
                            soundCue = PlaybackSoundCue.DEFEAT
                        )
                    )
                }

                is CombatDomainEvent.CombatEnded -> {
                    entries.add(
                        CauseAndEffectEntry(
                            stepIndex = stepIdx++,
                            causeTitlePt = if (ev.victory) "Vitória no Turno ${ev.turnNumber}!" else "Derrota no Turno ${ev.turnNumber}",
                            effectSummaryPt = if (ev.victory) "Todos os inimigos foram derrotados!" else "Ambos os heróis caíram.",
                            soundCue = if (ev.victory) PlaybackSoundCue.VICTORY else PlaybackSoundCue.DEFEAT,
                            enemyAnimationState = if (ev.victory) EnemyVisualAnimationState.DEFEATED else EnemyVisualAnimationState.IDLE
                        )
                    )
                }

                // Sobrecarga (W-1, 0.6.0 Etapa 4): only fights with the era rule emit these; the pair watches the Rede move.
                is CombatDomainEvent.GridMeterRose -> entries.add(
                    CauseAndEffectEntry(
                        stepIndex = stepIdx++,
                        causeTitlePt = "Rede ${ev.newValue}/${ev.threshold}",
                        effectSummaryPt = if (ev.newValue >= ev.threshold) "O próximo turno começa em Sobrecarga." else "A Rede subiu para ${ev.newValue}."
                    )
                )

                is CombatDomainEvent.OverloadStarted -> entries.add(
                    CauseAndEffectEntry(
                        stepIndex = stepIdx++,
                        causeTitlePt = "Sobrecarga no turno ${ev.turnNumber}",
                        effectSummaryPt = "A primeira carta de Ataque de cada herói causa +${ev.attackBonusPct}%, e a Guarda que os heróis ganham perde 1/${ev.guardLossDivisor}."
                    )
                )

                is CombatDomainEvent.GuardReducedByOverload -> entries.add(
                    CauseAndEffectEntry(
                        stepIndex = stepIdx++,
                        targetHeroId = ev.heroId,
                        causeTitlePt = "Sobrecarga · Guarda de ${ev.heroId.displayName}",
                        effectSummaryPt = "${ev.gainAfter} de Guarda em vez de ${ev.gainBefore} (${ev.sourcePt})."
                    )
                )

                is CombatDomainEvent.GridMeterReset -> entries.add(
                    CauseAndEffectEntry(
                        stepIndex = stepIdx++,
                        causeTitlePt = "A Rede voltou a ${ev.newValue}",
                        effectSummaryPt = "A Sobrecarga passou; a Rede volta a subir."
                    )
                )

                // OP-3 golpe adiado (0.6.0 Etapa 5): the mark is shown when it is applied and when it detonates (its damage follows).
                is CombatDomainEvent.DelayedStrikeMarked -> entries.add(
                    CauseAndEffectEntry(
                        stepIndex = stepIdx++,
                        actorHeroId = ev.ownerHeroId,
                        targetEnemyId = ev.targetEnemyId,
                        causeTitlePt = "${ev.ownerHeroId.displayName} marca ${ev.targetNamePt}",
                        effectSummaryPt = "${ev.sourceLabelPt}: ${ev.baseDamage} no fim do turno" + if (ev.appliesShatter) ", e depois Estilhaçar." else "."
                    )
                )

                is CombatDomainEvent.DelayedStrikeDetonated -> entries.add(
                    CauseAndEffectEntry(
                        stepIndex = stepIdx++,
                        actorHeroId = ev.ownerHeroId,
                        targetEnemyId = ev.targetEnemyId,
                        causeTitlePt = "${ev.sourceLabelPt} se cumpre",
                        effectSummaryPt = "A marca em ${ev.targetNamePt} detona no fim do turno."
                    )
                )

                is CombatDomainEvent.MultiHitOverflow -> entries.add(
                    CauseAndEffectEntry(
                        stepIndex = stepIdx++,
                        actorHeroId = ev.sourceHeroId,
                        targetEnemyId = ev.toEnemyId,
                        causeTitlePt = "${ev.sourceLabelPt} · Transbordo",
                        effectSummaryPt = "Ao abater ${ev.fromEnemyNamePt}, ${ev.remainingHits} golpe(s) restante(s) passaram para ${ev.toEnemyNamePt}."
                    )
                )

                is CombatDomainEvent.PackDispersed -> entries.add(
                    CauseAndEffectEntry(
                        stepIndex = stepIdx++,
                        actorHeroId = ev.heroId,
                        targetEnemyId = ev.dispersedEnemyIds.first(),
                        causeTitlePt = "Matilha dispersa",
                        effectSummaryPt = "Sem o Lobo Alfa, a matilha não ataca neste turno.",
                        cancelledIntention = true,
                        soundCue = PlaybackSoundCue.CONTROL,
                        enemyAnimationState = EnemyVisualAnimationState.CONTROLLED
                    )
                )

                // Quebra em Dupla (5.0-J.5): shown after the card that completed the count; its Estilhaçar follows.
                is CombatDomainEvent.EnemyBlowBroken -> entries.add(
                    CauseAndEffectEntry(
                        stepIndex = stepIdx++,
                        actorHeroId = ev.finishingHeroId,
                        targetEnemyId = ev.enemyId,
                        causeTitlePt = "${ev.intentionTitlePt} · Golpe quebrado",
                        effectSummaryPt = when {
                            ev.isSpecial && !ev.wasAlreadyCancelled -> "A dupla quebrou o golpe de ${ev.enemyNamePt}: ele perde força."
                            ev.dispersedEnemyIds.isNotEmpty() -> "A dupla quebrou o golpe de ${ev.enemyNamePt}: a matilha se dispersa."
                            else -> "A dupla quebrou o golpe de ${ev.enemyNamePt}."
                        },
                        cancelledIntention = !ev.isSpecial,
                        soundCue = PlaybackSoundCue.CONTROL,
                        enemyAnimationState = if (ev.isSpecial) EnemyVisualAnimationState.PREPARE_INTENTION else EnemyVisualAnimationState.CONTROLLED
                    )
                )

                else -> Unit
            }
            if (entries.size > previousSize) {
                entries[entries.lastIndex] = entries.last().copy(confirmedEvent = ev)
            }
        }
        return entries
    }

    /** Card controls (Congelar/Atordoar) attributed to the hero whose play emitted them, in event order. */
    private fun controlsBySourceHero(events: List<CombatDomainEvent>): Map<HeroId, Int> {
        val counts = mutableMapOf<HeroId, Int>()
        var actor: HeroId? = null
        for (ev in events) {
            when (ev) {
                is CombatDomainEvent.ActionExecuted -> actor = ev.heroId
                is CombatDomainEvent.ActionFailed -> actor = ev.heroId
                is CombatDomainEvent.StatusAppliedToEnemy ->
                    if (ev.statusNamePt == "Congelar" || ev.statusNamePt == "Atordoar") {
                        actor?.let { counts[it] = (counts[it] ?: 0) + 1 }
                    }
                else -> Unit
            }
        }
        return counts
    }

    fun buildContributionSummary(events: List<CombatDomainEvent>): TurnContributionSummary {
        val controlsBySource = controlsBySourceHero(events)
        fun buildForHero(heroId: HeroId): HeroTurnContribution {
            val actions = events.filterIsInstance<CombatDomainEvent.ActionExecuted>()
                .count { it.heroId == heroId && it.verb != ActionVerb.PASS }
            val dmgHp = events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>()
                .filter { it.sourceHeroId == heroId }
                .sumOf { it.hpLost }
            val dmgGuard = events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>()
                .filter { it.sourceHeroId == heroId }
                .sumOf { it.absorbedByGuard }
            val guardGained = events.filterIsInstance<CombatDomainEvent.GuardGainedByHero>()
                .filter { it.heroId == heroId }
                .sumOf { it.amount }
            val guardAbsorbed = events.filterIsInstance<CombatDomainEvent.DamageDealtToHero>()
                .filter { it.targetHeroId == heroId }
                .sumOf { it.absorbedByGuard }
            val cancelled = controlsBySource[heroId] ?: 0
            val sparks = events.filterIsInstance<CombatDomainEvent.SparkGained>()
                .count { it.heroId == heroId }
            val merges = events.filterIsInstance<CombatDomainEvent.HandMerged>()
                .count { it.heroId == heroId && !it.fromDrawOrUninspire }
            val bridges = events.filterIsInstance<CombatDomainEvent.BridgeTransferred>()
                .count { it.fromHero == heroId }
            val promos = if (heroId == HeroId.ILSA) {
                events.filterIsInstance<CombatDomainEvent.CardPromoted>().size
            } else {
                0
            }
            return HeroTurnContribution(
                heroId = heroId,
                actionsExecuted = actions,
                damageToEnemyHp = dmgHp,
                damageToEnemyGuard = dmgGuard,
                overkillDamageToEnemy = events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>()
                    .filter { it.sourceHeroId == heroId }.sumOf { it.overkillDamage },
                guardGrantedOrGained = guardGained,
                damageAbsorbedByOwnGuard = guardAbsorbed,
                intentionsCancelled = cancelled,
                sparksGained = sparks,
                mergesTriggered = merges,
                bridgeCardsSent = bridges,
                promotionsGranted = promos
            )
        }

        val rhenC = buildForHero(HeroId.RHEN)
        val ilsaC = buildForHero(HeroId.ILSA)
        val resEv = events.filterIsInstance<CombatDomainEvent.DoubleResonanceTriggered>().firstOrNull()
        // Effective resonance damage: Vida + Guarda really removed (overkill excluded), as in the report.
        val resonanceEffective = events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>()
            .filter { it.isResonance }.sumOf { it.hpLost + it.absorbedByGuard }
        fun controlTag(c: HeroTurnContribution) = if (c.intentionsCancelled > 0) " / ${c.intentionsCancelled} controle" else ""

        val headline = when {
            resEv != null ->
                "Sinergia Máxima: Rhen e Ilsa dispararam a Ressonância Dupla ($resonanceEffective de dano" +
                    if (resEv.stunned) " e Atordoar)!" else ")!"
            rhenC.hasActiveContribution && ilsaC.hasActiveContribution ->
                "Cooperação Ativa: Rhen (${rhenC.totalOffensiveOutput} dano / ${rhenC.totalDefensiveOutput} def${controlTag(rhenC)}) + Ilsa (${ilsaC.totalOffensiveOutput} dano / ${ilsaC.totalDefensiveOutput} def${controlTag(ilsaC)})."
            rhenC.hasActiveContribution && !ilsaC.hasActiveContribution ->
                "Apenas Rhen agiu ativamente neste turno (${rhenC.totalOffensiveOutput} dano / ${rhenC.totalDefensiveOutput} def); Ilsa não executou ações de impacto."
            !rhenC.hasActiveContribution && ilsaC.hasActiveContribution ->
                "Apenas Ilsa agiu ativamente neste turno (${ilsaC.totalOffensiveOutput} dano / ${ilsaC.totalDefensiveOutput} def); Rhen não executou ações de impacto."
            else ->
                "Turno de passagem: nenhum dos heróis executou ações ofensivas ou defensivas."
        }

        return TurnContributionSummary(
            rhen = rhenC,
            ilsa = ilsaC,
            resonanceTriggered = resEv != null,
            resonanceDamage = if (resEv != null) resonanceEffective else 0,
            agencyHeadlinePt = headline
        )
    }
}
