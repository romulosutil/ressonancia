package br.com.ressonancia.core.rules.effects

import br.com.ressonancia.core.content.CardDefinition
import br.com.ressonancia.core.content.CardRankSpec
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.ActionFailureReason
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.CardRank
import br.com.ressonancia.core.model.CardType
import java.util.concurrent.ConcurrentHashMap

/**
 * Pure compiler that transforms a [CardDefinition] and [CardRank] from the active ruleset
 * into an ordered list of [EffectOp].
 *
 * Decides primarily by [CardType] and [CardRankSpec] fields rather than card identity.
 */
object LegacyCardCompiler {
    private const val MAX_CACHE_ENTRIES = 1024

    private class CompileCacheKey(
        val cardDef: CardDefinition,
        val rank: CardRank,
        val compilerJ4Extensions: Boolean,
        val multiHitSumsPerTarget: Boolean
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is CompileCacheKey) return false
            return cardDef === other.cardDef &&
                rank == other.rank &&
                compilerJ4Extensions == other.compilerJ4Extensions &&
                multiHitSumsPerTarget == other.multiHitSumsPerTarget
        }

        override fun hashCode(): Int {
            var result = System.identityHashCode(cardDef)
            result = 31 * result + rank.ordinal
            result = 31 * result + if (compilerJ4Extensions) 1 else 0
            result = 31 * result + if (multiHitSumsPerTarget) 1 else 0
            return result
        }
    }

    private val compileCache = ConcurrentHashMap<CompileCacheKey, List<EffectOp>>()

    fun compile(cardDef: CardDefinition, rank: CardRank, config: RulesetConfig? = null): List<EffectOp> {
        val cacheKey = CompileCacheKey(
            cardDef = cardDef,
            rank = rank,
            compilerJ4Extensions = config?.compilerJ4Extensions == true,
            multiHitSumsPerTarget = config?.multiHitSumsPerTarget == true
        )
        compileCache[cacheKey]?.let { return it }

        val spec = cardDef.spec(rank)
        validateNoIgnoredFields(cardDef, spec, config)

        val effects = when (cardDef.cardType) {
            CardType.POSTURE -> {
                buildList {
                    add(
                        EffectOp.Posture(
                            provoke = spec.appliesProvoke,
                            reductionPct = spec.postureDamageReductionPct,
                            counterAttack = spec.postureCounterAttack,
                            debuffImmunity = spec.appliesPostureDebuffImmunity
                        )
                    )
                    if (spec.selfNextAttackBonusFixed > 0) {
                        // P-2 (Fornalha Azul): the hero's own next Attack card this turn.
                        add(EffectOp.SelfNextAttackFixed(spec.selfNextAttackBonusFixed))
                    }
                    if (spec.selfGuardGain > 0) {
                        add(EffectOp.GainGuard(amount = spec.selfGuardGain, target = HeroTargetSpec.SELF))
                    }
                    if (spec.allyGuardGain > 0) {
                        add(EffectOp.GainGuard(amount = spec.allyGuardGain, target = cardDef.allyGuardTarget))
                    }
                    if (spec.allHeroesGuardGain > 0) {
                        add(EffectOp.GainGuard(amount = spec.allHeroesGuardGain, target = HeroTargetSpec.ALL_STANDING_HEROES))
                    }
                    if (spec.veilReflectionAmount > 0) {
                        // EXT-3 (Lâmina de Ferro Negro): reflexão na própria Postura, com a regra P-1 do maior valor.
                        add(EffectOp.Reflect(amount = spec.veilReflectionAmount, target = HeroTargetSpec.SELF))
                    }
                    add(
                        EffectOp.Announce(
                            timing = AnnouncementTiming.AFTER_EFFECTS,
                            style = AnnouncementStyle.Activated
                        )
                    )
                }
            }

            CardType.GUARD -> {
                require(spec.syncBonusFixed == 0) { "${cardDef.abilityId}: syncBonusFixed ignorado em GUARD" }
                require(spec.bossChargeReduction == 0) { "${cardDef.abilityId}: bossChargeReduction ignorado em GUARD" }
                require(spec.selfNextAttackBonusFixed == 0) { "${cardDef.abilityId}: selfNextAttackBonusFixed ignorado em GUARD" }
                if (spec.baseDamage > 0) {
                    // Hybrid damage + ally guard card (e.g. Brado Rubro, Geada Protetora)
                    buildList {
                        add(
                            EffectOp.Announce(
                                timing = AnnouncementTiming.BEFORE_EFFECTS,
                                style = AnnouncementStyle.Played
                            )
                        )
                        add(
                            EffectOp.Damage(
                                amount = spec.baseDamage,
                                target = EnemyTargetSpec.CHOSEN_ENEMY,
                                removesGuardBeforeHit = spec.removesGuardBeforeHit
                            )
                        )
                        if (spec.selfGuardGain > 0) {
                            add(EffectOp.GainGuard(amount = spec.selfGuardGain, target = HeroTargetSpec.SELF))
                        }
                        if (spec.allyGuardGain > 0) {
                            add(EffectOp.GainGuard(amount = spec.allyGuardGain, target = cardDef.allyGuardTarget))
                        }
                        if (spec.allHeroesGuardGain > 0) {
                            add(EffectOp.GainGuard(amount = spec.allHeroesGuardGain, target = HeroTargetSpec.ALL_STANDING_HEROES))
                        }
                    }
                } else if (spec.allHeroesGuardGain > 0 || spec.appliesVeilDebuffProtection) {
                    // Protection of the pair (Véu Ouro): each op comes from its own field; allyGuardGain/veilReflectionAmount are refused
                    // by validateNoIgnoredFields (this branch has no chosen target).
                    buildList {
                        if (spec.allHeroesGuardGain > 0) {
                            add(
                                EffectOp.GainGuard(
                                    amount = spec.allHeroesGuardGain,
                                    target = HeroTargetSpec.ALL_STANDING_HEROES,
                                    sourceLabelOverride = "${cardDef.namePt} (${rank.displayName})"
                                )
                            )
                        }
                        if (spec.appliesVeilDebuffProtection) {
                            add(EffectOp.DebuffShield(target = HeroTargetSpec.ALL_STANDING_HEROES))
                        }
                        add(
                            EffectOp.Announce(
                                timing = AnnouncementTiming.AFTER_EFFECTS,
                                style = AnnouncementStyle.ProtectedPairGold
                            )
                        )
                    }
                } else {
                    listOf(
                        EffectOp.RequireHeroStanding(
                            target = cardDef.allyGuardTarget,
                            failureReason = ActionFailureReason.TARGET_HERO_FALLEN
                        ),
                        EffectOp.GainGuard(
                            amount = spec.allyGuardGain,
                            target = cardDef.allyGuardTarget,
                            alwaysEmitEvent = true
                        ),
                        EffectOp.Reflect(
                            amount = spec.veilReflectionAmount,
                            target = cardDef.allyGuardTarget
                        ),
                        EffectOp.Announce(
                            timing = AnnouncementTiming.AFTER_EFFECTS,
                            style = AnnouncementStyle.GrantedGuardToTarget
                        )
                    )
                }
            }

            CardType.INSPIRATION -> {
                buildList {
                    // RequireHeroStanding(PARTNER) is only for cards whose ENTIRE effect targets the partner (e.g. Elo).
                    // Cards that also deal damage or apply status (e.g. Runa da Fissura) can still resolve when partner is Fallen.
                    val entireEffectOnPartner = spec.baseDamage == 0 && !spec.appliesShatter &&
                        spec.selfNextAttackBonusFixed == 0 && !spec.appliesStun &&
                        spec.bossChargeReduction == 0 && spec.delayedDamage == 0 &&
                        (spec.promotionMaxTargets > 0 || spec.rhenNextAttackBonusFixed > 0)

                    if (!entireEffectOnPartner) {
                        add(
                            EffectOp.Announce(
                                timing = AnnouncementTiming.BEFORE_EFFECTS,
                                style = AnnouncementStyle.Played
                            )
                        )
                    }

                    if (entireEffectOnPartner) {
                        // The limit marker precedes the requirement: a play that fails on a Caído partner still spent the turn's
                        // Inspiration (the rule since 0.1; the parity oracle checks it). Every other Inspiration marks it last (below).
                        add(EffectOp.MarkInspirationUsedThisTurn)
                        add(
                            EffectOp.RequireHeroStanding(
                                target = HeroTargetSpec.PARTNER,
                                failureReason = ActionFailureReason.TARGET_HERO_FALLEN
                            )
                        )
                    }

                    if (spec.baseDamage > 0) {
                        add(
                            EffectOp.Damage(
                                amount = spec.baseDamage,
                                target = EnemyTargetSpec.CHOSEN_ENEMY,
                                removesGuardBeforeHit = spec.removesGuardBeforeHit
                            )
                        )
                    }
                    if (spec.appliesShatter) {
                        add(EffectOp.Shatter)
                    }
                    if (spec.promotionMaxTargets > 0) {
                        add(
                            EffectOp.Promote(
                                maxTargets = spec.promotionMaxTargets,
                                onlyBronzeTargets = spec.promotionOnlyBronzeTargets
                            )
                        )
                    }
                    if (spec.rhenNextAttackBonusFixed > 0) {
                        add(EffectOp.PartnerNextAttackFixed(spec.rhenNextAttackBonusFixed))
                    }
                    if (spec.selfNextAttackBonusFixed > 0) {
                        // EXT-1 (Despertar Rubro): bônus no próprio próximo Ataque nesta Inspiração.
                        add(EffectOp.SelfNextAttackFixed(spec.selfNextAttackBonusFixed))
                    }
                    if (spec.appliesStun) {
                        // EXT-4 (Vontade do Rei Ouro): Atordoar antes do corte de Carga, como na Gaiola (B5.5/B6).
                        add(EffectOp.Stun)
                    }
                    if (spec.bossChargeReduction > 0) {
                        // EXT-4 (Vontade do Rei): redução de Carga de chefe/elite numa Inspiração.
                        add(EffectOp.ReduceBossCharge(spec.bossChargeReduction))
                    }
                    if (spec.delayedDamage > 0) {
                        // EXT-5 (Sentença da Aurora): golpe adiado numa Inspiração (sem congelar bônus de Ataque).
                        add(EffectOp.MarkDelayedStrike(spec.delayedDamage, spec.delayedAppliesShatter))
                    }
                    if (spec.allyGuardGain > 0) {
                        // B5.7 (Fio Condutor Prata/Ouro): Guarda to the partner through the existing op and the central Guarda gain.
                        add(EffectOp.GainGuard(amount = spec.allyGuardGain, target = cardDef.allyGuardTarget))
                    }
                    if (!entireEffectOnPartner) {
                        // Limit of 1 Inspiration per turn, marked at the end of the card's effects.
                        add(EffectOp.MarkInspirationUsedThisTurn)
                    }

                    if (entireEffectOnPartner) {
                        val style = if (spec.promotionMaxTargets > 0) {
                            AnnouncementStyle.PromotionSummary
                        } else {
                            AnnouncementStyle.InspiredPartner(spec.rhenNextAttackBonusFixed)
                        }
                        add(
                            EffectOp.Announce(
                                timing = AnnouncementTiming.AFTER_EFFECTS,
                                style = style
                            )
                        )
                    }
                }
            }

            CardType.ATTACK,
            CardType.CONTROL,
            CardType.BRIDGE,
            CardType.ULTIMATE -> {
                buildList {
                    add(
                        EffectOp.Announce(
                            timing = AnnouncementTiming.BEFORE_EFFECTS,
                            style = AnnouncementStyle.Played
                        )
                    )
                    if (spec.syncBonusFixed > 0) {
                        // OP-1 Sincronia: read by the card's Damage that follows (validateNoIgnoredFields requires baseDamage > 0).
                        add(EffectOp.SyncBonusFixed(spec.syncBonusFixed))
                    }
                    if (spec.hitsAllEnemies) {
                        // validateNoIgnoredFields requires baseDamage > 0 here (no Damage(0) in any path).
                        add(
                            EffectOp.Damage(
                                amount = spec.baseDamage,
                                target = EnemyTargetSpec.ALL_ENEMIES,
                                removesGuardBeforeHit = spec.removesGuardBeforeHit
                            )
                        )
                    } else {
                        if (spec.hits > 1) {
                            add(
                                EffectOp.MultiHit(
                                    hits = spec.hits,
                                    perHit = spec.baseDamage,
                                    removesGuardBeforeHit = spec.removesGuardBeforeHit
                                )
                            )
                        } else if (spec.baseDamage > 0) {
                            add(
                                EffectOp.Damage(
                                    amount = spec.baseDamage,
                                    target = EnemyTargetSpec.CHOSEN_ENEMY,
                                    removesGuardBeforeHit = spec.removesGuardBeforeHit
                                )
                            )
                        }
                        if (spec.scorchStacksToApply > 0) {
                            add(EffectOp.Scorch(spec.scorchStacksToApply))
                        }
                        if (spec.appliesFreeze) {
                            add(EffectOp.Freeze)
                        }
                        if (spec.appliesStun) {
                            add(EffectOp.Stun)
                        }
                        if (spec.appliesShatter) {
                            add(EffectOp.Shatter)
                        }
                        if (spec.secondaryEnemyDamage > 0) {
                            add(EffectOp.SplashOthers(spec.secondaryEnemyDamage))
                        }
                        if (spec.bossChargeReduction > 0) {
                            // OP-4 (Gaiola de Prismas): after the hit and the Atordoar, so a successful Atordoar already cancelled the
                            // intention and the cut gives no mitigation (B5.5).
                            add(EffectOp.ReduceBossCharge(spec.bossChargeReduction))
                        }
                        if (spec.delayedDamage > 0) {
                            // OP-3 (Sentença em Contagem): the mark on the primary target, after every immediate effect of the card.
                            add(EffectOp.MarkDelayedStrike(spec.delayedDamage, spec.delayedAppliesShatter))
                        }
                    }
                    if (cardDef.cardType == CardType.ATTACK) {
                        // Every hit of the card (primary, all enemies, wave) had the Attack bonuses; consume them before any Guarda.
                        add(EffectOp.ConsumeAttackBonuses)
                    }
                    if (spec.selfGuardGain > 0) {
                        add(EffectOp.GainGuard(amount = spec.selfGuardGain, target = HeroTargetSpec.SELF))
                    }
                    if (spec.allyGuardGain > 0) {
                        add(EffectOp.GainGuard(amount = spec.allyGuardGain, target = cardDef.allyGuardTarget))
                    }
                    if (spec.allHeroesGuardGain > 0) {
                        add(EffectOp.GainGuard(amount = spec.allHeroesGuardGain, target = HeroTargetSpec.ALL_STANDING_HEROES))
                    }
                }
            }
        }
        // Disposition marker, read by the caller (never by the interpreter): last, for every card whose spec asks for it.
        val ops = if (spec.exilesEntireStackOnPlay) effects + EffectOp.ExileStackOnPlay else effects
        checkAnnouncement(cardDef, rank, ops)
        if (compileCache.size >= MAX_CACHE_ENTRIES) {
            compileCache.clear()
        }
        return compileCache.putIfAbsent(cacheKey, ops) ?: ops
    }

    /** Ops of [abilityId] at [rank] in [config]; the form for callers that hold a hand stack, not its [CardDefinition]. */
    fun compile(abilityId: CardAbilityId, rank: CardRank, config: RulesetConfig): List<EffectOp> =
        compile(RulesetCatalogue.cardDefinition(abilityId, config), rank, config)

    /**
     * Checks that no non-zero / non-null field of [spec] is silently ignored by the compiler for [cardDef]'s [CardType].
     */
    private fun validateNoIgnoredFields(cardDef: CardDefinition, spec: CardRankSpec, config: RulesetConfig? = null) {
        require(spec.hits >= 1) { "${cardDef.abilityId}: hits precisa ser >= 1" }
        when (cardDef.cardType) {
            CardType.POSTURE -> {
                require(spec.hits == 1) { "${cardDef.abilityId}: hits ignorado em POSTURE" }
                require(spec.baseDamage == 0) { "${cardDef.abilityId}: baseDamage ignorado em POSTURE" }
                require(!spec.hitsAllEnemies) { "${cardDef.abilityId}: hitsAllEnemies ignorado em POSTURE" }
                require(!spec.removesGuardBeforeHit) { "${cardDef.abilityId}: removesGuardBeforeHit ignorado em POSTURE" }
                require(spec.scorchStacksToApply == 0) { "${cardDef.abilityId}: scorchStacksToApply ignorado em POSTURE" }
                require(!spec.appliesFreeze) { "${cardDef.abilityId}: appliesFreeze ignorado em POSTURE" }
                require(spec.secondaryEnemyDamage == 0) { "${cardDef.abilityId}: secondaryEnemyDamage ignorado em POSTURE" }
                require(!spec.appliesStun) { "${cardDef.abilityId}: appliesStun ignorado em POSTURE" }
                require(!spec.appliesShatter) { "${cardDef.abilityId}: appliesShatter ignorado em POSTURE" }
                require(spec.veilReflectionAmount == 0 || config?.compilerJ4Extensions == true) { "${cardDef.abilityId}: veilReflectionAmount ignorado em POSTURE" }
                require(!spec.appliesVeilDebuffProtection) { "${cardDef.abilityId}: appliesVeilDebuffProtection ignorado em POSTURE" }
                require(spec.rhenNextAttackBonusFixed == 0) { "${cardDef.abilityId}: rhenNextAttackBonusFixed ignorado em POSTURE" }
                require(spec.promotionMaxTargets == 0) { "${cardDef.abilityId}: promotionMaxTargets ignorado em POSTURE" }
                require(!spec.promotionOnlyBronzeTargets) { "${cardDef.abilityId}: promotionOnlyBronzeTargets ignorado em POSTURE" }
                require(spec.syncBonusFixed == 0) { "${cardDef.abilityId}: syncBonusFixed ignorado em POSTURE" }
                require(spec.bossChargeReduction == 0) { "${cardDef.abilityId}: bossChargeReduction ignorado em POSTURE" }
                require(spec.delayedDamage == 0) { "${cardDef.abilityId}: delayedDamage ignorado em POSTURE" }
                require(!spec.delayedAppliesShatter) { "${cardDef.abilityId}: delayedAppliesShatter ignorado em POSTURE" }
            }
            CardType.GUARD -> {
                require(spec.hits == 1) { "${cardDef.abilityId}: hits ignorado em GUARD" }
                require(spec.delayedDamage == 0) { "${cardDef.abilityId}: delayedDamage ignorado em GUARD" }
                require(!spec.delayedAppliesShatter) { "${cardDef.abilityId}: delayedAppliesShatter ignorado em GUARD" }
                if (spec.baseDamage > 0) {
                    require(!spec.hitsAllEnemies) { "${cardDef.abilityId}: hitsAllEnemies ignorado em GUARD com dano" }
                    require(spec.scorchStacksToApply == 0) { "${cardDef.abilityId}: scorchStacksToApply ignorado em GUARD com dano" }
                    require(!spec.appliesFreeze) { "${cardDef.abilityId}: appliesFreeze ignorado em GUARD com dano" }
                    require(spec.secondaryEnemyDamage == 0) { "${cardDef.abilityId}: secondaryEnemyDamage ignorado em GUARD com dano" }
                    require(!spec.appliesStun) { "${cardDef.abilityId}: appliesStun ignorado em GUARD com dano" }
                    require(!spec.appliesShatter) { "${cardDef.abilityId}: appliesShatter ignorado em GUARD com dano" }
                    require(spec.allHeroesGuardGain == 0) { "${cardDef.abilityId}: allHeroesGuardGain ignorado em GUARD com dano" }
                    require(spec.veilReflectionAmount == 0) { "${cardDef.abilityId}: veilReflectionAmount ignorado em GUARD com dano" }
                    require(!spec.appliesVeilDebuffProtection) { "${cardDef.abilityId}: appliesVeilDebuffProtection ignorado em GUARD com dano" }
                    require(!spec.appliesProvoke) { "${cardDef.abilityId}: appliesProvoke ignorado em GUARD com dano" }
                    require(spec.postureDamageReductionPct == 0) { "${cardDef.abilityId}: postureDamageReductionPct ignorado em GUARD com dano" }
                    require(spec.postureCounterAttack == 0) { "${cardDef.abilityId}: postureCounterAttack ignorado em GUARD com dano" }
                    require(!spec.appliesPostureDebuffImmunity) { "${cardDef.abilityId}: appliesPostureDebuffImmunity ignorado em GUARD com dano" }
                    require(spec.rhenNextAttackBonusFixed == 0) { "${cardDef.abilityId}: rhenNextAttackBonusFixed ignorado em GUARD com dano" }
                    require(spec.promotionMaxTargets == 0) { "${cardDef.abilityId}: promotionMaxTargets ignorado em GUARD com dano" }
                    require(!spec.promotionOnlyBronzeTargets) { "${cardDef.abilityId}: promotionOnlyBronzeTargets ignorado em GUARD com dano" }
                } else {
                    require(spec.baseDamage == 0) { "${cardDef.abilityId}: baseDamage ignorado em GUARD" }
                    require(!spec.hitsAllEnemies) { "${cardDef.abilityId}: hitsAllEnemies ignorado em GUARD" }
                    require(!spec.removesGuardBeforeHit) { "${cardDef.abilityId}: removesGuardBeforeHit ignorado em GUARD" }
                    require(spec.scorchStacksToApply == 0) { "${cardDef.abilityId}: scorchStacksToApply ignorado em GUARD" }
                    require(!spec.appliesFreeze) { "${cardDef.abilityId}: appliesFreeze ignorado em GUARD" }
                    require(spec.secondaryEnemyDamage == 0) { "${cardDef.abilityId}: secondaryEnemyDamage ignorado em GUARD" }
                    require(!spec.appliesStun) { "${cardDef.abilityId}: appliesStun ignorado em GUARD" }
                    require(!spec.appliesShatter) { "${cardDef.abilityId}: appliesShatter ignorado em GUARD" }
                    require(spec.selfGuardGain == 0) { "${cardDef.abilityId}: selfGuardGain ignorado em GUARD" }
                    require(!spec.appliesProvoke) { "${cardDef.abilityId}: appliesProvoke ignorado em GUARD" }
                    require(spec.postureDamageReductionPct == 0) { "${cardDef.abilityId}: postureDamageReductionPct ignorado em GUARD" }
                    require(spec.postureCounterAttack == 0) { "${cardDef.abilityId}: postureCounterAttack ignorado em GUARD" }
                    require(!spec.appliesPostureDebuffImmunity) { "${cardDef.abilityId}: appliesPostureDebuffImmunity ignorado em GUARD" }
                    require(spec.rhenNextAttackBonusFixed == 0) { "${cardDef.abilityId}: rhenNextAttackBonusFixed ignorado em GUARD" }
                    require(spec.promotionMaxTargets == 0) { "${cardDef.abilityId}: promotionMaxTargets ignorado em GUARD" }
                    require(!spec.promotionOnlyBronzeTargets) { "${cardDef.abilityId}: promotionOnlyBronzeTargets ignorado em GUARD" }
                    if (spec.allHeroesGuardGain > 0 || spec.appliesVeilDebuffProtection) {
                        // Protection of the pair: no chosen target, so a Guarda/reflection for one hero would be dropped.
                        require(spec.allyGuardGain == 0) { "${cardDef.abilityId}: allyGuardGain ignorado em GUARD de proteção da dupla" }
                        require(spec.veilReflectionAmount == 0) { "${cardDef.abilityId}: veilReflectionAmount ignorado em GUARD de proteção da dupla" }
                    }
                }
            }
            CardType.INSPIRATION -> {
                require(spec.hits == 1) { "${cardDef.abilityId}: hits ignorado em INSPIRATION" }
                require(!spec.hitsAllEnemies) { "${cardDef.abilityId}: hitsAllEnemies ignorado em INSPIRATION" }
                require(!spec.removesGuardBeforeHit) { "${cardDef.abilityId}: removesGuardBeforeHit ignorado em INSPIRATION" }
                require(spec.scorchStacksToApply == 0) { "${cardDef.abilityId}: scorchStacksToApply ignorado em INSPIRATION" }
                require(!spec.appliesFreeze) { "${cardDef.abilityId}: appliesFreeze ignorado em INSPIRATION" }
                require(spec.secondaryEnemyDamage == 0) { "${cardDef.abilityId}: secondaryEnemyDamage ignorado em INSPIRATION" }
                require(!spec.appliesStun || config?.compilerJ4Extensions == true) { "${cardDef.abilityId}: appliesStun ignorado em INSPIRATION" }
                require(spec.selfGuardGain == 0) { "${cardDef.abilityId}: selfGuardGain ignorado em INSPIRATION" }
                require(spec.syncBonusFixed == 0) { "${cardDef.abilityId}: syncBonusFixed ignorado em INSPIRATION" }
                require(spec.bossChargeReduction == 0 || config?.compilerJ4Extensions == true) { "${cardDef.abilityId}: bossChargeReduction ignorado em INSPIRATION" }
                require(spec.selfNextAttackBonusFixed == 0 || config?.compilerJ4Extensions == true) { "${cardDef.abilityId}: selfNextAttackBonusFixed ignorado em INSPIRATION" }
                require(spec.delayedDamage == 0 || config?.compilerJ4Extensions == true) { "${cardDef.abilityId}: delayedDamage ignorado em INSPIRATION" }
                require(!spec.delayedAppliesShatter || (spec.delayedDamage > 0 && config?.compilerJ4Extensions == true)) { "${cardDef.abilityId}: delayedAppliesShatter ignorado em INSPIRATION" }
                require(spec.allHeroesGuardGain == 0) { "${cardDef.abilityId}: allHeroesGuardGain ignorado em INSPIRATION" }
                require(spec.veilReflectionAmount == 0) { "${cardDef.abilityId}: veilReflectionAmount ignorado em INSPIRATION" }
                require(!spec.appliesVeilDebuffProtection) { "${cardDef.abilityId}: appliesVeilDebuffProtection ignorado em INSPIRATION" }
                require(!spec.appliesProvoke) { "${cardDef.abilityId}: appliesProvoke ignorado em INSPIRATION" }
                require(spec.postureDamageReductionPct == 0) { "${cardDef.abilityId}: postureDamageReductionPct ignorado em INSPIRATION" }
                require(spec.postureCounterAttack == 0) { "${cardDef.abilityId}: postureCounterAttack ignorado em INSPIRATION" }
                require(!spec.appliesPostureDebuffImmunity) { "${cardDef.abilityId}: appliesPostureDebuffImmunity ignorado em INSPIRATION" }
                require(!spec.promotionOnlyBronzeTargets || spec.promotionMaxTargets > 0) {
                    "${cardDef.abilityId}: promotionOnlyBronzeTargets ignorado sem promotionMaxTargets em INSPIRATION"
                }
            }
            CardType.ATTACK, CardType.CONTROL, CardType.BRIDGE, CardType.ULTIMATE -> {
                require(spec.veilReflectionAmount == 0) { "${cardDef.abilityId}: veilReflectionAmount ignorado em ${cardDef.cardType}" }
                require(!spec.appliesVeilDebuffProtection) { "${cardDef.abilityId}: appliesVeilDebuffProtection ignorado em ${cardDef.cardType}" }
                require(!spec.appliesProvoke) { "${cardDef.abilityId}: appliesProvoke ignorado em ${cardDef.cardType}" }
                require(spec.postureDamageReductionPct == 0) { "${cardDef.abilityId}: postureDamageReductionPct ignorado em ${cardDef.cardType}" }
                require(spec.postureCounterAttack == 0) { "${cardDef.abilityId}: postureCounterAttack ignorado em ${cardDef.cardType}" }
                require(!spec.appliesPostureDebuffImmunity) { "${cardDef.abilityId}: appliesPostureDebuffImmunity ignorado em ${cardDef.cardType}" }
                require(spec.rhenNextAttackBonusFixed == 0) { "${cardDef.abilityId}: rhenNextAttackBonusFixed ignorado em ${cardDef.cardType}" }
                require(spec.promotionMaxTargets == 0) { "${cardDef.abilityId}: promotionMaxTargets ignorado em ${cardDef.cardType}" }
                require(!spec.promotionOnlyBronzeTargets) { "${cardDef.abilityId}: promotionOnlyBronzeTargets ignorado em ${cardDef.cardType}" }
                require(spec.selfNextAttackBonusFixed == 0) { "${cardDef.abilityId}: selfNextAttackBonusFixed ignorado em ${cardDef.cardType}" }
                require(spec.syncBonusFixed == 0 || spec.baseDamage > 0) { "${cardDef.abilityId}: syncBonusFixed sem baseDamage em ${cardDef.cardType}" }
                require(!spec.delayedAppliesShatter || spec.delayedDamage > 0) { "${cardDef.abilityId}: delayedAppliesShatter sem delayedDamage em ${cardDef.cardType}" }
                // Fields that only modify a hit: without baseDamage there is no Damage op (never Damage(0)) to carry them.
                require(!spec.hitsAllEnemies || spec.baseDamage > 0) { "${cardDef.abilityId}: hitsAllEnemies sem baseDamage em ${cardDef.cardType}" }
                require(!spec.removesGuardBeforeHit || spec.baseDamage > 0) { "${cardDef.abilityId}: removesGuardBeforeHit sem baseDamage em ${cardDef.cardType}" }
                require(spec.secondaryEnemyDamage == 0 || spec.baseDamage > 0) { "${cardDef.abilityId}: secondaryEnemyDamage sem baseDamage em ${cardDef.cardType}" }
                if (spec.hits > 1) {
                    require(cardDef.cardType == CardType.ATTACK && config?.multiHitSumsPerTarget == true) {
                        "${cardDef.abilityId}: hits ignorado fora de ATTACK com OP-2 ativo"
                    }
                    require(spec.baseDamage > 0) { "${cardDef.abilityId}: hits sem baseDamage em ${cardDef.cardType}" }
                    require(!spec.hitsAllEnemies) { "${cardDef.abilityId}: hits ignorado com hitsAllEnemies" }
                    require(spec.secondaryEnemyDamage == 0) { "${cardDef.abilityId}: hits ignorado com secondaryEnemyDamage" }
                    require(spec.delayedDamage == 0) { "${cardDef.abilityId}: hits ignorado com delayedDamage" }
                }
                if (spec.hitsAllEnemies) {
                    require(spec.scorchStacksToApply == 0) { "${cardDef.abilityId}: scorchStacksToApply ignorado com hitsAllEnemies" }
                    require(!spec.appliesFreeze) { "${cardDef.abilityId}: appliesFreeze ignorado com hitsAllEnemies" }
                    require(!spec.appliesStun) { "${cardDef.abilityId}: appliesStun ignorado com hitsAllEnemies" }
                    require(!spec.appliesShatter) { "${cardDef.abilityId}: appliesShatter ignorado com hitsAllEnemies" }
                    require(spec.secondaryEnemyDamage == 0) { "${cardDef.abilityId}: secondaryEnemyDamage ignorado com hitsAllEnemies" }
                    require(spec.bossChargeReduction == 0) { "${cardDef.abilityId}: bossChargeReduction ignorado com hitsAllEnemies" }
                    require(spec.delayedDamage == 0) { "${cardDef.abilityId}: delayedDamage ignorado com hitsAllEnemies" }
                }
            }
        }
    }

    /**
     * The interpreter announces when it reaches the [EffectOp.Announce]: the moment is the position in the list, and
     * [AnnouncementTiming] only documents it. Exactly one Announce; BEFORE_EFFECTS is the first op; AFTER_EFFECTS comes after every
     * effect op (only the [EffectOp.ExileStackOnPlay] marker, which the interpreter ignores, may follow it).
     */
    private fun checkAnnouncement(cardDef: CardDefinition, rank: CardRank, ops: List<EffectOp>) {
        val announces = ops.withIndex().filter { it.value is EffectOp.Announce }
        check(announces.size == 1) { "${cardDef.abilityId} $rank: ${announces.size} Announce (esperado 1): $ops" }
        val (index, op) = announces.single()
        when ((op as EffectOp.Announce).timing) {
            AnnouncementTiming.BEFORE_EFFECTS ->
                check(index == 0) { "${cardDef.abilityId} $rank: Announce BEFORE_EFFECTS fora da 1ª posição: $ops" }
            AnnouncementTiming.AFTER_EFFECTS ->
                check(ops.drop(index + 1).all { it is EffectOp.ExileStackOnPlay }) {
                    "${cardDef.abilityId} $rank: op de efeito depois do Announce AFTER_EFFECTS: $ops"
                }
        }
    }
}
