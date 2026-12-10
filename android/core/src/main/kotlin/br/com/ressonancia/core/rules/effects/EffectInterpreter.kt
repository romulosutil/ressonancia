package br.com.ressonancia.core.rules.effects

import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.DamageAndEffectsRules
import br.com.ressonancia.core.rules.DelayedStrikeRules
import br.com.ressonancia.core.rules.EloPromotionRules
import br.com.ressonancia.core.rules.HeroGuardRules
import br.com.ressonancia.core.rules.OverloadRules

/**
 * Executes a list of [EffectOp] (in list order: an Announce fires where it stands) and emits [CombatDomainEvent].
 * Decides only from the ops, the [CardType] (which hits are Attack/Ponte hits) and [heroId] (who acts; journey perks that belong to one
 * hero); never branches on which card it is. [abilityId] is only copied into the ActionExecuted event.
 */
object EffectInterpreter {
    /**
     * The one resolution of a [HeroTargetSpec] (GainGuard, Reflect, DebuffShield, RequireHeroStanding, PartnerNextAttackFixed, the guard
     * announcement and the play validation all use it):
     * - SELF: who plays ([actor]); PARTNER: the actor's partner.
     * - CHOSEN_HERO: the hero of an [ActionTarget.HeroTarget]. Without one (no target or a target of another kind) the rule is, explicitly,
     *   the actor: "sem herói escolhido, a carta vai para quem jogou" (same rule as the play validation since 0.1; the parity oracle pins it).
     * - ALL_STANDING_HEROES: Rhen then Ilsa (fixed order), Caídos left out.
     */
    fun resolveHeroTargets(spec: HeroTargetSpec, actor: HeroId, target: ActionTarget?, state: CombatState): List<HeroId> = when (spec) {
        HeroTargetSpec.SELF -> listOf(actor)
        HeroTargetSpec.PARTNER -> listOf(actor.partner())
        HeroTargetSpec.CHOSEN_HERO -> listOf((target as? ActionTarget.HeroTarget)?.heroId ?: actor)
        HeroTargetSpec.ALL_STANDING_HEROES -> listOf(HeroId.RHEN, HeroId.ILSA).filter { !state.hero(it).isFallen }
    }

