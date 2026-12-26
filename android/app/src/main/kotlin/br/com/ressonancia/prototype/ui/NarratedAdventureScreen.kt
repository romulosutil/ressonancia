package br.com.ressonancia.prototype.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.model.*
import br.com.ressonancia.prototype.ExcludeDialogFromScrollCapture
import br.com.ressonancia.prototype.audio.NarrationPlaybackState
import kotlinx.coroutines.delay

internal data class NarrationLine(val startMs: Int, val endMs: Int, val text: String)
internal data class NarrationClip(val id: String, val resource: Int, val durationMs: Int, val lines: List<NarrationLine>) {
    fun captionAt(positionMs: Int): String = lines.lastOrNull { it.startMs <= positionMs }?.text ?: lines.firstOrNull()?.text.orEmpty()
    /** Start of the first sentence that begins after [positionMs], or null once the last sentence is showing. */
    fun nextCaptionStartAfter(positionMs: Int): Int? = lines.map { it.startMs }.filter { it > positionMs }.minOrNull()
}

internal fun narrationClipId(adventure: AdventureState): String? = when (adventure.currentNode) {
    AdventureNodeId.TAVERNA_DO_ELO -> "tavern"
    AdventureNodeId.FOGUEIRA -> if (adventure.chosenRoute == RouteChoice.RASTROS) "camp_rastros" else "camp_vila"
    AdventureNodeId.PORTAO_DE_CINZAS -> if (adventure.chosenCampfire == CampfireChoice.PREPARAR_PONTE) "gate_bridge" else "gate_rest"
    AdventureNodeId.ENCERRAMENTO -> if (adventure.chosenRoute == RouteChoice.RASTROS) "end_rastros" else "end_vila"
    else -> null
}

