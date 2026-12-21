package br.com.ressonancia.core.rules

import br.com.ressonancia.core.content.EnemySkinCatalogue
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*

object EnemyRules {

    /**
     * FE-5 (1): corte, em %, do Especial anunciado de [enemy]: os pontos de mitigação (até [RulesetConfig.specialMitigationMaxPoints])
     * vezes [RulesetConfig.specialMitigationPctPerChargeRemoved]. 0 quando a intenção não é Especial. É o mesmo número que a resolução
     * do golpe usa; a UI só formata.
     */
    fun specialMitigationPct(enemy: EnemyCombatState, config: RulesetConfig): Int =
        specialMitigationPct(enemy.currentIntention, enemy.specialMitigationPoints, config)

    /** FE-5 (1), R-1: a mesma conta para uma [intention] e os [points] de mitigação; é a que a resolução do golpe usa. */
    fun specialMitigationPct(intention: EnemyIntention, points: Int, config: RulesetConfig): Int =
        if (!intention.isSpecial) 0 else specialMitigationPctForPoints(points, config)

    /** Corte (%) de [points] de mitigação, até o teto do catálogo, quando o Especial já é sabido (ex.: o evento de Carga). */
    fun specialMitigationPctForPoints(points: Int, config: RulesetConfig): Int =
        minOf(config.specialMitigationMaxPoints, points.coerceAtLeast(0)) * config.specialMitigationPctPerChargeRemoved

    /** FE-5 (1): o maior corte possível de um Especial no [config] (teto de pontos × % por ponto). */
    fun maxSpecialMitigationPct(config: RulesetConfig): Int =
        config.specialMitigationMaxPoints * config.specialMitigationPctPerChargeRemoved

    fun furiaBonusForTurn(turnNumber: Int, config: RulesetConfig): Int =
        if (turnNumber >= config.furiaStartTurn) {
            (turnNumber - config.furiaStartTurn + 1) * config.furiaDamagePerTurn
        } else {
            0
        }

    fun selectHeroByHighestHp(
        rhen: HeroCombatState,
        ilsa: HeroCombatState,
        initiative: HeroId
    ): HeroId? {
        if (rhen.isFallen && ilsa.isFallen) return null
        if (rhen.isFallen) return HeroId.ILSA
        if (ilsa.isFallen) return HeroId.RHEN
        return when {
            rhen.hp > ilsa.hp -> HeroId.RHEN
            ilsa.hp > rhen.hp -> HeroId.ILSA
            else -> initiative
        }
    }

    fun selectHeroByLowestHp(
        rhen: HeroCombatState,
        ilsa: HeroCombatState,
        initiative: HeroId
    ): HeroId? {
        if (rhen.isFallen && ilsa.isFallen) return null
        if (rhen.isFallen) return HeroId.ILSA
        if (ilsa.isFallen) return HeroId.RHEN
        return when {
            rhen.hp < ilsa.hp -> HeroId.RHEN
            ilsa.hp < rhen.hp -> HeroId.ILSA
            else -> initiative
        }
    }

    /** Single-target rule used by the configurable targets (T.3 knobs); only HIGHEST_HP and LOWEST_HP are valid here. */
    fun selectHeroByRule(
        rule: IntentionTargetRule,
        rhen: HeroCombatState,
        ilsa: HeroCombatState,
        initiative: HeroId
    ): HeroId? = when (rule) {
        IntentionTargetRule.LOWEST_HP -> selectHeroByLowestHp(rhen, ilsa, initiative)
        IntentionTargetRule.HIGHEST_HP -> selectHeroByHighestHp(rhen, ilsa, initiative)
        else -> throw IllegalArgumentException("Regra de alvo único inválida: $rule")
    }

    fun standingHeroesInOrder(rhen: HeroCombatState, ilsa: HeroCombatState): List<HeroId> =
        buildList {
            if (!rhen.isFallen) add(HeroId.RHEN)
            if (!ilsa.isFallen) add(HeroId.ILSA)
        }

    /**
     * Reveals the next intention for an enemy at the given turnNumber.
     * Fixes announced damage components and targets based on current HP and initiative.
     * A skin of Voltéria (B4.4) plays as its profile ([EnemySkinCatalogue.profileOf]): same intention id, numbers and rng draws; only the
     * intention's name on screen is the skin's.
     */
    fun revealNextIntention(
        enemy: EnemyCombatState,
        rhen: HeroCombatState,
        ilsa: HeroCombatState,
        initiative: HeroId,
        turnNumber: Int,
        rng: DeterministicRngSnapshot,
        config: RulesetConfig
    ): Pair<EnemyCombatState, DeterministicRngSnapshot> {
        if (!enemy.isAlive) return enemy to rng
        val (revealed, nextRng) = revealByProfile(enemy, rhen, ilsa, initiative, turnNumber, rng, config)
        val intention = revealed.currentIntention
        val title = EnemySkinCatalogue.intentionTitlePt(enemy.kind, intention.intentionId, intention.titlePt)
        return (if (title == intention.titlePt) revealed else revealed.copy(currentIntention = intention.copy(titlePt = title))) to nextRng
    }

