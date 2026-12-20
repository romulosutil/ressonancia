package br.com.ressonancia.core.rules

import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*

data class ComputedHit(
    val baseDamage: Int,
    val fixedBonusApplied: Int,
    val offensivePctApplied: Int,
    val rawDamage: Int,
    val weakenApplied: Int,
    val defensiveReductionPctApplied: Int,
    val receivedDamage: Int,
    val absorbedByGuard: Int,
    val hpLost: Int,
    val breakdownPt: List<String>,
    val overkillDamage: Int = 0,
    /** Journey trigger blessings whose bonus this hit includes (0.5.0); the resolution emits PerkTriggered for them. */
    val triggeredPerks: List<JourneyPerkId> = emptyList()
)

object DamageAndEffectsRules {

    /**
     * Redirects a target enemy ID if the marked enemy is dead:
     * picks the first living enemy to the right of its original position, wrapping around to the left.
     */
    fun resolveLivingEnemyTarget(
        enemies: List<EnemyCombatState>,
        requestedEnemyId: String?
    ): EnemyCombatState? {
        if (enemies.none { it.isAlive }) return null
        if (requestedEnemyId == null) return enemies.firstOrNull { it.isAlive }
        val originalIdx = enemies.indexOfFirst { it.instanceId == requestedEnemyId }
        if (originalIdx == -1) return enemies.firstOrNull { it.isAlive }
        val original = enemies[originalIdx]
        if (original.isAlive) return original

        for (offset in 1 until enemies.size) {
            val candidate = enemies[(originalIdx + offset) % enemies.size]
            if (candidate.isAlive) return candidate
        }
        return null
    }

    /**
     * Implements GDD §8.1 exact integer floor damage pipeline:
     * bruto = floor((base + min(15, somaFixos)) * (1 + min(1, somaPercentuais)))
     * recebido = floor(max(0, bruto - enfraquecer) * (1 - min(0.60, reducoes)))
     */
    fun computeHitNumbers(
        baseDamage: Int,
        fixedBonusSum: Int = 0,
        offensivePctSum: Int = 0,
        attackerWeaken: Int = 0,
        defenderReductionPctSum: Int = 0,
        defenderGuard: Int = 0,
        isFixedEffectWithoutAttackerModifiers: Boolean = false,
        breakdownLabelsPt: List<String> = emptyList(),
        // Only caps are read here; the caller passes the config of the combat it is resolving.
        config: RulesetConfig,
        defenderHp: Int = Int.MAX_VALUE
    ): ComputedHit {
        val cappedFixed = if (isFixedEffectWithoutAttackerModifiers) {
            0
        } else {
            minOf(config.fixedBonusCap, maxOf(0, fixedBonusSum))
        }
        val cappedOffPct = if (isFixedEffectWithoutAttackerModifiers) {
            0
        } else {
            minOf(config.offensivePctCap, maxOf(0, offensivePctSum))
        }

        val modifiedBase = maxOf(0, baseDamage) + cappedFixed
        val rawDamage = (modifiedBase * (100 + cappedOffPct)) / 100

        val effectiveWeaken = if (isFixedEffectWithoutAttackerModifiers) 0 else maxOf(0, attackerWeaken)
        val afterWeaken = maxOf(0, rawDamage - effectiveWeaken)

        val cappedDefRedPct = minOf(config.defensiveReductionPctCap, maxOf(0, defenderReductionPctSum))
        val receivedDamage = (afterWeaken * (100 - cappedDefRedPct)) / 100

        val absorbed = minOf(maxOf(0, defenderGuard), receivedDamage)
        val damageAfterGuard = maxOf(0, receivedDamage - absorbed)
        val hpLost = minOf(maxOf(0, defenderHp), damageAfterGuard)

        return ComputedHit(
            baseDamage = baseDamage,
            fixedBonusApplied = cappedFixed,
            offensivePctApplied = cappedOffPct,
            rawDamage = rawDamage,
            weakenApplied = effectiveWeaken,
            defensiveReductionPctApplied = cappedDefRedPct,
            receivedDamage = receivedDamage,
            absorbedByGuard = absorbed,
            hpLost = hpLost,
            breakdownPt = breakdownLabelsPt,
            overkillDamage = damageAfterGuard - hpLost
        )
    }