/** The same prepared choices, with a short spoken scene and images carrying the atmosphere. */
@Composable
fun AdventureSceneScreen(
    adventure: AdventureState,
    onSelectOption: (String) -> Unit,
    onUnlockDuoVotePass: () -> Unit,
    onStartNewAdventureFromEnding: () -> Unit,
    onReturnHome: () -> Unit,
    reducedMotionEnabled: Boolean = false,
    narrationEnabled: Boolean = true,
    narration: NarrationPlaybackState = NarrationPlaybackState(),
    onNarrate: (String, Int, Boolean) -> Unit = { _, _, _ -> },
    onStopNarration: (() -> Unit)? = null,
    onToggleNarration: (Boolean) -> Unit = {},
    tipContent: @Composable () -> Unit = {},
    endingContent: @Composable () -> Unit = {},
    sceneOverride: ValidatedScene? = null,
    choicesEnabled: Boolean = true,
    choiceStatus: String? = null,
    onConnection: (() -> Unit)? = null
) {
    val world = LocalWorldVisualTheme.current
    val scene = remember(adventure, sceneOverride) { sceneOverride ?: AdventureEngine.currentValidatedScene(adventure) }
    if (adventure.mode == GameMode.LOCAL_DUO && adventure.duoVoteState.awaitingPassDeviceForVote) {
        PassDeviceScreen(adventure.duoVoteState.currentVoter, subtitlePt = "Vez de escolher o caminho.",
            leaderNotePt = "Desempate: ${adventure.narrativeLeader.displayName}", onReadyClick = onUnlockDuoVotePass)
        return
    }
    val clip = narrationClipId(adventure)?.let { NarrationAssets.clips[it] }
    val sceneKey = "${adventure.adventureId}:${adventure.currentNode}:${adventure.duoVoteState.currentVoter}:${adventure.committedChoices.size}"
    var selectedId by remember(sceneKey) { mutableStateOf<String?>(null) }
    var showDetails by remember(sceneKey) { mutableStateOf(false) }
    // Same narrator clock as the journey screens (JourneyNarration.kt); leaving this screen is handled by MainActivity.
    val playhead = rememberNarrationPlayhead(
        sceneKey, clip, narration, narrationEnabled, reducedMotionEnabled, onNarrate, stopOnLeave = onStopNarration
    )
    val position = playhead.positionMs
    val progress = playhead.progress
    val background = world.assets.sceneBackgroundRes(adventure)
    BoxWithConstraints(Modifier.fillMaxSize().background(world.background).testTag("narrated-scene")) {
        val choicesHeight = maxHeight * .46f
        Image(painterResource(background), scene.titlePt, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                scaleX = 1.045f + progress * .035f; scaleY = scaleX
                translationX = (progress - .5f) * 12.dp.toPx()
                translationY = -progress * 8.dp.toPx()
            })
        if (adventure.currentNode == AdventureNodeId.PORTAO_DE_CINZAS) Image(
            painterResource(world.assets.enemySpriteRes(EnemyKind.KAEL)), null, contentScale = ContentScale.Fit,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 80.dp).fillMaxWidth(.8f).fillMaxHeight(.57f)
                .graphicsLayer { translationY = -progress * 10.dp.toPx(); scaleX = 1f + progress * .025f; scaleY = scaleX })
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(world.background.copy(alpha = .47f), Color.Transparent, world.background.copy(alpha = .94f), world.background))))
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(scene.sourceBadgePt, color = world.text, fontSize = 10.sp,
                    modifier = Modifier.weight(1f), maxLines = 2)
                TextButton(onClick = onReturnHome) { Text("Início") }
                if (onConnection != null) TextButton(onClick = onConnection, modifier = Modifier.testTag("remote-connection")) { Text("Conexão") }
            }
            PlaytestRulesBadge(adventure.rulesetVersion)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Rhen ${adventure.rhenHp}/${adventure.rhenMaxHp}", fontSize = 12.sp, color = world.text)
                Text("Ilsa ${adventure.ilsaHp}/${adventure.ilsaMaxHp}", fontSize = 12.sp, color = world.text)
            }
            Spacer(Modifier.weight(1f))
            Text(scene.titlePt, color = world.accent, fontSize = 23.sp, fontWeight = FontWeight.Bold, maxLines = 2)
            if (choiceStatus != null) Text(choiceStatus, color = world.accent, fontSize = 12.sp)
            Text(clip?.captionAt(position) ?: "O próximo passo pertence à dupla.", color = world.text,
                fontSize = 16.sp, lineHeight = 22.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("narrator-caption"))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (clip != null) {
                    IconButton(onClick = { if (narrationEnabled) onNarrate(sceneKey, clip.resource, false) else onToggleNarration(true) },
                        modifier = Modifier.semantics { contentDescription = if (narration.isPlaying) "Pausar mestre" else "Ouvir mestre" }) {
                        CombatGlyphIcon(if (narration.key == sceneKey && narration.isPlaying) CombatGlyph.PAUSE else CombatGlyph.NEXT,
                            world.accent, Modifier.size(16.dp))
                    }
                    TextButton(onClick = { onToggleNarration(!narrationEnabled) }) { Text(if (narrationEnabled) "Voz ligada" else "Voz desligada", fontSize = 11.sp) }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { showDetails = true }) { Text("Ler", fontSize = 12.sp) }
            }
            if (adventure.mode == GameMode.LOCAL_DUO && scene.options.size > 1) Text(
                "${adventure.duoVoteState.currentVoter.displayName} escolhe · desempate: ${adventure.narrativeLeader.displayName}",
                color = world.accent, fontSize = 12.sp)
            Column(Modifier.fillMaxWidth().heightIn(max = choicesHeight).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tipContent()
                scene.options.forEachIndexed { index, option ->
                    val selected = selectedId == option.optionId
                    val icon = world.assets.sceneOptionArtRes(adventure.currentNode, index)
                    GameSurface(color = if (selected) world.accentSurface else world.surface.copy(alpha = .95f), shape = GameShapes.Panel,
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) world.accent else world.outline),
                        modifier = Modifier.fillMaxWidth().testTag("scene-option:${option.optionId}").semantics { this.selected = selected }
                            .clickable { selectedId = option.optionId }) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Image(painterResource(icon), null, contentScale = ContentScale.Crop, modifier = Modifier.size(42.dp))
                                Text(option.labelPt, color = world.accent, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                                if (selected) Text("✓", color = world.accent, fontWeight = FontWeight.Bold)
                            }
                            if (selected) {
                                Text("O que muda: ${option.mechanicalConsequencePt}", color = world.text, fontSize = 12.sp)
                                GameButton(onClick = { onSelectOption(option.optionId) }, enabled = choicesEnabled,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("remote-vote-${option.optionId}")) {
                                    Text(if (adventure.mode == GameMode.LOCAL_DUO) "Confirmar voto de ${adventure.duoVoteState.currentVoter.displayName}" else "Confirmar escolha")
                                }
                            }
                        }
                    }
                }
                if (scene.options.isEmpty()) {
                    endingContent()
                    GameButton(onClick = onStartNewAdventureFromEnding, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Nova aventura") }
                    GameOutlinedButton(onClick = onReturnHome, modifier = Modifier.fillMaxWidth()) { Text("Início e relatório") }
                }
            }
        }
    }
    if (showDetails) Dialog(onDismissRequest = { showDetails = false }) {
        ExcludeDialogFromScrollCapture()
        GameSurface(shape = GameShapes.Panel, color = world.surface) {
            Column(Modifier.padding(18.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(scene.narrativeTextPt, color = world.text, fontSize = 15.sp)
                adventure.committedChoices.lastOrNull()?.takeIf { it.tieBrokenByLeader }?.let {
                    Text("Na escolha anterior, os votos divergiram; prevaleceu a liderança de ${it.narrativeLeader.displayName}.", color = world.accent)
                }
                TextButton(onClick = { showDetails = false }) { Text("Voltar à cena") }
            }
        }
    }
}
