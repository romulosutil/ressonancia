package br.com.ressonancia.core.rules

import br.com.ressonancia.core.bot.PublicPromotionAssessment
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.effects.EffectOp
import br.com.ressonancia.core.rules.effects.EnemyTargetSpec
import br.com.ressonancia.core.rules.effects.HeroTargetSpec
import br.com.ressonancia.core.rules.effects.LegacyCardCompiler
import br.com.ressonancia.core.rules.effects.isWholeEffectOnPartner
import br.com.ressonancia.core.rules.effects.usesInspirationLimit
object PlanAssistanceRules {

    fun findMergeOpportunitiesInHand(
        state: CombatState,
        heroId: HeroId,
        plan: HeroTurnPlan,
        config: RulesetConfig = RulesetCatalogue.configFor(state)
    ): List<HandMergeOpportunity> {
        val hero = state.hero(heroId)
        val canFreeMove = plan.freeMove == null && !hero.hasSootCurrentTurn && !hero.isFallen
        // M resolves before every paid action: its fusions are read on the hand at the start of the turn.
        // Otherwise a paid move acts in the first open slot, after the earlier own actions.
        val heroAtMove = if (canFreeMove) {
            hero
        } else {
            val slot = plan.normalizedPaidActions().indexOfFirst { it.verb == ActionVerb.PASS }
            if (slot == -1 || hero.isFallen) return emptyList()
            GameEngine.stateBeforePaidSlot(state, plan, slot, config).hero(heroId)
        }
        val hand = heroAtMove.hand
        val opportunities = mutableListOf<HandMergeOpportunity>()

        for ((originIdx, originStack) in hand.withIndex()) {
            if (originStack.inTransit || !originStack.canMergeAutomatically) continue
            val destinations = buildMoveDestinationsForHand(hand, originIdx, heroAtMove, config)
            val bestMerge = destinations.filter { it.triggersMerge }
                .maxByOrNull { it.resultingMergeRank?.stars ?: 0 }
            if (bestMerge != null && bestMerge.resultingMergeRank != null) {
                val anchorId = (bestMerge.moveTarget as? MoveTarget.AfterAnchor)?.anchorPhysicalCardId
                opportunities.add(
                    HandMergeOpportunity(
                        originPhysicalCardId = originStack.primaryPhysicalId,
                        anchorPhysicalCardId = anchorId,
                        moveTarget = bestMerge.moveTarget,
                        cardNamePt = RulesetCatalogue.cardDefinition(originStack.abilityId, config).namePt,
                        resultingRank = bestMerge.resultingMergeRank,
                        canUseFreeMove = canFreeMove,
                        grantsSpark = bestMerge.grantsSpark
                    )
                )
            }
        }
        return opportunities
    }

    fun computeNextStepGuidance(
        state: CombatState,
        heroId: HeroId,
        plan: HeroTurnPlan,
        selectedPhysicalCardId: String?,
        config: RulesetConfig = RulesetCatalogue.configFor(state)
    ): NextStepGuidance {
        val hero = state.hero(heroId)
        val paid = plan.normalizedPaidActions()
        val filledPaid = paid.count { it.verb != ActionVerb.PASS }
        val mergeOps = findMergeOpportunitiesInHand(state, heroId, plan, config)
        val hasFreeMerge = mergeOps.any { it.canUseFreeMove }

        if (hero.isFallen) {
            return NextStepGuidance(
                stepTitlePt = "${heroId.displayName} está Caído",
                stepSubtitlePt = "Toque em Confirmar Plano para a dupla prosseguir.",
                canConfirmImmediately = true,
                filledPaidSlotsCount = 0,
                hasMergeOpportunityWithFreeMove = false
            )
        }

        if (selectedPhysicalCardId != null) {
            val stack = hero.findStackByPhysicalId(selectedPhysicalCardId)
            val cardName = stack?.let { RulesetCatalogue.cardDefinition(it.abilityId, config).namePt } ?: "Carta"
            return NextStepGuidance(
                stepTitlePt = "$cardName selecionada",
                stepSubtitlePt = "Escolha a ação e o alvo no painel abaixo (ou toque fora para fechar).",
                canConfirmImmediately = true,
                filledPaidSlotsCount = filledPaid,
                hasMergeOpportunityWithFreeMove = hasFreeMerge
            )
        }

        val usedUlt = paid.any { it.verb == ActionVerb.ULTIMATE }
        if (hero.ultimateState == UltimateState.READY && !usedUlt && filledPaid < 3) {
            val ultName = RulesetCatalogue.ultimateDefinition(heroId, config).namePt
            return NextStepGuidance(
                stepTitlePt = "Supremo $ultName pronto (${hero.ultimateTurnsRemaining}T)",
                stepSubtitlePt = "Toque em Slot U para disparar no Slot ${filledPaid + 1} ou selecione uma carta.",
                canConfirmImmediately = true,
                filledPaidSlotsCount = filledPaid,
                hasMergeOpportunityWithFreeMove = hasFreeMerge
            )
        }

        if (hasFreeMerge) {
            val firstOp = mergeOps.first { it.canUseFreeMove }
            return NextStepGuidance(
                stepTitlePt = "Fusão Grátis disponível (M): ${firstOp.cardNamePt} → ${firstOp.resultingRank.displayName}",
                stepSubtitlePt = if (firstOp.grantsSpark) {
                    "Toque na carta com selo ✨ para fundir sem gastar ações; +1 Centelha se o ganho continuar elegível."
                } else {
                    "Pode fundir sem gastar ações. Sem Centelha: medidor completo, teto do turno ou bloqueio de Supremo."
                },
                canConfirmImmediately = true,
                filledPaidSlotsCount = filledPaid,
                hasMergeOpportunityWithFreeMove = true
            )
        }

        return if (filledPaid < 3) {
            NextStepGuidance(
                stepTitlePt = "Planejando ${heroId.displayName} · Slot ${filledPaid + 1} de 3 livre",
                stepSubtitlePt = "Toque numa carta para jogar/mover, ou confirme o plano (slots livres viram Passar).",
                canConfirmImmediately = true,
                filledPaidSlotsCount = filledPaid,
                hasMergeOpportunityWithFreeMove = false
            )
        } else {
            NextStepGuidance(
                stepTitlePt = "Plano de ${heroId.displayName} completo (3/3 ações)",
                stepSubtitlePt = "Toque em Confirmar Plano para avançar, ou em ✕ na faixa para desfazer um slot.",
                canConfirmImmediately = true,
                filledPaidSlotsCount = 3,
                hasMergeOpportunityWithFreeMove = false
            )
        }
    }