    fun interpret(
        state: CombatState,
        heroId: HeroId,
        cardType: CardType,
        slotLabel: String,
        originId: String,
        target: ActionTarget,
        cardNamePt: String,
        rank: CardRank,
        playMotion: CardMotion?,
        abilityId: CardAbilityId?,
        ops: List<EffectOp>,
        eventsOut: MutableList<CombatDomainEvent>,
        config: RulesetConfig,
        emitPresentationEvents: Boolean = true
    ): CombatState {
        var currentState = state
        var primaryTargetId: String? = null
        var promotedCount = 0
        // OP-1 Sincronia of the card (SyncBonusFixed precedes its Damage); 0 for every other card.
        var syncBonus = 0
        fun syncBonusOn(enemyId: String): Int =
            if (syncBonus > 0 && DamageAndEffectsRules.partnerHitThisTurn(currentState, heroId, enemyId)) syncBonus else 0

        fun consumeAttackBonuses() {
            // Consume the actor's nextAttackBonusFixed (Elo/Runa) after the Attack card's hits
            if (currentState.hero(heroId).nextAttackBonusFixed > 0) {
                currentState = currentState.updateHero(heroId) { it.copy(nextAttackBonusFixed = 0) }
            }
            // P-2 (Fornalha Azul): the hero's own bonus is spent by the same card.
            if ((currentState.selfNextAttackBonusFixed[heroId] ?: 0) > 0) {
                currentState = currentState.copy(selfNextAttackBonusFixed = currentState.selfNextAttackBonusFixed - heroId)
            }
            // Journey perk "Brasa Rancorosa" (0.5.0): the Attack card that carried the bonus consumes it (every hit of the card had it).
            val grudgePct = currentState.modifiers?.grudgeNextAttackPct ?: 0
            if (heroId == HeroId.RHEN && grudgePct > 0 && currentState.perkTriggers.grudgeArmed) {
                currentState = currentState.copy(perkTriggers = currentState.perkTriggers.copy(grudgeArmed = false))
                if (currentState.modifiers?.announcePerks == true) {
                    eventsOut.add(
                        CombatDomainEvent.PerkTriggered(
                            perkId = JourneyPerkId.DANO_RHEN,
                            heroId = HeroId.RHEN,
                            targetEnemyId = (target as? ActionTarget.EnemyTarget)?.enemyInstanceId,
                            perkNamePt = JourneyBalance.perk(JourneyPerkId.DANO_RHEN).namePt,
                            detailPt = "+$grudgePct% em $cardNamePt"
                        )
                    )
                }
            }
        }

        fun resolvePrimaryTarget(): String? {
            if (primaryTargetId != null) return primaryTargetId
            val requestedEnemyId = (target as? ActionTarget.EnemyTarget)?.enemyInstanceId
            val resolved = DamageAndEffectsRules.resolveLivingEnemyTarget(currentState.enemies, requestedEnemyId)
            primaryTargetId = resolved?.instanceId
            return primaryTargetId
        }

        fun resolveHeroTargets(targetSpec: HeroTargetSpec): List<HeroId> =
            resolveHeroTargets(targetSpec, heroId, target, currentState)

        for (op in ops) {
            when (op) {
                is EffectOp.MarkInspirationUsedThisTurn -> {
                    currentState = if (config.inspirationLimitPerHero) {
                        currentState.copy(inspirationResolvedBy = currentState.inspirationResolvedBy + heroId)
                    } else {
                        currentState.copy(eloResolvedThisTurn = true)
                    }
                }

                is EffectOp.ConsumeAttackBonuses -> {
                    consumeAttackBonuses()
                }

                is EffectOp.RequireHeroStanding -> {
                    // Every resolved hero must stand; ALL_STANDING_HEROES (Caídos already left out) fails only when nobody stands.
                    val targetHeroIds = resolveHeroTargets(op.target)
                    if (targetHeroIds.isEmpty() || targetHeroIds.any { currentState.hero(it).isFallen }) {
                        eventsOut.add(
                            CombatDomainEvent.ActionFailed(
                                heroId = heroId,
                                slotLabel = slotLabel,
                                verb = ActionVerb.PLAY,
                                originPhysicalCardId = originId,
                                reason = op.failureReason,
                                costSpent = true
                            )
                        )
                        return currentState
                    }
                }

                is EffectOp.Announce -> {
                    if (!emitPresentationEvents) continue
                    val summary = when (op.style) {
                        is AnnouncementStyle.Played ->
                            "${heroId.displayName} jogou $cardNamePt (${rank.displayName})."

                        is AnnouncementStyle.Activated ->
                            "${heroId.displayName} ativou $cardNamePt (${rank.displayName})."

                        is AnnouncementStyle.ProtectedPairGold ->
                            "${heroId.displayName} protegeu a dupla com $cardNamePt (${rank.displayName})."

                        is AnnouncementStyle.GrantedGuardToTarget -> {
                            // Names who the card's Guarda went to, through the same resolution as its GainGuard op.
                            val guardTarget = ops.filterIsInstance<EffectOp.GainGuard>().firstOrNull()?.target ?: HeroTargetSpec.CHOSEN_HERO
                            val targetNames = resolveHeroTargets(guardTarget).joinToString(" e ") { it.displayName }
                            "${heroId.displayName} concedeu Guarda a $targetNames com $cardNamePt (${rank.displayName})."
                        }

                        is AnnouncementStyle.InspiredPartner ->
                            "${heroId.displayName} inspirou ${heroId.partner().displayName} (+${op.style.bonusFixed} no próximo Ataque deste turno)."

                        is AnnouncementStyle.PromotionSummary -> {
                            if (promotedCount > 0) {
                                "${heroId.displayName} usou $cardNamePt (${rank.displayName}): $promotedCount carta(s) de ${heroId.partner().displayName} promovida(s)."
                            } else {
                                "A carta marcada saiu da mão ou era incompatível. A promoção não aconteceu. 1 ação foi gasta."
                            }
                        }
                    }

                    eventsOut.add(
                        CombatDomainEvent.ActionExecuted(
                            heroId = heroId,
                            slotLabel = slotLabel,
                            verb = ActionVerb.PLAY,
                            originPhysicalCardId = originId,
                            abilityId = abilityId,
                            resolvedRank = rank,
                            summaryPt = summary,
                            cardMotion = playMotion
                        )
                    )
                }

                is EffectOp.Damage -> {
                    // A hit of 0 would still fire DamageDealtToEnemy and the hit perks (ghost hit): the compiler never emits it.
                    require(op.amount > 0) { "Damage(${op.amount}) em $cardNamePt: dano de carta precisa ser > 0" }
                    val isAttack = cardType == CardType.ATTACK
                    val isBridge = cardType == CardType.BRIDGE
                    when (op.target) {
                        EnemyTargetSpec.ALL_ENEMIES -> {
                            val livingIds = currentState.enemies.filter { it.isAlive }.map { it.instanceId }
                            val mainId = resolvePrimaryTarget() ?: livingIds.firstOrNull()
                            for (eId in livingIds) {
                                if (currentState.phase != CombatPhase.PLANNING) break
                                val skipFixed = config.fixedBonusMainTargetOnly && eId != mainId
                                currentState = DamageAndEffectsRules.applyDamageToEnemy(
                                    state = currentState,
                                    sourceHeroId = heroId,
                                    sourceLabelPt = "$cardNamePt (${rank.displayName})",
                                    targetEnemyId = eId,
                                    baseDamage = op.amount,
                                    isAttackCard = isAttack,
                                    isBridgeCard = isBridge,
                                    removesGuardBeforeHit = op.removesGuardBeforeHit,
                                    isFixedReactionOrResonance = false,
                                    isReaction = false,
                                    isResonance = false,
                                    eventsOut = eventsOut,
                                    config = config,
                                    syncBonusFixed = if (skipFixed) 0 else syncBonusOn(eId),
                                    countsForSync = true,
                                    skipFixedBonuses = skipFixed
                                )
                            }
                        }

                        EnemyTargetSpec.CHOSEN_ENEMY -> {
                            val targetId = resolvePrimaryTarget()
                            if (targetId != null) {
                                currentState = DamageAndEffectsRules.applyDamageToEnemy(
                                    state = currentState,
                                    sourceHeroId = heroId,
                                    sourceLabelPt = "$cardNamePt (${rank.displayName})",
                                    targetEnemyId = targetId,
                                    baseDamage = op.amount,
                                    isAttackCard = isAttack,
                                    isBridgeCard = isBridge,
                                    removesGuardBeforeHit = op.removesGuardBeforeHit,
                                    isFixedReactionOrResonance = false,
                                    isReaction = false,
                                    isResonance = false,
                                    eventsOut = eventsOut,
                                    config = config,
                                    syncBonusFixed = syncBonusOn(targetId),
                                    countsForSync = true
                                )
                            }
                        }
                    }
                }

                is EffectOp.MultiHit -> {
                    require(op.hits >= 1 && op.perHit > 0) { "MultiHit(${op.hits}x${op.perHit}) inválido em $cardNamePt" }
                    val isAttack = cardType == CardType.ATTACK
                    val isBridge = cardType == CardType.BRIDGE
                    var remainingHits = op.hits
                    var currentTargetId = resolvePrimaryTarget()
                    var isPrimary = true
                    while (remainingHits > 0 && currentTargetId != null && currentState.phase == CombatPhase.PLANNING) {
                        val enemy = currentState.enemies.firstOrNull { it.instanceId == currentTargetId && it.isAlive } ?: break
                        val removesGuard = isPrimary && op.removesGuardBeforeHit
                        val skipFixed = !isPrimary
                        val syncForTarget = if (isPrimary) syncBonusOn(enemy.instanceId) else 0
                        val (usedHits, _) = DamageAndEffectsRules.computeMultiHitForTarget(
                            state = currentState,
                            sourceHeroId = heroId,
                            enemy = enemy,
                            maxHits = remainingHits,
                            perHit = op.perHit,
                            removesGuardBeforeHit = removesGuard,
                            isAttackCard = isAttack,
                            isBridgeCard = isBridge,
                            config = config,
                            syncBonusFixed = syncForTarget,
                            skipFixedBonuses = skipFixed
                        )
                        currentState = DamageAndEffectsRules.applyDamageToEnemy(
                            state = currentState,
                            sourceHeroId = heroId,
                            sourceLabelPt = "$cardNamePt (${rank.displayName})",
                            targetEnemyId = enemy.instanceId,
                            baseDamage = usedHits * op.perHit,
                            isAttackCard = isAttack,
                            isBridgeCard = isBridge,
                            removesGuardBeforeHit = removesGuard,
                            isFixedReactionOrResonance = false,
                            isReaction = false,
                            isResonance = false,
                            eventsOut = eventsOut,
                            config = config,
                            syncBonusFixed = syncForTarget,
                            countsForSync = true,
                            skipFixedBonuses = skipFixed
                        )
                        remainingHits -= usedHits
                        if (remainingHits > 0 && currentState.phase == CombatPhase.PLANNING) {
                            val nextEnemy = DamageAndEffectsRules.resolveLivingEnemyTarget(currentState.enemies, enemy.instanceId)
                            if (nextEnemy == null) {
                                break
                            }
                            eventsOut.add(
                                CombatDomainEvent.MultiHitOverflow(
                                    sourceHeroId = heroId,
                                    sourceLabelPt = "$cardNamePt (${rank.displayName})",
                                    fromEnemyId = enemy.instanceId,
                                    fromEnemyNamePt = enemy.kind.displayName,
                                    toEnemyId = nextEnemy.instanceId,
                                    toEnemyNamePt = nextEnemy.kind.displayName,
                                    remainingHits = remainingHits
                                )
                            )
                            currentTargetId = nextEnemy.instanceId
                            isPrimary = false
                        }
                    }
                }

                // Post-damage statuses on the primary target if still alive and combat continues (§8.1, §8.2), in the compiled order
                // Scorch → Freeze → Stun → Shatter. For Prisão Ouro: Freeze first, then Shatter; failing Freeze due to Resistance does
                // NOT block Shatter!
                is EffectOp.Scorch -> {
                    val targetId = resolvePrimaryTarget()
                    if (targetId != null && currentState.phase == CombatPhase.PLANNING && op.stacks > 0) {
                        currentState = DamageAndEffectsRules.applyScorchToEnemy(
                            state = currentState,
                            targetEnemyId = targetId,
                            stacksToAdd = op.stacks,
                            eventsOut = eventsOut,
                            config = config
                        )
                    }
                }

                is EffectOp.Freeze -> {
                    val targetId = resolvePrimaryTarget()
                    if (targetId != null && currentState.phase == CombatPhase.PLANNING) {
                        val (afterFreeze, froze) = DamageAndEffectsRules.applyControlToEnemy(
                            state = currentState,
                            targetEnemyId = targetId,
                            ignoreResistance = false,
                            controlLabelPt = "Congelar",
                            eventsOut = eventsOut,
                            config = config,
                            isFreeze = true
                        )
                        currentState = afterFreeze
                        // Journey perk "Gelo e Brasa": Ilsa's freeze arms Rhen's next Attack on this enemy.
                        if (froze && heroId == HeroId.ILSA && (currentState.modifiers?.freezeFollowupPct ?: 0) > 0) {
                            currentState = currentState.copy(enemies = currentState.enemies.map {
                                if (it.instanceId == targetId) it.copy(followupArmed = true) else it
                            })
                        }
                    }
                }

                is EffectOp.Stun -> {
                    val targetId = resolvePrimaryTarget()
                    if (targetId != null && currentState.phase == CombatPhase.PLANNING) {
                        currentState = DamageAndEffectsRules.applyControlToEnemy(
                            state = currentState,
                            targetEnemyId = targetId,
                            ignoreResistance = false,
                            controlLabelPt = "Atordoar",
                            eventsOut = eventsOut,
                            config = config
                        ).first
                    }
                }

                is EffectOp.Shatter -> {
                    val targetId = resolvePrimaryTarget()
                    if (targetId != null && currentState.phase == CombatPhase.PLANNING) {
                        currentState = DamageAndEffectsRules.applyShatterToEnemy(
                            state = currentState,
                            targetEnemyId = targetId,
                            eventsOut = eventsOut,
                            config = config
                        )
                    }
                }

                is EffectOp.SplashOthers -> {
                    // The primary is never hit twice, even if it fell. Remaining living targets
                    // receive one attack component through the same damage/modifier rules.
                    if (primaryTargetId != null && op.amount > 0) {
                        val others = currentState.enemies.filter {
                            it.isAlive && it.instanceId != primaryTargetId
                        }.map { it.instanceId }
                        for (otherId in others) {
                            if (currentState.phase != CombatPhase.PLANNING) break
                            currentState = DamageAndEffectsRules.applyDamageToEnemy(
                                state = currentState,
                                sourceHeroId = heroId,
                                sourceLabelPt = "$cardNamePt · onda (${rank.displayName})",
                                targetEnemyId = otherId,
                                baseDamage = op.amount,
                                isAttackCard = (cardType == CardType.ATTACK),
                                isBridgeCard = false,
                                removesGuardBeforeHit = false,
                                isFixedReactionOrResonance = false,
                                isReaction = false,
                                isResonance = false,
                                eventsOut = eventsOut,
                                config = config,
                                countsForSync = true,
                                skipFixedBonuses = config.fixedBonusMainTargetOnly
                            )
                        }
                    }
                }

                is EffectOp.GainGuard -> {
                    val source = op.sourceLabelOverride ?: "$cardNamePt (${rank.displayName})"
                    val targetHeroIds = resolveHeroTargets(op.target)
                    for (targetHeroId in targetHeroIds) {
                        val targetHero = currentState.hero(targetHeroId)
                        if ((op.amount > 0 || op.alwaysEmitEvent) && !targetHero.isFallen) {
                            currentState = HeroGuardRules.grantGuard(currentState, targetHeroId, op.amount, source, eventsOut, config)
                        }
                    }
                }

                is EffectOp.Reflect -> {
                    for (targetHeroId in resolveHeroTargets(op.target)) {
                        val targetHero = currentState.hero(targetHeroId)
                        if (!targetHero.isFallen) {
                            val newReflection = maxOf(targetHero.veilReflection, op.amount)
                            currentState = currentState.updateHero(targetHeroId) {
                                it.copy(veilReflection = newReflection)
                            }
                        }
                    }
                }

                is EffectOp.DebuffShield -> {
                    for (targetHeroId in resolveHeroTargets(op.target)) {
                        val targetHero = currentState.hero(targetHeroId)
                        if (!targetHero.isFallen) {
                            currentState = currentState.updateHero(targetHeroId) {
                                it.copy(veilDebuffProtection = true)
                            }
                        }
                    }
                }

                is EffectOp.Posture -> {
                    // Posture repeats keep the highest reduction, highest counter-attack, and immunity if any was Gold (§8.1)
                    currentState = currentState.updateHero(heroId) { h ->
                        h.copy(
                            hasProvoke = h.hasProvoke || op.provoke,
                            postureDamageReductionPct = maxOf(h.postureDamageReductionPct, op.reductionPct),
                            postureCounterAttack = maxOf(h.postureCounterAttack, op.counterAttack),
                            postureDebuffImmunity = h.postureDebuffImmunity || op.debuffImmunity
                        )
                    }
                }

                is EffectOp.PartnerNextAttackFixed -> {
                    // A Caído partner gets no bonus: the part of the card that is for the partner is skipped and the rest resolves
                    // (Runa Ouro, B). A card whose whole effect is this bonus required the partner standing before (RequireHeroStanding).
                    for (partnerId in resolveHeroTargets(HeroTargetSpec.PARTNER)) {
                        if (currentState.hero(partnerId).isFallen) continue
                        currentState = currentState.updateHero(partnerId) {
                            it.copy(nextAttackBonusFixed = it.nextAttackBonusFixed + op.amount)
                        }
                    }
                }

                is EffectOp.Promote -> {
                    val partnerId = heroId.partner()
                    val rawTargets = when (target) {
                        is ActionTarget.PromotionTargets -> target.targetPhysicalCardIds
                        else -> emptyList()
                    }.take(op.maxTargets)

                    if (rawTargets.isEmpty()) {
                        eventsOut.add(
                            CombatDomainEvent.PromotionInvalid(
                                targetHeroId = partnerId,
                                targetPhysicalCardId = "nenhum",
                                reason = ActionFailureReason.PROMOTION_TARGET_NOT_IN_HAND
                            )
                        )
                    }

                    val alreadyPromotedStackPrimaryIds = mutableSetOf<String>()

                    for (targetCardId in rawTargets) {
                        val currentPartner = currentState.hero(partnerId)
                        val stackIdx = currentPartner.findStackIndexByPhysicalId(targetCardId)
                        if (stackIdx == -1) {
                            eventsOut.add(
                                CombatDomainEvent.PromotionInvalid(
                                    targetHeroId = partnerId,
                                    targetPhysicalCardId = targetCardId,
                                    reason = ActionFailureReason.PROMOTION_TARGET_NOT_IN_HAND
                                )
                            )
                            continue
                        }

                        val targetStack = currentPartner.hand[stackIdx]
                        if (targetStack.primaryPhysicalId in alreadyPromotedStackPrimaryIds) {
                            continue
                        }
                        if (targetStack.inTransit) {
                            eventsOut.add(
                                CombatDomainEvent.PromotionInvalid(
                                    targetHeroId = partnerId,
                                    targetPhysicalCardId = targetCardId,
                                    reason = ActionFailureReason.PROMOTION_TARGET_IN_TRANSIT
                                )
                            )
                            continue
                        }
                        if (!EloPromotionRules.rankPromotable(op.onlyBronzeTargets, targetStack.rank)) {
                            eventsOut.add(
                                CombatDomainEvent.PromotionInvalid(
                                    targetHeroId = partnerId,
                                    targetPhysicalCardId = targetCardId,
                                    reason = ActionFailureReason.PROMOTION_TARGET_RANK_INCOMPATIBLE
                                )
                            )
                            continue
                        }

                        val fromRank = targetStack.rank
                        val toRank = fromRank.promoteByOne()
                        val promotedStack = targetStack.copy(
                            rank = toRank,
                            inspired = true
                        )
                        val updatedHand = currentPartner.hand.toMutableList()
                        updatedHand[stackIdx] = promotedStack
                        currentState = currentState.updateHero(partnerId) {
                            it.copy(hand = updatedHand)
                        }
                        alreadyPromotedStackPrimaryIds.add(promotedStack.primaryPhysicalId)
                        promotedCount++

                        eventsOut.add(
                            CombatDomainEvent.CardPromoted(
                                targetHeroId = partnerId,
                                targetPhysicalCardId = targetCardId,
                                fromRank = fromRank,
                                toRank = toRank,
                                abilityId = targetStack.abilityId,
                                sourceAbilityId = abilityId
                            )
                        )
                    }
                }

                is EffectOp.ExileStackOnPlay -> {
                    // Stack disposition is handled in the caller.
                }

                is EffectOp.SyncBonusFixed -> {
                    syncBonus = op.amount
                }

                is EffectOp.ReduceBossCharge -> {
                    // OP-4 on the primary target, through the Supremo's own function (a common enemy is untouched).
                    val targetId = resolvePrimaryTarget()
                    if (targetId != null && currentState.phase == CombatPhase.PLANNING) {
                        currentState = currentState.copy(enemies = currentState.enemies.map { enemy ->
                            if (enemy.instanceId == targetId) {
                                DamageAndEffectsRules.reduceBossCharge(enemy, op.amount, cardNamePt, eventsOut, config)
                            } else enemy
                        })
                    }
                }

                is EffectOp.MarkDelayedStrike -> {
                    // OP-3: the mark on the primary target (redirected like every other op of the card); it detonates at step 7.
                    val targetId = resolvePrimaryTarget()
                    if (targetId != null && currentState.phase == CombatPhase.PLANNING && op.amount > 0) {
                        val mark = DelayedStrikeRules.newMark(
                            state = currentState,
                            heroId = heroId,
                            cardType = cardType,
                            sourceLabelPt = "$cardNamePt (${rank.displayName})",
                            amount = op.amount,
                            appliesShatter = op.appliesShatter,
                            originPhysicalCardId = originId,
                            config = config
                        )
                        currentState = DelayedStrikeRules.applyMark(currentState, targetId, mark, eventsOut)
                    }
                }

                is EffectOp.SelfNextAttackFixed -> {
                    // P-2: the actor plays it, so the actor stands. Two sources add up; the fixed-bonus cap applies at the hit.
                    val current = currentState.selfNextAttackBonusFixed[heroId] ?: 0
                    currentState = currentState.copy(selfNextAttackBonusFixed = currentState.selfNextAttackBonusFixed + (heroId to current + op.amount))
                }
            }
        }

        // Sobrecarga: every hit of this Attack card had the bonus of the hero's first Attack card of the turn; now it is spent.
        if (cardType == CardType.ATTACK) currentState = OverloadRules.afterAttackCard(currentState, heroId, config)
        return currentState
    }
}
