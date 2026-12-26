package br.com.ressonancia.prototype.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.JourneyPerk
import br.com.ressonancia.core.content.PerkAffinity
import br.com.ressonancia.core.model.AdventureState
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.JourneyPerkId
import br.com.ressonancia.core.model.PlaybackSoundCue
import br.com.ressonancia.core.model.SceneOptionProposal
import br.com.ressonancia.prototype.R
import br.com.ressonancia.prototype.ui.vfx.VfxPalette
import br.com.ressonancia.prototype.ui.vfx.VfxRenderKit
import br.com.ressonancia.prototype.ui.vfx.drawUnitRadial
import br.com.ressonancia.prototype.ui.vfx.drawVfxSprite
import br.com.ressonancia.prototype.ui.vfx.rememberVfxRenderKit
import br.com.ressonancia.prototype.ui.vfx.vfxEaseOutBack
import br.com.ressonancia.prototype.ui.vfx.vfxEaseOutCubic
import br.com.ressonancia.prototype.ui.vfx.vfxEaseOutExpo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal const val PERK_REVEAL_TOTAL_MS = 1050
internal const val PERK_CONFIRM_CELEBRATION_MS = 260
internal const val PERK_SEAL_BURST_END = 0.36f
private const val PERK_FLIP_START = 0.30f
private const val PERK_FLIP_STAGGER = 0.14f
private const val PERK_FLIP_SPAN = 0.38f

/** Short 1-line impact headline for a blessing card, reading numbers exclusively from [JourneyBalance]. */
internal fun perkHeadlineEffectPt(perk: JourneyPerk, bridgeNamePt: String): String = when (perk.id) {
    JourneyPerkId.DANO_RHEN -> "+${JourneyBalance.PERK_GRUDGE_NEXT_ATTACK_PCT}% no próximo Ataque ao sofrer dano"
    JourneyPerkId.DANO_ILSA -> "+${JourneyBalance.PERK_FROZEN_TARGET_ILSA_PCT}% em Congelado ou Geada (${JourneyBalance.PERK_FROZEN_TARGET_ILSA_LINGER_TURNS}t)"
    JourneyPerkId.DANO_DUPLA -> "+${JourneyBalance.PERK_SECOND_HIT_SAME_TARGET_PCT}% no 2º golpe no mesmo alvo"
    JourneyPerkId.VIDA_MAXIMA -> "+${JourneyBalance.PERK_MAX_HP} Vida máx. + cura de ${JourneyBalance.PERK_MAX_HP}"
    JourneyPerkId.PONTE_FORTE -> "+${JourneyBalance.PERK_BRIDGE_FIXED} dano fixo na $bridgeNamePt"
    JourneyPerkId.ESTILHACAR_FORTE -> "Estilhaçar dá +${JourneyBalance.PERK_SHATTER_BONUS_PCT}% de bônus"
    JourneyPerkId.CENTELHA_INICIAL -> "+${JourneyBalance.PERK_START_SPARKS} Centelha no início da luta"
    JourneyPerkId.GUARDA_INICIAL -> "+${JourneyBalance.PERK_START_GUARD} Guarda no Turno 1"
    JourneyPerkId.ELO_BRONZE -> "+${JourneyBalance.PERK_ELO_BRONZE_BONUS_FIXED} dano no Elo Bronze para Rhen"
    JourneyPerkId.DUPLA_GELO_E_BRASA -> "+${JourneyBalance.PERK_FREEZE_FOLLOWUP_PCT}% no Ataque após Congelar"
    JourneyPerkId.DUPLA_PONTE_PROTETORA -> "+${JourneyBalance.PERK_BRIDGE_RECEIVED_GUARD} Guarda ao receber $bridgeNamePt"
    JourneyPerkId.LUZ_FATUA -> "Segura golpe letal com ${JourneyBalance.PERK_LAST_STAND_HP} Vida (≥${JourneyBalance.PERK_LAST_STAND_MIN_HP_PCT}%)"
}

internal fun perkCardFlipProgress(revealProgress: Float, cardIndex: Int): Float {
    val start = PERK_FLIP_START + cardIndex.coerceAtLeast(0) * PERK_FLIP_STAGGER
    val raw = ((revealProgress - start) / PERK_FLIP_SPAN).coerceIn(0f, 1f)
    return vfxEaseOutCubic(raw)
}

internal fun perkCardRotationY(flipProgress: Float): Float =
    180f * (1f - flipProgress.coerceIn(0f, 1f))