    /**
     * Shared, side-effect-free hit calculation for confirmed enemy damage and planning previews.
     * Guard removal is represented in the numbers; the caller emits the removal event on commit.
     */
    fun computeHeroHitAgainstEnemy(
        state: CombatState,
        sourceHeroId: HeroId?,
        enemy: EnemyCombatState,
        baseDamage: Int,
        isAttackCard: Boolean,
        isBridgeCard: Boolean,
        removesGuardBeforeHit: Boolean,
        isFixedReactionOrResonance: Boolean = false,
        config: RulesetConfig = RulesetCatalogue.configFor(state),
        /** OP-1 Sincronia (B5.3): fixed bonus of this hit, already decided by the caller (0 = none). Joins the capped fixed sum. */
        syncBonusFixed: Int = 0,
        /** R7 / OP-2 (0.7.0): em alvos secundários, omite bônus fixos (Elo, Clamor, Fornalha, Sincronia, Ponte preparada), mantendo %s. */
        skipFixedBonuses: Boolean = false
    ): ComputedHit {
        val attacker = sourceHeroId?.let(state::hero)
        val triggered = mutableListOf<JourneyPerkId>()
        val sum = BonusSum(mutableListOf("Base $baseDamage"))
        val breakdown = sum.breakdown

        if (!isFixedReactionOrResonance) {
            // Same sources and label order as before the OP-3: attacker (card), Sincronia, target, attacker (turn), hit-order blessings.
            addAttackerCardSources(sum, state, attacker, isAttackCard, isBridgeCard, config, skipFixedBonuses = skipFixedBonuses)
            if (!skipFixedBonuses && syncBonusFixed > 0) {
                sum.fixed += syncBonusFixed
                breakdown.add("Sincronia +$syncBonusFixed")
            }
            addTargetScorch(sum, enemy, config)
            if (isAttackCard && enemy.hasShatter) {
                sum.pct += config.shatterBonusPct
                breakdown.add("Estilhaçar +${config.shatterBonusPct}%")
            }
            addAttackerTurnSources(sum, state, sourceHeroId, isAttackCard, config)
            val mods = state.modifiers
            if (mods != null) {
                if (mods.freezeFollowupPct > 0 && sourceHeroId == HeroId.RHEN && isAttackCard && enemy.followupArmed) {
                    sum.pct += mods.freezeFollowupPct
                    breakdown.add("Gelo e Brasa +${mods.freezeFollowupPct}%")
                    triggered += JourneyPerkId.DUPLA_GELO_E_BRASA
                }
                // 0.5.0 trigger blessings: the state that arms them (perkTriggers, isFrozen) is part of the fight, so the preview and
                // the bot read exactly what the resolution will apply.
                if (mods.grudgeNextAttackPct > 0 && sourceHeroId == HeroId.RHEN && isAttackCard && state.perkTriggers.grudgeArmed) {
                    sum.pct += mods.grudgeNextAttackPct
                    breakdown.add("Brasa Rancorosa +${mods.grudgeNextAttackPct}%")
                    triggered += JourneyPerkId.DANO_RHEN
                }
                if (mods.frozenTargetIlsaPct > 0 && sourceHeroId == HeroId.ILSA && state.perkTriggers.isFrosted(enemy, state.turnNumber)) {
                    sum.pct += mods.frozenTargetIlsaPct
                    breakdown.add("Olhar do Inverno +${mods.frozenTargetIlsaPct}%")
                    triggered += JourneyPerkId.DANO_ILSA
                }
                if (mods.secondHitSameTargetPct > 0 && sourceHeroId != null &&
                    state.perkTriggers.firstHitter(state.turnNumber, enemy.instanceId) == sourceHeroId.partner() &&
                    !state.perkTriggers.secondHitAlreadyPaid(state.turnNumber, enemy.instanceId)
                ) {
                    sum.pct += mods.secondHitSameTargetPct
                    breakdown.add("Martelo e Bigorna +${mods.secondHitSameTargetPct}%")
                    triggered += JourneyPerkId.DANO_DUPLA
                }
            }
        }

        return computeHitNumbers(
            baseDamage = baseDamage,
            fixedBonusSum = sum.fixed,
            offensivePctSum = sum.pct,
            attackerWeaken = attacker?.weakenAmount ?: 0,
            defenderGuard = if (removesGuardBeforeHit) 0 else enemy.guard,
            isFixedEffectWithoutAttackerModifiers = isFixedReactionOrResonance,
            breakdownLabelsPt = breakdown,
            config = config,
            defenderHp = enemy.hp
        ).copy(triggeredPerks = triggered)
    }

    /** Running sum of the fixed and % sources of one hit, with the breakdown labels in the order they were added. */
    private class BonusSum(val breakdown: MutableList<String>) {
        var fixed = 0
        var pct = 0
    }

