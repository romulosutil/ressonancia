package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.SynergyRules
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.JourneyPhase
import br.com.ressonancia.core.model.PlaybackSoundCue
import br.com.ressonancia.core.remote.RemoteCommandKind
import br.com.ressonancia.core.remote.RemoteRoomView
import br.com.ressonancia.prototype.economy.ProfileEntitlements
import br.com.ressonancia.prototype.economy.deckOwnershipOf
import br.com.ressonancia.prototype.remote.RemoteConnectionFeedback
import br.com.ressonancia.prototype.remote.RemoteJourney
import br.com.ressonancia.prototype.remote.RemoteUiState
import br.com.ressonancia.prototype.remote.RemoteViewModel

private fun cardNamePt(id: CardAbilityId) = RulesetCatalogue.cardDefinitionOrNull(id)?.namePt ?: id.code

/**
 * What, besides the room's reward events, makes [RemoteJourneyHost] apply them again: the profile (collection, balance, redeemed
 * keys) and whether it can be written. It changes after any successful write of the collection, so a payment that failed earlier in
 * the room is retried; it does not change after a failed one, so a failure never loops.
 */
internal fun remoteRewardRetryKey(uiState: RessonanciaUiState): Any = uiState.collection to uiState.collectionReadOnly

/**
 * The non-combat steps of a journey room (remote duo, protocol 3): the same screens as the local journey (scene, blessings, deck,
 * merchant, end) driven by the room's view. Each step that needs both people shows a clear "aguardando" state once this seat is done.
 * The rewards of the shared journey are paid to THIS device's profile (idempotent by their stable ids).
 */
@Composable
internal fun RemoteJourneyHost(
    room: RemoteRoomView,
    state: RemoteUiState,
    vm: RemoteViewModel,
    uiState: RessonanciaUiState,
    preferences: RessonanciaViewModel,
    onBack: () -> Unit,
    onPlaySoundCue: (PlaybackSoundCue) -> Unit,
    /** The narrator (0.5.0): the act scenes, the blessing and the end speak here too, each device with its own voice preference. */
    narration: NarrationHooks = NarrationHooks(),
    mapProgress: MutableIntState? = null
) {
    val journey = room.journey ?: return
    val adventure = remember(room) { RemoteJourney.adventureOf(room) } ?: return
    val ready = state.connected && !state.busy && state.session?.pendingCommand == null && !state.editingServer
    // Retried when the room lists new victories AND when the profile changes (a later write succeeded, a purchase, a deck): a payment
    // whose write failed is not lost while the room goes on. Idempotent by discovery key, so a re-run that has nothing new pays 0.
    LaunchedEffect(journey.rewardEvents, remoteRewardRetryKey(uiState)) {
        preferences.applyRemoteJourneyRewards(journey.rewardEvents, journey.definitionId)
    }
    val partner = room.hero.partner().displayName
    when (journey.phase) {
        JourneyPhase.MERCHANT ->
            if (room.hero in journey.merchantDone) RemoteWaitingStep("Mercador", "Você saiu do mercador. Esperando $partner terminar as compras.", room, state, onBack)
            else JourneyMerchantStep(
                collection = uiState.collection,
                notice = uiState.collectionNotice,
                onPurchase = preferences::purchaseCard,
                onContinue = { if (ready) vm.sendMerchantDone(RemoteJourney.reportedOwned(uiState.collection, room.hero)) },
                onPlaySoundCue = onPlaySoundCue,
                backgroundRes = LocalWorldVisualTheme.current.assets.journeySceneBackgroundRes(JourneyDirector.currentAct(adventure).sceneId),
                // B6.11: o mesmo mercador e o mesmo caminho de compra do local (a economia é deste aparelho); só o rótulo de empréstimo
                // lê a jornada da sala.
                journey = adventure.journey
            )
        JourneyPhase.DECK ->
            if (room.hero in journey.deckConfirmed) RemoteDeckWaiting(room, state, onBack)
            else key(room.code, journey.actIndex) {
                val fight = JourneyDirector.currentCombat(adventure)
                val start = RemoteJourney.deckStart(room, uiState.collection)
                // B6.5 c: posse e empréstimo lidos da JourneyEntitlements da sala (a posse vem da coleção deste aparelho).
                val own = remember(uiState.collection, adventure.journey) {
                    deckOwnershipOf(ProfileEntitlements.ofJourney(uiState.collection, adventure.journey))
                }
                DeckSelectionScreen(
                    heroes = listOf(room.hero),
                    unlocked = mapOf(room.hero to own.unlocked.getValue(room.hero)),
                    loaned = own.loaned,
                    initial = start,
                    // The room's ruleset (J.1): no card bought for a later ruleset, and the base Ponte only (no Ponte selector).
                    config = RulesetCatalogue.configFor(adventure),
                    onConfirm = { chosen, _ ->
                        val deck = chosen.getValue(room.hero)
                        if (ready) {
                            onPlaySoundCue(PlaybackSoundCue.CONFIRM)
                            vm.sendDeck(deck, RemoteJourney.reportedOwned(uiState.collection, room.hero))
                            preferences.saveLastDeck(room.hero, deck)
                        }
                    },
                    onBack = null,
                    title = fight?.let { "Ato ${journey.actIndex + 1} · ${it.encounterTitlePt}" } ?: "Montar deck",
                    confirmLabel = if (ready) "Confirmar meu deck" else "Aguarde a sincronização",
                    backgroundRes = LocalWorldVisualTheme.current.assets.journeySceneBackgroundRes(JourneyDirector.currentAct(adventure).sceneId)
                )
            }
        JourneyPhase.FINISHED -> JourneyEndScreen(
            adventure = adventure,
            collection = uiState.collection,
            ledger = uiState.diamondLedger,
            notice = uiState.journeyNotice,
            progress = uiState.victoryProgress,
            onNewJourney = onBack,
            onOpenJournal = onBack,
            onReturnHome = onBack,
            narration = narration
        )
        // Remote rooms never play Provas (offline only, the server keeps the 0.3.0 content); a room that somehow reports one just waits.
        JourneyPhase.PUZZLE -> RemoteWaitingStep("Prova", "Esta sala não tem Provas: aguardando a sala seguir para o próximo passo.", room, state, onBack)
        // POST_FIGHT_LOAN_PICK is offline only (Voltéria); a room never reports it.
        JourneyPhase.PERK_PICK -> PerkRewardScreen(
            adventure = adventure,
            notice = uiState.journeyNotice,
            onSelectOption = { optionId ->
                onPlaySoundCue(PlaybackSoundCue.CONFIRM)
                vm.send(RemoteCommandKind.VOTE, option = optionId)
            },
            onUnlockDuoVotePass = {},
            onReturnHome = onBack,
            choicesEnabled = ready && room.ownVote == null,
            status = "Sala ${room.code} · ${room.hero.displayName} · " + when {
                !state.connected || room.ownVote != null || state.session?.pendingCommand != null -> RemoteConnectionFeedback.status(state)
                else -> "Escolham o próximo passo"
            },
            narration = narration,
            onPlaySoundCue = onPlaySoundCue
        )
        JourneyPhase.SCENE, JourneyPhase.LOAN_PICK, JourneyPhase.POST_FIGHT_LOAN_PICK, JourneyPhase.COMBAT -> JourneySceneScreen(
            adventure = adventure,
            notice = uiState.journeyNotice,
            onSelectOption = { optionId ->
                onPlaySoundCue(PlaybackSoundCue.CONFIRM)
                vm.send(RemoteCommandKind.VOTE, option = optionId)
            },
            onUnlockDuoVotePass = {},
            onReturnHome = onBack,
            choicesEnabled = ready && room.ownVote == null,
            status = "Sala ${room.code} · ${room.hero.displayName} · " + when {
                !state.connected || room.ownVote != null || state.session?.pendingCommand != null -> RemoteConnectionFeedback.status(state)
                else -> "Escolham o próximo passo"
            },
            narration = narration,
            // Diamantes are paid to this device's profile by discovery, so the hint is this profile's too (the Crônica is never read here).
            collection = uiState.collection,
            mapProgress = mapProgress,
            onPlaySoundCue = onPlaySoundCue
        )
    }
}