    fun evaluateCardOptions(
        state: CombatState,
        heroId: HeroId,
        plan: HeroTurnPlan,
        stack: HandStack,
        config: RulesetConfig = RulesetCatalogue.configFor(state),
        replacePaidMoveSlot: Boolean = true
    ): CardActionEvaluation {
        val hero = state.hero(heroId)
        val preview = GameEngine.preview(state, plan, config)
        val simHand = preview.simulatedHandAfterPlan
        val effectiveStack = simHand.find { it.containsPhysicalId(stack.primaryPhysicalId) } ?: stack
        val originId = effectiveStack.primaryPhysicalId

        val paid = plan.normalizedPaidActions()
        val nextOpenSlot = paid.indexOfFirst { it.verb == ActionVerb.PASS }.takeIf { it != -1 }
        // Same slot the plan setters use: default keeps legacy parity (replaces any non-PASS slot for this originId);
        // UI/server pass replacePaidMoveSlot = false so an earlier PAID_MOVE keeps its slot and the merged stack plays in the next slot.
        val replacedSlot = paid.indexOfFirst {
            it.originPhysicalCardId == originId &&
                if (replacePaidMoveSlot) it.verb != ActionVerb.PASS
                else (it.verb == ActionVerb.PLAY || it.verb == ActionVerb.BRIDGE)
        }.takeIf { it != -1 }
        val actionSlot = replacedSlot ?: nextOpenSlot
        // Numbers come from the own plan simulated right before that slot (same path as the plan preview).
        val stateAtSlot = GameEngine.stateBeforePaidSlot(state, plan, actionSlot ?: paid.size, config)
        val heroAtSlot = stateAtSlot.hero(heroId)
        val stackAtSlot = heroAtSlot.findStackByPhysicalId(originId) ?: effectiveStack
        val cardDef = RulesetCatalogue.cardDefinition(stackAtSlot.abilityId, config)
        val rankSpec = cardDef.spec(stackAtSlot.rank)

        val scheduledLabels = buildList {
            if (plan.freeMove?.originPhysicalCardId?.let { effectiveStack.containsPhysicalId(it) } == true) {
                add("M")
            }
            paid.forEachIndexed { index, act ->
                if (act.originPhysicalCardId?.let { effectiveStack.containsPhysicalId(it) } == true) {
                    add((index + 1).toString())
                }
            }
        }
        val alreadyPlayedOrBridged = paid.any { act ->
            (act.verb == ActionVerb.PLAY || act.verb == ActionVerb.BRIDGE) &&
                act.originPhysicalCardId != null &&
                effectiveStack.containsPhysicalId(act.originPhysicalIdOrEmpty())
        }

        val opsAtSlot = LegacyCardCompiler.compile(cardDef, stackAtSlot.rank, config)
        val primaryDamageOp = opsAtSlot.filterIsInstance<EffectOp.Damage>().firstOrNull()
        val multiHitOp = opsAtSlot.filterIsInstance<EffectOp.MultiHit>().firstOrNull()
        val splashOp = opsAtSlot.filterIsInstance<EffectOp.SplashOthers>().firstOrNull()
        val hasFreeze = opsAtSlot.any { it is EffectOp.Freeze }
        val hasStun = opsAtSlot.any { it is EffectOp.Stun }
        val hasShatter = opsAtSlot.any { it is EffectOp.Shatter }
        val scorchOp = opsAtSlot.filterIsInstance<EffectOp.Scorch>().firstOrNull()
        val removesGuardBeforeHit = primaryDamageOp?.removesGuardBeforeHit ?: multiHitOp?.removesGuardBeforeHit ?: false
        val hasSync = opsAtSlot.any { it is EffectOp.SyncBonusFixed }
        val chargeCutOp = opsAtSlot.filterIsInstance<EffectOp.ReduceBossCharge>().firstOrNull()
        val delayedOp = opsAtSlot.filterIsInstance<EffectOp.MarkDelayedStrike>().firstOrNull()

        val livingEnemies = stateAtSlot.enemies.filter { it.isAlive }
        val enemyPreviews = livingEnemies.map { enemy ->
            val isSecondaryInAll = primaryDamageOp?.target == EnemyTargetSpec.ALL_ENEMIES &&
                enemy.instanceId != livingEnemies.firstOrNull()?.instanceId
            val hit = GameEngine.previewCardHitAgainstEnemy(stateAtSlot, heroId, stackAtSlot, enemy, config, isSecondaryTarget = isSecondaryInAll)
            // OP-1 (B5.3): the second value assumes the partner hits this enemy first; the partner's plan is never read.
            val syncHit = if (hasSync) GameEngine.previewCardHitAgainstEnemy(stateAtSlot, heroId, stackAtSlot, enemy, config, isSecondaryTarget = isSecondaryInAll, assumeSync = true) else null
            // OP-3 (B5.4): the mark's damage at the end of the turn, through the same function as the detonation.
            val delayedHit = if (delayedOp != null) GameEngine.previewDelayedStrikeAgainstEnemy(stateAtSlot, heroId, stackAtSlot, enemy, config) else null
            val received = hit?.receivedDamage ?: 0
            val absorbed = hit?.absorbedByGuard ?: 0
            val hpLost = hit?.hpLost ?: 0
            val freezeBlocked = (hasFreeze || hasStun) && enemy.resistanceUntilEndOfTurn >= stateAtSlot.turnNumber
            val warning = when {
                freezeBlocked -> "Resistência ativa até T${enemy.resistanceUntilEndOfTurn}: ${if (hasStun) "Atordoar" else "Congelar"} será bloqueado"
                removesGuardBeforeHit && enemy.guard > 0 -> "Remove ${enemy.guard} de Guarda antes do golpe!"
                else -> null
            }
            LegalEnemyTargetPreview(
                enemyId = enemy.instanceId,
                enemyNamePt = enemy.kind.displayName,
                currentHp = enemy.hp,
                currentGuard = enemy.guard,
                predictedReceivedDamage = received,
                predictedGuardAbsorbed = absorbed,
                predictedHpLost = hpLost,
                predictedOverkillDamage = hit?.overkillDamage ?: 0,
                removesGuardBeforeHit = removesGuardBeforeHit,
                willDefeatEnemy = hpLost >= enemy.hp && enemy.hp > 0,
                freezeBlockedByResistance = freezeBlocked,
                warningPt = warning,
                modifierBreakdownPt = hit?.breakdownPt ?: delayedHit?.breakdownPt ?: emptyList(),
                syncDamage = syncHit?.receivedDamage,
                delayedDamage = delayedHit?.receivedDamage
            )
        }

        val promoteOp = opsAtSlot.filterIsInstance<EffectOp.Promote>().firstOrNull()
        val promoPreviews = if (promoteOp != null) {
            val partner = state.hero(heroId.partner())
            partner.hand.map { rStack ->
                val rDef = RulesetCatalogue.cardDefinition(rStack.abilityId, config)
                val invalidReason = when {
                    partner.isFallen -> "${heroId.partner().displayName} está Caído."
                    rStack.inTransit -> "Em trânsito pela Ponte (indisponível neste turno)."
                    rStack.rank == CardRank.GOLD -> "Já está no nível máximo (Ouro ★3)."
                    !EloPromotionRules.rankPromotable(promoteOp.onlyBronzeTargets, rStack.rank) -> "Elo Prata promove apenas cartas Bronze ★1."
                    else -> null
                }
                LegalPromotionTargetPreview(
                    physicalCardId = rStack.primaryPhysicalId,
                    cardNamePt = rDef.namePt,
                    currentRank = rStack.rank,
                    promotedRank = if (invalidReason == null) rStack.rank.promoteByOne() else null,
                    isEligible = invalidReason == null,
                    invalidReasonPt = invalidReason,
                    fusionRiskPt = if (invalidReason == null) eloTargetFusionRiskPt(state, promoteOp, rStack.primaryPhysicalId) else null
                )
            }
        } else {
            emptyList()
        }

        val hasInspirationLimit = opsAtSlot.usesInspirationLimit()
        val otherEloInPlan = hasInspirationLimit &&
            paid.withIndex().any { (idx, act) ->
                idx != replacedSlot &&
                    act.verb == ActionVerb.PLAY &&
                    act.originPhysicalCardId != null &&
                    !effectiveStack.containsPhysicalId(act.originPhysicalCardId) &&
                    hero.findStackByPhysicalId(act.originPhysicalCardId)?.let {
                        LegacyCardCompiler.compile(it.abilityId, it.rank, config).usesInspirationLimit()
                    } == true
            }

        val partnerFallen = state.hero(heroId.partner()).isFallen
        val partnerStandingReq = opsAtSlot.filterIsInstance<EffectOp.RequireHeroStanding>()
            .firstOrNull { it.target == HeroTargetSpec.PARTNER }
        val playInvalidReason = when {
            hero.isFallen -> "Herói está Caído."
            stackAtSlot.inTransit -> "Carta Em trânsito (recebida pela Ponte neste turno; libera no próximo turno)."
            alreadyPlayedOrBridged -> "Esta carta já está agendada na faixa do plano. Toque em ✕ no slot para alterar."
            actionSlot == null -> "Todos os 3 slots pagos (1, 2, 3) estão ocupados. Toque em ✕ na faixa para abrir espaço."
            // A card whose whole effect is on the partner (the Elo) names itself; any other Inspiration names the shared limit.
            otherEloInPlan -> if (opsAtSlot.isWholeEffectOnPartner()) {
                "Limite de 1 ${cardDef.namePt} por turno já atingido no plano."
            } else {
                "Limite de 1 Inspiração por turno já atingido no plano."
            }
            partnerStandingReq != null && partnerFallen -> "${heroId.partner().displayName} está Caído e não pode receber ${cardDef.namePt}."
            promoteOp != null && promoPreviews.none { it.isEligible } ->
                // Deliberate change of Etapa 1 (B2): the requirement follows what this Elo promotes (onlyBronzeTargets), not its rank.
                "${heroId.partner().displayName} não possui cartas elegíveis na mão para promoção (${if (promoteOp.onlyBronzeTargets) "exige Bronze" else "exige Bronze/Prata"})."
            livingEnemies.isEmpty() -> "Nenhum inimigo ativo."
            else -> null
        }

        // Sobrecarga: a card without damage keeps its rank text and says the Guarda it will actually give (same central gain as the
        // resolution). Empty outside a Sobrecarga turn.
        val overloadGuardNotePt = opsAtSlot.filterIsInstance<EffectOp.GainGuard>().firstOrNull { it.amount > 0 }?.let { op ->
            val granted = HeroGuardRules.guardGainFor(stateAtSlot, op.amount, config)
            if (granted != op.amount) " Sobrecarga: $granted de Guarda em vez de ${op.amount}." else ""
        }.orEmpty()

        // Damage numbers only for a card that deals damage; every other card shows its rank text.
        val firstDelayed = enemyPreviews.firstOrNull()?.takeIf { it.delayedDamage != null }
        val playConsequencePt = if (primaryDamageOp == null && delayedOp != null && firstDelayed != null) {
            // OP-3: no immediate damage; the mark says what it will deal at the end of the turn.
            buildString {
                append("${firstDelayed.delayedDamage} no fim do turno em ${firstDelayed.enemyNamePt}")
                if (delayedOp.appliesShatter) append(" · depois, Estilhaçar (+${config.shatterBonusPct}% no próximo Ataque)")
            }
        } else if (primaryDamageOp == null) {
            rankSpec.effectTextPt + overloadGuardNotePt
        } else {
            val firstTarget = enemyPreviews.firstOrNull()
            if (firstTarget == null) {
                rankSpec.effectTextPt
            } else if (primaryDamageOp.target == EnemyTargetSpec.ALL_ENEMIES) {
                val totalDmg = enemyPreviews.sumOf { it.predictedReceivedDamage }
                "Golpeia todos os inimigos (${firstTarget.predictedReceivedDamage} no alvo principal · total $totalDmg)."
            } else {
                buildString {
                    append("Causa ${firstTarget.predictedReceivedDamage} a ${firstTarget.enemyNamePt}")
                    if (firstTarget.predictedGuardAbsorbed > 0) {
                        append(" (${firstTarget.predictedGuardAbsorbed} na Guarda, ${firstTarget.predictedHpLost} na Vida)")
                    }
                    firstTarget.syncDamage?.let { if (it != firstTarget.predictedReceivedDamage) append(" · $it em sincronia") }
                    // The Guarda the hero will receive, through the same central gain as the resolution.
                    val selfGuard = opsAtSlot.filterIsInstance<EffectOp.GainGuard>()
                        .firstOrNull { it.target == HeroTargetSpec.SELF }?.amount ?: 0
                    if (selfGuard > 0) append(" · +${HeroGuardRules.guardGainFor(stateAtSlot, selfGuard, config)} Guarda")
                    val allyGuard = opsAtSlot.filterIsInstance<EffectOp.GainGuard>()
                        .firstOrNull { it.target == HeroTargetSpec.PARTNER || it.target == HeroTargetSpec.CHOSEN_HERO }?.amount ?: 0
                    if (allyGuard > 0) append(" · +${HeroGuardRules.guardGainFor(stateAtSlot, allyGuard, config)} Guarda para a dupla")
                    if (scorchOp != null && scorchOp.stacks > 0) append(" · +${scorchOp.stacks} Chamuscar")
                    if (hasFreeze) {
                        if (firstTarget.freezeBlockedByResistance) {
                            append(" · Congelar bloqueado por Resistência")
                        } else {
                            append(" · Congela e cancela intenção")
                        }
                    }
                    if (splashOp != null && splashOp.amount > 0) append(" · Onda nos demais: ${splashOp.amount} de dano base por inimigo")
                    if (hasStun) {
                        append(if (firstTarget.freezeBlockedByResistance) " · Atordoar bloqueado por Resistência" else " · Atordoa o alvo principal e cancela intenção")
                    }
                    if (hasShatter) append(" · Aplica Estilhaçar (+${config.shatterBonusPct}%)")
                    if (chargeCutOp != null) append(" · Reduz ${chargeCutOp.amount} de Carga de chefe ou elite")
                }
            }
        }

        val isBridge = stackAtSlot.cardType == CardType.BRIDGE
        val bridgeInvalidReason = when {
            !isBridge -> "Apenas a carta ${GameEngine.bridgeNameInPlay(state, config)} pode atravessar a Ponte."
            hero.isFallen -> "Herói está Caído."
            partnerFallen -> "${heroId.partner().displayName} está Caído: a Ponte não pode ser enviada."
            stackAtSlot.inTransit -> "Carta Em trânsito não pode ser reenviada no mesmo turno."
            alreadyPlayedOrBridged -> "Esta carta já está agendada na faixa do plano."
            actionSlot == null -> "Todos os 3 slots pagos (1, 2, 3) estão ocupados."
            else -> null
        }

        val freeMoveInvalidReason = when {
            hero.isFallen -> "Herói está Caído."
            effectiveStack.inTransit -> "Carta Em trânsito não pode ser movida neste turno."
            alreadyPlayedOrBridged -> "Carta já agendada para sair da mão neste turno."
            hero.hasSootCurrentTurn -> "Bloqueado por Fuligem neste turno. Use Mover Pago (1 ação)."
            plan.freeMove != null -> "Movimento grátis (M) já usado no plano (toque em M na faixa para desfazer)."
            hero.hand.size <= 1 -> "Não há outra posição na mão para mover."
            else -> null
        }

        val paidMoveInvalidReason = when {
            hero.isFallen -> "Herói está Caído."
            stackAtSlot.inTransit -> "Carta Em trânsito não pode ser movida neste turno."
            alreadyPlayedOrBridged -> "Carta já agendada para sair da mão neste turno."
            actionSlot == null -> "Todos os 3 slots pagos (1, 2, 3) estão ocupados."
            heroAtSlot.hand.size <= 1 -> "Não há outra posição na mão para mover."
            else -> null
        }

        // Breaking an own planned action is checked only when there is another planned action to break.
        val baseline = preview
        fun hasOtherPlanned(skipLabel: String): Boolean =
            baseline.actionPreviews.any { it.verb != ActionVerb.PASS && it.slotLabel != skipLabel }
        fun breaksWith(changed: HeroTurnPlan, skipLabel: String): String? =
            if (!hasOtherPlanned(skipLabel)) null
            else describeBrokenOwnAction(baseline, GameEngine.preview(state, changed, config), skipLabel)
        fun withSlot(action: PlannedAction): HeroTurnPlan? = actionSlot?.let { slot ->
            plan.copy(paidActions = paid.toMutableList().also { it[slot] = action })
        }
        val slotLabel = actionSlot?.let { (it + 1).toString() } ?: "-"

        // Free move resolves before every paid action: destinations on the start-of-turn hand.
        val freeMoveDestinations = if (freeMoveInvalidReason == null) {
            val originIdx = hero.findStackIndexByPhysicalId(originId)
            buildMoveDestinationsForHand(hero.hand, originIdx, hero, config).map { option ->
                option.copy(breaksOwnActionPt = breaksWith(
                    plan.copy(freeMove = PlannedAction(ActionVerb.FREE_MOVE, originId, ActionTarget.MoveDestination(option.moveTarget))), "M"))
            }
        } else emptyList()
        // Paid move resolves in its slot, after the earlier own actions (and replacing this card's slot).
        val paidMoveDestinations = if (paidMoveInvalidReason == null) {
            val originIdx = heroAtSlot.findStackIndexByPhysicalId(originId)
            buildMoveDestinationsForHand(heroAtSlot.hand, originIdx, heroAtSlot, config).map { option ->
                option.copy(breaksOwnActionPt = withSlot(PlannedAction(ActionVerb.PAID_MOVE, originId,
                    ActionTarget.MoveDestination(option.moveTarget)))?.let { breaksWith(it, slotLabel) })
            }
        } else emptyList()
        val moveDestinations = if (freeMoveInvalidReason == null) freeMoveDestinations else paidMoveDestinations
        val bestMergeOption = moveDestinations.filter { it.triggersMerge }
            .maxByOrNull { it.resultingMergeRank?.stars ?: 0 }

        // The target the card would be played with: promoted cards, an enemy, the inspired partner, otherwise the hero itself.
        val representativePlay = when {
            promoteOp != null -> ActionTarget.PromotionTargets(promoPreviews.filter { it.isEligible }.take(promoteOp.maxTargets).map { it.physicalCardId })
            // Any op that acts on the chosen enemy (a hit or a status such as the Estilhaçar of the Runa Bronze) asks for an enemy target.
            opsAtSlot.any {
                it is EffectOp.Damage || it is EffectOp.MultiHit || it is EffectOp.Shatter || it is EffectOp.Freeze || it is EffectOp.Stun ||
                    it is EffectOp.Scorch || it is EffectOp.ReduceBossCharge || it is EffectOp.MarkDelayedStrike
            } ->
                ActionTarget.EnemyTarget(livingEnemies.firstOrNull()?.instanceId ?: "")
            opsAtSlot.any { it is EffectOp.PartnerNextAttackFixed } -> ActionTarget.HeroTarget(heroId.partner())
            else -> ActionTarget.HeroTarget(heroId)
        }.let { PlannedAction(ActionVerb.PLAY, originId, it) }
        val playWarning = if (playInvalidReason == null) {
            listOfNotNull(
                withSlot(representativePlay)?.let { breaksWith(it, slotLabel) },
                actionSlot?.let { partnerBridgeRiskPt(state, stateAtSlot, heroId, plan, it, originId, config) }
            ).firstOrNull()
        } else null
        val bridgeWarning = if (isBridge && bridgeInvalidReason == null) {
            listOfNotNull(
                withSlot(PlannedAction(ActionVerb.BRIDGE, originId, ActionTarget.HeroTarget(heroId.partner())))?.let { breaksWith(it, slotLabel) },
                actionSlot?.let { partnerBridgeRiskPt(state, stateAtSlot, heroId, plan, it, originId, config) }
            ).firstOrNull()
        } else null
        val riskyPromotions = promoPreviews.filter { it.isEligible && it.fusionRiskPt != null }
        val warnings = buildList {
            playWarning?.let { add("Jogar: $it") }
            bridgeWarning?.let { add("Enviar: $it") }
            if (playInvalidReason == null && riskyPromotions.isNotEmpty()) {
                val positions = riskyPromotions.map { p -> state.rhen.findStackIndexByPhysicalId(p.physicalCardId) + 1 }
                add("Elo: a(s) carta(s) ${positions.joinToString(", ")} de Rhen pode(m) se fundir antes do Elo; a promoção falharia.")
            }
        }

        val bridgeAdvice = describeBridgeConsequence(state, heroId, plan, effectiveStack, preview.predictedSparksGainedOwnActions, config)
        val slotBadge = actionSlot?.let { "Slot ${it + 1}" } ?: "Sem slot livre"
        return CardActionEvaluation(
            physicalCardId = effectiveStack.primaryPhysicalId,
            cardNamePt = cardDef.namePt,
            rank = stackAtSlot.rank,
            inTransit = effectiveStack.inTransit,
            inspired = effectiveStack.inspired,
            scheduledSlotLabels = scheduledLabels,
            markedForFreeDiscard = plan.freeDiscardPhysicalCardId?.let { effectiveStack.containsPhysicalId(it) } == true,
            nextOpenPaidSlotIndex = actionSlot,
            canPlay = playInvalidReason == null,
            playCostLabelPt = "1 Ação ($slotBadge)",
            playInvalidReasonPt = playInvalidReason,
            playConsequencePt = playConsequencePt,
            canSendBridge = isBridge && bridgeInvalidReason == null,
            isBridgeCard = isBridge,
            bridgeCostLabelPt = "1 Ação ($slotBadge)",
            bridgeInvalidReasonPt = bridgeInvalidReason,
            bridgeConsequencePt = bridgeAdvice.detailPt,
            canFreeMove = freeMoveInvalidReason == null,
            freeMoveInvalidReasonPt = freeMoveInvalidReason,
            canPaidMove = paidMoveInvalidReason == null,
            paidMoveInvalidReasonPt = paidMoveInvalidReason,
            bestMergeMoveOption = bestMergeOption,
            moveDestinations = moveDestinations,
            canFreeDiscard = freeDiscardInvalidReason(hero, effectiveStack) == null,
            freeDiscardInvalidReasonPt = freeDiscardInvalidReason(hero, effectiveStack),
            enemyTargetPreviews = enemyPreviews,
            promotionTargetPreviews = promoPreviews,
            bridgeSummaryPt = bridgeAdvice.summaryPt,
            paidMoveDestinations = paidMoveDestinations,
            playWarningPt = playWarning,
            bridgeWarningPt = bridgeWarning,
            warningsPt = warnings,
            allyTargetHeroIds = if (opsAtSlot.any { it is EffectOp.RequireHeroStanding && it.target == HeroTargetSpec.CHOSEN_HERO }) {
                listOf(heroId, heroId.partner()).filter { !state.hero(it).isFallen }
            } else emptyList()
        )
    }