    /**
     * OP-2 (0.7.0, R3): encontra o menor k em 1..[maxHits] cujo golpe acumulado (k * [perHit]) cobre a Guarda e a Vida de [enemy]
     * pela fórmula central ([computeHeroHitAgainstEnemy]), ou [maxHits] se nenhum cobrir.
     */
    fun computeMultiHitForTarget(
        state: CombatState,
        sourceHeroId: HeroId?,
        enemy: EnemyCombatState,
        maxHits: Int,
        perHit: Int,
        removesGuardBeforeHit: Boolean,
        isAttackCard: Boolean = true,
        isBridgeCard: Boolean = false,
        config: RulesetConfig,
        syncBonusFixed: Int = 0,
        skipFixedBonuses: Boolean = false
    ): Pair<Int, ComputedHit> {
        require(maxHits >= 1 && perHit > 0) { "MultiHit inválido: maxHits=$maxHits perHit=$perHit" }
        for (k in 1..maxHits) {
            val hit = computeHeroHitAgainstEnemy(
                state = state,
                sourceHeroId = sourceHeroId,
                enemy = enemy,
                baseDamage = k * perHit,
                isAttackCard = isAttackCard,
                isBridgeCard = isBridgeCard,
                removesGuardBeforeHit = removesGuardBeforeHit,
                config = config,
                syncBonusFixed = syncBonusFixed,
                skipFixedBonuses = skipFixedBonuses
            )
            if (k == maxHits || hit.hpLost >= enemy.hp) return k to hit
        }
        error("unreachable")
    }

    /** The attacker's sources tied to the card: Elo, Fornalha and Brasa on an Attack card; the Ponte preparada on a Ponte. */
    private fun addAttackerCardSources(
        sum: BonusSum,
        state: CombatState,
        attacker: HeroCombatState?,
        isAttackCard: Boolean,
        isBridgeCard: Boolean,
        config: RulesetConfig,
        skipFixedBonuses: Boolean = false
    ) {
        if (isAttackCard && attacker != null) {
            if (!skipFixedBonuses && attacker.nextAttackBonusFixed > 0) {
                sum.fixed += attacker.nextAttackBonusFixed
                sum.breakdown.add("Elo +${attacker.nextAttackBonusFixed}")
            }
            // P-2 (B5.6): the hero's own bonus (Fornalha Azul) joins the same capped fixed sum, with its own label.
            val ownBonus = state.selfNextAttackBonusFixed[attacker.heroId] ?: 0
            if (!skipFixedBonuses && ownBonus > 0) {
                sum.fixed += ownBonus
                sum.breakdown.add("Fornalha +$ownBonus")
            }
            val brasaPct = attacker.brasaBonusPct(config)
            if (brasaPct > 0) {
                sum.pct += brasaPct
                sum.breakdown.add("Brasa +$brasaPct%")
            }
        }
        if (!skipFixedBonuses && isBridgeCard && state.bridgeBonusDamageFixed > 0) {
            sum.fixed += state.bridgeBonusDamageFixed
            sum.breakdown.add("Ponte preparada +${state.bridgeBonusDamageFixed}")
        }
    }

    /** The target's Chamuscar. */
    private fun addTargetScorch(sum: BonusSum, enemy: EnemyCombatState, config: RulesetConfig) {
        if (enemy.scorchStacks > 0) {
            val scorchBonus = enemy.scorchStacks * config.scorchPctPerStack
            sum.pct += scorchBonus
            sum.breakdown.add("Chamuscar +$scorchBonus%")
        }
    }

    /** The attacker's sources of the turn: Sobrecarga (first Attack card of the hero) and the journey blessing ([CombatModifiers.damagePctFor]). */
    private fun addAttackerTurnSources(sum: BonusSum, state: CombatState, sourceHeroId: HeroId?, isAttackCard: Boolean, config: RulesetConfig) {
        // Sobrecarga (era rule): the first Attack card of each hero in the turn joins the same offensive sum, so the cap applies.
        val overloadPct = OverloadRules.attackBonusPct(state, sourceHeroId, isAttackCard, config)
        if (overloadPct > 0) {
            sum.pct += overloadPct
            sum.breakdown.add("Sobrecarga +$overloadPct%")
        }
        // Journey blessings (5.0-J.1; state.modifiers is null elsewhere). They join the same offensive sum, so the cap applies, and this
        // single function feeds both the preview and the resolution.
        val perkPct = state.modifiers?.damagePctFor(sourceHeroId) ?: 0
        if (perkPct > 0) {
            sum.pct += perkPct
            sum.breakdown.add("Bênção +$perkPct%")
        }
    }

    /** OP-3 (B5.4): the attacker's sources frozen into a mark when the card is played. */
    data class FrozenStrikeBonuses(val fixed: Int, val offensivePct: Int, val weaken: Int)