    /**
     * §7.1 step 7 and §9.2, for a [state] whose turn number and Initiative were just advanced to the new turn: +1 Carga to each living
     * boss or elite, the reveal of each living enemy ([revealNextIntention], in order, threading the RNG), the Sobrecarga twist and the
     * announcement of the Quebra em Dupla ([DuoBreakRules.announce]). Extracted from the turn transition of [GameEngine] without any
     * change (rodada 2), so [EnemyForecast] reads the very table the announcement uses.
     */
    internal fun chargeAndRevealForNewTurn(
        state: CombatState,
        nextTurnIsOverload: Boolean,
        eventsOut: MutableList<CombatDomainEvent>,
        config: RulesetConfig
    ): CombatState {
        val nextInitiative = state.initiative
        val nextTurnNumber = state.turnNumber
        var rng = state.rng
        val nextEnemies = state.enemies.map { enemy ->
            if (!enemy.isAlive) {
                enemy
            } else {
                var e = enemy
                if (e.kind.isBossOrElite) {
                    val oldCharge = e.charge
                    val newCharge = minOf(3, oldCharge + 1)
                    if (newCharge != oldCharge) {
                        eventsOut.add(
                            CombatDomainEvent.BossChargeChanged(
                                enemyId = e.instanceId,
                                enemyNamePt = e.kind.displayName,
                                oldCharge = oldCharge,
                                newCharge = newCharge,
                                specialMitigationPoints = 0,
                                reasonPt = "+1 de Carga de fim de turno"
                            )
                        )
                    }
                    e = e.copy(charge = newCharge)
                }
                val (revealed, nextRng) = revealNextIntention(
                    enemy = e,
                    rhen = state.rhen,
                    ilsa = state.ilsa,
                    initiative = nextInitiative,
                    turnNumber = nextTurnNumber,
                    rng = rng,
                    config = config
                )
                rng = nextRng
                OverloadRules.withIntentionTwist(revealed, nextTurnIsOverload, config)
            }
        }
        return DuoBreakRules.announce(state.enemies, state.copy(rng = rng, enemies = nextEnemies), config)
    }

