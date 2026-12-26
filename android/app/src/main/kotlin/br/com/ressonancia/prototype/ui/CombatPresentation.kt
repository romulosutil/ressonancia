package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.content.BanterLine
import br.com.ressonancia.core.content.BanterTrigger
import br.com.ressonancia.core.content.CombatBanterCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.EnemyRules
import br.com.ressonancia.core.rules.PromotionTextPt
import kotlin.reflect.KClass

/** MOB-5: fração do tempo base que um quadro miúdo do replay usa ([BattleFrame.isMinorBeat]). Ritmo de apresentação, não regra. */
internal const val MINOR_BEAT_SCALE = 0.5f

/** Uses encounter order so an identical enemy keeps its label after another falls. */
internal fun combatEnemyLabelsPt(enemies: List<EnemyCombatState>): Map<String, String> =
    buildMap {
        for ((name, group) in enemies.groupBy { it.kind.displayName }) {
            group.forEachIndexed { index, enemy ->
                put(enemy.instanceId, if (group.size == 1) name else "$name ${index + 1}")
            }
        }
    }

/** Read-only projection of confirmed events. No rules, RNG or engine commands run here. */
internal data class BattleCardVisual(
    val abilityId: CardAbilityId?,
    val rank: CardRank,
    val heroId: HeroId,
    val physicalIds: List<String>,
    val ultimate: Boolean = false,
    val publicCardType: CardType? = null,
    /** Ruleset of the combat being shown (card names/types come from its catalogue). Always passed by name. */
    val rules: RulesetConfig,
    /**
     * 0.7.0 E1: verdadeiro fora do combate (Coleção, montagem de baralho, oferta de empréstimo), onde [rank] é só o acabamento da
     * moldura e a carta não tem nível de verdade: a face mostra a arte base, nunca a de um nível. Sempre passado por nome.
     */
    val baseArt: Boolean = false
) {
    /** Nível cuja arte a face mostra; null = arte base. */
    val artRank: CardRank? get() = if (baseArt) null else rank
    val name: String get() = if (ultimate) RulesetCatalogue.ultimateDefinition(heroId, rules).namePt
        else abilityId?.let { RulesetCatalogue.cardDefinition(it, rules).namePt }.orEmpty()
}