    /**
     * OP-3 golpe adiado (B5.4), at play: the attacker's sources of a hit of this card right now (the fixed part, the blessing %, and Brasa
     * and Sobrecarga when the card is an Attack), frozen into the mark. A Controle card (Sentença em Contagem) freezes only the blessing.
     */
    fun frozenDelayedStrikeBonuses(
        state: CombatState, sourceHeroId: HeroId, isAttackCard: Boolean, isBridgeCard: Boolean, config: RulesetConfig
    ): FrozenStrikeBonuses {
        val attacker = state.hero(sourceHeroId)
        val sum = BonusSum(mutableListOf())
        addAttackerCardSources(sum, state, attacker, isAttackCard, isBridgeCard, config)
        addAttackerTurnSources(sum, state, sourceHeroId, isAttackCard, config)
        return FrozenStrikeBonuses(sum.fixed, sum.pct, attacker.weakenAmount)
    }

    /**
     * OP-3 at the detonation: the hit of [strike] on [enemy] through the central formula ([computeHitNumbers]). The attacker's sources are
     * the ones frozen at play; the target's are read now (Guarda, Chamuscar and the "Olhar do Inverno" of a frosted target). The target's
     * Estilhaçar is not used, and the hit-order blessings (Martelo e Bigorna, Brasa Rancorosa, Gelo e Brasa) do not apply.
     */
    fun computeDelayedStrikeAgainstEnemy(
        state: CombatState,
        strike: DelayedStrike,
        enemy: EnemyCombatState,
        config: RulesetConfig = RulesetCatalogue.configFor(state)
    ): ComputedHit {
        val triggered = mutableListOf<JourneyPerkId>()
        val sum = BonusSum(mutableListOf("Base ${strike.baseDamage}"))
        sum.fixed = strike.frozenFixedBonus
        sum.pct = strike.frozenOffensivePct
        if (strike.frozenFixedBonus > 0) sum.breakdown.add("Ao marcar +${strike.frozenFixedBonus}")
        if (strike.frozenOffensivePct > 0) sum.breakdown.add("Ao marcar +${strike.frozenOffensivePct}%")
        addTargetScorch(sum, enemy, config)
        val mods = state.modifiers
        if (mods != null && mods.frozenTargetIlsaPct > 0 && strike.ownerHeroId == HeroId.ILSA && state.perkTriggers.isFrosted(enemy, state.turnNumber)) {
            sum.pct += mods.frozenTargetIlsaPct
            sum.breakdown.add("Olhar do Inverno +${mods.frozenTargetIlsaPct}%")
            triggered += JourneyPerkId.DANO_ILSA
        }
        return computeHitNumbers(
            baseDamage = strike.baseDamage,
            fixedBonusSum = sum.fixed,
            offensivePctSum = sum.pct,
            attackerWeaken = strike.frozenWeaken,
            defenderGuard = enemy.guard,
            breakdownLabelsPt = sum.breakdown,
            config = config,
            defenderHp = enemy.hp
        ).copy(triggeredPerks = triggered)
    }

