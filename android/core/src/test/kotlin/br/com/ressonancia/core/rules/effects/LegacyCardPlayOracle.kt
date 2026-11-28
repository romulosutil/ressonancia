package br.com.ressonancia.core.rules.effects

import br.com.ressonancia.core.content.CardDefinition
import br.com.ressonancia.core.content.CardRankSpec
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.DamageAndEffectsRules
import br.com.ressonancia.core.rules.EloPromotionRules

/**
 * Literal copy of GameEngine.resolveCardPlayEffect before 0.6.0 refactoring.
 * Used exclusively by EffectInterpreterParityTest as an oracle to guarantee 100% identical behavior.
 */
object LegacyCardPlayOracle {
    fun resolveCardPlayEffect(
        state: CombatState,
        heroId: HeroId,
        slotLabel: String,
        originId: String,
        originHandIndex: Int,
        playedStack: HandStack,
        cardDef: CardDefinition,
        rankSpec: CardRankSpec,
        target: ActionTarget,
        eventsOut: MutableList<CombatDomainEvent>,
        config: RulesetConfig
    ): CombatState {
        var currentState = state
        val playMotion = CardMotion(
            physicalCardIds = playedStack.members.map { it.id },
            from = CardMotionEndpoint(CardMotionZone.HAND, heroId, handIndex = originHandIndex),
            to = CardMotionEndpoint(CardMotionZone.ACTION_SLOT, heroId, slotLabel = slotLabel)
        )

        when (playedStack.abilityId) {
            CardAbilityId.IMPACTO_ALVORECER,
            CardAbilityId.CORTE_SOLAR,
            CardAbilityId.INVESTIDA_RUBRA,
            CardAbilityId.PRISAO_CRISTAL,
            CardAbilityId.PONTE_FLAMEJANTE,
            CardAbilityId.LAMINA_ASCENDENTE,
            CardAbilityId.BRADO_RUBRO,
            CardAbilityId.LANCA_DE_CRISTAL,
            CardAbilityId.NEVASCA_FINA,
            CardAbilityId.GEADA_PROTETORA -> {
                val isAttack = playedStack.cardType == CardType.ATTACK
                val isBridge = playedStack.cardType == CardType.BRIDGE
                val requestedEnemyId = (target as? ActionTarget.EnemyTarget)?.enemyInstanceId

                eventsOut.add(
                    CombatDomainEvent.ActionExecuted(
                        heroId = heroId,
                        slotLabel = slotLabel,
                        verb = ActionVerb.PLAY,
                        originPhysicalCardId = originId,
                        abilityId = playedStack.abilityId,
                        resolvedRank = playedStack.rank,
                        summaryPt = "${heroId.displayName} jogou ${cardDef.namePt} (${playedStack.rank.displayName}).",
                        cardMotion = playMotion
                    )
                )

                if (rankSpec.hitsAllEnemies) {
                    val livingIds = currentState.enemies.filter { it.isAlive }.map { it.instanceId }
                    for (eId in livingIds) {
                        if (currentState.phase != CombatPhase.PLANNING) break
                        currentState = DamageAndEffectsRules.applyDamageToEnemy(
                            state = currentState,
                            sourceHeroId = heroId,
                            sourceLabelPt = "${cardDef.namePt} (${playedStack.rank.displayName})",
                            targetEnemyId = eId,
                            baseDamage = rankSpec.baseDamage,
                            isAttackCard = isAttack,
                            isBridgeCard = isBridge,
                            removesGuardBeforeHit = rankSpec.removesGuardBeforeHit,
                            isFixedReactionOrResonance = false,
                            isReaction = false,
                            isResonance = false,
                            eventsOut = eventsOut,
                            config = config
                        )
                    }
                } else {
                    val resolvedTarget = DamageAndEffectsRules.resolveLivingEnemyTarget(
                        enemies = currentState.enemies,
                        requestedEnemyId = requestedEnemyId
                    )
                    if (resolvedTarget != null) {
                        currentState = DamageAndEffectsRules.applyDamageToEnemy(
                            state = currentState,
                            sourceHeroId = heroId,
                            sourceLabelPt = "${cardDef.namePt} (${playedStack.rank.displayName})",
                            targetEnemyId = resolvedTarget.instanceId,
                            baseDamage = rankSpec.baseDamage,
                            isAttackCard = isAttack,
                            isBridgeCard = isBridge,
                            removesGuardBeforeHit = rankSpec.removesGuardBeforeHit,
                            isFixedReactionOrResonance = false,
                            isReaction = false,
                            isResonance = false,
                            eventsOut = eventsOut,
                            config = config
                        )

                        // Post-damage statuses on target if still alive and combat continues (§8.1, §8.2)
                        // Order for Prisão Ouro: Freeze first, then Shatter; failing Freeze due to Resistance does NOT block Shatter!
                        if (currentState.phase == CombatPhase.PLANNING) {
                            if (rankSpec.scorchStacksToApply > 0) {
                                currentState = DamageAndEffectsRules.applyScorchToEnemy(
                                    state = currentState,
                                    targetEnemyId = resolvedTarget.instanceId,
                                    stacksToAdd = rankSpec.scorchStacksToApply,
                                    eventsOut = eventsOut,
                                    config = config
                                )
                            }
                            if (rankSpec.appliesFreeze) {
                                val (afterFreeze, froze) = DamageAndEffectsRules.applyControlToEnemy(
                                    state = currentState,
                                    targetEnemyId = resolvedTarget.instanceId,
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
                                        if (it.instanceId == resolvedTarget.instanceId) it.copy(followupArmed = true) else it
                                    })
                                }
                            }
                            if (rankSpec.appliesStun) {
                                currentState = DamageAndEffectsRules.applyControlToEnemy(
                                    state = currentState,
                                    targetEnemyId = resolvedTarget.instanceId,
                                    ignoreResistance = false,
                                    controlLabelPt = "Atordoar",
                                    eventsOut = eventsOut,
                                    config = config
                                ).first
                            }
                            if (rankSpec.appliesShatter) {
                                currentState = DamageAndEffectsRules.applyShatterToEnemy(
                                    state = currentState,
                                    targetEnemyId = resolvedTarget.instanceId,
                                    eventsOut = eventsOut,
                                    config = config
                                )
                            }
                        }
                        // The primary is never hit twice, even if it fell. Remaining living targets
                        // receive one attack component through the same damage/modifier rules.
                        if (rankSpec.secondaryEnemyDamage > 0) {
                            val others = currentState.enemies.filter {
                                it.isAlive && it.instanceId != resolvedTarget.instanceId
                            }.map { it.instanceId }
                            for (otherId in others) {
                                if (currentState.phase != CombatPhase.PLANNING) break
                                currentState = DamageAndEffectsRules.applyDamageToEnemy(
                                    state = currentState, sourceHeroId = heroId,
                                    sourceLabelPt = "${cardDef.namePt} · onda (${playedStack.rank.displayName})",
                                    targetEnemyId = otherId, baseDamage = rankSpec.secondaryEnemyDamage,
                                    isAttackCard = isAttack, isBridgeCard = false,
                                    removesGuardBeforeHit = false, isFixedReactionOrResonance = false,
                                    isReaction = false, isResonance = false,
                                    eventsOut = eventsOut, config = config
                                )
                            }
                        }
                    }
                }

                // Consume Rhen's nextAttackBonusFixed after playing an Attack card
                if (isAttack && currentState.hero(heroId).nextAttackBonusFixed > 0) {
                    currentState = currentState.updateHero(heroId) { it.copy(nextAttackBonusFixed = 0) }
                }
                // Journey perk "Brasa Rancorosa" (0.5.0): the Attack card that carried the bonus consumes it (every hit of the card had it).
                val grudgePct = currentState.modifiers?.grudgeNextAttackPct ?: 0
                if (isAttack && heroId == HeroId.RHEN && grudgePct > 0 && currentState.perkTriggers.grudgeArmed) {
                    currentState = currentState.copy(perkTriggers = currentState.perkTriggers.copy(grudgeArmed = false))
                    if (currentState.modifiers?.announcePerks == true) eventsOut.add(
                        CombatDomainEvent.PerkTriggered(
                            perkId = JourneyPerkId.DANO_RHEN,
                            heroId = HeroId.RHEN,
                            targetEnemyId = (target as? ActionTarget.EnemyTarget)?.enemyInstanceId,
                            perkNamePt = JourneyBalance.perk(JourneyPerkId.DANO_RHEN).namePt,
                            detailPt = "+$grudgePct% em ${cardDef.namePt}"
                        )
                    )
                }

                // Self Guard gain (Investida Rubra)
                if (rankSpec.selfGuardGain > 0 && !currentState.hero(heroId).isFallen) {
                    val newGuard = currentState.hero(heroId).guard + rankSpec.selfGuardGain
                    currentState = currentState.updateHero(heroId) { it.copy(guard = newGuard) }
                    eventsOut.add(
                        CombatDomainEvent.GuardGainedByHero(
                            heroId = heroId,
                            amount = rankSpec.selfGuardGain,
                            newGuard = newGuard,
                            sourcePt = "${cardDef.namePt} (${playedStack.rank.displayName})"
                        )
                    )
                }

                // Partner Guard gain (0.3.0 cards: Brado Rubro, Geada Protetora). The partner is fixed, not chosen; a Caído partner gets nothing.
                if (rankSpec.allyGuardGain > 0) {
                    val partnerId = heroId.partner()
                    if (!currentState.hero(partnerId).isFallen) {
                        val newGuard = currentState.hero(partnerId).guard + rankSpec.allyGuardGain
                        currentState = currentState.updateHero(partnerId) { it.copy(guard = newGuard) }
                        eventsOut.add(
                            CombatDomainEvent.GuardGainedByHero(
                                heroId = partnerId,
                                amount = rankSpec.allyGuardGain,
                                newGuard = newGuard,
                                sourcePt = "${cardDef.namePt} (${playedStack.rank.displayName})"
                            )
                        )
                    }
                }
            }

