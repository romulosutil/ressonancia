package br.com.ressonancia.prototype.ui

import br.com.ressonancia.core.model.*

/** Commands shared by the real combat UI; each mode owns its persistence/execution. */
interface CombatActions {
    fun setPlannedActionInFirstAvailablePaidSlot(action: PlannedAction): ValidationResult
    fun setPlannedActionInSlot(slotIndex: Int, action: PlannedAction): ValidationResult
    fun setFreeMoveAction(moveTarget: MoveTarget, originPhysicalCardId: String): ValidationResult
    fun clearFreeMoveAction()
    fun clearPaidSlot(slotIndex: Int)
    fun removeCardFromPlan(physicalCardId: String)
    fun toggleFreeDiscardCard(physicalCardId: String)
    fun togglePing(ping: PingType)
    fun confirmActiveHeroPlan()
    fun chooseMandatoryExcessDiscard(physicalCardId: String)
    fun confirmVictoryAndContinueAdventure()
    fun retryCurrentFightWithFullHp()
    fun restartEntireAdventure()
    fun navigateTo(screen: AppScreen)
    fun clearToast()
    fun updateTurnPlaybackStepIndex(stepIndex: Int)
    fun skipTurnPlaybackToEnd()
    fun dismissTurnResolutionModal()
    fun setPlaybackSpeedMultiplier(multiplier: Int)
    fun setSoundEffectsEnabled(enabled: Boolean)
    fun setAccessibleHandListMode(enabled: Boolean)
    fun acknowledgeFirstMatchTip(key: String)
    fun dismissFirstMatchTips()
    fun unlockDuoCombatPassScreen()
    fun passTurnWhenHumanFallenInSolo()
}

internal class LocalCombatActions(private val vm: RessonanciaViewModel) : CombatActions {
    override fun setPlannedActionInFirstAvailablePaidSlot(action: PlannedAction) = vm.setPlannedActionInFirstAvailablePaidSlot(action)
    override fun setPlannedActionInSlot(slotIndex: Int, action: PlannedAction) = vm.setPlannedActionInSlot(slotIndex, action)
    override fun setFreeMoveAction(moveTarget: MoveTarget, originPhysicalCardId: String) = vm.setFreeMoveAction(moveTarget, originPhysicalCardId)
    override fun clearFreeMoveAction() = vm.clearFreeMoveAction()
    override fun clearPaidSlot(slotIndex: Int) = vm.clearPaidSlot(slotIndex)
    override fun removeCardFromPlan(physicalCardId: String) = vm.removeCardFromPlan(physicalCardId)
    override fun toggleFreeDiscardCard(physicalCardId: String) = vm.toggleFreeDiscardCard(physicalCardId)
    override fun togglePing(ping: PingType) = vm.togglePing(ping)
    override fun confirmActiveHeroPlan() = vm.confirmActiveHeroPlan()
    override fun chooseMandatoryExcessDiscard(physicalCardId: String) = vm.chooseMandatoryExcessDiscard(physicalCardId)
    override fun confirmVictoryAndContinueAdventure() = vm.confirmVictoryAndContinueAdventure()
    override fun retryCurrentFightWithFullHp() = vm.retryCurrentFightWithFullHp()
    override fun restartEntireAdventure() = vm.restartEntireAdventure()
    override fun navigateTo(screen: AppScreen) = vm.navigateTo(screen)
    override fun clearToast() = vm.clearToast()
    override fun updateTurnPlaybackStepIndex(stepIndex: Int) = vm.updateTurnPlaybackStepIndex(stepIndex)
    override fun skipTurnPlaybackToEnd() = vm.skipTurnPlaybackToEnd()
    override fun dismissTurnResolutionModal() = vm.dismissTurnResolutionModal()
    override fun setPlaybackSpeedMultiplier(multiplier: Int) = vm.setPlaybackSpeedMultiplier(multiplier)
    override fun setSoundEffectsEnabled(enabled: Boolean) = vm.setSoundEffectsEnabled(enabled)
    override fun setAccessibleHandListMode(enabled: Boolean) = vm.setAccessibleHandListMode(enabled)
    override fun acknowledgeFirstMatchTip(key: String) = vm.acknowledgeFirstMatchTip(key)
    override fun dismissFirstMatchTips() = vm.dismissFirstMatchTips()
    override fun unlockDuoCombatPassScreen() = vm.unlockDuoCombatPassScreen()
    override fun passTurnWhenHumanFallenInSolo() = vm.passTurnWhenHumanFallenInSolo()
}

data class RemoteCombatContext(
    val data: br.com.ressonancia.core.remote.RemoteCombatView,
    val code: String,
    val canEdit: Boolean,
    val status: String,
    val playbackPartnerHand: List<PartnerCardPublicView>? = null,
    val waitingLabel: String? = null,
    val onConnection: () -> Unit
)