    /**
     * Applies a hit from a hero card/ultimate/resonance/reaction to an enemy.
     * Order per §8.1:
     * 1. Explicit Guard removal before hit (if removesGuardBeforeHit)
     * 2. Base + fixed bonuses + offensive%/vulnerability -> weaken -> defender reductions -> Guard -> HP
     * 3. Consume Shatter if Attack card
     */
    fun applyDamageToEnemy(
        state: CombatState,
        sourceHeroId: HeroId?,
        sourceLabelPt: String,
        targetEnemyId: String,
        baseDamage: Int,
        isAttackCard: Boolean,
        isBridgeCard: Boolean,
        removesGuardBeforeHit: Boolean,
        isFixedReactionOrResonance: Boolean,
        isReaction: Boolean,
        isResonance: Boolean,
        eventsOut: MutableList<CombatDomainEvent>,
        config: RulesetConfig = RulesetCatalogue.configFor(state),
        /** OP-1 Sincronia: fixed bonus of this hit (see [computeHeroHitAgainstEnemy]). */
        syncBonusFixed: Int = 0,
        /**
         * OP-1 Sincronia: this is a card hit (Damage / SplashOthers, Ponte included) or a Supremo hit, the only ones that count as "the
         * partner hit this enemy" (Ressonância, reactions and delayed hits pass false). Recorded only while [CombatState.syncTracking] is on.
         */
        countsForSync: Boolean = false,
        /**
         * OP-3 (B5.4): this is the detonation of [delayedStrike]. The hit is [computeDelayedStrikeAgainstEnemy] (bonuses of the attacker
         * frozen at play, the target's read now); the target's Estilhaçar and "Gelo e Brasa" are not consumed and the "Martelo e Bigorna"
         * bookkeeping is not touched. Callers pass isAttackCard = false, removesGuardBeforeHit = false and countsForSync = false.
         */
        delayedStrike: DelayedStrike? = null,
        /** R7 / OP-2 (0.7.0): em alvos secundários, omite bônus fixos (Elo, Clamor, Fornalha, Sincronia, Ponte preparada). */
        skipFixedBonuses: Boolean = false
    ): CombatState {
        var currentState = state
        val enemyIdx = currentState.enemies.indexOfFirst { it.instanceId == targetEnemyId }
        if (enemyIdx == -1) return currentState
        var enemy = currentState.enemies[enemyIdx]
        if (!enemy.isAlive) return currentState

        if (removesGuardBeforeHit && enemy.guard > 0) {
            val removed = enemy.guard
            enemy = enemy.copy(guard = 0)
            eventsOut.add(
                CombatDomainEvent.GuardRemovedBeforeHit(
                    targetEnemyId = enemy.instanceId,
                    targetNamePt = enemy.kind.displayName,
                    removedGuard = removed
                )
            )
        }

        val hit = if (delayedStrike != null) computeDelayedStrikeAgainstEnemy(currentState, delayedStrike, enemy, config) else computeHeroHitAgainstEnemy(
            state = currentState,
            sourceHeroId = sourceHeroId,
            enemy = enemy,
            baseDamage = baseDamage,
            isAttackCard = isAttackCard,
            isBridgeCard = isBridgeCard,
            removesGuardBeforeHit = removesGuardBeforeHit,
            isFixedReactionOrResonance = isFixedReactionOrResonance,
            config = config,
            syncBonusFixed = if (skipFixedBonuses) 0 else syncBonusFixed,
            skipFixedBonuses = skipFixedBonuses
        )

        val wasPhase2 = enemy.isPhase2
        val newGuard = maxOf(0, enemy.guard - hit.absorbedByGuard)
        val newHp = maxOf(0, enemy.hp - hit.hpLost)
        val shatterAfterHit = if (isAttackCard && enemy.hasShatter) false else enemy.hasShatter
        // "Gelo e Brasa" is consumed by Rhen's next Attack card on the enemy Ilsa froze (only possible with the perk).
        val followupAfterHit = if (enemy.followupArmed && isAttackCard && sourceHeroId == HeroId.RHEN && !isFixedReactionOrResonance) false else enemy.followupArmed

        enemy = enemy.copy(
            hp = newHp,
            guard = newGuard,
            hasShatter = shatterAfterHit,
            followupArmed = followupAfterHit,
            // OP-3: a dead enemy loses its marks (empty list everywhere else, so nothing changes).
            delayedStrikes = if (newHp == 0) emptyList() else enemy.delayedStrikes
        )
        val updatedEnemies = currentState.enemies.toMutableList()
        updatedEnemies[enemyIdx] = enemy
        currentState = currentState.copy(enemies = updatedEnemies)
        currentState = recordHitForPerks(currentState, sourceHeroId, enemy, hit, isFixedReactionOrResonance, eventsOut,
            recordsHitOrder = delayedStrike == null)
        // OP-1: a hit counts once it was received (≥ 1 before Guarda), so a hit absorbed whole by the Guarda counts too.
        if (countsForSync && currentState.syncTracking && sourceHeroId != null && hit.receivedDamage >= 1) {
            currentState = currentState.copy(
                partnerHitsThisTurn = currentState.partnerHitsThisTurn.with(currentState.turnNumber, SyncHit(sourceHeroId, enemy.instanceId))
            )
        }
        // Quebra em Dupla (5.0-J.5): the same hits count for the break, whatever the decks carry.
        if (countsForSync && config.duoBreak != null && sourceHeroId != null && hit.receivedDamage >= 1) {
            currentState = DuoBreakRules.recordHit(currentState, enemy.instanceId)
        }

        eventsOut.add(
            CombatDomainEvent.DamageDealtToEnemy(
                sourceHeroId = sourceHeroId,
                sourceLabelPt = sourceLabelPt,
                targetEnemyId = enemy.instanceId,
                targetNamePt = enemy.kind.displayName,
                rawDamage = hit.rawDamage,
                receivedDamage = hit.receivedDamage,
                absorbedByGuard = hit.absorbedByGuard,
                hpLost = hit.hpLost,
                overkillDamage = hit.overkillDamage,
                damageAccountingVersion = DamageAccounting.CURRENT_VERSION,
                remainingHp = enemy.hp,
                remainingGuard = enemy.guard,
                isReaction = isReaction,
                isResonance = isResonance
            )
        )

        if (enemy.isAlive && !wasPhase2 && enemy.isPhase2) {
            eventsOut.add(
                CombatDomainEvent.BossPhase2Entered(
                    enemyId = enemy.instanceId,
                    enemyNamePt = enemy.kind.displayName,
                    currentHp = enemy.hp,
                    thresholdHp = config.kaelPhase2ThresholdHp
                )
            )
        }

        if (!enemy.isAlive) {
            eventsOut.add(
                CombatDomainEvent.EnemyDefeated(
                    enemyId = enemy.instanceId,
                    enemyNamePt = enemy.kind.displayName
                )
            )
            if (currentState.enemies.none { it.isAlive }) {
                currentState = currentState.copy(phase = CombatPhase.VICTORY)
                eventsOut.add(
                    CombatDomainEvent.CombatEnded(
                        victory = true,
                        turnNumber = currentState.turnNumber
                    )
                )
            }
        }

        return currentState
    }

