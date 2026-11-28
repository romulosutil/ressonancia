package br.com.ressonancia.prototype.remote

import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.remote.*
import br.com.ressonancia.core.rules.TurnPlaybackBuilder
import br.com.ressonancia.prototype.ui.RessonanciaUiState

/** Read-only adapter for the shared arena; synthetic RNG is never passed to any rule or preview. */
object RemoteCombatPresentation {
    private fun partnerHero(public: PartnerPublicState) = HeroCombatState(public.heroId, public.maxHp, public.hp,
        guard = public.guard, sparks = public.sparks, ultimateState = public.ultimateState,
        ultimateTurnsRemaining = public.ultimateTurnsRemaining)

    fun snapshot(view: RemoteBattleSnapshot, ruleset: String, content: String, ownPlan: HeroTurnPlan = HeroTurnPlan(view.ownHero.heroId)): CombatState {
        val own = view.ownHero
        val partner = partnerHero(view.partner)
        val publicPlan = HeroTurnPlan(partner.heroId, pings = view.partner.pings,
            promotionRequest = view.partner.promotionRequest, isConfirmed = view.partner.planConfirmed)
        return CombatState(ruleset, content, view.combatId, view.attemptId,
            rng = DeterministicRngSnapshot(initialSeed = 0, currentState = 0), turnNumber = view.turnNumber,
            phase = view.phase, initiative = view.initiative,
            rhen = if (own.heroId == HeroId.RHEN) own else partner,
            ilsa = if (own.heroId == HeroId.ILSA) own else partner, enemies = view.enemies,
            planRhen = if (own.heroId == HeroId.RHEN) ownPlan else publicPlan,
            planIlsa = if (own.heroId == HeroId.ILSA) ownPlan else publicPlan,
            activePlannerInDuo = own.heroId, awaitingPassDeviceScreen = false, modifiers = view.modifiers)
    }
    /** Steps are rebuilt from the sent events: a 0.2.3 server sends the Double Resonance damage twice. */
    fun playback(room: RemoteRoomView): TurnResolutionResult? = room.playback?.let { p ->
        TurnPlaybackBuilder.withRebuiltPresentation(TurnResolutionResult(p.resultId, p.turnNumber,
            snapshot(p.end, room.rulesetVersion, room.contentVersion), p.events, p.headlines, p.steps, p.contribution,
            snapshot(p.start, room.rulesetVersion, room.contentVersion)))
    }
    fun uiState(state: RemoteUiState, preferences: RessonanciaUiState): RessonanciaUiState? {
        val room = state.room ?: return null
        val c = room.combat ?: return null
        val acceptedPlan = c.ownPlan // Render only the plan with a matching server preview/evaluation.
        val battle = snapshot(RemoteBattleSnapshot(c.combatId, c.attemptId, c.turnNumber, c.phase, c.initiative,
            c.ownHero, c.partner, c.enemies, c.modifiers), room.rulesetVersion, room.contentVersion, acceptedPlan)
            .copy(pendingExcessDiscardHero = if (c.mustDiscard) room.hero else room.hero.partner(), bridgeBonusDamageFixed = c.bridgeBonusDamageFixed)
        val adventure = AdventureState(room.rulesetVersion, room.contentVersion, "remote_${room.code}", "remote_${room.code}",
            seed = 0, rng = battle.rng, mode = GameMode.LOCAL_DUO, humanHero = room.hero,
            currentNode = room.scene.sceneId, narrativeLeader = room.narrativeLeader,
            rhenHp = battle.rhen.hp, ilsaHp = battle.ilsa.hp, activeCombat = battle,
            combatSummaries = room.combatSummaries)
        val result = playback(room)
        val session = state.session
        val showPlayback = room.awaitingResultAck && !room.ownResultAck && session?.readResultId != room.result?.resultId
        return preferences.copy(adventure = adventure,
            activeTurnResolutionModal = result?.takeIf { showPlayback },
            activeTurnPlaybackStepIndex = if (session?.playbackResultId == result?.resultId) session?.playbackStepIndex ?: 0 else 0,
            lastCompletedTurnResult = result, statusToastMessage = state.message,
            firstMatchTips = (session?.firstMatchTips ?: br.com.ressonancia.prototype.persistence.FirstMatchTipsProgress()).bindFirstAdventure(adventure.adventureId),
            victoryProgress = br.com.ressonancia.prototype.persistence.VictoryProgress())
    }
}