    private fun freeDiscardInvalidReason(hero: HeroCombatState, stack: HandStack): String? = when {
        hero.isFallen -> "Herói está Caído."
        stack.inTransit -> "Carta Em trânsito não pode ser escolhida no descarte livre de fim de turno."
        else -> null
    }

    /** First own planned action that an offered change makes fail or resolve with another rank. */
    private fun describeBrokenOwnAction(baseline: PlanPreview, changed: PlanPreview, skipLabel: String): String? {
        for (before in baseline.actionPreviews) {
            if (before.verb == ActionVerb.PASS || before.slotLabel == skipLabel) continue
            val after = changed.actionPreviews.firstOrNull { it.slotLabel == before.slotLabel } ?: continue
            val label = if (before.slotLabel == "M") "seu M" else "sua ação ${before.slotLabel}"
            if (before.isValidInPreview && !after.isValidInPreview) return "$label falharia."
            if (before.verb == ActionVerb.PLAY && before.isValidInPreview && after.isValidInPreview &&
                before.resolvedRank != null && after.resolvedRank != null && before.resolvedRank != after.resolvedRank
            ) return "$label sairia ${after.resolvedRank.displayName} (antes ${before.resolvedRank.displayName})."
        }
        return null
    }

    /**
     * Warnings from public information only (partner pings and public hand, Rhen's public hand).
     * Used by the plan preview for each planned paid action.
     */
    fun publicRiskWarnings(
        state: CombatState,
        stateBeforeSlot: CombatState,
        heroId: HeroId,
        plan: HeroTurnPlan,
        slotIndex: Int,
        action: PlannedAction,
        config: RulesetConfig = RulesetCatalogue.configFor(state)
    ): List<String> {
        val origin = action.originPhysicalCardId ?: return emptyList()
        if (action.verb != ActionVerb.PLAY && action.verb != ActionVerb.BRIDGE && action.verb != ActionVerb.PAID_MOVE) return emptyList()
        val out = mutableListOf<String>()
        partnerBridgeRiskPt(state, stateBeforeSlot, heroId, plan, slotIndex, origin, config)?.let(out::add)
        val stack = stateBeforeSlot.hero(heroId).findStackByPhysicalId(origin)
        val targets = (action.target as? ActionTarget.PromotionTargets)?.targetPhysicalCardIds.orEmpty()
        if (action.verb == ActionVerb.PLAY && stack != null) {
            val promoteOp = LegacyCardCompiler.compile(stack.abilityId, stack.rank, config).filterIsInstance<EffectOp.Promote>().firstOrNull()
            if (promoteOp != null) {
                targets.mapNotNull { eloTargetFusionRiskPt(state, promoteOp, it) }.distinct().forEach(out::add)
            }
        }
        return out
    }