    /** OP-1 Sincronia: the partner of [heroId] already hit [enemyInstanceId] this turn with a card or the Supremo. */
    fun partnerHitThisTurn(state: CombatState, heroId: HeroId, enemyInstanceId: String): Boolean =
        state.partnerHitsThisTurn.hit(state.turnNumber, heroId.partner(), enemyInstanceId)

    /**
     * OP-4, the one Carga cut of the Supremo of Ilsa (Reescrever Destino) and of a card (Gaiola de Prismas, B5.5): a living boss or
     * elite with Carga loses up to [amount]; after an announced, not cancelled Especial each point removed becomes mitigation (GDD §9.2).
     * Any other enemy is returned untouched. [sourceNamePt] names the source in the event.
     */
    fun reduceBossCharge(
        enemy: EnemyCombatState,
        amount: Int,
        sourceNamePt: String,
        eventsOut: MutableList<CombatDomainEvent>,
        config: RulesetConfig
    ): EnemyCombatState {
        if (!(enemy.isAlive && enemy.kind.isBossOrElite && enemy.charge > 0) || amount <= 0) return enemy
        val removed = minOf(amount, enemy.charge)
        val newCharge = enemy.charge - removed
        val newMitigation = if (enemy.currentIntention.isSpecial && !enemy.currentIntention.isCancelled) {
            minOf(config.specialMitigationMaxPoints, enemy.specialMitigationPoints + removed)
        } else {
            enemy.specialMitigationPoints
        }
        eventsOut.add(
            CombatDomainEvent.BossChargeChanged(
                enemyId = enemy.instanceId,
                enemyNamePt = enemy.kind.displayName,
                oldCharge = enemy.charge,
                newCharge = newCharge,
                specialMitigationPoints = newMitigation,
                reasonPt = "$sourceNamePt removeu $removed de Carga"
            )
        )
        return enemy.copy(
            charge = newCharge,
            specialMitigationPoints = newMitigation
        )
    }

    /**
     * Bookkeeping of the 0.5.0 trigger blessings after a hero hit: "Martelo e Bigorna" remembers the first hero who hit each enemy this
     * turn and pays its bonus once per enemy and turn; every per-hit trigger the hit included emits [CombatDomainEvent.PerkTriggered]
     * ("Brasa Rancorosa" is announced once, when the Attack card consumes it, by the engine). No-op without journey modifiers.
     */
    private fun recordHitForPerks(
        state: CombatState,
        sourceHeroId: HeroId?,
        enemy: EnemyCombatState,
        hit: ComputedHit,
        isFixedReactionOrResonance: Boolean,
        eventsOut: MutableList<CombatDomainEvent>,
        /** false for a golpe adiado (OP-3): it neither counts nor consumes the "Martelo e Bigorna" order. */
        recordsHitOrder: Boolean = true
    ): CombatState {
        val mods = state.modifiers ?: return state
        var current = state
        if (mods.secondHitSameTargetPct > 0 && sourceHeroId != null && !isFixedReactionOrResonance && recordsHitOrder) {
            val t0 = current.perkTriggers
            val t = if (t0.hitsTurn == current.turnNumber) t0
            else t0.copy(hitsTurn = current.turnNumber, firstHitterByEnemy = emptyMap(), secondHitPaid = emptySet())
            val withFirst = if (enemy.instanceId in t.firstHitterByEnemy) t
            else t.copy(firstHitterByEnemy = t.firstHitterByEnemy + (enemy.instanceId to sourceHeroId))
            val paid = if (JourneyPerkId.DANO_DUPLA in hit.triggeredPerks) withFirst.copy(secondHitPaid = withFirst.secondHitPaid + enemy.instanceId)
            else withFirst
            current = current.copy(perkTriggers = paid)
        }
        if (sourceHeroId != null && mods.announcePerks) for (perk in hit.triggeredPerks) {
            val detail = when (perk) {
                JourneyPerkId.DANO_ILSA -> "+${mods.frozenTargetIlsaPct}% em ${enemy.kind.displayName} " + if (enemy.isFrozen) "Congelado" else "ainda com geada"
                JourneyPerkId.DANO_DUPLA -> "+${mods.secondHitSameTargetPct}% no segundo golpe em ${enemy.kind.displayName}"
                JourneyPerkId.DUPLA_GELO_E_BRASA -> "+${mods.freezeFollowupPct}% no Ataque de Rhen em ${enemy.kind.displayName}"
                else -> continue // Brasa Rancorosa is announced once per card, when the engine consumes it
            }
            eventsOut.add(
                CombatDomainEvent.PerkTriggered(
                    perkId = perk,
                    heroId = sourceHeroId,
                    targetEnemyId = enemy.instanceId,
                    perkNamePt = JourneyBalance.perk(perk).namePt,
                    detailPt = detail
                )
            )
        }
        return current
    }