internal fun perkSealPulseProgress(revealProgress: Float): Float =
    (revealProgress / PERK_SEAL_BURST_END).coerceIn(0f, 1f)

internal fun perkBurstGlowAlpha(revealProgress: Float): Float {
    val t = revealProgress.coerceIn(0f, 1f)
    return when {
        t < 0.22f -> (t / 0.22f) * 0.85f
        t < 0.62f -> (1f - (t - 0.22f) / 0.40f) * 0.85f
        else -> 0f
    }
}

internal fun shouldUseThreeColumnPerkGrid(maxWidthDp: Float, fontScale: Float): Boolean =
    maxWidthDp >= 324f && fontScale < 1.3f

internal fun perkTalkBackDescriptionPt(perk: JourneyPerk, bridgeNamePt: String, selected: Boolean): String = buildList {
    add(perk.namePt)
    add(perkAffinityLabelPt(perk.affinity))
    if (perk.cooperative) add("Só em cooperação")
    add(perkHeadlineEffectPt(perk, bridgeNamePt))
    add(perk.descriptionFor(bridgeNamePt))
    if (perk.lorePt.isNotBlank()) add(perk.lorePt)
    if (selected) add("Selecionada")
}.joinToString(". ")

private val headlineNumberRegex = Regex("""(\+\d+%?|\d+t|≥\d+%|(?<!\S)\d+(?=\s+Vida))""")

private fun highlightHeadlineNumbers(text: String, accent: Color): AnnotatedString = buildAnnotatedString {
    append(text)
    for (match in headlineNumberRegex.findAll(text)) {
        addStyle(
            SpanStyle(color = accent, fontWeight = FontWeight.Bold),
            match.range.first,
            match.range.last + 1
        )
    }
}

private data class PerkOptionEntry(
    val option: SceneOptionProposal,
    val perk: JourneyPerk
)

/**
 * Dedicated reward screen for [br.com.ressonancia.core.model.JourneyPhase.PERK_PICK]:
 * opens with a short skippable seal burst + 3D cascaded card flip, presents 3 visual blessing cards
 * with 1-line impact headlines, and keeps full rules + lore in a compact footer.
 */