/** This seat's deck is in; the fight starts when the partner confirms theirs. Shows both decks and the pairs of synergy. */
@Composable
private fun RemoteDeckWaiting(room: RemoteRoomView, state: RemoteUiState, onBack: () -> Unit) {
    val journey = room.journey ?: return
    val partner = room.hero.partner()
    fun names(hero: HeroId) = (journey.decks[hero] ?: CollectionCatalogue.baseAbilities(hero)).joinToString(", ") { cardNamePt(it) }
    val synergies = SynergyRules.pairsFor(
        journey.decks[HeroId.RHEN] ?: CollectionCatalogue.baseAbilities(HeroId.RHEN),
        journey.decks[HeroId.ILSA] ?: CollectionCatalogue.baseAbilities(HeroId.ILSA)
    ).map { it.textPt }
    RemoteWaitingStep("Decks", "Seu deck está pronto. Esperando ${partner.displayName} confirmar o dele; a luta começa quando os dois estiverem prontos.", room, state, onBack) {
        Text("${room.hero.displayName}: ${names(room.hero)}", fontSize = 13.sp, modifier = Modifier.testTag("remote-deck-own"))
        Text(
            if (partner in journey.deckConfirmed) "${partner.displayName}: ${names(partner)}" else "${partner.displayName} ainda está escolhendo.",
            fontSize = 13.sp, modifier = Modifier.testTag("remote-deck-partner")
        )
        if (synergies.isNotEmpty()) {
            Text("Combinações", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            synergies.forEach { Text("• $it", fontSize = 12.sp) }
        }
    }
}

/** A step this seat has finished: nothing to press, the partner decides when the room moves on. The room stays saved. */
@Composable
private fun RemoteWaitingStep(
    title: String,
    message: String,
    room: RemoteRoomView,
    state: RemoteUiState,
    onBack: () -> Unit,
    extra: @Composable ColumnScope.() -> Unit = {}
) {
    val world = LocalWorldVisualTheme.current
    val header = RemoteJourney.adventureOf(room)?.let(::journeyActHeaderPt).orEmpty()
    Column(
        Modifier.fillMaxSize().background(world.background).statusBarsPadding().navigationBarsPadding().padding(16.dp)
            .verticalScroll(rememberScrollState()).testTag("remote-journey-wait"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(header, color = world.accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Text(title, color = world.accent, fontSize = 22.sp, fontWeight = FontWeight.Bold, fontFamily = GameDisplayFont,
            modifier = Modifier.semantics { heading() })
        GameSurface(color = world.surface, border = BorderStroke(1.dp, world.outline), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(message, color = world.text, fontSize = 14.sp, lineHeight = 20.sp)
                Text(RemoteConnectionFeedback.status(state), color = world.accent, fontSize = 13.sp, modifier = Modifier.testTag("remote-wait-status"))
                extra()
            }
        }
        Text("Sem pressa: vocês seguem quando os dois concluírem. Pode voltar ao início e retomar esta sala depois.", color = world.muted, fontSize = 12.sp)
        GameOutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Voltar ao início") }
    }
}