    private fun revealByProfile(
        enemy: EnemyCombatState,
        rhen: HeroCombatState,
        ilsa: HeroCombatState,
        initiative: HeroId,
        turnNumber: Int,
        rng: DeterministicRngSnapshot,
        config: RulesetConfig
    ): Pair<EnemyCombatState, DeterministicRngSnapshot> {
        val furia = furiaBonusForTurn(turnNumber, config)

        return when (EnemySkinCatalogue.profileOf(enemy.kind)) {
            EnemyKind.ECO_LOBO -> {
                val step = enemy.cycleStep % 3
                val intention = if (step == 0 || step == 1) {
                    val target = (if (enemy.targetsLowestHp) selectHeroByLowestHp(rhen, ilsa, initiative)
                        else selectHeroByHighestHp(rhen, ilsa, initiative)) ?: HeroId.RHEN
                    val dmg = config.ecoLoboBiteDamage + enemy.permanentAttackBonus + furia
                    EnemyIntention(
                        intentionId = "eco_lobo_mordida",
                        titlePt = "Mordida",
                        isSpecial = false,
                        targetRule = if (enemy.targetsLowestHp) IntentionTargetRule.LOWEST_HP else IntentionTargetRule.HIGHEST_HP,
                        damageComponents = listOf(
                            AnnouncedDamageComponent(
                                targetHeroId = target,
                                basePlusFuriaDamage = dmg
                            )
                        )
                    )
                } else {
                    EnemyIntention(
                        intentionId = "eco_lobo_uivo",
                        titlePt = "Uivo",
                        isSpecial = false,
                        targetRule = IntentionTargetRule.NONE,
                        permanentAttackBuffGain = config.ecoLoboHowlBuff
                    )
                }
                enemy.copy(
                    cycleStep = (step + 1) % 3,
                    currentIntention = intention,
                    isControlledThisTurn = false,
                    specialMitigationPoints = 0
                ) to rng
            }

            // 5.0-J.5 only: Mordida / Chamado da Matilha / Mordida. The answers of the pack are announced afterwards (DuoBreakRules.announce).
            EnemyKind.LOBO_ALFA -> {
                val rule = requireNotNull(config.duoBreak) { "Lobo Alfa fora do 5.0-J.5" }
                val step = enemy.cycleStep % 3
                val calls = step == 1
                val targetRule = if (calls) IntentionTargetRule.LOWEST_HP else IntentionTargetRule.HIGHEST_HP
                val target = selectHeroByRule(targetRule, rhen, ilsa, initiative) ?: HeroId.RHEN
                enemy.copy(
                    cycleStep = (step + 1) % 3,
                    currentIntention = EnemyIntention(
                        intentionId = if (calls) DuoBreakRules.ALPHA_CALL else DuoBreakRules.ALPHA_BITE,
                        titlePt = if (calls) "Chamado da Matilha" else "Mordida",
                        targetRule = targetRule,
                        damageComponents = listOf(
                            AnnouncedDamageComponent(
                                targetHeroId = target,
                                basePlusFuriaDamage = if (calls) DuoBreakRules.packBlowDamage(enemy, turnNumber, config)
                                    else rule.alphaBiteDamage + enemy.permanentAttackBonus + furia
                            )
                        )
                    ),
                    isControlledThisTurn = false,
                    specialMitigationPoints = 0
                ) to rng
            }

            EnemyKind.SENTINELA_LASCA -> {
                val step = enemy.cycleStep % 3
                val duoBreak = config.duoBreak
                val intention = if (duoBreak != null && step == 0) {
                    // 5.0-J.5: Cobrir / Golpe / Golpe Pesado. Who the Cobrir protects is announced afterwards (DuoBreakRules.announce).
                    EnemyIntention(
                        intentionId = DuoBreakRules.SENTINELA_COVER,
                        titlePt = "Cobrir",
                        targetRule = IntentionTargetRule.NONE,
                        guardGain = config.sentinelaGuardGain
                    )
                } else if (duoBreak != null && step == 2) {
                    EnemyIntention(
                        intentionId = DuoBreakRules.SENTINELA_HEAVY_STRIKE,
                        titlePt = "Golpe Pesado",
                        targetRule = IntentionTargetRule.HIGHEST_HP,
                        damageComponents = listOf(
                            AnnouncedDamageComponent(
                                targetHeroId = selectHeroByHighestHp(rhen, ilsa, initiative) ?: HeroId.RHEN,
                                basePlusFuriaDamage = duoBreak.sentinelaHeavyStrikeDamage + furia
                            )
                        )
                    )
                } else if (step == 0) {
                    EnemyIntention(
                        intentionId = "sentinela_guarda",
                        titlePt = "Erguer Lasca",
                        isSpecial = false,
                        targetRule = IntentionTargetRule.NONE,
                        guardGain = config.sentinelaGuardGain
                    )
                } else {
                    val strikeRule = if (step == 2) config.sentinelaSecondStrikeTargetRule else IntentionTargetRule.HIGHEST_HP
                    val target = selectHeroByRule(strikeRule, rhen, ilsa, initiative) ?: HeroId.RHEN
                    val dmg = config.sentinelaStrikeDamage + furia
                    EnemyIntention(
                        intentionId = "sentinela_golpe",
                        titlePt = "Golpe de Lasca",
                        isSpecial = false,
                        targetRule = strikeRule,
                        damageComponents = listOf(
                            AnnouncedDamageComponent(
                                targetHeroId = target,
                                basePlusFuriaDamage = dmg
                            )
                        )
                    )
                }
                enemy.copy(
                    cycleStep = (step + 1) % 3,
                    currentIntention = intention,
                    isControlledThisTurn = false,
                    specialMitigationPoints = 0
                ) to rng
            }

            // 0.3.0 elite of the journey (act 4). Cycle of three like the Sentinela de Lasca (Erguer / Golpe / Golpe) with elite numbers and,
            // at Carga 3, the Especial "Marco Ancestral" (primary target + the other hero; Congelar/Atordoar/Supremo of Ilsa cancel or
            // weaken it like Kael's Juízo). The special does not advance the cycle.
            EnemyKind.SENTINELA_ANCESTRAL -> {
                if (enemy.charge >= 3) {
                    val primaryTarget = selectHeroByHighestHp(rhen, ilsa, initiative) ?: HeroId.RHEN
                    val components = mutableListOf(
                        AnnouncedDamageComponent(targetHeroId = primaryTarget, basePlusFuriaDamage = config.ancestralMarkPrimaryDamage + furia)
                    )
                    val otherHero = primaryTarget.partner()
                    val otherHeroState = when (otherHero) { HeroId.RHEN -> rhen; HeroId.ILSA -> ilsa }
                    if (!otherHeroState.isFallen) {
                        components.add(AnnouncedDamageComponent(targetHeroId = otherHero, basePlusFuriaDamage = config.ancestralMarkSecondaryDamage + furia))
                    }
                    enemy.copy(
                        currentIntention = EnemyIntention(
                            intentionId = "sentinela_ancestral_marco",
                            titlePt = "Marco Ancestral",
                            isSpecial = true,
                            targetRule = IntentionTargetRule.HIGHEST_HP_AND_OTHER,
                            damageComponents = components
                        ),
                        isControlledThisTurn = false,
                        specialMitigationPoints = 0
                    ) to rng
                } else {
                    val step = enemy.cycleStep % 3
                    val intention = if (step == 0) {
                        EnemyIntention(
                            intentionId = "sentinela_ancestral_escudo",
                            titlePt = "Erguer Escudo Ancestral",
                            isSpecial = false,
                            targetRule = IntentionTargetRule.NONE,
                            guardGain = config.ancestralGuardGain
                        )
                    } else {
                        val strikeRule = if (step == 2) config.sentinelaSecondStrikeTargetRule else IntentionTargetRule.HIGHEST_HP
                        val target = selectHeroByRule(strikeRule, rhen, ilsa, initiative) ?: HeroId.RHEN
                        EnemyIntention(
                            intentionId = "sentinela_ancestral_golpe",
                            titlePt = "Golpe Ancestral",
                            isSpecial = false,
                            targetRule = strikeRule,
                            damageComponents = listOf(
                                AnnouncedDamageComponent(targetHeroId = target, basePlusFuriaDamage = config.ancestralStrikeDamage + furia)
                            )
                        )
                    }
                    enemy.copy(
                        cycleStep = (step + 1) % 3,
                        currentIntention = intention,
                        isControlledThisTurn = false,
                        specialMitigationPoints = 0
                    ) to rng
                }
            }

            EnemyKind.KAEL -> {
                val phase2 = enemy.isPhase2
                if (enemy.charge >= 3) {
                    val primaryTarget = selectHeroByHighestHp(rhen, ilsa, initiative) ?: HeroId.RHEN
                    val primaryDmg = (if (phase2) config.kaelJudgmentPrimaryDamagePhase2 else config.kaelJudgmentPrimaryDamage) + furia
                    val secondaryDmg = (if (phase2) config.kaelJudgmentSecondaryDamagePhase2 else config.kaelJudgmentSecondaryDamage) + furia
                    val components = mutableListOf(
                        AnnouncedDamageComponent(
                            targetHeroId = primaryTarget,
                            basePlusFuriaDamage = primaryDmg
                        )
                    )
                    val otherHero = primaryTarget.partner()
                    val otherHeroState = when (otherHero) { HeroId.RHEN -> rhen; HeroId.ILSA -> ilsa }
                    if (!otherHeroState.isFallen) {
                        components.add(
                            AnnouncedDamageComponent(
                                targetHeroId = otherHero,
                                basePlusFuriaDamage = secondaryDmg
                            )
                        )
                    }
                    val specialIntention = EnemyIntention(
                        intentionId = "kael_juizo",
                        titlePt = "Juízo das Cinzas",
                        isSpecial = true,
                        targetRule = IntentionTargetRule.HIGHEST_HP_AND_OTHER,
                        damageComponents = components
                    )
                    enemy.copy(
                        currentIntention = specialIntention,
                        isControlledThisTurn = false,
                        specialMitigationPoints = 0
                    ) to rng
                } else {
                    var currentRng = rng
                    var chosenId = ""
                    while (true) {
                        val (roll, nextRng) = DeterministicRng.rollD6(currentRng)
                        currentRng = nextRng
                        val candidateId = when (roll) {
                            1, 2 -> "kael_lamina_cinzenta"
                            3 -> "kael_varredura"
                            4 -> "kael_muralha"
                            5 -> "kael_brasa_fria"
                            else -> "kael_carga_dobrada"
                        }
                        if (candidateId != enemy.lastNormalIntentionId) {
                            chosenId = candidateId
                            break
                        }
                    }

                    val intention = when (chosenId) {
                        "kael_lamina_cinzenta" -> {
                            val bladeRule = if (phase2) config.kaelBladeTargetRulePhase2 else IntentionTargetRule.HIGHEST_HP
                            val target = selectHeroByRule(bladeRule, rhen, ilsa, initiative) ?: HeroId.RHEN
                            val dmg = (if (phase2) config.kaelBladeDamagePhase2 else config.kaelBladeDamage) + furia
                            EnemyIntention(
                                intentionId = chosenId,
                                titlePt = "Lâmina Cinzenta",
                                isSpecial = false,
                                targetRule = bladeRule,
                                damageComponents = listOf(
                                    AnnouncedDamageComponent(
                                        targetHeroId = target,
                                        basePlusFuriaDamage = dmg
                                    )
                                )
                            )
                        }
                        "kael_varredura" -> {
                            val dmg = (if (phase2) config.kaelSweepDamagePhase2 else config.kaelSweepDamage) + furia
                            val standing = standingHeroesInOrder(rhen, ilsa)
                            EnemyIntention(
                                intentionId = chosenId,
                                titlePt = "Varredura",
                                isSpecial = false,
                                targetRule = IntentionTargetRule.ALL_STANDING,
                                damageComponents = standing.map { heroId ->
                                    AnnouncedDamageComponent(
                                        targetHeroId = heroId,
                                        basePlusFuriaDamage = dmg
                                    )
                                }
                            )
                        }
                        "kael_muralha" -> {
                            val guardGain = if (phase2) config.kaelWallGuardPhase2 else config.kaelWallGuard
                            val components = if (phase2) {
                                val dmg = config.kaelWallDamagePhase2 + furia
                                standingHeroesInOrder(rhen, ilsa).map { heroId ->
                                    AnnouncedDamageComponent(
                                        targetHeroId = heroId,
                                        basePlusFuriaDamage = dmg
                                    )
                                }
                            } else {
                                emptyList()
                            }
                            EnemyIntention(
                                intentionId = chosenId,
                                titlePt = "Muralha",
                                isSpecial = false,
                                targetRule = if (phase2) IntentionTargetRule.ALL_STANDING else IntentionTargetRule.NONE,
                                damageComponents = components,
                                guardGain = guardGain
                            )
                        }
                        "kael_brasa_fria" -> {
                            val target = selectHeroByLowestHp(rhen, ilsa, initiative) ?: HeroId.ILSA
                            val dmg = (if (phase2) config.kaelColdEmberDamagePhase2 else config.kaelColdEmberDamage) + furia
                            EnemyIntention(
                                intentionId = chosenId,
                                titlePt = "Brasa Fria",
                                isSpecial = false,
                                targetRule = IntentionTargetRule.LOWEST_HP,
                                damageComponents = listOf(
                                    AnnouncedDamageComponent(
                                        targetHeroId = target,
                                        basePlusFuriaDamage = dmg,
                                        appliesSoot = true
                                    )
                                )
                            )
                        }
                        else -> { // kael_carga_dobrada
                            val target = selectHeroByLowestHp(rhen, ilsa, initiative) ?: HeroId.ILSA
                            val dmg = (if (phase2) config.kaelDoubleChargeDamagePhase2 else config.kaelDoubleChargeDamage) + furia
                            EnemyIntention(
                                intentionId = chosenId,
                                titlePt = "Carga Dobrada",
                                isSpecial = false,
                                targetRule = IntentionTargetRule.LOWEST_HP,
                                damageComponents = listOf(
                                    AnnouncedDamageComponent(
                                        targetHeroId = target,
                                        basePlusFuriaDamage = dmg
                                    )
                                ),
                                immediateChargeGain = 1
                            )
                        }
                    }

                    enemy.copy(
                        lastNormalIntentionId = chosenId,
                        currentIntention = intention,
                        isControlledThisTurn = false,
                        specialMitigationPoints = 0
                    ) to currentRng
                }
            }

            // profileOf never returns a skin (EnemySkinCatalogue checks it), so every kind lands on one of the four profiles above.
            else -> error("Inimigo sem perfil calibrado: ${enemy.kind}")
        }
    }

