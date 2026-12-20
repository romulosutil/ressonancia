package br.com.ressonancia.prototype.remote

import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.remote.RemoteCommandKind
import br.com.ressonancia.prototype.ui.*

class RemoteCombatActions(private val remote: RemoteViewModel, private val preferences: RessonanciaViewModel,
    private val onHome: () -> Unit) : CombatActions {
    private fun edit(transform: (HeroTurnPlan) -> HeroTurnPlan): ValidationResult {
        val state = remote.state.value
        val c = state.room?.combat ?: return ValidationResult(false, messagePt = "Sem combate remoto.")
        if (state.busy || !state.connected || c.ownPlan.isConfirmed || state.session?.pendingCommand != null)
            return ValidationResult(false, messagePt = RemoteConnectionFeedback.status(state))
        remote.submitDraft(transform(c.ownPlan))
        return ValidationResult(true)
    }
    override fun setPlannedActionInFirstAvailablePaidSlot(action: PlannedAction): ValidationResult {
        val slot = remote.state.value.room?.combat?.ownPlan?.normalizedPaidActions()?.indexOfFirst { it.verb == ActionVerb.PASS } ?: -1
        return if (slot < 0) ValidationResult(false, messagePt = "As três ações estão ocupadas.") else setPlannedActionInSlot(slot, action)
    }
    override fun setPlannedActionInSlot(slotIndex: Int, action: PlannedAction) = edit { plan ->
        require(slotIndex in 0..2)
        val promotion = (action.target as? ActionTarget.PromotionTargets)?.let { PromotionRequest(slotIndex + 1, it.targetPhysicalCardIds) }
        plan.copy(paidActions = plan.normalizedPaidActions().mapIndexed { i, a -> if (i == slotIndex) action else a },
            promotionRequest = promotion ?: plan.promotionRequest?.takeUnless { it.actionSlotNumber == slotIndex + 1 })
    }
    override fun setFreeMoveAction(moveTarget: MoveTarget, originPhysicalCardId: String) = edit {
        it.copy(freeMove = PlannedAction(ActionVerb.FREE_MOVE, originPhysicalCardId, ActionTarget.MoveDestination(moveTarget)))
    }
    override fun clearFreeMoveAction() { edit { it.copy(freeMove = null) } }
    override fun clearPaidSlot(slotIndex: Int) { edit { plan -> plan.copy(paidActions = plan.normalizedPaidActions().mapIndexed { i, a -> if (i == slotIndex) PlannedAction.pass() else a },
        promotionRequest = plan.promotionRequest?.takeUnless { it.actionSlotNumber == slotIndex + 1 }) } }
    override fun removeCardFromPlan(physicalCardId: String) { edit { p -> p.copy(freeMove = p.freeMove?.takeUnless { it.originPhysicalCardId == physicalCardId },
        paidActions = p.normalizedPaidActions().map { if (it.originPhysicalCardId == physicalCardId) PlannedAction.pass() else it },
        promotionRequest = null) } }
    override fun toggleFreeDiscardCard(physicalCardId: String) { edit { it.copy(freeDiscardPhysicalCardId = physicalCardId.takeUnless { id -> id == it.freeDiscardPhysicalCardId }) } }
    // Same as offline: at most two signals, the oldest gives way.
    // "Quebrar" belongs to the local 5.0-J.5 and the server refuses it: it never enters a remote draft.
    override fun togglePing(ping: PingType) { if (ping != PingType.BREAK) edit { it.copy(pings = if (ping in it.pings) it.pings - ping else (it.pings + ping).takeLast(2)) } }
    override fun confirmActiveHeroPlan() = remote.requestConfirm()
    override fun chooseMandatoryExcessDiscard(physicalCardId: String) = remote.send(RemoteCommandKind.DISCARD, card = physicalCardId)
    override fun confirmVictoryAndContinueAdventure() = remote.send(RemoteCommandKind.ADVANCE)
    override fun retryCurrentFightWithFullHp() = remote.send(RemoteCommandKind.RETRY)
    override fun restartEntireAdventure() = onHome()
    override fun navigateTo(screen: AppScreen) = onHome()
    override fun clearToast() = remote.clearMessage()
    override fun updateTurnPlaybackStepIndex(stepIndex: Int) = remote.updatePlaybackStep(stepIndex)
    override fun skipTurnPlaybackToEnd() = remote.updatePlaybackStep(remote.state.value.room?.playback?.steps?.size ?: 0)
    override fun dismissTurnResolutionModal() = remote.finishPlayback()
    override fun setPlaybackSpeedMultiplier(multiplier: Int) = preferences.setPlaybackSpeedMultiplier(multiplier)
    override fun setSoundEffectsEnabled(enabled: Boolean) = preferences.setSoundEffectsEnabled(enabled)
    override fun setAccessibleHandListMode(enabled: Boolean) = preferences.setAccessibleHandListMode(enabled)
    override fun acknowledgeFirstMatchTip(key: String) = remote.acknowledgeTip(key)
    override fun dismissFirstMatchTips() = remote.dismissTips()
    override fun unlockDuoCombatPassScreen() = Unit
    override fun passTurnWhenHumanFallenInSolo() = Unit
}