    /**
     * Applies Scorch (Chamuscar) to a living enemy after a hit.
     * Max 3 stacks; duration 2 turns including the current turn; reapplying refreshes duration.
     */
    fun applyScorchToEnemy(
        state: CombatState,
        targetEnemyId: String,
        stacksToAdd: Int,
        eventsOut: MutableList<CombatDomainEvent>,
        config: RulesetConfig = RulesetCatalogue.configFor(state)
    ): CombatState {
        if (stacksToAdd <= 0) return state
        val idx = state.enemies.indexOfFirst { it.instanceId == targetEnemyId }
        if (idx == -1) return state
        val enemy = state.enemies[idx]
        if (!enemy.isAlive) return state

        val newStacks = minOf(config.scorchMaxStacks, enemy.scorchStacks + stacksToAdd)
        val updatedEnemy = enemy.copy(
            scorchStacks = newStacks,
            scorchTurnsRemaining = config.scorchDurationTurns
        )
        val updatedEnemies = state.enemies.toMutableList()
        updatedEnemies[idx] = updatedEnemy
        eventsOut.add(
            CombatDomainEvent.StatusAppliedToEnemy(
                enemyId = enemy.instanceId,
                enemyNamePt = enemy.kind.displayName,
                statusNamePt = "Chamuscar",
                detailPt = "Chamuscar ×$newStacks (${config.scorchDurationTurns} turnos)"
            )
        )
        return state.copy(enemies = updatedEnemies)
    }