            CardAbilityId.POSTURA_LEAO -> {
                // Posture repeats keep the highest reduction, highest counter-attack, and immunity if any was Gold (§8.1)
                currentState = currentState.updateHero(heroId) { h ->
                    h.copy(
                        hasProvoke = h.hasProvoke || rankSpec.appliesProvoke,
                        postureDamageReductionPct = maxOf(h.postureDamageReductionPct, rankSpec.postureDamageReductionPct),
                        postureCounterAttack = maxOf(h.postureCounterAttack, rankSpec.postureCounterAttack),
                        postureDebuffImmunity = h.postureDebuffImmunity || rankSpec.appliesPostureDebuffImmunity
                    )
                }
                eventsOut.add(
                    CombatDomainEvent.ActionExecuted(
                        heroId = heroId,
                        slotLabel = slotLabel,
                        verb = ActionVerb.PLAY,
                        originPhysicalCardId = originId,
                        abilityId = playedStack.abilityId,
                        resolvedRank = playedStack.rank,
                        summaryPt = "${heroId.displayName} ativou ${cardDef.namePt} (${playedStack.rank.displayName}).",
                        cardMotion = playMotion
                    )
                )
            }

            CardAbilityId.VEU_ESPELHADO -> {
                if (playedStack.rank == CardRank.GOLD) {
                    // 12 Guard + debuff protection to each standing hero
                    for (hId in listOf(HeroId.RHEN, HeroId.ILSA)) {
                        val h = currentState.hero(hId)
                        if (!h.isFallen) {
                            val newGuard = h.guard + rankSpec.allHeroesGuardGain
                            currentState = currentState.updateHero(hId) {
                                it.copy(
                                    guard = newGuard,
                                    veilDebuffProtection = true
                                )
                            }
                            eventsOut.add(
                                CombatDomainEvent.GuardGainedByHero(
                                    heroId = hId,
                                    amount = rankSpec.allHeroesGuardGain,
                                    newGuard = newGuard,
                                    sourcePt = "${cardDef.namePt} (Ouro)"
                                )
                            )
                        }
                    }
                    eventsOut.add(
                        CombatDomainEvent.ActionExecuted(
                            heroId = heroId,
                            slotLabel = slotLabel,
                            verb = ActionVerb.PLAY,
                            originPhysicalCardId = originId,
                            abilityId = playedStack.abilityId,
                            resolvedRank = playedStack.rank,
                            summaryPt = "${heroId.displayName} protegeu a dupla com ${cardDef.namePt} (Ouro).",
                            cardMotion = playMotion
                        )
                    )
                } else {
                    val targetHeroId = (target as? ActionTarget.HeroTarget)?.heroId ?: heroId
                    val targetHero = currentState.hero(targetHeroId)
                    if (targetHero.isFallen) {
                        eventsOut.add(
                            CombatDomainEvent.ActionFailed(
                                heroId = heroId,
                                slotLabel = slotLabel,
                                verb = ActionVerb.PLAY,
                                originPhysicalCardId = originId,
                                reason = ActionFailureReason.TARGET_HERO_FALLEN,
                                costSpent = true
                            )
                        )
                    } else {
                        val newGuard = targetHero.guard + rankSpec.allyGuardGain
                        val newReflection = maxOf(targetHero.veilReflection, rankSpec.veilReflectionAmount)
                        currentState = currentState.updateHero(targetHeroId) {
                            it.copy(
                                guard = newGuard,
                                veilReflection = newReflection
                            )
                        }
                        eventsOut.add(
                            CombatDomainEvent.GuardGainedByHero(
                                heroId = targetHeroId,
                                amount = rankSpec.allyGuardGain,
                                newGuard = newGuard,
                                sourcePt = "${cardDef.namePt} (${playedStack.rank.displayName})"
                            )
                        )
                        eventsOut.add(
                            CombatDomainEvent.ActionExecuted(
                                heroId = heroId,
                                slotLabel = slotLabel,
                                verb = ActionVerb.PLAY,
                                originPhysicalCardId = originId,
                                abilityId = playedStack.abilityId,
                                resolvedRank = playedStack.rank,
                                summaryPt = "${heroId.displayName} concedeu Guarda a ${targetHeroId.displayName} com ${cardDef.namePt} (${playedStack.rank.displayName}).",
                                cardMotion = playMotion
                            )
                        )
                    }
                }
            }

