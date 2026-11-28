package br.com.ressonancia.core.playtest

import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.CardActionEvaluation
import br.com.ressonancia.core.rules.CardPlayTargets
import br.com.ressonancia.core.rules.EloPromotionRules
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.MoveDestinationOption
import br.com.ressonancia.core.rules.PlanAssistanceRules
import br.com.ressonancia.core.rules.PlayTargetKind

/** Copy of the ViewModel plan setters (setPlannedActionInSlot & co.) returning the new draft plan. */
object DuoPlanSetters {
    data class SetResult(val validation: ValidationResult, val plan: HeroTurnPlan?)

    private fun invalid(msg: String) = SetResult(ValidationResult(false, null, msg), null)

    private fun guard(combat: CombatState, hero: HeroId): SetResult? {
        if (combat.phase != CombatPhase.PLANNING || combat.awaitingPassDeviceScreen) return invalid("Aguarde sua vez de planejar.")
        if (combat.planFor(hero).isConfirmed) return invalid("Este plano já foi confirmado.")
        return null
    }

    fun setInFirstAvailable(combat: CombatState, hero: HeroId, action: PlannedAction): SetResult {
        val paid = combat.planFor(hero).normalizedPaidActions()
        val existingIdx = when {
            action.originPhysicalCardId != null -> paid.indexOfFirst { it.originPhysicalCardId == action.originPhysicalCardId && it.verb != ActionVerb.PASS }
            action.verb == ActionVerb.ULTIMATE -> paid.indexOfFirst { it.verb == ActionVerb.ULTIMATE }
            else -> -1
        }
        val target = if (existingIdx != -1) existingIdx else paid.indexOfFirst { it.verb == ActionVerb.PASS }
        if (target == -1) return invalid("Você já escolheu suas ações")
        return setInSlot(combat, hero, target, action)
    }

    fun setInSlot(combat: CombatState, hero: HeroId, slotIndex: Int, action: PlannedAction): SetResult {
        guard(combat, hero)?.let { return it }
        if (slotIndex !in 0..2 || action.verb == ActionVerb.PASS || action.verb == ActionVerb.FREE_MOVE) return invalid("Escolha uma ação de 1 a 3.")
        val plan = combat.planFor(hero)
        val paid = plan.normalizedPaidActions().toMutableList()
        val occupied = paid[slotIndex]
        val sameOrigin = action.originPhysicalCardId != null && occupied.originPhysicalCardId == action.originPhysicalCardId
        val sameUltimate = action.verb == ActionVerb.ULTIMATE && occupied.verb == ActionVerb.ULTIMATE
        if (occupied.verb != ActionVerb.PASS && !sameOrigin && !sameUltimate) return invalid("Já há uma carta aqui.")
        if (paid.withIndex().any { (i, p) ->
                i != slotIndex && p.verb != ActionVerb.PASS &&
                    ((action.originPhysicalCardId != null && p.originPhysicalCardId == action.originPhysicalCardId) ||
                        (action.verb == ActionVerb.ULTIMATE && p.verb == ActionVerb.ULTIMATE))
            }) return invalid("Você já escolheu esta carta ou Supremo para outra ação.")
        val v = GameEngine.validatePlannedAction(combat, hero, plan, slotIndex, action)
        if (!v.isValid) return SetResult(v, null)
        paid[slotIndex] = action
        val t = action.target
        val promo = if (t is ActionTarget.PromotionTargets) {
            PromotionRequest(slotIndex + 1, t.targetPhysicalCardIds)
        } else if (plan.promotionRequest?.actionSlotNumber == slotIndex + 1) null else plan.promotionRequest
        return SetResult(ValidationResult(true), plan.copy(paidActions = paid, promotionRequest = promo))
    }

    fun setFreeMove(combat: CombatState, hero: HeroId, moveTarget: MoveTarget, originId: String): SetResult {
        val plan = combat.planFor(hero)
        val candidate = PlannedAction(ActionVerb.FREE_MOVE, originId, ActionTarget.MoveDestination(moveTarget))
        val v = GameEngine.validatePlannedAction(combat, hero, plan, null, candidate)
        if (!v.isValid) return SetResult(v, null)
        guard(combat, hero)?.let { return it }
        return SetResult(ValidationResult(true), plan.copy(freeMove = candidate))
    }

    fun toggleFreeDiscard(combat: CombatState, hero: HeroId, cardId: String): SetResult {
        guard(combat, hero)?.let { return it }
        val plan = combat.planFor(hero)
        val next = if (plan.freeDiscardPhysicalCardId == cardId) null else cardId
        return SetResult(ValidationResult(true), plan.copy(freeDiscardPhysicalCardId = next))
    }
}