    /**
     * Resolves all living enemies' actions from left to right (§7.1 step 6, §8, §9).
     */
    fun resolveEnemyActions(
        state: CombatState,
        eventsOut: MutableList<CombatDomainEvent>,
        config: RulesetConfig = RulesetCatalogue.configFor(state)
    ): CombatState {
        var currentState = state
        val enemyIdsInOrder = currentState.enemies.map { it.instanceId }

        for (enemyId in enemyIdsInOrder) {
            if (currentState.phase != CombatPhase.PLANNING) break
            val idx = currentState.enemies.indexOfFirst { it.instanceId == enemyId }
            if (idx == -1) continue
            var enemy = currentState.enemies[idx]
            if (!enemy.isAlive) continue

            val intention = enemy.currentIntention
            if (enemy.isControlledThisTurn || intention.isCancelled) {
                if (enemy.kind.isBossOrElite && enemy.charge > 2) {
                    val cappedCharge = minOf(enemy.charge, 2)
                    enemy = enemy.copy(charge = cappedCharge)
                    val list = currentState.enemies.toMutableList()
                    list[idx] = enemy
                    currentState = currentState.copy(enemies = list)
                }
                continue
            }

            // 1. Immediate Guard gain
            val coveredIdx = DuoBreakRules.guardTargetOf(currentState, enemyId)
                ?.let { id -> currentState.enemies.indexOfFirst { it.instanceId == id && it.isAlive } } ?: -1
            if (intention.guardGain > 0 && coveredIdx != -1) {
                // Cobrir (5.0-J.5): the Guarda goes to the enemy fixed at the announcement; if that one fell, the branch below (itself).
                val covered = currentState.enemies[coveredIdx].let { it.copy(guard = it.guard + intention.guardGain) }
                currentState = currentState.copy(enemies = currentState.enemies.toMutableList().also { it[coveredIdx] = covered })
                eventsOut.add(
                    CombatDomainEvent.GuardGainedByEnemy(
                        enemyId = covered.instanceId,
                        enemyNamePt = covered.kind.displayName,
                        amount = intention.guardGain,
                        newGuard = covered.guard
                    )
                )
            } else if (intention.guardGain > 0) {
                enemy = enemy.copy(guard = enemy.guard + intention.guardGain)
                val list = currentState.enemies.toMutableList()
                list[idx] = enemy
                currentState = currentState.copy(enemies = list)
                eventsOut.add(
                    CombatDomainEvent.GuardGainedByEnemy(
                        enemyId = enemy.instanceId,
                        enemyNamePt = enemy.kind.displayName,
                        amount = intention.guardGain,
                        newGuard = enemy.guard
                    )
                )
            }

            // 2. Permanent Attack Buff (Uivo)
            if (intention.permanentAttackBuffGain > 0) {
                enemy = enemy.copy(permanentAttackBonus = enemy.permanentAttackBonus + intention.permanentAttackBuffGain)
                val list = currentState.enemies.toMutableList()
                list[idx] = enemy
                currentState = currentState.copy(enemies = list)
                eventsOut.add(
                    CombatDomainEvent.StatusAppliedToEnemy(
                        enemyId = enemy.instanceId,
                        enemyNamePt = enemy.kind.displayName,
                        statusNamePt = intention.titlePt, // "Uivo" (the Drone's "Sincronizar")
                        detailPt = "+${intention.permanentAttackBuffGain} permanente aos próximos golpes"
                    )
                )
            }

            // 3. Immediate Charge gain (Carga Dobrada)
            if (intention.immediateChargeGain > 0 && enemy.kind.isBossOrElite) {
                val oldCharge = enemy.charge
                val newCharge = minOf(3, oldCharge + intention.immediateChargeGain)
                enemy = enemy.copy(charge = newCharge)
                val list = currentState.enemies.toMutableList()
                list[idx] = enemy
                currentState = currentState.copy(enemies = list)
                eventsOut.add(
                    CombatDomainEvent.BossChargeChanged(
                        enemyId = enemy.instanceId,
                        enemyNamePt = enemy.kind.displayName,
                        oldCharge = oldCharge,
                        newCharge = newCharge,
                        specialMitigationPoints = enemy.specialMitigationPoints,
                        reasonPt = "${intention.titlePt} concedeu +${intention.immediateChargeGain} de Carga"
                    )
                )
            }

            // 4. Resolve Damage Components with Provoke & Fallen redirection
            val effectiveComponents = resolveRedirectedComponents(
                intention = intention,
                rhen = currentState.rhen,
                ilsa = currentState.ilsa
            )

            for (comp in effectiveComponents) {
                if (currentState.phase != CombatPhase.PLANNING) break
                val latestEnemy = currentState.enemies.firstOrNull { it.instanceId == enemyId }
                if (latestEnemy == null || !latestEnemy.isAlive) break

                currentState = applyEnemyDamageComponentToHero(
                    state = currentState,
                    enemy = latestEnemy,
                    intention = intention,
                    component = comp,
                    eventsOut = eventsOut,
                    config = config
                )
            }

            // 5. If Special executed, reset Charge to 0 and specialMitigationPoints to 0
            if (intention.isSpecial && currentState.phase == CombatPhase.PLANNING) {
                val latestIdx = currentState.enemies.indexOfFirst { it.instanceId == enemyId }
                if (latestIdx != -1 && currentState.enemies[latestIdx].isAlive) {
                    val latestEnemy = currentState.enemies[latestIdx]
                    val oldCharge = latestEnemy.charge
                    val updatedEnemy = latestEnemy.copy(
                        charge = 0,
                        specialMitigationPoints = 0
                    )
                    val list = currentState.enemies.toMutableList()
                    list[latestIdx] = updatedEnemy
                    currentState = currentState.copy(enemies = list)
                    eventsOut.add(
                        CombatDomainEvent.BossChargeChanged(
                            enemyId = updatedEnemy.instanceId,
                            enemyNamePt = updatedEnemy.kind.displayName,
                            oldCharge = oldCharge,
                            newCharge = 0,
                            specialMitigationPoints = 0,
                            reasonPt = "Carga zerada após executar Especial"
                        )
                    )
                }
            }
        }

        return currentState
    }