internal data class BattleFrame(
    val index: Int,
    val step: CauseAndEffectEntry,
    val before: CombatState,
    val after: CombatState,
    val card: BattleCardVisual?,
    val mergeInputs: List<BattleCardVisual> = emptyList()
) {
    val event get() = step.confirmedEvent
    private val rules: RulesetConfig get() = RulesetCatalogue.configFor(before)
    val isHit get() = event is CombatDomainEvent.DamageDealtToEnemy || event is CombatDomainEvent.DamageDealtToHero
    // Bookkeeping stays in the saved event log; the arena plays only meaningful beats.
    private val isPlayTechniqueBuff: Boolean get() {
        val ab = card?.abilityId ?: return false
        return RulesetCatalogue.cardDefinition(ab, rules).cardType in setOf(CardType.POSTURE, CardType.INSPIRATION)
    }
    val isFeatured: Boolean get() = when (val ev = event) {
        is CombatDomainEvent.ActionExecuted -> ev.verb == ActionVerb.FREE_MOVE || ev.verb == ActionVerb.PAID_MOVE ||
            (ev.verb == ActionVerb.PLAY && (ev.abilityId in setOf(CardAbilityId.POSTURA_LEAO, CardAbilityId.ELO_INSPIRACAO) || isPlayTechniqueBuff))
        is CombatDomainEvent.HandMerged -> !ev.fromDrawOrUninspire
        is CombatDomainEvent.CardDrawn, is CombatDomainEvent.PlayedStackDiscarded,
        is CombatDomainEvent.CardDiscarded, is CombatDomainEvent.StackExiled -> false
        else -> isHit || ev is CombatDomainEvent.HandMerged || ev is CombatDomainEvent.BridgeTransferred ||
            ev is CombatDomainEvent.CardPromoted || ev is CombatDomainEvent.GuardGainedByHero ||
            ev is CombatDomainEvent.GuardGainedByEnemy || ev is CombatDomainEvent.StatusAppliedToEnemy ||
            ev is CombatDomainEvent.ActionFailed || ev is CombatDomainEvent.PromotionInvalid ||
            ev is CombatDomainEvent.ControlBlockedByResistance || ev is CombatDomainEvent.CombatEnded ||
            ev is CombatDomainEvent.BossPhase2Entered || ev is CombatDomainEvent.GuardRemovedBeforeHit ||
            // Sobrecarga (0.6.0 Etapa 4): the Rede and its turn are part of what the pair watches.
            ev is CombatDomainEvent.GridMeterRose || ev is CombatDomainEvent.OverloadStarted ||
            ev is CombatDomainEvent.GuardReducedByOverload || ev is CombatDomainEvent.GridMeterReset ||
            // Sentença em Contagem (0.6.0 Etapa 5): the mark and its detonation. The Carga cut of the Gaiola stays a projected
            // BossChargeChanged (like the Supremo's): the bar shows it from the next beat on.
            ev is CombatDomainEvent.DelayedStrikeMarked || ev is CombatDomainEvent.DelayedStrikeDetonated ||
            ev is CombatDomainEvent.MultiHitOverflow || ev is CombatDomainEvent.EnemyBlowBroken || ev is CombatDomainEvent.PackDispersed
    }
    fun concealsHandCardFor(viewer: HeroId): Boolean = card?.heroId != viewer && when (val ev = event) {
        is CombatDomainEvent.CardDrawn, is CombatDomainEvent.HandMerged,
        is CombatDomainEvent.CardPromoted, is CombatDomainEvent.BridgeTransferred -> true
        is CombatDomainEvent.ActionExecuted -> ev.verb == ActionVerb.FREE_MOVE || ev.verb == ActionVerb.PAID_MOVE
        else -> false
    }
    /**
     * MOB-5 (≡ DS-2 parcial): quadro miúdo do replay — movimento na mão, Centelha, Guarda sem carta e fusão. Ele toca a [MINOR_BEAT_SCALE]
     * do tempo base; acertos, golpes de inimigo, Supremo, Ressonância, Quebra e morte ficam com o tempo base.
     */
    val isMinorBeat: Boolean get() = when (val ev = event) {
        is CombatDomainEvent.HandMerged, is CombatDomainEvent.SparkGained -> true
        is CombatDomainEvent.GuardGainedByHero -> card == null
        is CombatDomainEvent.ActionExecuted -> ev.verb == ActionVerb.FREE_MOVE || ev.verb == ActionVerb.PAID_MOVE
        else -> false
    }

    /** Tempo do quadro em 1× (ms), já com o corte dos quadros miúdos ([isMinorBeat]). */
    val durationMs: Int get() = if (isMinorBeat) (baseDurationMs * MINOR_BEAT_SCALE).toInt() else baseDurationMs

    /** Tabela de tempo anterior ao MOB-5 (ms em 1×). Fica como referência do "antes" e para os quadros que não são miúdos. */
    val baseDurationMs: Int get() = when (val ev = event) {
        is CombatDomainEvent.HandMerged -> 700
        is CombatDomainEvent.DamageDealtToEnemy -> if (ev.isResonance || card?.ultimate == true) 1050 else if (card != null) 900 else 620
        is CombatDomainEvent.DamageDealtToHero -> {
            val attacker = before.enemies.firstOrNull { it.instanceId == ev.sourceEnemyId }
            val isHeavy = attacker?.currentIntention?.isSpecial == true ||
                attacker?.kind == EnemyKind.KAEL || attacker?.kind == EnemyKind.AURORA_PERPETUA
            if (isHeavy) 900 else 760
        }
        is CombatDomainEvent.BridgeTransferred -> 650
        is CombatDomainEvent.CardPromoted -> 540
        is CombatDomainEvent.GuardGainedByHero -> if (card != null) 800 else 280
        is CombatDomainEvent.ActionExecuted -> when (ev.verb) {
            ActionVerb.PASS, ActionVerb.BRIDGE -> 60
            ActionVerb.ULTIMATE -> 580
            ActionVerb.PLAY -> if (ev.abilityId in setOf(CardAbilityId.POSTURA_LEAO, CardAbilityId.ELO_INSPIRACAO) || isPlayTechniqueBuff) 900 else 300
            else -> 320
        }
        is CombatDomainEvent.CardDrawn -> 150
        is CombatDomainEvent.PlayedStackDiscarded, is CombatDomainEvent.CardDiscarded,
        is CombatDomainEvent.StackExiled -> 150
        is CombatDomainEvent.SparkGained -> 280
        is CombatDomainEvent.CombatEnded, is CombatDomainEvent.BossPhase2Entered, is CombatDomainEvent.OverloadStarted,
        is CombatDomainEvent.EnemyBlowBroken, is CombatDomainEvent.PackDispersed -> 850
        is CombatDomainEvent.GridMeterRose, is CombatDomainEvent.GuardReducedByOverload -> 600
        is CombatDomainEvent.DelayedStrikeMarked, is CombatDomainEvent.DelayedStrikeDetonated -> 650
        is CombatDomainEvent.MultiHitOverflow -> 420
        is CombatDomainEvent.ActionFailed, is CombatDomainEvent.PromotionInvalid -> 700
        else -> 280
    }

    /** Headline for [viewer]: a hand card hidden from them (partner's move or promoted card) is not named. */
    fun titleFor(viewer: HeroId): String = when (val ev = event) {
        is CombatDomainEvent.ActionExecuted -> if (concealsHandCardFor(viewer)) "Dupla · Movimento na mão" else title
        is CombatDomainEvent.CardPromoted -> PromotionTextPt.arenaTitle(ev, rules, revealName = !concealsHandCardFor(viewer))
        else -> title
    }

    val title: String get() = when (val ev = event) {
        is CombatDomainEvent.HandMerged -> "FUSÃO · ${ev.resultingRank.displayName}"
        is CombatDomainEvent.DamageDealtToEnemy -> if (ev.isResonance) "RESSONÂNCIA DUPLA" else card?.let { "${it.heroId.displayName} · ${it.name}" } ?: ev.sourceLabelPt
        is CombatDomainEvent.DamageDealtToHero -> ev.sourceNamePt
        is CombatDomainEvent.ActionExecuted -> if (ev.verb == ActionVerb.PASS) "${ev.heroId.displayName} passa" else card?.let { "${it.heroId.displayName} · ${it.name}" } ?: "${ev.heroId.displayName} · Movimento"
        is CombatDomainEvent.BridgeTransferred -> "${ev.fromHero.displayName} fortalece ${ev.toHero.displayName}"
        is CombatDomainEvent.CardPromoted -> PromotionTextPt.arenaTitle(ev, rules)
        is CombatDomainEvent.StatusAppliedToEnemy -> ev.statusNamePt
        is CombatDomainEvent.ControlBlockedByResistance -> "${ev.enemyNamePt} resistiu"
        is CombatDomainEvent.ActionFailed -> "${ev.heroId.displayName} · A jogada não saiu"
        is CombatDomainEvent.PromotionInvalid -> "A inspiração não alcançou a carta"
        is CombatDomainEvent.SparkGained -> "${ev.heroId.displayName} · +1 Centelha"
        is CombatDomainEvent.GuardGainedByHero -> if (card != null && card.heroId != ev.heroId)
            "${card.heroId.displayName} protege ${ev.heroId.displayName}" else "${ev.heroId.displayName} · +${ev.amount} Guarda"
        is CombatDomainEvent.GuardGainedByEnemy -> "+${ev.amount} Guarda"
        is CombatDomainEvent.GuardRemovedBeforeHit -> "Guarda removida · ${ev.removedGuard}"
        is CombatDomainEvent.CardDrawn -> "${ev.heroId.displayName} compra"
        is CombatDomainEvent.PlayedStackDiscarded, is CombatDomainEvent.CardDiscarded -> "Carta ao descarte"
        is CombatDomainEvent.CombatEnded -> if (ev.victory) "A vitória é da dupla!" else "A dupla caiu. Vamos de novo?"
        is CombatDomainEvent.BossPhase2Entered -> "${ev.enemyNamePt} despertou!"
        is CombatDomainEvent.GridMeterRose -> "$GRID_METER_LABEL_PT ${ev.newValue}/${ev.threshold}"
        is CombatDomainEvent.OverloadStarted -> OVERLOAD_SEAL_PT.uppercase()
        is CombatDomainEvent.GuardReducedByOverload -> "${ev.heroId.displayName} · Guarda reduzida"
        is CombatDomainEvent.GridMeterReset -> "A Rede voltou a ${ev.newValue}"
        is CombatDomainEvent.DelayedStrikeMarked -> "${ev.ownerHeroId.displayName} marca ${ev.targetNamePt}"
        is CombatDomainEvent.DelayedStrikeDetonated -> "${ev.sourceLabelPt.substringBefore(" (")} detona"
        is CombatDomainEvent.MultiHitOverflow -> "Golpes seguem para ${ev.toEnemyNamePt}"
        is CombatDomainEvent.EnemyBlowBroken -> "Golpe quebrado"
        is CombatDomainEvent.PackDispersed -> "Matilha dispersa"
        else -> step.causeTitlePt
    }

    /** Fala curta contextual do quadro (não vaza cartas ocultas do parceiro nem altera RNG/duração do replay). */
    val banterLine: BanterLine? get() = when (val ev = event) {
        is CombatDomainEvent.DoubleResonanceTriggered -> CombatBanterCatalogue.pick(BanterTrigger.DOUBLE_RESONANCE, turnNumber = before.turnNumber)
        is CombatDomainEvent.DamageDealtToEnemy -> if (ev.isResonance) {
            CombatBanterCatalogue.pick(BanterTrigger.DOUBLE_RESONANCE, turnNumber = before.turnNumber)
        } else null
        is CombatDomainEvent.BossPhase2Entered -> {
            val bossKind = before.enemies.firstOrNull { it.instanceId == ev.enemyId }?.kind
            CombatBanterCatalogue.pick(BanterTrigger.BOSS_PHASE_2, enemyKind = bossKind, turnNumber = before.turnNumber)
        }
        is CombatDomainEvent.EnemyBlowBroken -> CombatBanterCatalogue.pick(BanterTrigger.DUO_BREAK, turnNumber = before.turnNumber)
        is CombatDomainEvent.BridgeTransferred -> CombatBanterCatalogue.pick(BanterTrigger.BRIDGE_SENT, heroId = ev.fromHero, turnNumber = before.turnNumber)
        is CombatDomainEvent.ActionExecuted -> if (ev.verb == ActionVerb.ULTIMATE) {
            CombatBanterCatalogue.pick(BanterTrigger.ULTIMATE_CAST, heroId = ev.heroId, turnNumber = before.turnNumber)
        } else null
        is CombatDomainEvent.EnemyDefeated -> CombatBanterCatalogue.pick(BanterTrigger.ENEMY_DEFEATED, turnNumber = before.turnNumber)
        is CombatDomainEvent.HeroFallen -> CombatBanterCatalogue.pick(BanterTrigger.HERO_FALLEN, heroId = ev.heroId, turnNumber = before.turnNumber)
        is CombatDomainEvent.DamageDealtToHero -> {
            val targetHero = after.hero(ev.targetHeroId)
            val lowHp = targetHero.hp in 1..(targetHero.maxHp * 25 / 100)
            if (lowHp) CombatBanterCatalogue.pick(BanterTrigger.HERO_LOW_HP, heroId = ev.targetHeroId, turnNumber = before.turnNumber) else null
        }
        else -> null
    }

    /** Short arena copy; the full saved event history remains available for inspection. */
    val summaryPt: String? get() = when (val ev = event) {
        is CombatDomainEvent.ActionExecuted -> when {
            ev.verb == ActionVerb.FREE_MOVE || ev.verb == ActionVerb.PAID_MOVE -> "Reorganiza a mão antes das ações."
            ev.abilityId == CardAbilityId.ELO_INSPIRACAO && card?.rank == CardRank.BRONZE ->
                "Prepara o próximo Ataque de Rhen."
            ev.abilityId == CardAbilityId.ELO_INSPIRACAO -> "Apoio para Rhen."
            ev.abilityId in setOf(CardAbilityId.ELO_DE_RESSONANCIA, CardAbilityId.CLAMOR_DA_FORJA) ->
                "Fortalece o parceiro."
            ev.abilityId == CardAbilityId.POSTURA_LEAO -> "Provoca e protege."
            ev.abilityId == CardAbilityId.MURALHA_RUBRA -> "Provoca + Guarda."
            ev.verb == ActionVerb.PLAY -> card?.abilityId?.let { conciseEffectHintPt(it, card.rank, rules) }
            ev.verb == ActionVerb.ULTIMATE -> RulesetCatalogue.ultimateDefinition(ev.heroId, rules).effectTextPt.trimEnd('.')
            else -> null
        }
        is CombatDomainEvent.DamageDealtToEnemy -> {
            val hitBreakdown = when {
                ev.hpLost > 0 && ev.absorbedByGuard > 0 -> "${ev.hpLost} na Vida · ${ev.absorbedByGuard} na Guarda"
                ev.hpLost > 0 -> "${ev.hpLost} na Vida"
                ev.absorbedByGuard > 0 -> "Absorvido pela Guarda (${ev.absorbedByGuard})"
                else -> "${ev.receivedDamage} de dano"
            }
            val effectTag = if (!ev.isResonance && !ev.isReaction) {
                card?.abilityId?.let { conciseDamageMechanicTagPt(it, card.rank, rules) }
            } else null
            if (ev.isResonance) "Ressonância Dupla · $hitBreakdown"
            else listOfNotNull(hitBreakdown, effectTag).joinToString(" · ")
        }
        is CombatDomainEvent.DamageDealtToHero -> {
            val attacker = before.enemies.firstOrNull { it.instanceId == ev.sourceEnemyId }
            val special = attacker?.currentIntention?.isSpecial == true
            val impact = when {
                ev.hpLost == 0 && ev.absorbedByGuard > 0 -> "Bloqueado pela Guarda (${ev.absorbedByGuard})"
                ev.absorbedByGuard > 0 -> "${ev.hpLost} na Vida · ${ev.absorbedByGuard} na Guarda em ${ev.targetHeroId.displayName}"
                else -> "${ev.hpLost} na Vida em ${ev.targetHeroId.displayName}"
            }
            if (special) "Especial · $impact" else impact
        }
        is CombatDomainEvent.BridgeTransferred -> if (ev.mergedWithReceiverBridge)
            "Ponte fundida! Em trânsito."
            else "Em trânsito até o fim do turno."
        is CombatDomainEvent.CardPromoted -> PromotionTextPt.arenaHint(ev, rules)
        is CombatDomainEvent.GuardGainedByHero -> "+${ev.amount} Guarda (${ev.heroId.displayName})."
        is CombatDomainEvent.StatusAppliedToEnemy -> if (step.cancelledIntention) "${ev.enemyNamePt} não age neste turno." else null
        is CombatDomainEvent.CombatEnded -> null
        is CombatDomainEvent.GridMeterRose -> if (ev.newValue >= ev.threshold) "O próximo turno começa em Sobrecarga." else null
        is CombatDomainEvent.OverloadStarted ->
            "1º Ataque +${ev.attackBonusPct}% · Guarda ÷${ev.guardLossDivisor}."
        is CombatDomainEvent.GuardReducedByOverload -> "Sobrecarga: +${ev.gainAfter} Guarda."
        is CombatDomainEvent.DelayedStrikeMarked -> "Detona no fim do turno."
        is CombatDomainEvent.DelayedStrikeDetonated -> null
        is CombatDomainEvent.MultiHitOverflow -> "${ev.remainingHits} golpes seguem."
        is CombatDomainEvent.PackDispersed -> "Sem o Lobo Alfa, ninguém responde ao Chamado."
        is CombatDomainEvent.EnemyBlowBroken -> when {
            ev.isSpecial && ev.wasAlreadyCancelled -> "O golpe já estava cancelado."
            // FE-5 (1): o corte vem do core; a tela só formata. A projeção deste quadro já leva os pontos do corte ao inimigo.
            ev.isSpecial -> "O golpe perde força: -${after.enemies.firstOrNull { it.instanceId == ev.enemyId }
                ?.let { EnemyRules.specialMitigationPct(it, rules) } ?: EnemyRules.maxSpecialMitigationPct(rules)}% de dano."
            ev.dispersedEnemyIds.isNotEmpty() -> "A matilha se dispersa."
            else -> "${ev.enemyNamePt} perde o golpe deste turno."
        }
        else -> null
    }
}