    /**
     * Public bound only: Rhen may fuse this target (M or own actions) before Ilsa's Elo resolves.
     * Uses order, type, rank and states of Rhen's public hand; never names or Rhen's plan.
     * [promote] is the Promote op of the Elo actually played (compiled at its rank).
     */
    fun eloTargetFusionRiskPt(
        state: CombatState,
        promote: EffectOp.Promote,
        targetPhysicalId: String
    ): String? {
        val rhenView = state.publicPartnerStateFor(HeroId.ILSA)
        if (rhenView.isFallen) return null
        val target = rhenView.handView.firstOrNull { targetPhysicalId in it.memberPhysicalIds } ?: return null
        if (target.inspired || target.inTransit || target.rank == CardRank.GOLD) return null
        val maxStars = PublicPromotionAssessment.maximumFusionStars(target, rhenView.handView)
        val breaks = maxStars > EloPromotionRules.maxTargetRank(promote.onlyBronzeTargets).stars
        return if (breaks) "a carta ${target.positionIndex + 1} de Rhen pode se fundir antes do Elo; a promoção falharia." else null
    }

    /**
     * Partner signalled Ponte and has a public Ponte able to merge: if this own Ponte is at the left edge
     * when the partner's Ponte may arrive, the merged stack becomes Em trânsito and the planned action fails.
     */
    fun partnerBridgeRiskPt(
        state: CombatState,
        stateBeforeSlot: CombatState,
        heroId: HeroId,
        plan: HeroTurnPlan,
        slotIndex: Int,
        originPhysicalId: String,
        config: RulesetConfig = RulesetCatalogue.configFor(state)
    ): String? {
        val partner = state.publicPartnerStateFor(heroId)
        if (partner.isFallen || PingType.BRIDGE !in partner.pings) return null
        if (partner.handView.none { it.cardType == CardType.BRIDGE && it.rank != CardRank.GOLD && !it.inspired && !it.inTransit }) return null
        // With the Initiative, own slot 1 resolves before the partner's slot 1.
        if (slotIndex == 0 && state.initiative == heroId) return null
        val afterFreeMove = GameEngine.stateBeforePaidSlot(state, plan, 0, config).hero(heroId).hand
        val atEdge = listOf(afterFreeMove, stateBeforeSlot.hero(heroId).hand).any { hand ->
            hand.firstOrNull()?.let {
                it.containsPhysicalId(originPhysicalId) && it.cardType == CardType.BRIDGE && it.canMergeAutomatically
            } == true
        }
        return if (atEdge) "${partner.heroId.displayName} sinalizou Ponte: esta Ponte na borda pode fundir e ficar Em trânsito; a ação falharia." else null
    }

