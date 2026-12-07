package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.remote.*
import br.com.ressonancia.prototype.ExcludeDialogFromScrollCapture
import br.com.ressonancia.prototype.audio.NarrationPlaybackState
import br.com.ressonancia.prototype.remote.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@Composable
fun RemoteRoomScreen(
    vm: RemoteViewModel,
    preferences: RessonanciaViewModel,
    onBack: () -> Unit,
    onPlaySoundCue: (PlaybackSoundCue) -> Unit = {},
    narration: NarrationPlaybackState = NarrationPlaybackState(),
    onNarrate: (String, Int, Boolean) -> Unit = { _, _, _ -> },
    onStopNarration: () -> Unit = {}
) {
    val state by vm.state.collectAsState()
    val prefs by preferences.uiState.collectAsState()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive) { vm.refresh(); delay(RemoteConnectionFeedback.retryDelayMillis(vm.state.value.syncFailures)) }
        }
    }
    val clipboard = LocalClipboardManager.current
    val room = state.room
    val mapProgress = rememberJourneyMapProgress(room?.code, room?.journey?.actIndex)
    val session = state.session
    val notice = RemoteConnectionFeedback.notice(state)
    // Brief successful sends stay quiet and do not repeatedly move the arena.
    var showSending by remember { mutableStateOf(false) }
    LaunchedEffect(session?.pendingCommand?.requestId) {
        showSending = false
        if (session?.pendingCommand != null) { delay(800); showSending = true }
    }
    val actions = remember(vm, preferences, onBack) { RemoteCombatActions(vm, preferences, onBack) }
    val arena = RemoteCombatPresentation.uiState(state, prefs)
    val export: () -> Unit = {
        room?.let { clipboard.setText(AnnotatedString(RemoteProtocol.json.encodeToString(RemoteRoomView.serializer(), it))); vm.export() }
    }
    Surface(Modifier.fillMaxSize(), color = LocalWorldVisualTheme.current.background, contentColor = LocalWorldVisualTheme.current.text) {
      Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().clipToBounds()) {
        when {
            room == null || !room.partnerJoined -> RemoteLobby(state, vm, onBack)
            room.awaitingResultAck && (room.ownResultAck || session?.readResultId == room.result?.resultId) -> {
                Box(Modifier.fillMaxSize()) {
                    arena?.activeCombat?.let { BattlefieldStage(it, room.hero, prefs.reducedMotionEnabled, Modifier.fillMaxSize().padding(bottom = 140.dp)) }
                    GameSurface(Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(16.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Text("Sala ${room.code} · Sua parte está pronta")
                            Text(RemoteConnectionFeedback.status(state), modifier = Modifier.testTag("remote-result-wait"))
                            Text("Sem pressa: vocês seguem quando os dois concluírem. Pode voltar ao início e retomar esta sala depois.", style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = { vm.editServer(true) }, modifier = Modifier.testTag("remote-connection")) { Text("Conexão e servidor") }
                            TextButton(onClick = onBack) { Text("Voltar ao início") }
                        }
                    }
                }
            }
            room.awaitingResultAck && room.playback == null -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Resultado anterior à atualização", style = MaterialTheme.typography.titleLarge)
                room.result?.lines?.forEach { Text(it) }
                GameButton(onClick = vm::finishPlayback, enabled = !state.busy) { Text("Continuar") }
                TextButton(onClick = { vm.editServer(true) }) { Text("Conexão e servidor") }
            }
            arena != null && room.combat != null -> {
                val c = room.combat!!
                val canEdit = state.connected && !state.busy && session?.pendingCommand == null && !state.editingServer &&
                    !c.ownPlan.isConfirmed && !room.awaitingResultAck
                val status = RemoteConnectionFeedback.status(state)
                val waitingLabel = when {
                    !state.connected -> "Em pausa"
                    session?.pendingCommand != null -> "Enviando"
                    c.ownPlan.isConfirmed -> "Pronto"
                    c.phase == CombatPhase.AWAITING_EXCESS_DISCARD && !c.mustDiscard -> "Sua dupla"
                    else -> "Aguarde"
                }
                CombatScreen(arena, actions, onPlaySoundCue, RemoteCombatContext(c, room.code, canEdit, status,
                    playbackPartnerHand = room.playback?.start?.partner?.handView, waitingLabel = waitingLabel) { vm.editServer(true) })
            }
            room.journey != null -> RemoteJourneyHost(room, state, vm, prefs, preferences, onBack, onPlaySoundCue,
                NarrationHooks(narration, prefs.narrationEnabled, prefs.reducedMotionEnabled, onNarrate, onStopNarration, preferences::setNarrationEnabled),
                mapProgress = mapProgress)
            else -> {
                val info = room.adventureInfo
                val adv = AdventureState(room.rulesetVersion, room.contentVersion, info?.adventureId ?: "remote_${room.code}", room.code,
                    seed = 0, rng = DeterministicRngSnapshot(initialSeed = 0, currentState = 0), mode = GameMode.LOCAL_DUO,
                    humanHero = room.hero, currentNode = room.scene.sceneId, narrativeLeader = room.narrativeLeader,
                    duoVoteState = DuoNarrativeVoteState(currentVoter = room.hero),
                    rhenHp = info?.rhenHp ?: 0, rhenMaxHp = info?.rhenMaxHp ?: 80,
                    ilsaHp = info?.ilsaHp ?: 0, ilsaMaxHp = info?.ilsaMaxHp ?: 60,
                    chosenRoute = info?.route, chosenCampfire = info?.campfire, combatSummaries = room.combatSummaries)
                AdventureSceneScreen(adv,
                    onSelectOption = { vm.send(RemoteCommandKind.VOTE, option = it) }, onUnlockDuoVotePass = {},
                    onStartNewAdventureFromEnding = onBack, onReturnHome = onBack,
                    reducedMotionEnabled = prefs.reducedMotionEnabled, narrationEnabled = prefs.narrationEnabled,
                    narration = narration, onNarrate = onNarrate, onToggleNarration = preferences::setNarrationEnabled,
                    sceneOverride = room.scene, choicesEnabled = state.connected && !state.busy && room.ownVote == null,
                    choiceStatus = "Sala ${room.code} · ${room.hero.displayName} · " + when {
                        !state.connected || room.ownVote != null || session?.pendingCommand != null -> RemoteConnectionFeedback.status(state)
                        else -> "Escolham o próximo passo"
                    }, onConnection = { vm.editServer(true) })
            }
        }
        }
        // Replace the header while reconnecting; never shrink the battlefield or hand.
        if (room?.partnerJoined == true && notice != null && (!state.connected || showSending))
            RemoteStatusNotice(notice, state.busy, vm::reconnect) { vm.editServer(true) }
      }
    }
    if (state.editingServer) RemoteConnectionDialog(state, vm, export, onBack)
    if (state.confirmEmptyPlan) AlertDialog(onDismissRequest = vm::cancelEmptyConfirmation,
        title = {
            ExcludeDialogFromScrollCapture()
            Text("Passar sem jogar?")
        }, text = { Text("Seu plano está vazio. Você pode voltar e escolher suas cartas antes de confirmar.") },
        confirmButton = { TextButton(onClick = vm::confirmEmpty, enabled = !state.busy) { Text("Passar este turno") } },
        dismissButton = { TextButton(onClick = vm::cancelEmptyConfirmation) { Text("Voltar às cartas") } })
}