@Composable
internal fun PerkRewardScreen(
    adventure: AdventureState,
    notice: String?,
    onSelectOption: (String) -> Unit,
    onUnlockDuoVotePass: () -> Unit,
    onReturnHome: () -> Unit,
    choicesEnabled: Boolean = true,
    status: String? = null,
    narration: NarrationHooks = NarrationHooks(),
    testLoanedCards: Set<CardAbilityId> = emptySet(),
    onPlaySoundCue: (PlaybackSoundCue) -> Unit = {}
) {
    val world = LocalWorldVisualTheme.current
    val journey = adventure.journey ?: return
    if (adventure.mode == GameMode.LOCAL_DUO && adventure.duoVoteState.awaitingPassDeviceForVote) {
        PassDeviceScreen(
            adventure.duoVoteState.currentVoter,
            subtitlePt = "Vez de escolher a bênção.",
            leaderNotePt = "Desempate: ${adventure.narrativeLeader.displayName}",
            onReadyClick = onUnlockDuoVotePass
        )
        return
    }

    val scene = remember(adventure, testLoanedCards) { AdventureEngine.currentValidatedScene(adventure, extraLoaned = testLoanedCards) }
    val bridgeName = JourneyDirector.bridgeNamePt(adventure, testLoanedCards)
    val act = JourneyDirector.currentAct(adventure)
    val sceneKey = "${adventure.adventureId}:${journey.actIndex}:${journey.phase}:${adventure.duoVoteState.currentVoter}:${adventure.committedChoices.size}"
    val motionReduced = battleMotionReduced(narration.reducedMotion, systemAnimationsOff())
    val duo = adventure.mode == GameMode.LOCAL_DUO
    val isVolteria = world == VolteriaVisualTheme

    val entries = remember(scene.options) {
        scene.options.mapNotNull { opt ->
            val perk = JourneyBalance.perks.firstOrNull { JourneyDirector.PERK_PREFIX + it.id.code == opt.optionId }
            perk?.let { PerkOptionEntry(opt, it) }
        }
    }

    var selectedId by rememberSaveable(sceneKey) { mutableStateOf<String?>(null) }
    var detailsExpanded by rememberSaveable(sceneKey) { mutableStateOf(false) }
    var confirmingId by remember(sceneKey) { mutableStateOf<String?>(null) }

    val revealAnim = remember(sceneKey, motionReduced) { Animatable(if (motionReduced) 1f else 0f) }
    val confirmAnim = remember(sceneKey) { Animatable(0f) }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(sceneKey, motionReduced) {
        if (!motionReduced && revealAnim.value < 0.999f) {
            onPlaySoundCue(PlaybackSoundCue.DRAW)
            val chimeJob = launch {
                delay(280)
                if (revealAnim.value < 0.999f) onPlaySoundCue(PlaybackSoundCue.PROMOTE)
            }
            revealAnim.animateTo(1f, tween(PERK_REVEAL_TOTAL_MS, easing = LinearEasing))
            chimeJob.cancel()
        }
    }

    LaunchedEffect(confirmingId) {
        val id = confirmingId ?: return@LaunchedEffect
        if (motionReduced) {
            onSelectOption(id)
        } else {
            onPlaySoundCue(PlaybackSoundCue.MERGE)
            confirmAnim.snapTo(0f)
            confirmAnim.animateTo(1f, tween(PERK_CONFIRM_CELEBRATION_MS, easing = FastOutSlowInEasing))
            onSelectOption(id)
        }
    }

    val revealProgress = revealAnim.value
    val revealed = revealProgress >= 0.999f
    val skipReveal: () -> Unit = {
        if (!revealed) {
            coroutineScope.launch { revealAnim.snapTo(1f) }
        }
    }

    val density = LocalDensity.current
    val vfxKit = rememberVfxRenderKit()
    val narrator = rememberJourneyNarrator(sceneKey, journeyNarrationClipId(adventure), narration)
    val selectedEntry = entries.firstOrNull { it.option.optionId == selectedId }

    Box(Modifier.fillMaxSize().background(world.background).testTag("narrated-scene")) {
        Image(
            backdropPainter(world.assets.journeySceneBackgroundRes(act.sceneId)),
            null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxSize()
        )
        JourneyAtmosphere(Modifier.fillMaxSize(), motionReduced)
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to world.background.copy(alpha = 0.68f),
                    0.45f to world.background.copy(alpha = 0.48f),
                    1f to world.background.copy(alpha = 0.92f)
                )
            )
        )

        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("journey-scene"),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Minimal celebratory header bar (no map strip, no hero HP row).
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Bênção da jornada",
                    color = world.gold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = GameDisplayFont,
                    modifier = Modifier.weight(1f).testTag("journey-act-header")
                )
                if (narrator != null) JourneyNarratorControls(narrator, compactVoice = true)
                TextButton(onClick = onReturnHome, modifier = Modifier.heightIn(min = 48.dp)) { Text("Início") }
            }

            if (journey.lastLevelUp != null) LevelUpBanner(journey.lastLevelUp!!)
            if (narrator != null) {
                JourneyNarratorCaption(
                    narrator = narrator,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    color = world.text.copy(alpha = 0.90f),
                    maxLines = 2,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
            if (notice != null) NoticeBanner(notice)
            if (status != null) NoticeBanner(status, "journey-remote-status")

            val headlineTitle = if (duo) "Vez de ${adventure.duoVoteState.currentVoter.displayName} · Bênção" else "Escolha sua bênção"
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                WordSafeText(
                    headlineTitle,
                    color = world.accent,
                    fontSize = 21.sp,
                    lineHeight = 25.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    style = androidx.compose.ui.text.TextStyle(fontFamily = GameDisplayFont),
                    modifier = Modifier.fillMaxWidth(),
                    textModifier = Modifier.semantics { heading() }.testTag("journey-scene-title")
                )
                if (duo && scene.options.size > 1) {
                    Text(
                        "${adventure.duoVoteState.currentVoter.displayName} escolhe · desempate: ${adventure.narrativeLeader.displayName}",
                        color = world.accent,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
                adventure.committedChoices.lastOrNull()?.takeIf { it.tieBrokenByLeader }?.let {
                    Text(
                        "${it.narrativeLeader.displayName} desempatou a última escolha.",
                        color = world.muted,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }

            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val useThreeColumns = shouldUseThreeColumnPerkGrid(maxWidth.value, density.fontScale)
                val cardTargetHeight = (maxHeight * 0.88f).coerceIn(194.dp, 244.dp)

                if (!motionReduced && !revealed) {
                    PerkRevealAtmosphereOverlay(
                        revealProgress = revealProgress,
                        vfxKit = vfxKit,
                        isVolteria = isVolteria,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                if (useThreeColumns) {
                    Row(
                        modifier = Modifier.fillMaxWidth().align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        entries.forEachIndexed { index, entry ->
                            val flipProgress = if (motionReduced) 1f else perkCardFlipProgress(revealProgress, index)
                            val rotY = perkCardRotationY(flipProgress)
                            val isSelected = selectedId == entry.option.optionId
                            val isConfirming = confirmingId == entry.option.optionId
                            val otherConfirming = confirmingId != null && !isConfirming
                            val confirmT = confirmAnim.value
                            val selScale by animateFloatAsState(
                                targetValue = when {
                                    isConfirming -> 1.07f
                                    otherConfirming -> 0.90f
                                    isSelected -> 1.035f
                                    selectedId != null -> 0.97f
                                    else -> 1f
                                },
                                animationSpec = tween(if (motionReduced) 0 else 180),
                                label = "perk-card-scale"
                            )
                            val cardAlpha = when {
                                otherConfirming -> (1f - 0.75f * confirmT).coerceIn(0.25f, 1f)
                                selectedId != null && !isSelected -> 0.86f
                                else -> 1f
                            }
                            val cardOffsetY = when {
                                isConfirming -> with(density) { -12.dp.toPx() * confirmT }
                                otherConfirming -> with(density) { 10.dp.toPx() * confirmT }
                                else -> 0f
                            }
                            val entryAlpha = if (motionReduced) 1f else ((revealProgress - (0.24f + index * 0.10f)) / 0.18f).coerceIn(0f, 1f)

                            Box(
                                modifier = Modifier.weight(1f).height(cardTargetHeight)
                                    .graphicsLayer {
                                        alpha = entryAlpha * cardAlpha
                                        scaleX = selScale
                                        scaleY = selScale
                                        translationY = cardOffsetY
                                    }
                            ) {
                                PerkPrizeVerticalCard(
                                    tag = entry.option.optionId,
                                    perk = entry.perk,
                                    bridgeNamePt = bridgeName,
                                    selected = isSelected,
                                    rotationYDeg = rotY,
                                    canSelect = flipProgress >= 0.85f && confirmingId == null,
                                    isVolteria = isVolteria,
                                    onSelect = {
                                        if (flipProgress >= 0.85f) {
                                            if (selectedId != entry.option.optionId) onPlaySoundCue(PlaybackSoundCue.SELECT)
                                            selectedId = entry.option.optionId
                                            detailsExpanded = false
                                        }
                                    }
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                    ) {
                        entries.forEachIndexed { index, entry ->
                            val flipProgress = if (motionReduced) 1f else perkCardFlipProgress(revealProgress, index)
                            val rotY = perkCardRotationY(flipProgress)
                            val isSelected = selectedId == entry.option.optionId
                            val isConfirming = confirmingId == entry.option.optionId
                            val otherConfirming = confirmingId != null && !isConfirming
                            val confirmT = confirmAnim.value
                            val cardAlpha = when {
                                otherConfirming -> (1f - 0.75f * confirmT).coerceIn(0.25f, 1f)
                                selectedId != null && !isSelected -> 0.86f
                                else -> 1f
                            }
                            val entryAlpha = if (motionReduced) 1f else ((revealProgress - (0.24f + index * 0.10f)) / 0.18f).coerceIn(0f, 1f)
                            Box(
                                modifier = Modifier.fillMaxWidth()
                                    .graphicsLayer {
                                        alpha = entryAlpha * cardAlpha
                                        if (isConfirming) {
                                            scaleX = 1f + 0.04f * confirmT
                                            scaleY = 1f + 0.04f * confirmT
                                        }
                                    }
                            ) {
                                PerkPrizeCompactRowCard(
                                    tag = entry.option.optionId,
                                    perk = entry.perk,
                                    bridgeNamePt = bridgeName,
                                    selected = isSelected,
                                    rotationYDeg = rotY,
                                    canSelect = flipProgress >= 0.85f && confirmingId == null,
                                    isVolteria = isVolteria,
                                    onSelect = {
                                        if (flipProgress >= 0.85f) {
                                            if (selectedId != entry.option.optionId) onPlaySoundCue(PlaybackSoundCue.SELECT)
                                            selectedId = entry.option.optionId
                                            detailsExpanded = false
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                if (!motionReduced && !revealed) {
                    val interactionSource = remember { MutableInteractionSource() }
                    Box(
                        Modifier.fillMaxSize()
                            .clickable(interactionSource = interactionSource, indication = null, onClick = skipReveal)
                    ) {
                        if (revealProgress <= PERK_SEAL_BURST_END + 0.18f) {
                            PerkRunicSealCenter(
                                revealProgress = revealProgress,
                                vfxKit = vfxKit,
                                isVolteria = isVolteria,
                                modifier = Modifier.align(Alignment.Center).testTag("perk-reward-seal")
                            )
                        }
                        Text(
                            "Toque para revelar",
                            color = world.muted,
                            fontSize = 12.sp,
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
                                .testTag("perk-reward-skip-hint")
                        )
                    }
                }
            }

            // Compact footer for selected blessing: full rule + optional lore toggle + confirm CTA.
            selectedEntry?.let { chosen ->
                val perk = chosen.perk
                val color = perkAffinityColor(perk.affinity)
                GameSurface(
                    color = world.background.copy(alpha = 0.90f),
                    shape = GameShapes.Panel,
                    border = BorderStroke(1.dp, color.copy(alpha = 0.65f)),
                    contentPadding = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            perk.descriptionFor(bridgeName),
                            color = world.text,
                            fontSize = 12.5.sp,
                            lineHeight = 16.sp,
                            modifier = Modifier.fillMaxWidth().testTag("perk-reward-rule")
                        )
                        if (perk.lorePt.isNotBlank()) {
                            AnimatedVisibility(
                                visible = detailsExpanded,
                                enter = androidx.compose.animation.expandVertically(tween(if (motionReduced) 0 else 140)) +
                                    androidx.compose.animation.fadeIn(tween(if (motionReduced) 0 else 140)),
                                exit = androidx.compose.animation.shrinkVertically(tween(if (motionReduced) 0 else 120)) +
                                    androidx.compose.animation.fadeOut(tween(if (motionReduced) 0 else 120))
                            ) {
                                Column(Modifier.fillMaxWidth().padding(top = 2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        perk.lorePt,
                                        color = world.text.copy(alpha = 0.86f),
                                        fontSize = 12.sp,
                                        lineHeight = 15.sp,
                                        fontStyle = FontStyle.Italic,
                                        modifier = Modifier.fillMaxWidth().testTag("perk-reward-lore")
                                    )
                                    Text(
                                        perkAffinityLabelPt(perk.affinity) + if (perk.trigger) " · age no combate" else "",
                                        color = world.muted,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(
                                    onClick = { detailsExpanded = !detailsExpanded },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("perk-reward-details-toggle")
                                ) {
                                    Text(
                                        if (detailsExpanded) "Ocultar lore" else "Lore / Detalhes",
                                        color = world.gold,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                        val ctaText = if (duo) "Votar em ${perk.namePt}" else "Receber ${perk.namePt}"
                        GameButton(
                            onClick = {
                                if (motionReduced) onSelectOption(chosen.option.optionId)
                                else confirmingId = chosen.option.optionId
                            },
                            enabled = choicesEnabled && confirmingId == null,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                .testTag("journey-confirm:${chosen.option.optionId}")
                        ) {
                            WordSafeText(ctaText, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PerkRevealAtmosphereOverlay(
    revealProgress: Float,
    vfxKit: VfxRenderKit,
    isVolteria: Boolean,
    modifier: Modifier = Modifier
) {
    val burstAlpha = perkBurstGlowAlpha(revealProgress)
    val primary = if (isVolteria) VfxPalette.IlsaCyan else VfxPalette.CardGold
    val secondary = if (isVolteria) VfxPalette.VolteriaEnemyGlow else VfxPalette.RhenMid
    Canvas(modifier) {
        if (burstAlpha <= 0.01f) return@Canvas
        val center = Offset(size.width * 0.5f, size.height * 0.46f)
        val radius = size.minDimension * 0.62f
        if (!isVolteria) {
            vfxKit.drawVictoryAtmosphereOrFallback(
                scope = this,
                floorCenter = Offset(center.x, center.y + radius * 0.35f),
                radius = radius,
                clock = revealProgress,
                fade = burstAlpha * 0.65f,
                reducedMotion = false
            )
        }
        val sprites = vfxKit.sprites
        if (sprites != null) {
            val auraSize = radius * (0.72f + vfxEaseOutExpo(revealProgress) * 1.15f)
            drawVfxSprite(
                image = sprites.arcaneAura,
                center = center,
                widthPx = auraSize,
                rotationDeg = revealProgress * 110f,
                alpha = burstAlpha * 0.50f,
                blendMode = BlendMode.Screen,
                tint = primary
            )
            val burstWin = ((revealProgress - 0.16f) / 0.36f).coerceIn(0f, 1f)
            if (burstWin > 0f && burstWin < 1f) {
                val burstFade = sin(burstWin * PI.toFloat()) * 0.56f
                drawVfxSprite(
                    image = sprites.emberBurst,
                    center = center,
                    widthPx = radius * (0.48f + vfxEaseOutExpo(burstWin) * 0.92f),
                    rotationDeg = -22f + burstWin * 35f,
                    alpha = burstFade,
                    blendMode = BlendMode.Screen,
                    tint = if (isVolteria) VfxPalette.IlsaCyan else VfxPalette.CardGoldHot
                )
            }
            for (i in 0 until 3) {
                val peakCenter = 0.34f + i * 0.14f
                val localT = ((revealProgress - (peakCenter - 0.14f)) / 0.28f).coerceIn(0f, 1f)
                if (localT > 0f && localT < 1f) {
                    val sparkAlpha = sin(localT * PI.toFloat()) * 0.52f
                    drawVfxSprite(
                        image = sprites.hitSparks,
                        center = Offset(size.width * (0.20f + i * 0.30f), center.y),
                        widthPx = radius * (0.40f + localT * 0.26f),
                        rotationDeg = -18f + i * 24f + localT * 18f,
                        flipX = if (i % 2 == 0) 1f else -1f,
                        alpha = sparkAlpha,
                        blendMode = BlendMode.Screen,
                        tint = primary
                    )
                }
            }
        } else {
            vfxKit.drawArcaneRingOrFallback(
                scope = this,
                center = center,
                rx = radius * (0.28f + vfxEaseOutExpo(revealProgress) * 0.68f),
                ry = radius * (0.18f + vfxEaseOutExpo(revealProgress) * 0.42f),
                rotation = revealProgress * 4.2f,
                alpha = burstAlpha * 0.72f,
                primary = primary,
                secondary = secondary
            )
        }
        // Soft radial motes expanding outward from the seal (zero allocations in DrawScope).
        val travel = vfxEaseOutCubic(((revealProgress - 0.16f) / 0.60f).coerceIn(0f, 1f))
        if (travel > 0f && travel < 1f) {
            val moteAlpha = (1f - travel) * burstAlpha * 0.9f
            for (i in 0 until 18) {
                val angle = (i / 18f) * (2f * PI.toFloat()) + (i % 3) * 0.17f
                val dist = radius * (0.14f + travel * (0.55f + (i % 4) * 0.12f))
                val pos = Offset(center.x + cos(angle) * dist, center.y + sin(angle) * dist * 0.72f)
                val moteR = (4.5.dp.toPx() + (i % 3) * 2.dp.toPx()) * (1f - travel * 0.45f)
                val brush = when {
                    isVolteria && i % 2 == 0 -> vfxKit.softMoteCyan
                    isVolteria -> vfxKit.softMoteGold
                    i % 3 == 0 -> vfxKit.softMoteEmber
                    else -> vfxKit.softMoteGold
                }
                drawUnitRadial(brush, pos, moteR, moteR, moteAlpha, BlendMode.Screen)
            }
        }
    }
}

@Composable
private fun PerkRunicSealCenter(
    revealProgress: Float,
    vfxKit: VfxRenderKit,
    isVolteria: Boolean,
    modifier: Modifier = Modifier
) {
    val pulse = perkSealPulseProgress(revealProgress)
    val openT = ((revealProgress - 0.22f) / 0.28f).coerceIn(0f, 1f)
    val scaleFactor = if (revealProgress < 0.26f) 0.78f + 0.28f * vfxEaseOutBack(pulse) else 1.06f + 0.26f * openT
    val alphaFactor = (1f - openT).coerceIn(0f, 1f)
    val rimColor = if (isVolteria) VfxPalette.IlsaCyan else VfxPalette.CardGold
    val radialBrush = if (isVolteria) vfxKit.etherealRadial else vfxKit.goldRadial

    Box(modifier.size(136.dp), contentAlignment = Alignment.Center) {
        Canvas(
            Modifier.fillMaxSize().graphicsLayer {
                val s = scaleFactor * 1.18f
                scaleX = s
                scaleY = s
                alpha = alphaFactor
            }
        ) {
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            val r = size.minDimension * 0.5f
            drawUnitRadial(radialBrush, c, r, r, 0.36f, BlendMode.Screen)
            vfxKit.sprites?.arcaneAura?.let { aura ->
                drawVfxSprite(
                    image = aura,
                    center = c,
                    widthPx = size.minDimension * 1.14f,
                    rotationDeg = revealProgress * 120f,
                    alpha = 0.54f,
                    blendMode = BlendMode.Screen,
                    tint = rimColor
                )
            }
        }
        Image(
            painter = painterResource(R.drawable.vfx_blessing_seal),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            colorFilter = if (isVolteria) ColorFilter.tint(VfxPalette.IlsaCyan.copy(alpha = 0.28f), BlendMode.SrcAtop) else null,
            modifier = Modifier.fillMaxSize(0.84f).graphicsLayer {
                scaleX = scaleFactor
                scaleY = scaleFactor
                alpha = alphaFactor
                rotationZ = (pulse - 0.5f) * 4f
            }
        )
    }
}

@Composable
private fun PerkPrizeVerticalCard(
    tag: String,
    perk: JourneyPerk,
    bridgeNamePt: String,
    selected: Boolean,
    rotationYDeg: Float,
    canSelect: Boolean,
    isVolteria: Boolean,
    onSelect: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    val density = LocalDensity.current.density
    val color = perkAffinityColor(perk.affinity)
    val headline = remember(perk.id, bridgeNamePt) { perkHeadlineEffectPt(perk, bridgeNamePt) }
    val showBack = rotationYDeg > 90f
    val talkBack = remember(perk.id, bridgeNamePt, selected) { perkTalkBackDescriptionPt(perk, bridgeNamePt, selected) }

    if (showBack) {
        PerkCardBackFace(
            color = color,
            isVolteria = isVolteria,
            modifier = Modifier.fillMaxSize().graphicsLayer {
                rotationY = rotationYDeg - 180f
                cameraDistance = 14f * density
            }
        )
        return
    }

    val surfaceColor = if (selected) lerp(world.background, color, 0.24f) else world.surface.copy(alpha = 0.96f)
    val borderColor = if (selected) world.gold else color.copy(alpha = 0.72f)
    GameSurface(
        color = surfaceColor,
        shape = GameShapes.Card,
        border = BorderStroke(if (selected) 2.2.dp else 1.2.dp, borderColor),
        contentPadding = 6.dp,
        modifier = Modifier.fillMaxSize()
            .graphicsLayer {
                rotationY = rotationYDeg
                cameraDistance = 14f * density
            }
            .testTag("scene-option:$tag")
            .semantics {
                this.selected = selected
                contentDescription = talkBack
            }
            .clickable(enabled = canSelect, role = Role.RadioButton, onClick = onSelect)
    ) {
        Box(Modifier.fillMaxSize().journeyInlay(if (selected) world.gold else color, selected)) {
            if (selected) {
                Text(
                    "✓",
                    color = world.gold,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                    modifier = Modifier.align(Alignment.TopEnd).padding(2.dp)
                )
            }
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 3.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(top = 2.dp).drawWithCache {
                        val haloRadius = size.minDimension * 0.72f
                        val haloBrush = Brush.radialGradient(
                            listOf(
                                color.copy(alpha = if (selected) 0.44f else 0.24f),
                                Color.Transparent
                            ),
                            radius = haloRadius.coerceAtLeast(1f)
                        )
                        onDrawBehind { drawCircle(haloBrush, radius = haloRadius) }
                    }
                ) {
                    PerkEmblem(perk, 56.dp, Modifier.testTag("perk-emblem:${perk.emblemKey}"), describe = false)
                }

                WordSafeText(
                    perk.namePt,
                    color = if (selected) world.gold else color,
                    fontSize = 13.sp,
                    lineHeight = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    style = androidx.compose.ui.text.TextStyle(fontFamily = GameDisplayFont),
                    modifier = Modifier.fillMaxWidth()
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        perk.affinity.labelPt,
                        color = contentOn(color),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.background(color.copy(alpha = 0.88f), GameShapes.Button)
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                    if (perk.cooperative) {
                        WordSafeText(
                            "Só em cooperação",
                            color = world.onAccent,
                            fontSize = 8.5.sp,
                            lineHeight = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.background(world.gold, GameShapes.Button)
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                            textModifier = Modifier.testTag("scene-option-badge:$tag")
                        )
                    }
                }

                WordSafeText(
                    highlightHeadlineNumbers(headline, if (selected) world.gold else color),
                    color = world.text,
                    fontSize = 10.5.sp,
                    lineHeight = 13.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun PerkPrizeCompactRowCard(
    tag: String,
    perk: JourneyPerk,
    bridgeNamePt: String,
    selected: Boolean,
    rotationYDeg: Float,
    canSelect: Boolean,
    isVolteria: Boolean,
    onSelect: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    val density = LocalDensity.current.density
    val color = perkAffinityColor(perk.affinity)
    val headline = remember(perk.id, bridgeNamePt) { perkHeadlineEffectPt(perk, bridgeNamePt) }
    val showBack = rotationYDeg > 90f
    val talkBack = remember(perk.id, bridgeNamePt, selected) { perkTalkBackDescriptionPt(perk, bridgeNamePt, selected) }

    if (showBack) {
        PerkCardBackFace(
            color = color,
            isVolteria = isVolteria,
            modifier = Modifier.fillMaxWidth().height(84.dp).graphicsLayer {
                rotationY = rotationYDeg - 180f
                cameraDistance = 14f * density
            }
        )
        return
    }

    GameSurface(
        color = if (selected) lerp(world.background, color, 0.24f) else world.surface.copy(alpha = 0.96f),
        shape = GameShapes.Card,
        border = BorderStroke(if (selected) 2.2.dp else 1.2.dp, if (selected) world.gold else color.copy(alpha = 0.72f)),
        contentPadding = 8.dp,
        modifier = Modifier.fillMaxWidth().heightIn(min = 76.dp)
            .graphicsLayer {
                rotationY = rotationYDeg
                cameraDistance = 14f * density
            }
            .testTag("scene-option:$tag")
            .semantics {
                this.selected = selected
                contentDescription = talkBack
            }
            .clickable(enabled = canSelect, role = Role.RadioButton, onClick = onSelect)
    ) {
        Row(
            Modifier.fillMaxWidth().journeyInlay(if (selected) world.gold else color, selected),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.drawWithCache {
                    val haloRadius = size.minDimension * 0.72f
                    val haloBrush = Brush.radialGradient(
                        listOf(color.copy(alpha = if (selected) 0.44f else 0.24f), Color.Transparent),
                        radius = haloRadius.coerceAtLeast(1f)
                    )
                    onDrawBehind { drawCircle(haloBrush, radius = haloRadius) }
                }
            ) {
                PerkEmblem(perk, 54.dp, Modifier.testTag("perk-emblem:${perk.emblemKey}"), describe = false)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WordSafeText(
                        perk.namePt,
                        color = if (selected) world.gold else color,
                        fontSize = 15.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        style = androidx.compose.ui.text.TextStyle(fontFamily = GameDisplayFont),
                        modifier = Modifier.weight(1f)
                    )
                    if (selected) Text("✓", color = world.gold, fontWeight = FontWeight.Black, fontSize = 14.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        perk.affinity.labelPt,
                        color = contentOn(color),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.background(color.copy(alpha = 0.88f), GameShapes.Button)
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                    if (perk.cooperative) {
                        WordSafeText(
                            "Só em cooperação",
                            color = world.onAccent,
                            fontSize = 9.5.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.background(world.gold, GameShapes.Button)
                                .padding(horizontal = 5.dp, vertical = 1.dp),
                            textModifier = Modifier.testTag("scene-option-badge:$tag")
                        )
                    }
                }
                WordSafeText(
                    highlightHeadlineNumbers(headline, if (selected) world.gold else color),
                    color = world.text,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun PerkCardBackFace(color: Color, isVolteria: Boolean, modifier: Modifier = Modifier) {
    val world = LocalWorldVisualTheme.current
    val accent = if (isVolteria) VfxPalette.IlsaCyan else world.gold
    Box(
        modifier = modifier.clip(GameShapes.Card).background(world.background),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(world.assets.slatePanelRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Spacer(
            Modifier.fillMaxSize().drawWithCache {
                val c = Offset(size.width * 0.5f, size.height * 0.5f)
                val r = (size.minDimension * 0.62f).coerceAtLeast(1f)
                val halo = Brush.radialGradient(
                    listOf(color.copy(alpha = 0.32f), Color.Transparent),
                    center = c,
                    radius = r
                )
                onDrawBehind { drawCircle(halo, radius = r, center = c) }
            }
        )
        Image(
            painter = painterResource(world.assets.cardFrameRes),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )
        world.assets.cardFrameRimRes?.let { rimRes ->
            Image(
                painter = painterResource(rimRes),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                colorFilter = ColorFilter.tint(accent.copy(alpha = 0.72f), BlendMode.SrcIn),
                modifier = Modifier.fillMaxSize()
            )
        }
        Image(
            painter = painterResource(R.drawable.ic_role_bridge_painted),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(0.42f)
        )
    }
}