internal fun conciseEffectHintPt(abilityId: CardAbilityId, rank: CardRank, rules: RulesetConfig): String =
    RulesetCatalogue.cardDefinition(abilityId, rules).spec(rank).effectTextPt.trim().trimEnd('.')

internal fun conciseDamageMechanicTagPt(abilityId: CardAbilityId, rank: CardRank, rules: RulesetConfig): String? {
    val spec = RulesetCatalogue.cardDefinition(abilityId, rules).spec(rank)
    val tags = buildList {
        if (spec.removesGuardBeforeHit) add("quebra Guarda")
        if (spec.appliesStun) add("Atordoa")
        if (spec.appliesFreeze) add("Congela")
        if (spec.appliesShatter) add("Estilhaça")
        if (spec.scorchStacksToApply > 0) add("Chamusca")
        if (spec.bossChargeReduction > 0) add("-${spec.bossChargeReduction} Carga")
        if (spec.hitsAllEnemies) add("todos inimigos")
    }
    return tags.take(2).joinToString(", ").ifEmpty { null }
}

internal object CombatPresentation {
    /** Raw event indices remain compatible with saved playback and the complete history. */
    fun nextFeaturedIndex(frames: List<BattleFrame>, from: Int): Int =
        frames.firstOrNull { it.index >= from && it.isFeatured }?.index ?: frames.size