    /**
     * Applies Freeze (Congelar) or Resonance Stun (Atordoar) to a living enemy.
     * Common control respects Resistance; Resonance ignores Resistance.
     * Successful application grants Resistance until the end of T+2 (turnNumber + 2)
     * and cancels the enemy's current intention. If boss/elite, caps charge at min(charge, 2).
     */
    fun applyControlToEnemy(
        state: CombatState,
        targetEnemyId: String,
        ignoreResistance: Boolean,
        controlLabelPt: String,
        eventsOut: MutableList<CombatDomainEvent>,
        config: RulesetConfig = RulesetCatalogue.configFor(state),
        /** Congelar (true) vs Atordoar: only recorded while "Olhar do Inverno" is active. */
        isFreeze: Boolean = false
    ): Pair<CombatState, Boolean> {
        val idx = state.enemies.indexOfFirst { it.instanceId == targetEnemyId }
        if (idx == -1) return state to false
        val enemy = state.enemies[idx]
        if (!enemy.isAlive) return state to false

        val hasActiveResistance = enemy.resistanceUntilEndOfTurn >= state.turnNumber
        if (hasActiveResistance && !ignoreResistance) {
            eventsOut.add(
                CombatDomainEvent.ControlBlockedByResistance(
                    enemyId = enemy.instanceId,
                    enemyNamePt = enemy.kind.displayName
                )
            )
            return state to false
        }

        val newResistanceEndTurn = maxOf(
            enemy.resistanceUntilEndOfTurn,
            state.turnNumber + config.resistanceFutureTurnsAfterApplication
        )
        val newCharge = if (enemy.kind.isBossOrElite) minOf(enemy.charge, 2) else enemy.charge
        if (enemy.kind.isBossOrElite && newCharge != enemy.charge) {
            eventsOut.add(
                CombatDomainEvent.BossChargeChanged(
                    enemyId = enemy.instanceId,
                    enemyNamePt = enemy.kind.displayName,
                    oldCharge = enemy.charge,
                    newCharge = newCharge,
                    specialMitigationPoints = enemy.specialMitigationPoints,
                    reasonPt = "$controlLabelPt cancelou a intenção e reduziu a Carga para $newCharge"
                )
            )
        }

        val tracksFreeze = (state.modifiers?.frozenTargetIlsaPct ?: 0) > 0
        val linger = state.modifiers?.frozenTargetIlsaLingerTurns ?: 0
        val updatedEnemy = enemy.copy(
            isControlledThisTurn = true,
            controlIsFreeze = if (tracksFreeze) isFreeze else enemy.controlIsFreeze,
            resistanceUntilEndOfTurn = newResistanceEndTurn,
            charge = newCharge,
            currentIntention = enemy.currentIntention.copy(isCancelled = true)
        )
        val updatedEnemies = state.enemies.toMutableList()
        updatedEnemies[idx] = updatedEnemy
        eventsOut.add(
            CombatDomainEvent.StatusAppliedToEnemy(
                enemyId = enemy.instanceId,
                enemyNamePt = enemy.kind.displayName,
                statusNamePt = controlLabelPt,
                detailPt = "Intenção cancelada; Resistência até o fim do turno $newResistanceEndTurn"
            )
        )
        // "Olhar do Inverno" (0.5.1): the frost of a Congelar lingers [linger] turns after this one (never shortened by a later control).
        val triggers = if (tracksFreeze && isFreeze && linger > 0) {
            val t = state.perkTriggers
            val until = maxOf(t.frostUntilTurnByEnemy[enemy.instanceId] ?: 0, state.turnNumber + linger)
            t.copy(frostUntilTurnByEnemy = t.frostUntilTurnByEnemy + (enemy.instanceId to until))
        } else state.perkTriggers
        return state.copy(enemies = updatedEnemies, perkTriggers = triggers) to true
    }

    /**
     * Applies Shatter (Estilhaçar) to a living enemy (+shatterBonusPct% to next Attack card).
     */
    fun applyShatterToEnemy(
        state: CombatState,
        targetEnemyId: String,
        eventsOut: MutableList<CombatDomainEvent>,
        config: RulesetConfig
    ): CombatState {
        val idx = state.enemies.indexOfFirst { it.instanceId == targetEnemyId }
        if (idx == -1) return state
        val enemy = state.enemies[idx]
        if (!enemy.isAlive) return state

        val updatedEnemy = enemy.copy(hasShatter = true)
        val updatedEnemies = state.enemies.toMutableList()
        updatedEnemies[idx] = updatedEnemy
        eventsOut.add(
            CombatDomainEvent.StatusAppliedToEnemy(
                enemyId = enemy.instanceId,
                enemyNamePt = enemy.kind.displayName,
                statusNamePt = "Estilhaçar",
                detailPt = "+${config.shatterBonusPct}% de dano na próxima carta de Ataque"
            )
        )
        return state.copy(enemies = updatedEnemies)
    }

    /**
     * Applies Soot (Fuligem) to a standing hero, checking Posture Gold Immunity first,
     * then Veil Gold consumable debuff protection.
     */
    fun applySootToHero(
        state: CombatState,
        targetHeroId: HeroId,
        eventsOut: MutableList<CombatDomainEvent>
    ): CombatState {
        val hero = state.hero(targetHeroId)
        if (hero.isFallen) return state

        if (hero.postureDebuffImmunity) {
            eventsOut.add(
                CombatDomainEvent.DebuffAppliedOrBlockedOnHero(
                    heroId = targetHeroId,
                    debuffNamePt = "Fuligem",
                    blockedByImmunity = true,
                    blockedByVeilProtection = false
                )
            )
            return state
        }
        if (hero.veilDebuffProtection) {
            eventsOut.add(
                CombatDomainEvent.DebuffAppliedOrBlockedOnHero(
                    heroId = targetHeroId,
                    debuffNamePt = "Fuligem",
                    blockedByImmunity = false,
                    blockedByVeilProtection = true
                )
            )
            return state.updateHero(targetHeroId) {
                it.copy(veilDebuffProtection = false)
            }
        }

        eventsOut.add(
            CombatDomainEvent.DebuffAppliedOrBlockedOnHero(
                heroId = targetHeroId,
                debuffNamePt = "Fuligem",
                blockedByImmunity = false,
                blockedByVeilProtection = false
            )
        )
        return state.updateHero(targetHeroId) {
            it.copy(hasSootNextTurn = true)
        }
    }
}