    private data class BridgeAdvice(val summaryPt: String, val detailPt: String)

    /** Only public partner fields; never simulate a secret partner plan. */
    private fun describeBridgeConsequence(
        state: CombatState, heroId: HeroId, plan: HeroTurnPlan, origin: HandStack,
        ownPredictedGains: Int, config: RulesetConfig
    ): BridgeAdvice {
        val hero = state.hero(heroId)
        val partner = state.publicPartnerStateFor(heroId)
        val edge = partner.handView.firstOrNull()
        // In-transit cards may participate in automatic merges, but cannot be acted on.
        val mergePossible = origin.cardType == CardType.BRIDGE && origin.canMergeAutomatically &&
            edge?.cardType == CardType.BRIDGE && edge.rank != CardRank.GOLD && !edge.inspired && !partner.isFallen
        val transfer = "Envia à esquerda de ${partner.heroId.displayName}; a pilha fica Em trânsito até o fim do turno. "
        if (!mergePossible) return BridgeAdvice("Só transfere · sem Centelha para quem envia", transfer +
            "Transferência sem fusão de Ponte na borda atual: não gera Centelha ao emissor. A borda pode mudar durante a resolução.")
        val ownBlocked = when {
            hero.ultimateState == UltimateState.READY -> "U pronto: não recebe Centelha"
            hero.usedUltimateThisTurn || plan.normalizedPaidActions().any { it.verb == ActionVerb.ULTIMATE } ->
                "usar U bloqueia ganhos no restante do turno"
            hero.sparks >= config.sparkMeterMax -> "medidor completo: U libera no próximo turno"
            hero.sparksGainedThisTurn + ownPredictedGains >= config.sparkTurnCapPerHero ->
                "teto de ${config.sparkTurnCapPerHero} Centelhas já atingido no turno/plano"
            else -> "+1 Centelha se ainda houver espaço no medidor e no teto do turno"
        }
        val partnerGain = when {
            partner.ultimateState == UltimateState.READY -> "U pronto: não recebe Centelha"
            partner.sparks >= config.sparkMeterMax -> "medidor completo: U libera no próximo turno"
            else -> "+1 Centelha se ainda houver espaço no medidor e no teto de ${config.sparkTurnCapPerHero}/turno"
        }
        return BridgeAdvice("Fusão possível · +1 por herói, sujeito ao teto e U",
            transfer + "Se a borda permanecer elegível, a Ponte funde. " +
            "${heroId.displayName}: $ownBlocked. ${partner.heroId.displayName}: $partnerGain.")
    }