    fun frames(result: TurnResolutionResult, publicPartnerCards: List<PartnerCardPublicView> = emptyList()): List<BattleFrame> {
        var state = result.presentationStartState ?: return emptyList()
        val rules = RulesetCatalogue.configFor(state)
        val allCards = listOf(state.rhen, state.ilsa).flatMap { hero ->
            hero.hand.flatMap { it.members } + hero.drawPile + hero.discardPile + hero.exilePile.map { it.physicalCard }
        }.associateBy { it.id }
        val activeCards = mutableMapOf<HeroId, BattleCardVisual>()
        // The hit of a detonating mark (OP-3) is not the last card its owner played: its frame shows the mark's own label.
        var detonatingLabel: String? = null
        return result.causeAndEffectSteps.mapIndexed { index, step ->
            val before = state
            val event = step.confirmedEvent
            fun visual(stack: HandStack, hero: HeroId) = BattleCardVisual(stack.abilityId, stack.rank, hero, stack.members.map { it.id }, rules = rules)
            fun actionVisual(action: CombatDomainEvent.ActionExecuted): BattleCardVisual {
                val stack = action.originPhysicalCardId?.let { before.hero(action.heroId).findStackByPhysicalId(it) }
                val publicCard = publicPartnerCards.firstOrNull { action.originPhysicalCardId in it.memberPhysicalIds }
                val ability = action.abilityId ?: stack?.abilityId ?: allCards[action.originPhysicalCardId]?.abilityId
                return BattleCardVisual(ability, action.resolvedRank ?: stack?.rank ?: publicCard?.rank ?: CardRank.GOLD, action.heroId,
                    action.cardMotion?.physicalCardIds ?: stack?.members?.map { it.id } ?: listOfNotNull(action.originPhysicalCardId),
                    ultimate = action.verb == ActionVerb.ULTIMATE, publicCardType = publicCard?.cardType?.takeIf { ability == null }, rules = rules)
            }
            val card = when (event) {
                is CombatDomainEvent.ActionExecuted -> {
                    if (event.verb == ActionVerb.PASS) null else actionVisual(event)
                }
                is CombatDomainEvent.HandMerged -> BattleCardVisual(event.abilityId, event.resultingRank, event.heroId, event.memberIds, rules = rules)
                is CombatDomainEvent.CardDrawn -> BattleCardVisual(event.abilityId, CardRank.BRONZE, event.heroId, listOf(event.physicalCardId), rules = rules)
                is CombatDomainEvent.BridgeTransferred -> before.hero(event.fromHero).hand.firstOrNull {
                    it.members.any { card -> card.id in (event.cardMotion?.physicalCardIds ?: event.memberIds) }
                }?.let { visual(it, event.fromHero) }
                is CombatDomainEvent.CardPromoted -> before.hero(event.targetHeroId).findStackByPhysicalId(event.targetPhysicalCardId)?.let {
                    visual(it.copy(rank = event.toRank), event.targetHeroId)
                }
                is CombatDomainEvent.DamageDealtToEnemy -> if (event.isReaction || event.isResonance) null
                    else if (detonatingLabel != null && event.sourceLabelPt == detonatingLabel) null
                    else activeCards[event.sourceHeroId]
                is CombatDomainEvent.DelayedStrikeDetonated -> null
                is CombatDomainEvent.DamageDealtToHero -> null
                is CombatDomainEvent.CardDiscarded -> BattleCardVisual(event.abilityId, event.rankBeforeDiscard, event.heroId, event.memberIds, rules = rules)
                is CombatDomainEvent.GuardGainedByHero -> {
                    // The recipient is not necessarily the caster. A Veil outcome precedes its
                    // PLAY marker, while Ultimate/Investida outcomes follow theirs. Match only
                    // the source of this confirmed outcome, never the recipient's last card.
                    fun matchesSource(candidate: BattleCardVisual): Boolean = candidate.name.isNotEmpty() &&
                        (event.sourcePt == candidate.name || event.sourcePt.startsWith("${candidate.name} ("))
                    val followingAction = result.causeAndEffectSteps.drop(index + 1)
                        .mapNotNull { it.confirmedEvent as? CombatDomainEvent.ActionExecuted }
                        .firstOrNull()
                    followingAction?.takeIf { it.verb == ActionVerb.PLAY && it.abilityId == CardAbilityId.VEU_ESPELHADO }
                        ?.let(::actionVisual)?.takeIf(::matchesSource)
                        ?: activeCards.values.firstOrNull(::matchesSource)
                }
                else -> activeCards[step.actorHeroId]
            }
            if (event is CombatDomainEvent.ActionExecuted) {
                if (card == null) activeCards.remove(event.heroId) else activeCards[event.heroId] = card
            }
            if (event is CombatDomainEvent.PlayedStackDiscarded) activeCards.remove(event.heroId)
            detonatingLabel = when (event) {
                is CombatDomainEvent.DelayedStrikeDetonated -> event.sourceLabelPt
                is CombatDomainEvent.DamageDealtToEnemy -> null
                else -> detonatingLabel
            }
            val inputs = if (event is CombatDomainEvent.HandMerged) before.hero(event.heroId).hand
                .filter { stack -> stack.members.any { it.id in event.memberIds } }.map { visual(it, event.heroId) } else emptyList()
            state = project(state, step, allCards)
            BattleFrame(index, step, before, state, card, inputs)
        }
    }