enum class OfferKind { PLAY, BRIDGE, ULTIMATE, FREE_MOVE, PAID_MOVE, FREE_DISCARD }

/** One command that the UI offers as legal (evaluateCardOptions / slot U / destinations). */
data class Offer(
    val kind: OfferKind,
    val action: PlannedAction?,
    val stack: HandStack?,
    val evaluation: CardActionEvaluation?,
    val evalPredictedDamage: Int? = null,
    val moveOption: MoveDestinationOption? = null,
    val discardId: String? = null
) {
    val ability: CardAbilityId? get() = stack?.abilityId
}

object DuoOfferEnumerator {
    private val damageAbilities = setOf(
        CardAbilityId.IMPACTO_ALVORECER, CardAbilityId.CORTE_SOLAR, CardAbilityId.INVESTIDA_RUBRA,
        CardAbilityId.PRISAO_CRISTAL, CardAbilityId.PONTE_FLAMEJANTE
    )

    fun offers(combat: CombatState, hero: HeroId): List<Offer> {
        val plan = combat.planFor(hero)
        val heroState = combat.hero(hero)
        if (heroState.isFallen) return emptyList()
        val planningHand = GameEngine.preview(combat, plan).simulatedHandAfterPlan
        val out = mutableListOf<Offer>()
        val living = combat.enemies.filter { it.isAlive }
        val config = RulesetCatalogue.configFor(combat)
        for (stack in planningHand) {
            val eval = PlanAssistanceRules.evaluateCardOptions(combat, hero, plan, stack)
            val id = stack.primaryPhysicalId
            // Rank-dependent choices follow the rank at the action slot (same as the card dialog).
            val spec = RulesetCatalogue.cardDefinition(stack.abilityId, config).spec(eval.rank)
            if (eval.canPlay) {
                if (!config.baseKitJ4) {
                    when {
                        stack.abilityId in damageAbilities && spec.baseDamage > 0 && !spec.hitsAllEnemies && eval.enemyTargetPreviews.size > 1 ->
                            for (p in eval.enemyTargetPreviews) out += Offer(
                                OfferKind.PLAY, PlannedAction(ActionVerb.PLAY, id, ActionTarget.EnemyTarget(p.enemyId)),
                                stack, eval, evalPredictedDamage = p.predictedReceivedDamage
                            )
                        stack.abilityId == CardAbilityId.POSTURA_LEAO ->
                            out += Offer(OfferKind.PLAY, PlannedAction(ActionVerb.PLAY, id, ActionTarget.HeroTarget(hero)), stack, eval)
                        stack.abilityId == CardAbilityId.VEU_ESPELHADO ->
                            for (h in HeroId.entries) if (!combat.hero(h).isFallen) out += Offer(
                                OfferKind.PLAY, PlannedAction(ActionVerb.PLAY, id, ActionTarget.HeroTarget(h)), stack, eval
                            )
                        stack.abilityId == CardAbilityId.ELO_INSPIRACAO -> {
                            // Por dados (como o diálogo da carta): sem alvos de promoção no spec, o Elo só fortalece o parceiro.
                            if (spec.promotionMaxTargets == 0) {
                                out += Offer(OfferKind.PLAY, PlannedAction(ActionVerb.PLAY, id, ActionTarget.HeroTarget(hero.partner())), stack, eval)
                            } else {
                                // UI default selection (CombatDecisionDialogs: eligible public cards, first N) plus single-target variants.
                                val partnerView = combat.publicPartnerStateFor(hero).handView
                                val eligible = partnerView.filter {
                                    !it.inTransit && (EloPromotionRules.rankPromotable(spec.promotionOnlyBronzeTargets, it.rank))
                                }.map { it.primaryPhysicalId }
                                val selections = (listOf(eligible.take(spec.promotionMaxTargets)) + eligible.map { listOf(it) }).distinct()
                                for (sel in selections) out += Offer(
                                    OfferKind.PLAY, PlannedAction(ActionVerb.PLAY, id, ActionTarget.PromotionTargets(sel)), stack, eval
                                )
                            }
                        }
                        else -> {
                            val first = living.firstOrNull()?.instanceId ?: ""
                            out += Offer(
                                OfferKind.PLAY, PlannedAction(ActionVerb.PLAY, id, ActionTarget.EnemyTarget(first)), stack, eval,
                                evalPredictedDamage = eval.enemyTargetPreviews.firstOrNull { it.enemyId == first }?.predictedReceivedDamage
                            )
                        }
                    }
                } else {
                    val first = living.firstOrNull()?.instanceId ?: ""
                    when (CardPlayTargets.kindOf(stack.abilityId, eval.rank, config)) {
                        PlayTargetKind.CHOSEN_ENEMY -> {
                            if (eval.enemyTargetPreviews.size > 1) {
                                for (p in eval.enemyTargetPreviews) out += Offer(
                                    OfferKind.PLAY, PlannedAction(ActionVerb.PLAY, id, ActionTarget.EnemyTarget(p.enemyId)),
                                    stack, eval, evalPredictedDamage = p.predictedReceivedDamage
                                )
                            } else {
                                out += Offer(
                                    OfferKind.PLAY, PlannedAction(ActionVerb.PLAY, id, ActionTarget.EnemyTarget(first)), stack, eval,
                                    evalPredictedDamage = eval.enemyTargetPreviews.firstOrNull { it.enemyId == first }?.predictedReceivedDamage
                                )
                            }
                        }
                        PlayTargetKind.ALL_ENEMIES -> out += Offer(
                            OfferKind.PLAY, PlannedAction(ActionVerb.PLAY, id, ActionTarget.EnemyTarget(first)), stack, eval,
                            evalPredictedDamage = eval.enemyTargetPreviews.firstOrNull { it.enemyId == first }?.predictedReceivedDamage
                        )
                        PlayTargetKind.CHOSEN_HERO -> for (h in HeroId.entries) if (!combat.hero(h).isFallen) out += Offer(
                            OfferKind.PLAY, PlannedAction(ActionVerb.PLAY, id, ActionTarget.HeroTarget(h)), stack, eval
                        )
                        PlayTargetKind.PARTNER -> out += Offer(
                            OfferKind.PLAY, PlannedAction(ActionVerb.PLAY, id, ActionTarget.HeroTarget(hero.partner())), stack, eval
                        )
                        PlayTargetKind.PROMOTION -> {
                            val partnerView = combat.publicPartnerStateFor(hero).handView
                            val eligible = partnerView.filter {
                                !it.inTransit && EloPromotionRules.rankPromotable(spec.promotionOnlyBronzeTargets, it.rank)
                            }.map { it.primaryPhysicalId }
                            val selections = (listOf(eligible.take(spec.promotionMaxTargets)) + eligible.map { listOf(it) })
                                .distinct().filter { it.isNotEmpty() }
                            for (sel in selections) out += Offer(
                                OfferKind.PLAY, PlannedAction(ActionVerb.PLAY, id, ActionTarget.PromotionTargets(sel)), stack, eval
                            )
                        }
                        PlayTargetKind.SELF -> out += Offer(
                            OfferKind.PLAY, PlannedAction(ActionVerb.PLAY, id, ActionTarget.HeroTarget(hero)), stack, eval
                        )
                    }
                }
            }
            if (eval.canSendBridge) out += Offer(
                OfferKind.BRIDGE, PlannedAction(ActionVerb.BRIDGE, id, ActionTarget.HeroTarget(hero.partner())), stack, eval
            )
            if (eval.canFreeMove) for (d in eval.moveDestinations) out += Offer(
                OfferKind.FREE_MOVE, PlannedAction(ActionVerb.FREE_MOVE, id, ActionTarget.MoveDestination(d.moveTarget)), stack, eval, moveOption = d
            )
            if (eval.canPaidMove) for (d in eval.paidMoveDestinations) out += Offer(
                OfferKind.PAID_MOVE, PlannedAction(ActionVerb.PAID_MOVE, id, ActionTarget.MoveDestination(d.moveTarget)), stack, eval, moveOption = d
            )
            if (eval.canFreeDiscard) out += Offer(OfferKind.FREE_DISCARD, null, stack, eval, discardId = id)
        }
        val paid = plan.normalizedPaidActions()
        if (heroState.ultimateState == UltimateState.READY && paid.none { it.verb == ActionVerb.ULTIMATE } &&
            paid.any { it.verb == ActionVerb.PASS }
        ) {
            for (e in living) out += Offer(OfferKind.ULTIMATE, PlannedAction(ActionVerb.ULTIMATE, null, ActionTarget.EnemyTarget(e.instanceId)), null, null)
        }
        return out
    }

    /** Applies an offer through the emulated ViewModel setter. */
    fun apply(combat: CombatState, hero: HeroId, offer: Offer): DuoPlanSetters.SetResult = when (offer.kind) {
        OfferKind.FREE_MOVE -> {
            val t = (offer.action!!.target as ActionTarget.MoveDestination).moveTarget
            DuoPlanSetters.setFreeMove(combat, hero, t, offer.action.originPhysicalCardId!!)
        }
        OfferKind.FREE_DISCARD -> DuoPlanSetters.toggleFreeDiscard(combat, hero, offer.discardId!!)
        else -> DuoPlanSetters.setInFirstAvailable(combat, hero, offer.action!!)
    }
}