    private fun PlannedAction.originPhysicalIdOrEmpty(): String = originPhysicalCardId ?: ""

    private fun buildMoveDestinationsForHand(
        hand: List<HandStack>,
        originIdx: Int,
        hero: HeroCombatState,
        config: RulesetConfig,
        priorActionGains: Int = 0,
        priorUltimatePlanned: Boolean = false
    ): List<MoveDestinationOption> {
        if (hand.size <= 1 || originIdx !in hand.indices) return emptyList()
        val originStack = hand[originIdx]
        val options = mutableListOf<MoveDestinationOption>()

        val candidates = mutableListOf<Pair<String, MoveTarget>>()
        if (originIdx != 0) {
            candidates.add("Posição 1 (Início)" to MoveTarget.ToStart)
        }
        for ((idx, anchorStack) in hand.withIndex()) {
            if (idx == originIdx) continue
            // Moving immediately after the card right before originIdx doesn't change order
            if (idx == originIdx - 1) continue
            val anchorName = RulesetCatalogue.cardDefinition(anchorStack.abilityId, config).namePt
            candidates.add(
                "Após #${idx + 1} $anchorName" to MoveTarget.AfterAnchor(anchorStack.primaryPhysicalId)
            )
        }

        val canGainSpark = !hero.usedUltimateThisTurn && !priorUltimatePlanned &&
            hero.ultimateState != UltimateState.READY &&
            hero.sparks + priorActionGains < config.sparkMeterMax &&
            hero.sparksGainedThisTurn + priorActionGains < config.sparkTurnCapPerHero

        for ((label, moveTarget) in candidates) {
            val mut = hand.toMutableList()
            mut.removeAt(originIdx)
            when (moveTarget) {
                is MoveTarget.ToStart -> mut.add(0, originStack)
                is MoveTarget.AfterAnchor -> {
                    val aIdx = mut.indexOfFirst { it.containsPhysicalId(moveTarget.anchorPhysicalCardId) }
                    if (aIdx != -1) mut.add(aIdx + 1, originStack) else mut.add(originStack)
                }
            }
            val simEvents = mutableListOf<CombatDomainEvent>()
            val (_, mergesCount) = HandAndMergeRules.stabilizeMerges(
                heroId = hero.heroId,
                hand = mut,
                fromDrawOrUninspire = false,
                eventsOut = simEvents
            )
            val firstMerge = simEvents.filterIsInstance<CombatDomainEvent.HandMerged>().firstOrNull()
            options.add(
                MoveDestinationOption(
                    labelPt = label,
                    moveTarget = moveTarget,
                    triggersMerge = mergesCount > 0,
                    resultingMergeRank = firstMerge?.resultingRank,
                    mergedCardNamePt = firstMerge?.let { RulesetCatalogue.cardDefinition(it.abilityId, config).namePt },
                    grantsSpark = mergesCount > 0 && canGainSpark
                )
            )
        }
        return options
    }
}