    /**
     * Redirects announced components according to GDD §8.2 & §9.1:
     * - Provoke redirects single-target components to Rhen (if Rhen is standing); does NOT concentrate area attacks.
     * - For "primary + other" (Juízo), if Provoke is active on standing Rhen, primary goes to Rhen and secondary goes to Ilsa (if standing), never hitting the same hero twice.
     * - If a target is Fallen, single-target redirects to the standing hero; area or secondary skips Fallen without hitting the same hero twice.
     */
    fun resolveRedirectedComponents(
        intention: EnemyIntention,
        rhen: HeroCombatState,
        ilsa: HeroCombatState
    ): List<AnnouncedDamageComponent> {
        if (intention.damageComponents.isEmpty()) return emptyList()
        val rhenProvoking = !rhen.isFallen && rhen.hasProvoke

        return when (intention.targetRule) {
            IntentionTargetRule.ALL_STANDING -> {
                intention.damageComponents.filter { comp ->
                    val hero = when (comp.targetHeroId) { HeroId.RHEN -> rhen; HeroId.ILSA -> ilsa }
                    !hero.isFallen
                }
            }

            IntentionTargetRule.HIGHEST_HP_AND_OTHER -> {
                val primaryComp = intention.damageComponents.first()
                val secondaryComp = intention.damageComponents.getOrNull(1)
                val primaryTarget = when {
                    rhenProvoking -> HeroId.RHEN
                    else -> {
                        val origHero = when (primaryComp.targetHeroId) { HeroId.RHEN -> rhen; HeroId.ILSA -> ilsa }
                        if (!origHero.isFallen) {
                            primaryComp.targetHeroId
                        } else {
                            val partnerId = primaryComp.targetHeroId.partner()
                            val partnerHero = when (partnerId) { HeroId.RHEN -> rhen; HeroId.ILSA -> ilsa }
                            if (!partnerHero.isFallen) partnerId else null
                        }
                    }
                } ?: return emptyList()

                val result = mutableListOf(primaryComp.copy(targetHeroId = primaryTarget))
                if (secondaryComp != null) {
                    val otherId = primaryTarget.partner()
                    val otherHero = when (otherId) { HeroId.RHEN -> rhen; HeroId.ILSA -> ilsa }
                    if (!otherHero.isFallen) {
                        result.add(secondaryComp.copy(targetHeroId = otherId))
                    }
                }
                result
            }

            else -> {
                // Single-target (HIGHEST_HP, LOWEST_HP)
                val comp = intention.damageComponents.first()
                val target = when {
                    rhenProvoking -> HeroId.RHEN
                    else -> {
                        val origHero = when (comp.targetHeroId) { HeroId.RHEN -> rhen; HeroId.ILSA -> ilsa }
                        if (!origHero.isFallen) {
                            comp.targetHeroId
                        } else {
                            val partnerId = comp.targetHeroId.partner()
                            val partnerHero = when (partnerId) { HeroId.RHEN -> rhen; HeroId.ILSA -> ilsa }
                            if (!partnerHero.isFallen) partnerId else null
                        }
                    }
                } ?: return emptyList()
                listOf(comp.copy(targetHeroId = target))
            }
        }
    }