    /** At the end always use the authoritative final state, including next-turn expirations. */
    fun stateAt(result: TurnResolutionResult, frames: List<BattleFrame>, index: Int, impacted: Boolean): CombatState =
        if (index >= frames.size) result.nextState else frames.getOrNull(index)?.let { if (impacted) it.after else it.before }
            ?: result.presentationStartState ?: result.nextState

    private fun project(state: CombatState, step: CauseAndEffectEntry, cards: Map<String, PhysicalCard>): CombatState {
        fun enemy(id: String, change: (EnemyCombatState) -> EnemyCombatState) = state.copy(enemies = state.enemies.map {
            if (it.instanceId == id) change(it) else it
        })
        fun remove(hero: HeroCombatState, ids: List<String>) = hero.copy(hand = hero.hand.filterNot { stack ->
            stack.members.any { it.id in ids }
        })
        return when (val ev = step.confirmedEvent) {
            is CombatDomainEvent.DamageDealtToEnemy -> enemy(ev.targetEnemyId) { it.copy(hp = ev.remainingHp, guard = ev.remainingGuard) }
            is CombatDomainEvent.DamageDealtToHero -> state.updateHero(ev.targetHeroId) { it.copy(hp = ev.remainingHp, guard = ev.remainingGuard) }
            is CombatDomainEvent.GuardRemovedBeforeHit -> enemy(ev.targetEnemyId) { it.copy(guard = 0) }
            is CombatDomainEvent.GuardGainedByEnemy -> enemy(ev.enemyId) { it.copy(guard = ev.newGuard) }
            is CombatDomainEvent.GuardGainedByHero -> state.updateHero(ev.heroId) { it.copy(guard = ev.newGuard) }
            is CombatDomainEvent.BossChargeChanged -> enemy(ev.enemyId) { it.copy(charge = ev.newCharge, specialMitigationPoints = ev.specialMitigationPoints) }
            is CombatDomainEvent.StatusAppliedToEnemy -> if (step.cancelledIntention) enemy(ev.enemyId) {
                it.copy(isControlledThisTurn = true, currentIntention = it.currentIntention.copy(isCancelled = true))
            } else state
            // Quebra em Dupla (5.0-J.5): the break weakens the Especial without touching the Carga (no BossChargeChanged), or cancels the blow.
            is CombatDomainEvent.EnemyBlowBroken -> {
                val cut = RulesetCatalogue.configFor(state).specialMitigationMaxPoints
                state.copy(
                    duoBreak = state.duoBreak.copy(brokenEnemyIds = state.duoBreak.brokenEnemyIds + ev.enemyId),
                    enemies = state.enemies.map { when {
                        it.instanceId == ev.enemyId && ev.isSpecial ->
                            if (it.currentIntention.isCancelled) it else it.copy(specialMitigationPoints = cut)
                        it.instanceId == ev.enemyId || it.instanceId in ev.dispersedEnemyIds ->
                            it.copy(currentIntention = it.currentIntention.copy(isCancelled = true))
                        else -> it
                    } }
                )
            }
            is CombatDomainEvent.EnemyDefeated -> enemy(ev.enemyId) { it.copy(hp = 0) }
            is CombatDomainEvent.PackDispersed -> state.copy(enemies = state.enemies.map {
                if (it.instanceId in ev.dispersedEnemyIds) it.copy(currentIntention = it.currentIntention.copy(isCancelled = true)) else it
            })
            is CombatDomainEvent.HeroFallen -> state.updateHero(ev.heroId) { it.copy(hp = 0) }
            is CombatDomainEvent.SparkGained -> state.updateHero(ev.heroId) { it.copy(sparks = ev.newSparks, careerSparksGained = ev.careerSparks) }
            is CombatDomainEvent.ActionExecuted -> state.updateHero(ev.heroId) { hero ->
                when (ev.verb) {
                    ActionVerb.PLAY -> remove(hero, listOfNotNull(ev.originPhysicalCardId))
                    ActionVerb.ULTIMATE -> hero.copy(sparks = 0, ultimateState = UltimateState.INACTIVE)
                    ActionVerb.FREE_MOVE, ActionVerb.PAID_MOVE -> {
                        val stack = ev.originPhysicalCardId?.let { hero.findStackByPhysicalId(it) }
                        if (stack == null) hero else {
                            val hand = hero.hand.filterNot { it == stack }.toMutableList()
                            hand.add((ev.cardMotion?.to?.handIndex ?: hand.size).coerceIn(0, hand.size), stack)
                            hero.copy(hand = hand)
                        }
                    }
                    else -> hero
                }
            }
            is CombatDomainEvent.BridgeTransferred -> {
                val ids = ev.cardMotion?.physicalCardIds ?: ev.memberIds
                val stack = state.hero(ev.fromHero).hand.firstOrNull { it.members.any { member -> member.id in ids } }
                if (stack == null) state else state.updateHero(ev.fromHero) { remove(it, ids) }
                    .updateHero(ev.toHero) { it.copy(hand = listOf(stack.copy(inTransit = true)) + it.hand) }
            }
            is CombatDomainEvent.HandMerged -> state.updateHero(ev.heroId) { hero ->
                val participating = hero.hand.filter { stack -> stack.members.any { it.id in ev.memberIds } }
                val hand = hero.hand.filterNot { it in participating }.toMutableList()
                val members = ev.memberIds.mapNotNull { cards[it] }
                if (members.size != ev.memberIds.size) hero else {
                    val merged = HandStack(ev.abilityId, RulesetCatalogue.cardDefinition(ev.abilityId, RulesetCatalogue.configFor(state)).cardType, ev.resultingRank,
                        members, inTransit = participating.any { it.inTransit })
                    hand.add((ev.cardMotion?.to?.handIndex ?: 0).coerceIn(0, hand.size), merged)
                    hero.copy(hand = hand)
                }
            }
            is CombatDomainEvent.CardPromoted -> state.updateHero(ev.targetHeroId) { hero -> hero.copy(hand = hero.hand.map {
                if (it.containsPhysicalId(ev.targetPhysicalCardId)) it.copy(rank = ev.toRank, inspired = true) else it
            }) }
            is CombatDomainEvent.CardDrawn -> state.updateHero(ev.heroId) { hero ->
                val card = cards[ev.physicalCardId]
                if (card == null) hero else hero.copy(hand = hero.hand + HandStack(card.abilityId, card.cardType, CardRank.BRONZE, listOf(card)))
            }
            is CombatDomainEvent.PlayedStackDiscarded -> state.updateHero(ev.heroId) { remove(it, ev.memberIds) }
            is CombatDomainEvent.CardDiscarded -> state.updateHero(ev.heroId) { remove(it, ev.memberIds) }
            is CombatDomainEvent.StackExiled -> state.updateHero(ev.heroId) { remove(it, ev.memberIds) }
            // Sobrecarga: the meter on the stage follows the Rede of the confirmed turn.
            is CombatDomainEvent.GridMeterRose -> state.copy(gridMeter = ev.newValue)
            is CombatDomainEvent.GridMeterReset -> state.copy(gridMeter = ev.newValue, overloadThisTurn = false)
            is CombatDomainEvent.OverloadStarted -> state.copy(overloadThisTurn = true)
            // OP-3: the mark shows on the enemy from the play to its detonation (the final state is the engine's, stateAt).
            is CombatDomainEvent.DelayedStrikeMarked -> enemy(ev.targetEnemyId) { e ->
                if (e.delayedStrikes.any { it.effectId == ev.effectId }) e else e.copy(delayedStrikes = e.delayedStrikes + DelayedStrike(
                    effectId = ev.effectId, ownerHeroId = ev.ownerHeroId, sourceLabelPt = ev.sourceLabelPt, baseDamage = ev.baseDamage,
                    appliesShatter = ev.appliesShatter, order = e.delayedStrikes.size + 1, markedOnTurn = state.turnNumber
                ))
            }
            is CombatDomainEvent.DelayedStrikeDetonated -> enemy(ev.targetEnemyId) { e ->
                e.copy(delayedStrikes = e.delayedStrikes.filterNot { it.effectId == ev.effectId })
            }
            // FE-2: no `else`. These only celebrate in the projection ([CELEBRATION_ONLY_EVENTS]); the final state comes from the engine
            // (stateAt). DoubleResonanceTriggered is a celebration, not a second damage event.
            is CombatDomainEvent.PerkTriggered, is CombatDomainEvent.TurnStarted, is CombatDomainEvent.CalmariaTriggered,
            is CombatDomainEvent.InspiredExpiredAndMerged, is CombatDomainEvent.DeckReshuffled, is CombatDomainEvent.ActionFailed,
            is CombatDomainEvent.SparkGainRefused, is CombatDomainEvent.PromotionInvalid, is CombatDomainEvent.GuardReducedByOverload,
            is CombatDomainEvent.ControlBlockedByResistance, is CombatDomainEvent.DebuffAppliedOrBlockedOnHero,
            is CombatDomainEvent.DoubleResonanceTriggered, is CombatDomainEvent.CombatEnded, is CombatDomainEvent.BossPhase2Entered,
            is CombatDomainEvent.MultiHitOverflow -> state
            // A step without a confirmed event (old saves) projects nothing.
            null -> state
        }
    }