            CardAbilityId.ELO_INSPIRACAO -> {
                currentState = currentState.copy(eloResolvedThisTurn = true)
                val rhen = currentState.rhen
                if (rhen.isFallen) {
                    eventsOut.add(
                        CombatDomainEvent.ActionFailed(
                            heroId = heroId,
                            slotLabel = slotLabel,
                            verb = ActionVerb.PLAY,
                            originPhysicalCardId = originId,
                            reason = ActionFailureReason.TARGET_HERO_FALLEN,
                            costSpent = true
                        )
                    )
                    return currentState
                }

                when (playedStack.rank) {
                    CardRank.BRONZE -> {
                        currentState = currentState.updateHero(HeroId.RHEN) {
                            it.copy(nextAttackBonusFixed = it.nextAttackBonusFixed + rankSpec.rhenNextAttackBonusFixed)
                        }
                        eventsOut.add(
                            CombatDomainEvent.ActionExecuted(
                                heroId = heroId,
                                slotLabel = slotLabel,
                                verb = ActionVerb.PLAY,
                                originPhysicalCardId = originId,
                                abilityId = playedStack.abilityId,
                                resolvedRank = CardRank.BRONZE,
                                summaryPt = "Ilsa inspirou Rhen (+${rankSpec.rhenNextAttackBonusFixed} no próximo Ataque deste turno).",
                                cardMotion = playMotion
                            )
                        )
                    }

                    CardRank.SILVER, CardRank.GOLD -> {
                        val rawTargets = when (target) {
                            is ActionTarget.PromotionTargets -> target.targetPhysicalCardIds
                            else -> emptyList()
                        }.take(rankSpec.promotionMaxTargets)

                        if (rawTargets.isEmpty()) {
                            eventsOut.add(
                                CombatDomainEvent.PromotionInvalid(
                                    targetHeroId = HeroId.RHEN,
                                    targetPhysicalCardId = "nenhum",
                                    reason = ActionFailureReason.PROMOTION_TARGET_NOT_IN_HAND
                                )
                            )
                        }

                        var promotedCount = 0
                        val alreadyPromotedStackPrimaryIds = mutableSetOf<String>()

                        for (targetCardId in rawTargets) {
                            val currentRhen = currentState.rhen
                            val stackIdx = currentRhen.findStackIndexByPhysicalId(targetCardId)
                            if (stackIdx == -1) {
                                eventsOut.add(
                                    CombatDomainEvent.PromotionInvalid(
                                        targetHeroId = HeroId.RHEN,
                                        targetPhysicalCardId = targetCardId,
                                        reason = ActionFailureReason.PROMOTION_TARGET_NOT_IN_HAND
                                    )
                                )
                                continue
                            }

                            val targetStack = currentRhen.hand[stackIdx]
                            if (targetStack.primaryPhysicalId in alreadyPromotedStackPrimaryIds) {
                                continue
                            }
                            if (targetStack.inTransit) {
                                eventsOut.add(
                                    CombatDomainEvent.PromotionInvalid(
                                        targetHeroId = HeroId.RHEN,
                                        targetPhysicalCardId = targetCardId,
                                        reason = ActionFailureReason.PROMOTION_TARGET_IN_TRANSIT
                                    )
                                )
                                continue
                            }
                            if (!EloPromotionRules.rankPromotable(rankSpec, targetStack.rank)) {
                                eventsOut.add(
                                    CombatDomainEvent.PromotionInvalid(
                                        targetHeroId = HeroId.RHEN,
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
                            val updatedHand = currentRhen.hand.toMutableList()
                            updatedHand[stackIdx] = promotedStack
                            currentState = currentState.updateHero(HeroId.RHEN) {
                                it.copy(hand = updatedHand)
                            }
                            alreadyPromotedStackPrimaryIds.add(promotedStack.primaryPhysicalId)
                            promotedCount++

                            eventsOut.add(
                                CombatDomainEvent.CardPromoted(
                                    targetHeroId = HeroId.RHEN,
                                    targetPhysicalCardId = targetCardId,
                                    fromRank = fromRank,
                                    toRank = toRank,
                                    // 0.6.0-dev.8: presentation-only fields of the confirmed event (no rule change).
                                    abilityId = targetStack.abilityId,
                                    sourceAbilityId = playedStack.abilityId
                                )
                            )
                        }

                        val summary = if (promotedCount > 0) {
                            "Ilsa usou Elo de Inspiração (${playedStack.rank.displayName}): $promotedCount carta(s) de Rhen promovida(s)."
                        } else {
                            "A carta marcada saiu da mão ou era incompatível. A promoção não aconteceu. 1 ação foi gasta."
                        }
                        eventsOut.add(
                            CombatDomainEvent.ActionExecuted(
                                heroId = heroId,
                                slotLabel = slotLabel,
                                verb = ActionVerb.PLAY,
                                originPhysicalCardId = originId,
                                abilityId = playedStack.abilityId,
                                resolvedRank = playedStack.rank,
                                summaryPt = summary,
                                cardMotion = playMotion
                            )
                        )
                    }
                }
            }
            else -> error("LegacyCardPlayOracle does not support ${playedStack.abilityId}")
        }

        return currentState
    }
}