    private fun applyEnemyDamageComponentToHero(
        state: CombatState,
        enemy: EnemyCombatState,
        intention: EnemyIntention,
        component: AnnouncedDamageComponent,
        eventsOut: MutableList<CombatDomainEvent>,
        config: RulesetConfig
    ): CombatState {
        var currentState = state
        val targetHeroId = component.targetHeroId
        var hero = currentState.hero(targetHeroId)
        if (hero.isFallen) return currentState

        val specialMitigationPct = EnemyRules.specialMitigationPct(intention, enemy.specialMitigationPoints, config)
        val totalDefenseReductionPct = hero.postureDamageReductionPct + specialMitigationPct

        var hit = DamageAndEffectsRules.computeHitNumbers(
            baseDamage = component.basePlusFuriaDamage,
            fixedBonusSum = 0,
            offensivePctSum = 0,
            attackerWeaken = 0,
            defenderReductionPctSum = totalDefenseReductionPct,
            defenderGuard = hero.guard,
            defenderHp = hero.hp,
            isFixedEffectWithoutAttackerModifiers = false,
            config = config
        )

        val mods = currentState.modifiers
        // Journey relic "Luz-fátua": once per journey (lastStand is false once spent), only for a hero who still had
        // PERK_LAST_STAND_MIN_HP_PCT of the Vida máx. before the blow (0.5.1); keeps PERK_LAST_STAND_HP Vida.
        val savedByLastStand = mods?.lastStand == true && !currentState.perkTriggers.lastStandUsed &&
            JourneyBalance.lastStandHolds(hero.hp, hero.maxHp, hit.hpLost)
        if (savedByLastStand) {
            val lost = maxOf(0, hero.hp - JourneyBalance.PERK_LAST_STAND_HP)
            hit = hit.copy(hpLost = lost, overkillDamage = hit.overkillDamage + (hit.hpLost - lost))
        }
        val newGuard = maxOf(0, hero.guard - hit.absorbedByGuard)
        val newHp = maxOf(0, hero.hp - hit.hpLost)
        hero = hero.copy(
            hp = newHp,
            guard = newGuard
        )
        currentState = currentState.updateHero(targetHeroId) { hero }
        if (hit.hpLost > 0) {
            currentState = currentState.copy(anyHeroLostHpThisTurn = true)
        }
        if (savedByLastStand) {
            currentState = currentState.copy(perkTriggers = currentState.perkTriggers.copy(lastStandUsed = true))
            if (mods?.announcePerks == true) eventsOut.add(
                CombatDomainEvent.PerkTriggered(
                    perkId = JourneyPerkId.LUZ_FATUA,
                    heroId = targetHeroId,
                    perkNamePt = JourneyBalance.perk(JourneyPerkId.LUZ_FATUA).namePt,
                    detailPt = "${targetHeroId.displayName} resiste com ${hero.hp} de Vida"
                )
            )
        }
        // Journey perk "Brasa Rancorosa" (0.5.0): Rhen losing Vida to an enemy arms his next Attack card (never stacks).
        if (targetHeroId == HeroId.RHEN && (mods?.grudgeNextAttackPct ?: 0) > 0 && hit.hpLost > 0 && !hero.isFallen && !currentState.perkTriggers.grudgeArmed) {
            currentState = currentState.copy(perkTriggers = currentState.perkTriggers.copy(grudgeArmed = true))
        }

        eventsOut.add(
            CombatDomainEvent.DamageDealtToHero(
                sourceEnemyId = enemy.instanceId,
                sourceNamePt = enemy.kind.displayName,
                targetHeroId = targetHeroId,
                rawDamage = hit.rawDamage,
                receivedDamage = hit.receivedDamage,
                absorbedByGuard = hit.absorbedByGuard,
                hpLost = hit.hpLost,
                overkillDamage = hit.overkillDamage,
                damageAccountingVersion = DamageAccounting.CURRENT_VERSION,
                remainingHp = hero.hp,
                remainingGuard = hero.guard
            )
        )

        if (hero.isFallen) {
            eventsOut.add(CombatDomainEvent.HeroFallen(targetHeroId))
            if (currentState.rhen.isFallen && currentState.ilsa.isFallen) {
                currentState = currentState.copy(phase = CombatPhase.DEFEAT)
                eventsOut.add(
                    CombatDomainEvent.CombatEnded(
                        victory = false,
                        turnNumber = currentState.turnNumber
                    )
                )
                return currentState
            }
        }

        // Apply post-hit debuff (Soot / Fuligem) if hero is still standing
        if (component.appliesSoot && !currentState.hero(targetHeroId).isFallen) {
            currentState = DamageAndEffectsRules.applySootToHero(
                state = currentState,
                targetHeroId = targetHeroId,
                eventsOut = eventsOut
            )
        }

        // Reactions (§8.1): direct hit with receivedDamage > 0 triggers Veil reflection and Posture counter-attack
        // even if Guard absorbed all damage, as long as the hero remains standing!
        val heroAfterHit = currentState.hero(targetHeroId)
        if (hit.receivedDamage > 0 && !heroAfterHit.isFallen) {
            if (heroAfterHit.veilReflection > 0 && currentState.phase == CombatPhase.PLANNING) {
                currentState = DamageAndEffectsRules.applyDamageToEnemy(
                    state = currentState,
                    sourceHeroId = targetHeroId,
                    sourceLabelPt = "Reflexão do Véu (${targetHeroId.displayName})",
                    targetEnemyId = enemy.instanceId,
                    baseDamage = heroAfterHit.veilReflection,
                    isAttackCard = false,
                    isBridgeCard = false,
                    removesGuardBeforeHit = false,
                    isFixedReactionOrResonance = true,
                    isReaction = true,
                    isResonance = false,
                    eventsOut = eventsOut,
                    config = config
                )
            }
            if (heroAfterHit.postureCounterAttack > 0 && currentState.phase == CombatPhase.PLANNING) {
                val enemyStillAlive = currentState.enemies.any { it.instanceId == enemy.instanceId && it.isAlive }
                if (enemyStillAlive) {
                    currentState = DamageAndEffectsRules.applyDamageToEnemy(
                        state = currentState,
                        sourceHeroId = targetHeroId,
                        sourceLabelPt = "Contra-ataque (${targetHeroId.displayName})",
                        targetEnemyId = enemy.instanceId,
                        baseDamage = heroAfterHit.postureCounterAttack,
                        isAttackCard = false,
                        isBridgeCard = false,
                        removesGuardBeforeHit = false,
                        isFixedReactionOrResonance = true,
                        isReaction = true,
                        isResonance = false,
                        eventsOut = eventsOut,
                        config = config
                    )
                }
            }
        }

        return currentState
    }
}