    /**
     * FE-2: every [CombatDomainEvent] subtype is classified for [project]. "Muda estado": the projection copies the value the event carries
     * into the shown state. "Só celebra": the frame plays, the shown state stays, and the engine's final state arrives at the end (stateAt).
     * `CombatPresentationTest` walks the sealed subtypes and fails when one is missing here; the `when` in [project] has no `else`.
     */
    val STATE_CHANGING_EVENTS: Set<KClass<out CombatDomainEvent>> = setOf(
        CombatDomainEvent.DamageDealtToEnemy::class, CombatDomainEvent.DamageDealtToHero::class,
        CombatDomainEvent.GuardRemovedBeforeHit::class, CombatDomainEvent.GuardGainedByEnemy::class,
        CombatDomainEvent.GuardGainedByHero::class, CombatDomainEvent.BossChargeChanged::class,
        CombatDomainEvent.StatusAppliedToEnemy::class, CombatDomainEvent.EnemyBlowBroken::class,
        CombatDomainEvent.EnemyDefeated::class, CombatDomainEvent.PackDispersed::class, CombatDomainEvent.HeroFallen::class,
        CombatDomainEvent.SparkGained::class, CombatDomainEvent.ActionExecuted::class, CombatDomainEvent.BridgeTransferred::class,
        CombatDomainEvent.HandMerged::class, CombatDomainEvent.CardPromoted::class, CombatDomainEvent.CardDrawn::class,
        CombatDomainEvent.PlayedStackDiscarded::class, CombatDomainEvent.CardDiscarded::class, CombatDomainEvent.StackExiled::class,
        CombatDomainEvent.GridMeterRose::class, CombatDomainEvent.GridMeterReset::class, CombatDomainEvent.OverloadStarted::class,
        CombatDomainEvent.DelayedStrikeMarked::class, CombatDomainEvent.DelayedStrikeDetonated::class
    )

    val CELEBRATION_ONLY_EVENTS: Set<KClass<out CombatDomainEvent>> = setOf(
        CombatDomainEvent.PerkTriggered::class, CombatDomainEvent.TurnStarted::class, CombatDomainEvent.CalmariaTriggered::class,
        CombatDomainEvent.InspiredExpiredAndMerged::class, CombatDomainEvent.DeckReshuffled::class, CombatDomainEvent.ActionFailed::class,
        CombatDomainEvent.SparkGainRefused::class, CombatDomainEvent.PromotionInvalid::class,
        CombatDomainEvent.GuardReducedByOverload::class, CombatDomainEvent.ControlBlockedByResistance::class,
        CombatDomainEvent.DebuffAppliedOrBlockedOnHero::class, CombatDomainEvent.DoubleResonanceTriggered::class,
        CombatDomainEvent.CombatEnded::class, CombatDomainEvent.BossPhase2Entered::class, CombatDomainEvent.MultiHitOverflow::class
    )
}