@Composable
private fun RemoteLobby(state: RemoteUiState, vm: RemoteViewModel, onBack: () -> Unit) {
    val world = LocalWorldVisualTheme.current
    val emulator = android.os.Build.FINGERPRINT.startsWith("generic") || android.os.Build.HARDWARE in listOf("ranchu", "goldfish")
    var server by rememberSaveable { mutableStateOf(if (emulator) "http://10.0.2.2:18080" else "") }
    var code by rememberSaveable { mutableStateOf("") }
    var hero by rememberSaveable { mutableStateOf(HeroId.RHEN) }
    val clipboard = LocalClipboardManager.current
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Dupla online", color = world.accent, fontFamily = GameDisplayFont, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        GameOutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Voltar ao início") }
        state.message?.let { Text(it, color = world.accent, modifier = Modifier.testTag("remote-message")) }
        RemoteConnectionFeedback.notice(state)?.let { Text(it.title); Text(it.detail) }
        if (state.session == null) {
            Text("Endereço do servidor")
            OutlinedTextField(server, { server = it }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("remote-server"))
            Text("Nos celulares, use o IP do computador na rede Wi-Fi. 10.0.2.2 funciona apenas no emulador.", style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroId.entries.forEach { id ->
                    GameFilterChip(
                        selected = hero == id,
                        onClick = { hero = id },
                        label = { Text(id.displayName, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.widthIn(min = 84.dp)
                    )
                }
            }
            GameButton(onClick = { vm.register(server, null, hero) }, enabled = !state.busy, modifier = Modifier.fillMaxWidth().testTag("remote-create")) { Text("Criar sala · Jornada como ${hero.displayName}") }
            Text("Código de oito caracteres")
            OutlinedTextField(code, { code = it.uppercase().take(8) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("remote-code"))
            GameOutlinedButton(onClick = { vm.register(server, code, hero) }, enabled = !state.busy && code.length == 8,
                modifier = Modifier.fillMaxWidth().testTag("remote-join")) { Text("Entrar na sala") }
            Text("A sala é uma Jornada de 5 atos para dois aparelhos na mesma rede. Quem entra assume o outro herói. O jogo começa quando a dupla estiver conectada. Os dois aparelhos e o servidor precisam usar versões compatíveis (protocolo ${RemoteProtocol.VERSION}).")
        } else {
            Text(state.session.baseUrl)
            val room = state.room
            if (room == null) Text("A sala ainda não foi confirmada. Confira o endereço se a conexão não responder.") else {
                Text("Sala ${room.code}", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.testTag("remote-room"))
                Text("Você joga como ${room.hero.displayName}")
                GameButton(onClick = { clipboard.setText(AnnotatedString(room.code)) }, modifier = Modifier.fillMaxWidth()) { Text("Copiar código da sala") }
                Text("Envie o código à sua dupla. Ela deve usar o mesmo endereço do servidor.")
            }
            if (state.connected) Text("Sala pronta. Convide sua dupla para começar, no tempo de vocês.")
            // Always available, including a timeout in flight.
            GameOutlinedButton(onClick = { vm.editServer(true) }, modifier = Modifier.fillMaxWidth().testTag("remote-connection")) { Text("Editar endereço e conexão") }
            GameOutlinedButton(onClick = vm::reconnect, enabled = !state.busy, modifier = Modifier.fillMaxWidth().testTag("remote-reconnect")) { Text("Tentar novamente") }
        }
    }
}

@Composable
private fun RemoteConnectionDialog(state: RemoteUiState, vm: RemoteViewModel, onExport: () -> Unit, onBack: () -> Unit) {
    val session = state.session ?: return
    var address by remember(session.baseUrl) { mutableStateOf(session.baseUrl) }
    var forget by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    AlertDialog(onDismissRequest = { vm.editServer(false) }, title = {
        ExcludeDialogFromScrollCapture()
        Text("Conexão da dupla")
    }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            state.room?.let { room -> Text("Sala ${room.code} · ${room.hero.displayName}")
                TextButton(onClick = { clipboard.setText(AnnotatedString(room.code)) }) { Text("Copiar código da sala") } }
            Text("Endereço do servidor")
            OutlinedTextField(address, { address = it }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("remote-edit-server"))
            Text("Trocar o endereço mantém sua credencial, sala e pedidos pendentes. Em uma sala já criada, o novo endereço deve apontar para o mesmo servidor.", style = MaterialTheme.typography.bodySmall)
            RemoteConnectionFeedback.notice(state)?.let { Text(it.title); Text(it.detail) }
            state.message?.let { Text(it, color = LocalWorldVisualTheme.current.accent) }
            GameButton(onClick = { vm.changeServer(address) }, enabled = !state.busy, modifier = Modifier.fillMaxWidth().testTag("remote-save-server")) { Text(if (state.busy) "Aguarde a conexão atual" else "Salvar endereço e reconectar") }
            TextButton(onClick = vm::reconnect, enabled = !state.busy) { Text("Tentar retomar agora") }
            if (state.room != null) TextButton(onClick = onExport, enabled = !state.busy) { Text("Copiar e salvar relatório remoto") }
            TextButton(onClick = { vm.editServer(false); onBack() }) { Text("Voltar ao início") }
            TextButton(onClick = { forget = true }, enabled = !state.busy) { Text("Remover conexão deste aparelho") }
        }
    }, confirmButton = { TextButton(onClick = { vm.editServer(false) }) { Text("Voltar ao jogo") } })
    if (forget) AlertDialog(onDismissRequest = { forget = false }, title = {
        ExcludeDialogFromScrollCapture()
        Text("Remover conexão?")
    },
        text = { Text("Isso remove a credencial deste aparelho. Para trocar somente o endereço, use Salvar endereço e reconectar.") },
        confirmButton = { TextButton(onClick = { forget = false; vm.forget() }) { Text("Remover conexão") } },
        dismissButton = { TextButton(onClick = { forget = false }) { Text("Cancelar") } })
}

@Composable
private fun RemoteStatusNotice(notice: RemoteConnectionNotice, busy: Boolean, onRetry: () -> Unit, onConnection: () -> Unit) {
    GameSurface(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 4.dp).testTag("remote-status")) {
        Row(Modifier.padding(horizontal = 6.dp).semantics { stateDescription = notice.detail },
            verticalAlignment = Alignment.CenterVertically) {
            Text(if (notice.canRetry) "Reconectando" else notice.title,
                style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            if (notice.canRetry) TextButton(onClick = onRetry, enabled = !busy,
                modifier = Modifier.testTag("remote-retry-inline")) { Text("Tentar") }
            TextButton(onClick = onConnection) { Text("Conexão") }
        }
    }
}
