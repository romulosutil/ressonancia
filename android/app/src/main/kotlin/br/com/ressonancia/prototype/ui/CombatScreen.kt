package br.com.ressonancia.prototype.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.IntOffset
import br.com.ressonancia.prototype.ui.diorama.DioramaSceneComposer
import br.com.ressonancia.prototype.ui.diorama.DioramaScenePlan
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.rules.ContextualHelpTopic
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.PlanAssistanceRules
import br.com.ressonancia.core.rules.CardActionEvaluation
import br.com.ressonancia.prototype.ExcludeDialogFromScrollCapture
import kotlin.math.roundToInt

@Composable
fun CombatScreen(
    uiState: RessonanciaUiState,
    viewModel: RessonanciaViewModel,
    onPlaySoundCue: (PlaybackSoundCue) -> Unit = {},
    sceneActive: Boolean = true
) {
    val actions = remember(viewModel) { LocalCombatActions(viewModel) }
    CombatScreen(uiState, actions, onPlaySoundCue, sceneActive = sceneActive, onEnemyEntranceShown = viewModel::consumeEnemyEntrance)
}

@Composable
fun CombatScreen(
    uiState: RessonanciaUiState,
    viewModel: CombatActions,
    onPlaySoundCue: (PlaybackSoundCue) -> Unit = {},
    remote: RemoteCombatContext? = null,
    sceneActive: Boolean = true,
    onEnemyEntranceShown: (String) -> Unit = {}
) {
    val reduced = battleMotionReduced(uiState.reducedMotionEnabled, systemAnimationsOff())
    val adventure = uiState.adventure ?: return
    val combat = adventure.activeCombat ?: return
    val world = LocalWorldVisualTheme.current
    val pendingPlayback = uiState.activeTurnResolutionModal
    val journeySceneId = adventure.journeySceneId()
    val scene = pendingPlayback?.presentationStartState ?: combat
    val backdropRes = world.assets.combatBackdropRes(scene.enemies, journeySceneId)
    val backdropLabel = world.assets.combatScenarioLabel(scene.enemies, journeySceneId)
    val sceneEnemyKinds = remember(scene.enemies) { scene.enemies.map { it.kind } }
    val dioramaPlan = remember(backdropRes, combat.combatId, sceneEnemyKinds) {
        DioramaSceneComposer.planFor(backdropRes, scene.enemies, combat.combatId)
    }
    val display = LocalConfiguration.current
    val backdropCamera = remember(pendingPlayback?.resultId) { mutableStateOf<() -> Offset>({ Offset.Zero }) }
    var groundBaseline by remember(combat.combatId, display.screenWidthDp, display.screenHeightDp, display.fontScale) { mutableFloatStateOf(0f) }

    Box(Modifier.fillMaxSize().background(world.background)) {
        BattleSceneBackdrop(backdropRes, backdropLabel, groundBaseline, Modifier.fillMaxSize(),
            world.assets.combatGroundFraction(backdropRes), reduced, dioramaPlan) { backdropCamera.value() }
        AnimatedContent(
            targetState = pendingPlayback?.resultId,
            transitionSpec = { combatPlaybackTransition(reduced) },
            label = "planning-replay"
        ) { playbackId ->
            val isCurrent = playbackId == pendingPlayback?.resultId
            val isInteractive = sceneActive && isCurrent
            var sceneState by remember { mutableStateOf(uiState) }
            if (isCurrent) SideEffect { sceneState = uiState }
            val visibleState = if (isCurrent) uiState else sceneState
            val turnResolution = visibleState.activeTurnResolutionModal
            Box(Modifier.fillMaxSize().departingScene(isInteractive)) {
                if (turnResolution != null) {
                    BattlePlaybackScreen(
                        result = turnResolution,
                        activeHeroId = visibleState.activeHumanPlannerHero(),
                        activeStepIndex = visibleState.activeTurnPlaybackStepIndex,
                        speedMultiplier = visibleState.playbackSpeedMultiplier,
                        reducedMotionEnabled = reduced,
                        onUpdateStepIndex = viewModel::updateTurnPlaybackStepIndex,
                        onToggleSpeedMultiplier = viewModel::setPlaybackSpeedMultiplier,
                        onSkipToEnd = viewModel::skipTurnPlaybackToEnd,
                        onPlaySoundCue = onPlaySoundCue,
                        onContinue = viewModel::dismissTurnResolutionModal,
                        onConnection = remote?.onConnection,
                        publicPartnerHand = remote?.playbackPartnerHand,
                        journeySceneId = journeySceneId,
                        sharedBackdrop = true,
                        dioramaPlanOverride = dioramaPlan,
                        onBackdropCamera = { backdropCamera.value = it },
                        playbackActive = isInteractive
                    )
                } else {
                    CombatPlanningScreen(visibleState, viewModel, onPlaySoundCue, remote, onEnemyEntranceShown,
                        reduced, isInteractive, dioramaPlan) { if (isInteractive && groundBaseline == 0f && it > 0f) groundBaseline = it }
                }
            }
        }
    }
}

internal fun combatPlaybackTransition(reduced: Boolean): ContentTransform =
    if (reduced) ContentTransform(EnterTransition.None, ExitTransition.None, sizeTransform = null)
    else ContentTransform(
        targetContentEnter = fadeIn(tween(180)),
        initialContentExit = fadeOut(tween(150)),
        targetContentZIndex = 1f,
        sizeTransform = null
    )

@Composable
private fun CombatPlanningScreen(
    uiState: RessonanciaUiState,
    viewModel: CombatActions,
    onPlaySoundCue: (PlaybackSoundCue) -> Unit,
    remote: RemoteCombatContext?,
    onEnemyEntranceShown: (String) -> Unit,
    reduced: Boolean,
    sceneActive: Boolean,
    dioramaPlan: DioramaScenePlan?,
    onGroundBaseline: (Float) -> Unit
) {
    val world = LocalWorldVisualTheme.current
    val adventure = uiState.adventure ?: return
    val combat = adventure.activeCombat ?: return
    // Numbers shown in combat come from this combat's own ruleset (a T.1 save keeps T.1 texts).
    val rules = RulesetCatalogue.configFor(combat)
    val activeHeroId = uiState.activeHumanPlannerHero()
    val journeySceneId = adventure.journeySceneId()
    val activeHero = combat.hero(activeHeroId)
    val partnerHeroId = activeHeroId.partner()
    val partnerPublic = remember(combat, activeHeroId) {
        remote?.data?.partner ?: combat.publicPartnerStateFor(activeHeroId)
    }
    val currentPlan = combat.planFor(activeHeroId)
    val ready = activeHero.ultimateState == UltimateState.READY
    val bothReady = ready && combat.hero(partnerHeroId).ultimateState == UltimateState.READY
    val battleSfx = LocalBattleSfx.current
    var lastReadyCue by remember(combat.combatId, activeHeroId) { mutableIntStateOf(0) }
    LaunchedEffect(ready, bothReady, sceneActive) {
        if (!sceneActive) return@LaunchedEffect
        val cue = if (bothReady) 2 else if (ready) 1 else 0
        if (cue > lastReadyCue) {
            battleSfx(BattleSound(BattleSoundKind.READY,
                if (bothReady) BattleSignature.DUET else heroSignature(activeHeroId),
                if (bothReady) CardRank.GOLD else CardRank.SILVER))
        }
        lastReadyCue = cue
    }
    val planPreview = remember(combat, currentPlan) {
        remote?.data?.preview ?: GameEngine.preview(combat, currentPlan)
    }
    val cardEvaluationCache = remember(combat, activeHeroId, currentPlan, remote?.data) {
        CombatCardEvaluationCache { stack ->
            remote?.data?.cardEvaluations?.firstOrNull {
                stack.containsPhysicalId(it.physicalCardId)
            } ?: if (remote == null) PlanAssistanceRules.evaluateCardOptions(
                combat,
                activeHeroId,
                currentPlan,
                stack,
                replacePaidMoveSlot = false
            ) else error("Servidor não enviou as opções desta carta.")
        }
    }
    fun cardOptions(stack: HandStack): CardActionEvaluation = cardEvaluationCache.get(stack)

    // The engine's own-plan projection gives immediate hand movement/fusion feedback.
    // Enemy HP and the committed state stay unchanged until Lutar.
    val planningHand = planPreview.simulatedHandAfterPlan
    fun planningStack(id: String) = planningHand.firstOrNull { it.containsPhysicalId(id) }
        ?: activeHero.findStackByPhysicalId(id)
    var selectedPhysicalCardId by remember(combat.turnNumber, activeHeroId) { mutableStateOf<String?>(null) }
    var showFullCardDetails by remember(combat.turnNumber, activeHeroId) { mutableStateOf(false) }
    val inspectedCardIndex = selectedPhysicalCardId?.let { id ->
        planningHand.indexOfFirst { it.containsPhysicalId(id) }.takeIf { it >= 0 }
    }

    val mergeOpportunities = remember(combat, activeHeroId, currentPlan) {
        remote?.data?.mergeOpportunities ?: PlanAssistanceRules.findMergeOpportunitiesInHand(combat, activeHeroId, currentPlan)
    }
    val mergeIndices = remember(mergeOpportunities, planningHand) {
        val ids = mergeOpportunities.flatMap { listOfNotNull(it.originPhysicalCardId, it.anchorPhysicalCardId) }.toSet()
        planningHand.mapIndexedNotNull { idx, stack ->
            if (ids.any { stack.containsPhysicalId(it) }) idx else null
        }.toSet()
    }
    // Journey (0.3.0): cards the partner armed (status on the field + the engine preview's own bonus). Empty in T.1/T.2 and remote rooms.
    val synergyHints = if (adventure.journey != null && remote == null) remember(combat, currentPlan, planningHand) {
        journeySynergyHints(combat, activeHeroId, planningHand) { cardOptions(it) }
    } else emptyMap()
    var showUltimateModal by remember(combat.turnNumber, activeHeroId) { mutableStateOf(false) }
    var showPlanReviewModal by remember(combat.turnNumber, activeHeroId) { mutableStateOf(false) }
    var showPartnerPanelExpanded by remember { mutableStateOf(false) }
    var showPingsModal by remember { mutableStateOf(false) }
    var showCombatOptionsModal by remember { mutableStateOf(false) }
    var confirmRestartAdventure by remember { mutableStateOf(false) }
    var showGameplayGuide by remember { mutableStateOf(false) }
    var activeHelpTopic by remember { mutableStateOf<ContextualHelpTopic?>(null) }
    // The Rede meter opens the help on its own tab (Sobrecarga, 0.6.0 Etapa 4).
    var helpOnOverload by remember { mutableStateOf(false) }
    var showLastTurnHistoryModal by remember { mutableStateOf(false) }
    val dragSession = remember { CombatDragSessionState() }
    LaunchedEffect(combat.turnNumber, activeHeroId) {
        dragSession.clear()
    }
    LaunchedEffect(planningHand) {
        dragSession.clearDragIfMissing(planningHand)
    }
    LaunchedEffect(combat, currentPlan) {
        if (dragSession.cardDrag != null) {
            dragSession.cardDrag = null
        }
    }
    var movePlacement by remember(combat.turnNumber, activeHeroId) { mutableStateOf<CombatMovePlacement?>(null) }
    var targetSlot by remember(combat.turnNumber, activeHeroId) { mutableStateOf<Int?>(null) }
    val dragHitSlopPx = with(LocalDensity.current) { 26.dp.toPx() }
    val draggedPhysicalId = dragSession.draggedPhysicalId
    val draggedStack = draggedPhysicalId?.let { id -> planningStack(id) }
    val highlightedStack = draggedStack ?: selectedPhysicalCardId?.let(::planningStack)
    val partnerArmed = highlightedStack != null && (highlightedStack.primaryPhysicalId in synergyHints ||
        highlightedStack.cardType == CardType.BRIDGE && highlightedStack.members.any { it.owner == partnerHeroId })
    val draggedElement = draggedStack?.let {
        when {
            it.cardType == CardType.BRIDGE -> world.gold
            activeHeroId == HeroId.RHEN -> Color(0xFFFF9746)
            else -> Color(0xFF83EBFF)
        }
    }
    val draggedOptions = remember(cardEvaluationCache, draggedStack) {
        draggedStack?.let(cardEvaluationCache::get)
    }
    val highlightedOptions = remember(cardEvaluationCache, highlightedStack) {
        highlightedStack?.let(cardEvaluationCache::get)
    }
    val validDragDestinations = remember(combat, currentPlan, draggedStack, draggedOptions, activeHeroId, rules) {
        if (draggedStack == null || draggedOptions == null) null
        else buildSet<CombatDropDestination> {
            for (enemy in combat.enemies) {
                if (!enemy.isAlive) continue
                val dest = CombatDropDestination.Enemy(enemy.instanceId)
                if (legalCombatDragChoices(draggedStack, draggedOptions, dest, currentPlan, activeHeroId, rules).isNotEmpty()) add(dest)
            }
            if (legalCombatDragChoices(draggedStack, draggedOptions, CombatDropDestination.Self, currentPlan, activeHeroId, rules).isNotEmpty()) {
                add(CombatDropDestination.Self)
            }
            if (legalCombatDragChoices(draggedStack, draggedOptions, CombatDropDestination.Partner, currentPlan, activeHeroId, rules).isNotEmpty()) {
                add(CombatDropDestination.Partner)
            }
        }
    }
    val enemyOrder = remember(combat.enemies) { enemyPaintOrder(combat.enemies) }
    val hoveredDrop by remember(dragSession, planningHand, enemyOrder, dragHitSlopPx, validDragDestinations) {
        derivedStateOf {
            dragSession.cardDrag?.let { drag ->
                dragSession.resolveDropDestination(
                    drag = drag,
                    planningHand = planningHand,
                    enemyPaintOrder = enemyOrder,
                    hitSlopPx = dragHitSlopPx,
                    validDragDestinations = validDragDestinations
                )
            }
        }
    }
    val hoverValid by remember(draggedStack, draggedOptions, currentPlan, activeHeroId, rules, dragSession, planningHand, enemyOrder, dragHitSlopPx, validDragDestinations) {
        derivedStateOf {
            hoveredDrop?.let { drop ->
                draggedStack?.let { stack -> draggedOptions?.let { options ->
                    legalCombatDragChoices(stack, options, drop, currentPlan, activeHeroId, rules).isNotEmpty()
                } }
            } == true
        }
    }
    val selectableEnemyIds = remember(combat, currentPlan, highlightedStack, highlightedOptions, activeHeroId, rules) {
        if (highlightedStack == null || highlightedOptions == null) emptySet()
        else highlightedOptions.enemyTargetPreviews.mapNotNull { preview ->
            val target = CombatDropDestination.Enemy(preview.enemyId)
            preview.enemyId.takeIf {
                legalCombatDragChoices(highlightedStack, highlightedOptions, target, currentPlan, activeHeroId, rules).isNotEmpty()
            }
        }.toSet()
    }
    val selectableHeroIds = remember(combat, currentPlan, highlightedStack, highlightedOptions, activeHeroId, rules) {
        if (highlightedStack == null || highlightedOptions == null) emptySet()
        else listOf(activeHeroId, partnerHeroId).filter { hero ->
            legalCombatDragChoices(
                highlightedStack,
                highlightedOptions,
                if (hero == activeHeroId) CombatDropDestination.Self else CombatDropDestination.Partner,
                currentPlan,
                activeHeroId,
                rules
            ).isNotEmpty()
        }.toSet()
    }

    // 1. In Local Duo mode, if awaitingPassDeviceScreen is true and combat is in PLANNING, show PassDeviceScreen
    if (adventure.mode == GameMode.LOCAL_DUO &&
        combat.phase == CombatPhase.PLANNING &&
        combat.awaitingPassDeviceScreen
    ) {
        val partnerFallen = combat.hero(partnerHeroId).isFallen
        val skippedNote = if (partnerFallen) {
            "${partnerHeroId.displayName} caiu. ${activeHeroId.displayName} ainda pode lutar pela dupla."
        } else {
            null
        }
        PassDeviceScreen(
            nextHero = activeHeroId,
            titlePt = "Passe o aparelho",
            subtitlePt = "Turno ${combat.turnNumber} · ${combat.initiative.displayName} age primeiro. Sua vez de preparar a jogada; a escolha da outra pessoa fica em segredo.",
            skippedFallenHeroNotePt = skippedNote,
            onReadyClick = {
                onPlaySoundCue(PlaybackSoundCue.CONFIRM)
                viewModel.unlockDuoCombatPassScreen()
            }
        )
        return
    }

    val newEncounter = remember(combat.combatId, combat.attemptId) {
        remote == null && combat.turnNumber == 1 && uiState.pendingEnemyEntranceAttemptId == combat.attemptId
    }
    LaunchedEffect(combat.combatId, combat.attemptId, newEncounter) {
        if (newEncounter) onEnemyEntranceShown(combat.attemptId)
    }
    val backgroundRes = remember(combat.enemies, world.assets, journeySceneId) {
        world.assets.combatBackdropRes(combat.enemies, journeySceneId)
    }
    val scenarioLabelPt = remember(combat.enemies, world.assets, journeySceneId) {
        world.assets.combatScenarioLabel(combat.enemies, journeySceneId)
    }

    fun executeDragChoice(command: CombatDragCommand, physicalId: String): Boolean {
        if (remote != null && !remote.canEdit && command !is CombatDragCommand.OpenDetails) return false
        var accepted = false
        when (command) {
            is CombatDragCommand.PlaceMove -> {
                selectedPhysicalCardId = physicalId
                movePlacement = CombatMovePlacement(physicalId, command.verb, command.slotIndex)
                targetSlot = null
                showFullCardDetails = false
            }
            is CombatDragCommand.ChooseTarget -> {
                selectedPhysicalCardId = physicalId
                targetSlot = command.slotIndex
                movePlacement = null
                showFullCardDetails = false
            }
            is CombatDragCommand.OpenDetails -> {
                selectedPhysicalCardId = physicalId
                targetSlot = command.slotIndex ?: targetSlot
                showFullCardDetails = true
            }
            is CombatDragCommand.Plan -> {
                val action = command.action
                val result = when {
                    action.verb == ActionVerb.FREE_MOVE -> {
                        val target = (action.target as ActionTarget.MoveDestination).moveTarget
                        viewModel.setFreeMoveAction(target, physicalId)
                    }
                    (command.slotIndex ?: targetSlot) != null && (command.slotIndex ?: targetSlot)!! >= 0 ->
                        viewModel.setPlannedActionInSlot((command.slotIndex ?: targetSlot)!!, action)
                    else -> viewModel.setPlannedActionInFirstAvailablePaidSlot(action)
                }
                accepted = result.isValid
                if (result.isValid) {
                    selectedPhysicalCardId = null
                    movePlacement = null
                    targetSlot = null
                }
                if (result.isValid) onPlaySoundCue(
                    when (action.verb) {
                        ActionVerb.FREE_MOVE, ActionVerb.PAID_MOVE -> PlaybackSoundCue.MERGE
                        ActionVerb.BRIDGE -> PlaybackSoundCue.BRIDGE
                        else -> PlaybackSoundCue.CONFIRM
                    }
                )
            }
        }
        return accepted
    }

    fun chooseQuickTarget(destination: CombatDropDestination) {
        val id = selectedPhysicalCardId ?: run {
            if (destination is CombatDropDestination.Slot) {
                targetSlot = destination.index
                movePlacement = null
            }
            return
        }
        val stack = planningStack(id) ?: return
        val options = cardOptions(stack)
        val choices = directCombatDragChoices(legalCombatDragChoices(stack, options, destination, currentPlan, activeHeroId, rules), destination, options)
        when (choices.size) {
            1 -> {
                executeDragChoice(choices.first().command, id)
            }
            0 -> Unit
            else -> { selectedPhysicalCardId = id; targetSlot = null }
        }
    }

    fun placeMove(target: MoveTarget) {
        val placement = movePlacement ?: return
        val stack = planningStack(placement.physicalId) ?: return
        val options = cardOptions(stack)
        val legal = if (placement.verb == ActionVerb.PAID_MOVE) paidDestinations(options) else options.moveDestinations
        if (legal.none { it.moveTarget == target }) return
        executeDragChoice(CombatDragCommand.Plan(PlannedAction(placement.verb, placement.physicalId,
            ActionTarget.MoveDestination(target)), placement.slotIndex), placement.physicalId)
    }
    fun selectHandCard(index: Int) {
        val id = planningHand[index].primaryPhysicalId
        val placement = movePlacement
        if (placement != null && id != placement.physicalId) {
            placeMove(MoveTarget.AfterAnchor(id))
        } else {
            val chosenSlot = targetSlot
            selectedPhysicalCardId = id.takeUnless { it == selectedPhysicalCardId }
            movePlacement = null
            if (selectedPhysicalCardId == null) targetSlot = null
            showFullCardDetails = false
            onPlaySoundCue(PlaybackSoundCue.SELECT)
            if (selectedPhysicalCardId != null && chosenSlot != null) {
                chooseQuickTarget(CombatDropDestination.Slot(chosenSlot))
            }
        }
    }
    BackHandler(enabled = sceneActive && (movePlacement != null || targetSlot != null || selectedPhysicalCardId != null)) {
        movePlacement = null
        targetSlot = null
        selectedPhysicalCardId = null
        showFullCardDetails = false
    }
    val placementOptions = remember(cardEvaluationCache, movePlacement, planningHand) {
        movePlacement?.let { placement ->
            planningStack(placement.physicalId)?.let {
                val options = cardOptions(it)
                if (placement.verb == ActionVerb.PAID_MOVE) paidDestinations(options) else options.moveDestinations
            }
        }.orEmpty()
    }

    val arenaMotionRunning = sceneActive && !showLastTurnHistoryModal && !showCombatOptionsModal && !showFullCardDetails &&
        !showPlanReviewModal && !showUltimateModal && !showGameplayGuide && !showPartnerPanelExpanded && !showPingsModal
    Box(Modifier.fillMaxSize()) {
        // Subtle top and bottom gradient overlays for text readability (§7)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            world.background.copy(alpha = .15f),
                            world.background.copy(alpha = .02f),
                            world.background.copy(alpha = .25f),
                            world.background.copy(alpha = .95f)
                        )
                    )
                )
        )
        // Second phase of a boss: a persistent warm grade over the whole screen (no edges: it is full-screen).
        PhaseWarmGrade(combat.enemies.any { it.isAlive && it.isPhase2 }, Modifier.fillMaxSize(), phaseGradeTintOf(combat.enemies))

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // --- TOP SECTION: Enemies, Intentions, Turn & Quick Controls ---
            // 0.5.1: in a boss fight the boss bar is the header row itself, so the boss stands on the whole stage (2 dp to the stage).
            val boss = bossOf(combat.enemies) { world.assets.enemyVisualSpec(it) }
            Column(
                modifier = Modifier
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(if (boss != null) 2.dp else 6.dp)
            ) {
                TopCombatHeaderBar(
                    combat = combat,
                    activeHeroId = activeHeroId,
                    mode = adventure.mode,
                    accessibleListMode = uiState.accessibleHandListMode,
                    onToggleHandMode = { viewModel.setAccessibleHandListMode(!uiState.accessibleHandListMode) },
                    scenarioLabelPt = scenarioLabelPt,
                    soundEffectsEnabled = uiState.soundEffectsEnabled,
                    onToggleSound = {
                        val next = !uiState.soundEffectsEnabled
                        viewModel.setSoundEffectsEnabled(next)
                        if (next) onPlaySoundCue(PlaybackSoundCue.SELECT)
                    },
                    onOpenHelp = {
                        onPlaySoundCue(PlaybackSoundCue.SELECT)
                        showGameplayGuide = true
                    },
                    onOpenPings = {
                        onPlaySoundCue(PlaybackSoundCue.SELECT)
                        showPingsModal = true
                    },
                    currentPlan = currentPlan,
                    canFreeMove = !activeHero.hasSootCurrentTurn,
                    onFreeMove = {
                        if (currentPlan.freeMove != null) viewModel.clearFreeMoveAction()
                        else chooseQuickTarget(CombatDropDestination.Slot(-1))
                    },
                    networkLabel = remote?.let { "Sala ${it.code} · ${it.status}" },
                    journeyBadge = if (adventure.journey != null && remote == null) { modifier, compact -> JourneyCombatBadge(adventure, modifier, compact) } else null,
                    journeyActLabel = if (adventure.journey != null && remote == null) journeyActHeaderPt(adventure) else null,
                    boss = boss,
                    bossFrostTurnsLeft = boss?.let { enemyFrostTurnsLeft(combat, it) },
                    onBossClick = boss?.let { b -> { chooseQuickTarget(CombatDropDestination.Enemy(b.instanceId)) } },
                    onOpenOptions = {
                        onPlaySoundCue(PlaybackSoundCue.SELECT)
                        if (remote != null) remote.onConnection() else showCombatOptionsModal = true
                    }
                )
                // Sobrecarga (W-1): the public Rede meter, only in a fight with the era rule.
                GridMeterStrip(combat, rules, onOpenHelp = {
                    onPlaySoundCue(PlaybackSoundCue.SELECT)
                    helpOnOverload = true
                    activeHelpTopic = ContextualHelpTopic.INTENCOES
                })

                BattlefieldStage(
                    state = combat,
                    activeHeroId = activeHeroId,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    reducedMotionEnabled = reduced,
                    bossBarInStage = false,
                    motionRunning = arenaMotionRunning,
                    onGroundBaseline = onGroundBaseline,
                    ambient = world.assets.ambientParticleStyle(backgroundRes),
                    backdropRes = backgroundRes, dioramaPlan = dioramaPlan, draggedElement = draggedElement, partnerArmed = partnerArmed,
                    playEnemyArrival = newEncounter && boss == null,
                    onEnemyBounds = { id, bounds -> dragSession.targetBounds["enemy:$id"] = bounds },
                    highlightedEnemyId = (hoveredDrop as? CombatDropDestination.Enemy)?.instanceId,
                    isValidHover = hoverValid,
                    highlightedHeroId = when (hoveredDrop) {
                        CombatDropDestination.Self -> activeHeroId
                        CombatDropDestination.Partner -> partnerHeroId
                        else -> null
                    },
                    selectableEnemyIds = selectableEnemyIds,
                    selectableHeroIds = selectableHeroIds,
                    onHeroBounds = { key, bounds ->
                        val padV = 14f * (bounds.height / 48f).coerceAtLeast(1f)
                        dragSession.targetBounds[key] = Rect(bounds.left, bounds.top - padV, bounds.right, bounds.bottom + padV * 0.5f)
                    },
                    onArenaBounds = { bounds -> dragSession.targetBounds["arena"] = bounds },
                    onEnemyClick = { chooseQuickTarget(CombatDropDestination.Enemy(it)) },
                    onHeroClick = { id ->
                        if (selectedPhysicalCardId != null) chooseQuickTarget(if (id == activeHeroId) CombatDropDestination.Self else CombatDropDestination.Partner)
                        else if (id != activeHeroId) showPartnerPanelExpanded = !showPartnerPanelExpanded
                    }
                )

                // Toast / Feedback Banner if any
                if (uiState.statusToastMessage != null) {
                    GameSurface(
                        color = world.dangerSurface,
                        shape = GameShapes.Panel,
                        border = BorderStroke(1.dp, world.secondary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("status-toast")
                            // Rejections are announced at once; dismissal stays manual (no auto-timeout) via a >=48 dp target.
                            .semantics { liveRegion = LiveRegionMode.Assertive }
                            .clickable(onClickLabel = "Fechar aviso", role = Role.Button) { viewModel.clearToast() }
                    ) {
                        Row(
                            modifier = Modifier.heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = uiState.statusToastMessage,
                                color = world.text,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                            Text("×", color = world.muted, fontSize = 18.sp, modifier = Modifier.padding(end = 12.dp))
                        }
                    }
                }
            }

            // --- BOTTOM SECTION: Next Step Guidance, Interactive Plan Strip, Heroes Status, 6-Card Fan, U & Confirm ---
            Column(
                modifier = Modifier
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Fixed-height toolbar: selecting a card never moves the hand under the finger.
                Box(Modifier.fillMaxWidth().height(maxOf(56.dp, 48.dp * LocalDensity.current.fontScale)).testTag("plan-controls")) {
                    val rawStack = selectedPhysicalCardId?.let { activeHero.findStackByPhysicalId(it) }
                    val projected = selectedPhysicalCardId?.let { id ->
                        planPreview.simulatedHandAfterPlan.firstOrNull { it.containsPhysicalId(id) }
                    } ?: rawStack
                    val tip = nextCombatTip(uiState)
                    if (projected != null) {
                        val options = cardOptions(projected)
                        QuickCardSelection(
                            stack = projected,
                            rules = rules,
                            options = options,
                            contextualTip = {
                                FirstMatchTipPrompt(nextCombatTip(uiState, projected)?.takeIf { it != tip }, viewModel::acknowledgeFirstMatchTip,
                                    viewModel::dismissFirstMatchTips, compact = true)
                            },
                            onMoveBounds = { dragSession.targetBounds["slot:-1"] = it },
                            onDetails = { showFullCardDetails = true },
                            onCancel = { selectedPhysicalCardId = null; movePlacement = null; targetSlot = null },
                            placementActive = movePlacement != null,
                            pendingPaidSlot = targetSlot?.takeIf { it >= 0 },
                            placementCost = movePlacement?.let { if (it.verb == ActionVerb.FREE_MOVE) "grátis" else "1 ação" },
                            onMove = if (movePlacement == null && (options.canFreeMove || options.canPaidMove)) {
                                {
                                    val verb = if (options.canFreeMove) ActionVerb.FREE_MOVE else ActionVerb.PAID_MOVE
                                    executeDragChoice(CombatDragCommand.PlaceMove(verb), projected.primaryPhysicalId)
                                }
                            } else null
                        )
                    } else Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            if (tip != null && targetSlot == null) {
                                FirstMatchTipPrompt(tip, viewModel::acknowledgeFirstMatchTip, viewModel::dismissFirstMatchTips)
                            } else if (targetSlot != null && !activeHero.isFallen && (remote?.canEdit ?: true)) {
                                Text(when (val slot = targetSlot) {
                                    -1 -> "Mover grátis · escolha uma carta"
                                    else -> "Ação ${(slot ?: 0) + 1} · escolha uma carta"
                                }, color = world.accent, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (targetSlot != null) TextButton(onClick = { targetSlot = null }) { Text("Cancelar", fontSize = 13.sp) }

                    }
                }
                CompactPlanQueue(
                    combat = combat, hero = activeHero, plan = currentPlan, reducedMotion = reduced,
                    onMove = { chooseQuickTarget(CombatDropDestination.Slot(-1)) },
                    onClearMove = { viewModel.clearFreeMoveAction() },
                    onClearSlot = { viewModel.clearPaidSlot(it) },
                    onMoveBounds = { dragSession.targetBounds["slot:-1"] = it }
                )

                // Hand: Overlapping 6-Card Fan (or Accessible List if toggled)
                if (activeHero.isFallen) {
                    FallenHeroCombatBanner(
                        heroId = activeHeroId,
                        isSoloMode = adventure.mode == GameMode.SOLO_BOT,
                        onPassForBotToAct = {
                            onPlaySoundCue(PlaybackSoundCue.CONFIRM)
                            viewModel.passTurnWhenHumanFallenInSolo()
                        },
                        onRetryFight = {
                            onPlaySoundCue(PlaybackSoundCue.CONFIRM)
                            viewModel.retryCurrentFightWithFullHp()
                        }
                    )
                } else if (uiState.accessibleHandListMode && movePlacement == null) {
                    AccessibleHandListSection(
                        hand = planningHand,
                        rules = rules,
                        currentPlan = currentPlan,
                        mergeIndices = mergeIndices,
                        onCardClick = ::selectHandCard,
                        synergyHints = synergyHints
                    )
                } else {
                    Box(modifier = Modifier.testTag("combat-hand").onGloballyPositioned { dragSession.targetBounds["hand"] = it.boundsInRoot() }) {
                        OverlappingSixCardFanHand(
                            hand = planningHand,
                            rules = rules,
                            currentPlan = currentPlan,
                            mergeIndices = mergeIndices,
                            selectedCardIndex = inspectedCardIndex,
                            reducedMotionEnabled = reduced,
                            motionRunning = arenaMotionRunning,
                            draggedPhysicalId = draggedPhysicalId,
                            hovered = hoveredDrop,
                            hoverValid = hoverValid,
                            onCardBounds = { id, bounds -> dragSession.cardBounds[id] = bounds },
                            onDragStart = { id, bounds, pointer ->
                                // A fresh gesture never inherits an unfinished target/slot.
                                targetSlot = null
                                movePlacement = null
                                selectedPhysicalCardId = null
                                showFullCardDetails = false
                                dragSession.startDrag(id, bounds, pointer)
                                onPlaySoundCue(PlaybackSoundCue.SELECT)
                            },
                            onDragDelta = { id, pointer, timeMs ->
                                dragSession.updateDrag(id, pointer, timeMs)
                            },
                            onDragEnd = { id ->
                                val activeDrag = dragSession.cardDrag?.takeIf { it.physicalId == id }
                                if (activeDrag != null) {
                                    var destinationPoint = activeDrag.sourceBounds.topLeft
                                    var accepted = false
                                    val target = dragSession.resolveDropDestination(
                                        drag = activeDrag,
                                        planningHand = planningHand,
                                        enemyPaintOrder = enemyOrder,
                                        hitSlopPx = dragHitSlopPx,
                                        validDragDestinations = validDragDestinations
                                    )
                                    val stack = planningStack(id)
                                    val options = stack?.let(::cardOptions)
                                    if (stack != null && options != null) {
                                        val choices = directCombatDragChoices(legalCombatDragChoices(stack, options, target, currentPlan, activeHeroId, rules), target, options)
                                        when (choices.size) {
                                            1 -> {
                                                val command = choices.first().command
                                                accepted = executeDragChoice(command, id)
                                                if (accepted && command is CombatDragCommand.Plan) {
                                                    val slot = if (command.action.verb == ActionVerb.FREE_MOVE) -1
                                                        else command.slotIndex ?: currentPlan.normalizedPaidActions().indexOfFirst { it.verb == ActionVerb.PASS }
                                                    dragSession.targetBounds["slot:$slot"]?.let { bounds ->
                                                        destinationPoint = bounds.center - Offset(activeDrag.sourceBounds.width / 2, activeDrag.sourceBounds.height / 2)
                                                    }
                                                }
                                            }
                                            0 -> Unit
                                            else -> { selectedPhysicalCardId = id; targetSlot = null }
                                        }
                                    }
                                    dragSession.finishDrag(activeDrag, destinationPoint, accepted)
                                } else {
                                    dragSession.cardDrag = null
                                }
                            },
                            onDragCancel = {
                                dragSession.cancelDrag()
                            },
                            onCardClick = ::selectHandCard,
                            movePlacement = movePlacement,
                            moveOptions = placementOptions,
                            onPlaceMove = ::placeMove,
                            synergyHints = synergyHints
                        )
                    }
                }

            }

            if (!activeHero.isFallen || remote != null) {
                BottomCombatActionBar(
                    rules = rules,
                    interactionEnabled = remote?.canEdit ?: true,
                    waitingLabel = remote?.takeIf { !it.canEdit }?.let { it.waitingLabel ?: it.status },
                    activeHero = activeHero,
                    reducedMotion = reduced,
                    motionRunning = arenaMotionRunning,
                    partnerUltimateReady = bothReady,
                    choosingPlacement = movePlacement != null || targetSlot != null || selectedPhysicalCardId != null,
                    currentPlan = currentPlan,
                    onUltimateClick = {
                        onPlaySoundCue(PlaybackSoundCue.SELECT)
                        showUltimateModal = true
                    },
                    onReviewClick = {
                        onPlaySoundCue(PlaybackSoundCue.SELECT)
                        showPlanReviewModal = true
                    },
                    onDirectConfirmClick = {
                        onPlaySoundCue(PlaybackSoundCue.CONFIRM)
                        viewModel.confirmActiveHeroPlan()
                    }
                )
            }
        }

        // The original card stays in its logical hand position while this visual copy follows
        // the finger above every HUD layer. The engine is only called after a legal drop.
        CombatDragOverlay(
            dragSession = dragSession,
            combat = combat,
            activeHeroId = activeHeroId,
            partnerHeroId = partnerHeroId,
            rules = rules,
            planningHand = planningHand,
            planningStack = ::planningStack,
            hoveredDrop = hoveredDrop,
            hoverValid = hoverValid,
            draggedOptions = draggedOptions,
            reduced = reduced,
            arenaMotionRunning = arenaMotionRunning,
            modifier = Modifier.matchParentSize()
        )

        if (showPartnerPanelExpanded) Dialog(onDismissRequest = { showPartnerPanelExpanded = false }) {
            ExcludeDialogFromScrollCapture()
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                PartnerPublicHandPanel(partnerPublic, rules) { showPartnerPanelExpanded = false }
                if (uiState.lastCompletedTurnResult != null) TextButton(onClick = {
                    showPartnerPanelExpanded = false
                    showLastTurnHistoryModal = true
                }) { Text("Rever último turno") }
            }
        }

        // --- MODALS & OVERLAYS ---

        // 1. Expanded Card Reader & Streamlined Verb/Target/Merge Modal
        val currentInspectedIdx = inspectedCardIndex
        if (showFullCardDetails && currentInspectedIdx != null && currentInspectedIdx in planningHand.indices) {
            ExpandedCardDetailModal(
                interactionEnabled = remote?.canEdit ?: true,
                evaluationOverride = remote?.let { cardOptions(planningHand[currentInspectedIdx]) },
                combat = combat,
                activeHero = activeHero.copy(hand = planningHand),
                partnerPublic = partnerPublic,
                currentPlan = currentPlan,
                onRequestMovePlacement = { verb, id ->
                    executeDragChoice(CombatDragCommand.PlaceMove(verb,
                        if (verb == ActionVerb.PAID_MOVE) targetSlot else null), id)
                },
                cardIndex = currentInspectedIdx,
                onNavigateCard = { newIdx ->
                    if (newIdx in planningHand.indices) {
                        onPlaySoundCue(PlaybackSoundCue.SELECT)
                        selectedPhysicalCardId = planningHand[newIdx].primaryPhysicalId
                    }
                },
                onChooseAction = { plannedAction ->
                    val res = targetSlot?.takeIf { it >= 0 }?.let {
                        viewModel.setPlannedActionInSlot(it, plannedAction)
                    } ?: viewModel.setPlannedActionInFirstAvailablePaidSlot(plannedAction)
                    if (res.isValid) {
                        val cue = when (plannedAction.verb) {
                            ActionVerb.BRIDGE -> PlaybackSoundCue.BRIDGE
                            ActionVerb.PAID_MOVE -> PlaybackSoundCue.MERGE
                            ActionVerb.ULTIMATE -> PlaybackSoundCue.ULTIMATE_RESONANCE
                            else -> PlaybackSoundCue.CONFIRM
                        }
                        onPlaySoundCue(cue)
                        selectedPhysicalCardId = null
                        targetSlot = null
                        showFullCardDetails = false
                    }
                },
                onUndoCardChoice = { physicalCardId ->
                    onPlaySoundCue(PlaybackSoundCue.SELECT)
                    viewModel.removeCardFromPlan(physicalCardId)
                },
                onToggleFreeDiscard = { physicalCardId ->
                    onPlaySoundCue(PlaybackSoundCue.SELECT)
                    viewModel.toggleFreeDiscardCard(physicalCardId)
                },
                onDismiss = { showFullCardDetails = false }
            )
        }

        // 2. Supremo (Slot U) Inspection & Selection Modal
        if (showUltimateModal) {
            UltimateDetailModal(
                combat = combat,
                activeHero = activeHero,
                partnerPublic = partnerPublic,
                currentPlan = currentPlan,
                onChooseUltimate = { targetEnemyId ->
                    val res = viewModel.setPlannedActionInFirstAvailablePaidSlot(
                        PlannedAction(
                            verb = ActionVerb.ULTIMATE,
                            originPhysicalCardId = null,
                            target = ActionTarget.EnemyTarget(targetEnemyId)
                        )
                    )
                    if (res.isValid) {
                        onPlaySoundCue(PlaybackSoundCue.ULTIMATE_RESONANCE)
                        showUltimateModal = false
                    }
                },
                onUndoUltimate = {
                    onPlaySoundCue(PlaybackSoundCue.SELECT)
                    val slotIdx = currentPlan.normalizedPaidActions().indexOfFirst { it.verb == ActionVerb.ULTIMATE }
                    if (slotIdx != -1) viewModel.clearPaidSlot(slotIdx)
                    showUltimateModal = false
                },
                onDismiss = { showUltimateModal = false }
            )
        }

        // 3. Plan Review & Confirmation Modal
        if (showPlanReviewModal) {
            PlanReviewAndConfirmModal(
                activeHero = activeHero,
                rules = rules,
                currentPlan = currentPlan,
                planPreview = planPreview,
                bridgeNotes = remote?.data?.bridgeNotes ?: currentPlan.normalizedPaidActions().mapIndexedNotNull { index, action ->
                    if (action.verb != ActionVerb.BRIDGE) null else {
                        val precedingPlan = currentPlan.copy(paidActions = currentPlan.normalizedPaidActions().mapIndexed { i, a ->
                            if (i < index) a else PlannedAction.pass()
                        })
                        val stack = GameEngine.preview(combat, precedingPlan).simulatedHandAfterPlan.firstOrNull {
                            it.containsPhysicalId(action.originPhysicalCardId ?: "")
                        }
                        stack?.let { "Ponte na ação ${index + 1}: " + PlanAssistanceRules.evaluateCardOptions(
                            combat, activeHeroId, precedingPlan, it).bridgeConsequencePt }
                    }
                },
                onClearFreeMove = { viewModel.clearFreeMoveAction() },
                onClearPaidSlot = { slotIdx -> viewModel.clearPaidSlot(slotIdx) },
                onClearFreeDiscard = {
                    currentPlan.freeDiscardPhysicalCardId?.let { viewModel.toggleFreeDiscardCard(it) }
                },
                onConfirmFinal = {
                    onPlaySoundCue(PlaybackSoundCue.CONFIRM)
                    showPlanReviewModal = false
                    viewModel.confirmActiveHeroPlan()
                },
                onDismiss = { showPlanReviewModal = false }
            )
        }

        // 4. Pings & Communication Modal
        if (showPingsModal) {
            PingsSelectionModal(
                currentPlan = currentPlan,
                onTogglePing = {
                    onPlaySoundCue(PlaybackSoundCue.SELECT)
                    viewModel.togglePing(it)
                },
                onDismiss = { showPingsModal = false }
            )
        }

        // Boss entrance (0.4.0 W12): over everything, only on the first turn of a boss fight; a tap skips; never alters state.
        if (newEncounter) BossIntroHost(combat, adventure.adventureId, reduced)

        // 5. Combat Options / Restart Modal (§10: "Reiniciar é sempre possível, inclusive durante uma luta, sem esperar derrota")
        if (showCombatOptionsModal) {
            CombatOptionsModal(
                combat = combat,
                onRetryFightWithFullHp = {
                    onPlaySoundCue(PlaybackSoundCue.CONFIRM)
                    showCombatOptionsModal = false
                    viewModel.retryCurrentFightWithFullHp()
                },
                onRestartAdventure = {
                    // Restarting discards the saved progress: ask first (Cancel never reaches the ViewModel).
                    onPlaySoundCue(PlaybackSoundCue.SELECT)
                    confirmRestartAdventure = true
                },
                onReturnHome = {
                    onPlaySoundCue(PlaybackSoundCue.SELECT)
                    showCombatOptionsModal = false
                    viewModel.navigateTo(AppScreen.HOME)
                },
                onDismiss = { showCombatOptionsModal = false }
            )
        }

        if (showGameplayGuide) HowToPlayGuide(
            rules = rules,
            onDismiss = { showGameplayGuide = false },
            onOpenRules = { showGameplayGuide = false; activeHelpTopic = ContextualHelpTopic.FUSAO }
        )

        // 6. Contextual Help Modal (Ponte, Fusão, Centelhas, Slot U, Intenções, Estados)
        val helpTopic = activeHelpTopic
        if (helpTopic != null) {
            ContextualHelpModal(
                initialTopic = helpTopic,
                rules = rules,
                onDismiss = { activeHelpTopic = null; helpOnOverload = false },
                bridgeNamePt = GameEngine.bridgeNameInPlay(combat, rules),
                enemies = combat.enemies,
                initialOverload = helpOnOverload
            )
        }

        // 7. Mandatory Excess Discard Modal (> 6 positions at end of turn, §6.5)
        if (combat.phase == CombatPhase.AWAITING_EXCESS_DISCARD && (remote == null || remote.data.mustDiscard)) {
            val excessHeroId = combat.pendingExcessDiscardHero ?: activeHeroId
            val excessHero = combat.hero(excessHeroId)
            MandatoryExcessDiscardModal(
                hero = excessHero,
                rules = rules,
                onSelectCardToDiscard = { physicalId ->
                    onPlaySoundCue(PlaybackSoundCue.SELECT)
                    viewModel.chooseMandatoryExcessDiscard(physicalId)
                }
            )
        }

        // 8. Saved Turn Playback Sequencer & Synergy Modal
        if (showLastTurnHistoryModal && uiState.lastCompletedTurnResult != null) {
            val histRes = uiState.lastCompletedTurnResult!!
            var historyStepIdx by remember(histRes.resultId) {
                mutableIntStateOf(histRes.causeAndEffectSteps.size)
            }
            TurnResolutionSequencerDialog(
                result = histRes,
                activeStepIndex = historyStepIdx,
                speedMultiplier = uiState.playbackSpeedMultiplier,
                reducedMotionEnabled = reduced,
                isHistoricalReview = true,
                onUpdateStepIndex = { historyStepIdx = it },
                onToggleSpeedMultiplier = { viewModel.setPlaybackSpeedMultiplier(it) },
                onSkipToEnd = { historyStepIdx = histRes.causeAndEffectSteps.size },
                onPlaySoundCue = onPlaySoundCue,
                onContinue = { showLastTurnHistoryModal = false }
            )
        }

        // 9. Victory / Defeat Overlay (shown once turn summary modal is dismissed or immediately)
        if (sceneActive && (combat.phase == CombatPhase.VICTORY || combat.phase == CombatPhase.DEFEAT)) {
            LaunchedEffect(combat.phase) {
                if (combat.phase == CombatPhase.VICTORY) {
                    onPlaySoundCue(PlaybackSoundCue.VICTORY)
                } else if (combat.phase == CombatPhase.DEFEAT) {
                    onPlaySoundCue(PlaybackSoundCue.DEFEAT)
                }
            }
            VictoryOrDefeatDialog(
                recordLocalProgress = remote == null,
                restartLabel = if (remote == null) "Recomeçar a aventura" else "Voltar ao início",
                combat = combat,
                progress = uiState.victoryProgress,
                adventure = adventure,
                journeyReward = if (adventure.journey != null && remote == null) {
                    { JourneyVictoryReward(adventure, uiState.collection, uiState.diamondLedger, uiState.victoryProgress) }
                } else null,
                onConfirmVictory = {
                    onPlaySoundCue(PlaybackSoundCue.CONFIRM)
                    viewModel.confirmVictoryAndContinueAdventure()
                },
                onRetryFightFullHp = {
                    onPlaySoundCue(PlaybackSoundCue.CONFIRM)
                    viewModel.retryCurrentFightWithFullHp()
                },
                onRestartAdventure = {
                    if (remote == null) {
                        onPlaySoundCue(PlaybackSoundCue.SELECT)
                        confirmRestartAdventure = true
                    } else {
                        onPlaySoundCue(PlaybackSoundCue.CONFIRM)
                        viewModel.restartEntireAdventure()
                    }
                }
            )
        }
        if (confirmRestartAdventure) {
            ReplaceSaveDialog(
                titlePt = "Recomeçar a aventura?",
                messagePt = "A aventura salva será substituída por uma nova e o progresso atual será perdido.",
                confirmLabelPt = "Recomeçar",
                onCancel = { confirmRestartAdventure = false },
                onConfirm = {
                    confirmRestartAdventure = false
                    showCombatOptionsModal = false
                    onPlaySoundCue(PlaybackSoundCue.CONFIRM)
                    viewModel.restartEntireAdventure()
                }
            )
        }
    }
}

@Composable
internal fun CombatDragOverlay(
    dragSession: CombatDragSessionState,
    combat: CombatState,
    activeHeroId: HeroId,
    partnerHeroId: HeroId,
    rules: RulesetConfig,
    planningHand: List<HandStack>,
    planningStack: (String) -> HandStack?,
    hoveredDrop: CombatDropDestination?,
    hoverValid: Boolean,
    draggedOptions: CardActionEvaluation?,
    reduced: Boolean,
    arenaMotionRunning: Boolean,
    modifier: Modifier = Modifier
) {
    val world = LocalWorldVisualTheme.current
    LaunchedEffect(dragSession.releasedDrag, reduced) {
        if (dragSession.releasedDrag != null) {
            dragSession.releaseMotion.snapTo(0f)
            if (!reduced) dragSession.releaseMotion.animateTo(1f, tween(190))
            else dragSession.releaseMotion.snapTo(1f)
            dragSession.releasedDrag = null
        }
    }

    val isDragging = dragSession.isDragging
    val inArenaDuringDrag = dragSession.inArenaDuringDrag
    val dragScaleState = animateFloatAsState(
        when {
            reduced || !isDragging -> 1f
            inArenaDuringDrag && hoverValid -> 0.76f
            hoverValid -> 1.04f
            else -> 1.02f
        },
        if (reduced) tween(0) else spring(dampingRatio = .70f, stiffness = 620f),
        label = "drag-lift"
    )
    val physicalId = dragSession.visualDragPhysicalId ?: return
    val sourceBounds = dragSession.visualDragSourceBounds ?: return
    val visualStack = planningStack(physicalId) ?: return
    if (reduced && !isDragging) return

    val density = LocalDensity.current
    val cardWidth = with(density) { sourceBounds.width.toDp() }
    val cardHeight = with(density) { sourceBounds.height.toDp() }
    val readyEdge = if (isDragging) hoverValid else dragSession.releaseAccepted
    val positionIndex = planningHand.indexOfFirst { it.containsPhysicalId(physicalId) }

    Box(modifier) {
        if (isDragging) {
            CombatDragAim(
                start = sourceBounds.center,
                endProvider = {
                    val pointer = dragSession.cardDrag?.pointerPosition ?: sourceBounds.center
                    combatAimPoint(hoveredDrop.takeIf { hoverValid }, dragSession.targetBounds, dragSession.dragGeometry, pointer)
                },
                valid = hoverValid,
                reduced = reduced,
                tint = if (hoverValid) heroSignature(activeHeroId).tint else world.secondary,
                modifier = Modifier.matchParentSize().zIndex(99f)
            )
        }
        Box(
            modifier = Modifier
                .offset {
                    val activeDrag = dragSession.cardDrag
                    val release = dragSession.releasedDrag
                    val drag = activeDrag ?: release?.first ?: return@offset IntOffset.Zero
                    val fingerOffsetY = if (dragSession.inArenaDuringDrag && !reduced) (-28).dp.toPx() else 0f
                    val from = drag.sourceBounds.topLeft + drag.displacement + Offset(0f, fingerOffsetY)
                    val position = if (activeDrag != null) from else from + (release!!.second - from) * dragSession.releaseMotion.value
                    IntOffset(position.x.roundToInt(), position.y.roundToInt())
                }
                .size(cardWidth, cardHeight)
                .dragCardShadow(
                    lift = {
                        val drag = dragSession.cardDrag ?: dragSession.releasedDrag?.first
                        if (drag != null) dragCardLift(drag, density.density, reduced) else .22f
                    },
                    opacity = { if (dragSession.cardDrag != null) 1f else 1f - dragSession.releaseMotion.value }
                )
                .testTag("dragging-card")
                .zIndex(100f)
        ) {
            if (!reduced && isDragging) {
                val tint = heroSignature(activeHeroId).tint
                Canvas(Modifier.matchParentSize()) {
                    val drag = dragSession.cardDrag ?: return@Canvas
                    val yaw = dragTiltYaw(drag, this.density)
                    val tip = Offset(size.width * .5f, size.height * .93f)
                    for (i in 0..5) {
                        val fade = 1f - i / 6f
                        val point = tip + Offset(-yaw * i * 7.dp.toPx() + (i % 3 - 1) * 8.dp.toPx(), i * 4.dp.toPx())
                        drawLine(tint, point, point + Offset(-yaw * 8.dp.toPx(), 7.dp.toPx()),
                            2.2.dp.toPx(), alpha = fade * (.16f + .28f * kotlin.math.abs(yaw)))
                    }
                }
            }
            FanCardItem(
                stack = visualStack,
                rules = rules,
                positionIndex = positionIndex,
                totalCards = planningHand.size,
                hasMergeOpportunity = false,
                isSelected = false,
                plannedBadge = null,
                cardWidth = cardWidth,
                cardHeight = cardHeight,
                modifier = Modifier.graphicsLayer {
                    val activeDrag = dragSession.cardDrag
                    val drag = activeDrag ?: dragSession.releasedDrag?.first
                    val pitch = if (drag != null) dragTiltPitch(drag, this.density) else 0f
                    val yaw = if (drag != null) dragTiltYaw(drag, this.density) else 0f
                    cameraDistance = 200.dp.toPx()
                    if (!reduced && arenaMotionRunning) {
                        rotationX = -pitch * 8f
                        rotationY = yaw * 16f
                        rotationZ = yaw * 4f
                    }
                    if (activeDrag == null) {
                        val progress = dragSession.releaseMotion.value
                        alpha = 1f - progress
                        scaleX = if (dragSession.releaseAccepted) 1f - .3f * progress else 1f
                        scaleY = scaleX
                    } else {
                        scaleX = dragScaleState.value
                        scaleY = dragScaleState.value
                        alpha = if (dragSession.inArenaDuringDrag && hoverValid) 0.86f else 1f
                    }
                }.dragCardEdge(if (readyEdge) world.accent else world.secondary, readyEdge)
            )
        }
        val enemyLabels = remember(combat.enemies) { combatEnemyLabelsPt(combat.enemies) }
        val hoverText = if (hoverValid) when (val destination = hoveredDrop) {
            is CombatDropDestination.Hand -> {
                val mergeOpt = draggedOptions?.let { opts ->
                    (opts.moveDestinations + paidDestinations(opts)).firstOrNull {
                        it.moveTarget == destination.target && it.triggersMerge
                    }
                }
                mergeOpt?.resultingMergeRank?.let { "Fusão · ${it.displayName}" } ?: "Mover"
            }
            is CombatDropDestination.Slot -> if (destination.index == -1) "Mover grátis" else "Ação ${destination.index + 1}"
            is CombatDropDestination.Enemy -> "Atacar · ${enemyLabels[destination.instanceId] ?: "Alvo"}"
            CombatDropDestination.Self -> "Proteger · ${activeHeroId.displayName}"
            CombatDropDestination.Partner -> "Apoiar · ${partnerHeroId.displayName}"
            else -> null
        } else null
        if (isDragging && hoverText != null) GameSurface(
            color = world.outline,
            shape = GameShapes.Panel,
            border = BorderStroke(1.5.dp, world.accent),
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 54.dp).zIndex(101f)
        ) {
            Text(hoverText, color = world.text, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), fontSize = 12.sp)
        }
    }
}

@Composable
private fun TopCombatHeaderBar(
    combat: CombatState, activeHeroId: HeroId, mode: GameMode,
    accessibleListMode: Boolean, onToggleHandMode: () -> Unit,
    scenarioLabelPt: String, soundEffectsEnabled: Boolean, onToggleSound: () -> Unit,
    onOpenHelp: () -> Unit, onOpenPings: () -> Unit, onOpenOptions: () -> Unit,
    currentPlan: HeroTurnPlan, canFreeMove: Boolean, onFreeMove: () -> Unit,
    networkLabel: String? = null,
    /** The act/level badge and the blessings chip; with `compact` (boss fight) only the blessings chip. */
    journeyBadge: (@Composable (Modifier, Boolean) -> Unit)? = null,
    /** "Ato 5 de 5 · Nível 5": listed in the menu while the boss bar takes the header. */
    journeyActLabel: String? = null,
    /** 0.5.1: the boss of the fight; its bar becomes the header row (left of the menu) instead of sitting at the top of the stage. */
    boss: EnemyCombatState? = null,
    bossFrostTurnsLeft: Int? = null,
    onBossClick: (() -> Unit)? = null
) {
    val theme = LocalWorldVisualTheme.current
    var menuOpen by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().zIndex(1f), horizontalArrangement = Arrangement.spacedBy(if (boss != null) 6.dp else 0.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically) {
        if (boss != null) {
            BossBarSlot(boss, combat.turnNumber, onBossClick, Modifier.weight(1f), compact = true, frostTurnsLeft = bossFrostTurnsLeft)
            // The connection stays one tap away (remote), and the blessings chip (journey); the act label and test rules go to the menu.
            if (networkLabel != null) TextButton(onClick = onOpenOptions, contentPadding = PaddingValues(horizontal = 6.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("remote-connection")
                    .semantics { contentDescription = networkLabel }) {
                Text("Sala", color = theme.accent, fontSize = 11.sp, maxLines = 1)
            } else journeyBadge?.invoke(Modifier, true)
        } else if (networkLabel != null) TextButton(onClick = onOpenOptions,
            modifier = Modifier.weight(1f).testTag("remote-connection")) {
            Text(networkLabel, color = theme.accent, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        } else if (journeyBadge != null) {
            Box(Modifier.weight(1f).padding(end = 8.dp), contentAlignment = Alignment.CenterStart) { journeyBadge(Modifier, false) }
        } else if (PlaytestRules.isActive(combat.rulesetVersion)) {
            // Permanent, discreet: what is running is a test candidate, not the default rules.
            PlaytestRulesBadge(combat.rulesetVersion, Modifier.weight(1f, fill = false).padding(end = 8.dp))
        }
        Box {
            GameOutlinedButton(onClick = { menuOpen = true }, contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(48.dp).testTag("combat-menu")
                    .semantics { contentDescription = "Menu e ajuda" }) {
                Canvas(Modifier.size(21.dp)) {
                    listOf(.25f, .5f, .75f).forEach { y ->
                        drawLine(theme.accent, Offset(size.width*.15f, size.height*y),
                            Offset(size.width*.85f, size.height*y), 1.5.dp.toPx())
                    }
                }
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(text = { Text("Turno ${combat.turnNumber} · ${activeHeroId.displayName}") },
                    onClick = {}, enabled = false)
                DropdownMenuItem(text = { Text("${combat.initiative.displayName} age primeiro") },
                    onClick = {}, enabled = false)
                if (boss != null && journeyActLabel != null) DropdownMenuItem(text = { Text(journeyActLabel) }, onClick = {}, enabled = false)
                if (PlaytestRules.isActive(combat.rulesetVersion)) DropdownMenuItem(
                    text = { Text(PlaytestRules.labelFor(combat.rulesetVersion)) }, onClick = {}, enabled = false)
                DropdownMenuItem(text = { Text(if (currentPlan.freeMove != null) "Desfazer movimento grátis" else "Mover grátis") },
                    onClick = { menuOpen = false; onFreeMove() }, enabled = canFreeMove || currentPlan.freeMove != null,
                    modifier = Modifier.testTag("combat-menu-move"))
                DropdownMenuItem(text = { Text("Combinar") }, onClick = { menuOpen = false; onOpenPings() })
                DropdownMenuItem(text = { Text(if (accessibleListMode) "Mão em leque" else "Mão em lista") },
                    onClick = { menuOpen = false; onToggleHandMode() })
                DropdownMenuItem(text = { Text("Como jogar · Ajuda de combate") }, onClick = { menuOpen = false; onOpenHelp() })
                DropdownMenuItem(text = { Text(if (soundEffectsEnabled) "Silenciar sons" else "Ativar sons") }, onClick = { menuOpen = false; onToggleSound() })
                DropdownMenuItem(text = { Text("Opções de combate") }, onClick = { menuOpen = false; onOpenOptions() })
            }
        }
    }
}

@Composable
private fun EnemiesHudSection(
    enemies: List<EnemyCombatState>,
    rules: RulesetConfig,
    turnNumber: Int,
    reducedMotionEnabled: Boolean,
    onEnemyBounds: (String, Rect) -> Unit,
    highlightedEnemyId: String?,
    isValidHover: Boolean
) {
    val world = LocalWorldVisualTheme.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        for (enemy in enemies) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { onEnemyBounds(enemy.instanceId, it.boundsInRoot()) }
                    .then(if (highlightedEnemyId == enemy.instanceId) Modifier.gameFrame(
                        if (isValidHover) world.accent else world.danger, selected = true
                    ) else Modifier)
            ) {
                AnimatedEnemyHudCard(
                    enemy = enemy,
                    rules = rules,
                    turnNumber = turnNumber,
                    reducedMotionEnabled = reducedMotionEnabled
                )
            }
        }
    }
}

@Composable
private fun HeroesAndPartnerBar(
    activeHero: HeroCombatState,
    rules: RulesetConfig,
    partnerPublic: PartnerPublicState,
    currentPlan: HeroTurnPlan,
    partnerExpanded: Boolean,
    onHeroBounds: (String, Rect) -> Unit,
    hovered: CombatDropDestination?,
    hoverValid: Boolean,
    onTogglePartnerExpanded: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Active Hero Pill
            GameSurface(
                color = world.surface,
                shape = GameShapes.Panel,
                border = BorderStroke(
                    if (hovered == CombatDropDestination.Self) 2.dp else 1.dp,
                    if (hovered == CombatDropDestination.Self && hoverValid) world.accent else world.secondary.copy(alpha = 0.7f)
                ),
                modifier = Modifier.onGloballyPositioned { onHeroBounds("self", it.boundsInRoot()) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${activeHero.heroId.displayName} ${activeHero.hp}/${activeHero.maxHp}",
                        color = world.text,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    if (activeHero.guard > 0) {
                        Text(
                            text = "Guarda +${activeHero.guard}",
                            color = world.accent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Partner Pill (toggles Partner Public Hand View, matching tela-combate-textos-v5.png)
            GameSurface(
                color = world.surface,
                shape = GameShapes.Panel,
                border = BorderStroke(1.dp, world.accent.copy(alpha = 0.6f)),
                modifier = Modifier
                    .onGloballyPositioned { onHeroBounds("partner", it.boundsInRoot()) }
                    .clickable { onTogglePartnerExpanded() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (partnerPublic.planConfirmed) CombatGlyphIcon(CombatGlyph.DOWN, world.recovery,
                        Modifier.size(13.dp).semantics { contentDescription = "Plano confirmado" })
                    Text(
                        text = "${partnerPublic.heroId.displayName} ${partnerPublic.hp}/${partnerPublic.maxHp}",
                        color = world.text,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    if (partnerPublic.guard > 0) {
                        Text(
                            text = "Guarda +${partnerPublic.guard}",
                            color = world.accent,
                            fontSize = 12.sp
                        )
                    }
                    Text(
                        text = if (partnerExpanded) "▼" else "▲",
                        color = world.accent,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Active Hero Buffs / Partner Pings & Promotion Requests
        val infoChips = buildList {
            partnerPublic.promotionRequest?.let { req ->
                add("${partnerPublic.heroId.displayName} pede Elo na ação ${req.actionSlotNumber}")
            }
            for (ping in partnerPublic.pings) {
                add("${partnerPublic.heroId.displayName}: ${ping.coopLabel}")
            }
            if (currentPlan.pings.isNotEmpty()) {
                add("Você: ${currentPlan.pings.joinToString { it.coopLabel }}")
            }
            if (activeHero.brasaBonusPct(rules) > 0) add("Brasa +${activeHero.brasaBonusPct(rules)}%")
            if (activeHero.exilePile.isNotEmpty()) add("Exílio ${activeHero.exilePile.size}")
            if (activeHero.hasProvoke) add("Provocar · -${activeHero.postureDamageReductionPct}% dano")
            if (activeHero.postureCounterAttack > 0) add("Contra-ataque ${activeHero.postureCounterAttack}")
            if (activeHero.veilReflection > 0) add("Reflexão ${activeHero.veilReflection}")
            if (activeHero.veilDebuffProtection) add("Proteção Véu ativa")
            if (activeHero.nextAttackBonusFixed > 0) add("Elo +${activeHero.nextAttackBonusFixed} próx. Ataque")
            if (activeHero.hasSootCurrentTurn) add("Fuligem (sem M grátis)")
            if (partnerPublic.planConfirmed) add("${partnerPublic.heroId.displayName}: tudo pronto!")
        }

        if (infoChips.isNotEmpty()) {
            Text(
                text = infoChips.joinToString(" · "),
                color = world.accent,
                fontSize = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PartnerPublicHandPanel(
    partnerPublic: PartnerPublicState,
    rules: RulesetConfig,
    onClose: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    GameSurface(
        color = world.surface,
        shape = GameShapes.Panel,
        border = BorderStroke(1.dp, world.accent.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Sua dupla · ${partnerPublic.heroId.displayName}\nCentelhas ${partnerPublic.sparks}/${rules.sparkMeterMax}",
                    modifier = Modifier.weight(1f),
                    color = world.accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                TextButton(
                    onClick = onClose,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Fechar ✕", color = world.muted, fontSize = 12.sp)
                }
            }
            Text("Combine pelos tipos e ranks. As cartas se revelam quando entram em jogo.",
                color = world.text, fontSize = 12.sp)
            partnerPublic.pings.forEach { ping ->
                Text("${partnerPublic.heroId.displayName}: ${ping.coopLabel}",
                    color = world.accent, fontSize = 12.sp)
            }
            partnerPublic.promotionRequest?.let { req ->
                Text("${partnerPublic.heroId.displayName} pede Elo na ação ${req.actionSlotNumber} para ${req.targetPhysicalCardIds.size} ${if (req.targetPhysicalCardIds.size == 1) "carta" else "cartas"}. Combine o momento do apoio!",
                    color = world.accent, fontSize = 12.sp)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (cardView in partnerPublic.handView) {
                    val borderColor = world.rank(cardView.rank)
                    val typeColor = world.role(cardView.cardType)
                    GameSurface(
                        color = world.background,
                        shape = GameShapes.Card,
                        border = BorderStroke(1.5.dp, borderColor),
                        modifier = Modifier.width(64.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CardRankCrest(cardView.rank, small = true)
                            RoleIcon(cardView.cardType, Modifier.size(28.dp), LocalWorldVisualTheme.current.role(cardView.cardType))
                            Text(roleLabel(cardView.cardType), color = LocalWorldVisualTheme.current.text,
                                fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Text(
                                text = if (cardView.positionIndex == 0) "Pos 1 (Ponte)" else "Pos ${cardView.positionIndex + 1}",
                                color = world.muted,
                                fontSize = 9.sp
                            )
                            if (cardView.inspired) {
                                Text("Inspirada", color = world.accent, fontSize = 9.sp)
                            }
                            if (cardView.inTransit) {
                                Text("Em trânsito", color = world.secondary, fontSize = 9.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomCombatActionBar(
    rules: RulesetConfig,
    activeHero: HeroCombatState,
    currentPlan: HeroTurnPlan,
    onUltimateClick: () -> Unit,
    onReviewClick: () -> Unit,
    onDirectConfirmClick: () -> Unit,
    choosingPlacement: Boolean = false,
    reducedMotion: Boolean = false,
    motionRunning: Boolean = true,
    partnerUltimateReady: Boolean = false,
    interactionEnabled: Boolean = true,
    waitingLabel: String? = null
) {
    val world = LocalWorldVisualTheme.current
    val paidCount = currentPlan.normalizedPaidActions().count { it.verb != ActionVerb.PASS }
    val hasFreeMove = currentPlan.freeMove?.verb == ActionVerb.FREE_MOVE
    val uReady = activeHero.ultimateState == UltimateState.READY
    val fallen = activeHero.isFallen

    val compactStyle = LocalTextStyle.current.copy(platformStyle = PlatformTextStyle(includeFontPadding = false))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        GameOutlinedButton(onClick = onUltimateClick, enabled = !fallen, contentPadding = PaddingValues(6.dp),
            border = if (activeHero.sparks >= rules.sparkMeterMax) BorderStroke(2.dp, world.gold) else null,
            modifier = Modifier.width(96.dp).heightIn(min = 52.dp)
                .readyGlow(activeHero.sparks >= rules.sparkMeterMax, reducedMotion, world.gold, motionRunning)
                .semantics {
                    contentDescription = ultimateStatusPt(activeHero, rules) +
                        if (partnerUltimateReady) " A dupla também tem o Supremo pronto." else ""
                }) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                WordSafeText(if (partnerUltimateReady) "Supremos" else "Supremo", color = world.accent,
                    fontSize = 12.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, style = compactStyle)
                WordSafeText(when {
                    uReady && activeHero.ultimateTurnsRemaining == 1 -> "1 turno"
                    uReady -> "${activeHero.ultimateTurnsRemaining} turnos"
                    activeHero.sparks >= rules.sparkMeterMax -> "Próx. turno"
                    else -> "${activeHero.sparks}/${rules.sparkMeterMax}"
                }, color = world.text, fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center, maxLines = 1, style = compactStyle)
            }
        }
        TextButton(onClick = onReviewClick, enabled = !fallen, modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = "Revisar plano" }) {
            WordSafeText("Plano", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        }
        GameButton(onClick = onDirectConfirmClick, enabled = !choosingPlacement && interactionEnabled && !fallen, modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("combat-confirm"),
            contentPadding = PaddingValues(horizontal = 6.dp),
            shape = GameShapes.Button,
            colors = ButtonDefaults.buttonColors(containerColor = world.accent, contentColor = world.onAccent)) {
            WordSafeText(when {
                fallen -> waitingLabel ?: "${activeHero.heroId.displayName} caiu"
                waitingLabel != null -> waitingLabel
                paidCount == 0 && !hasFreeMove -> "Passar"
                paidCount == 0 -> "Confirmar"
                else -> "Lutar"
            }, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1,
                textAlign = TextAlign.Center, style = LocalTextStyle.current.copy(fontFamily = GameDisplayFont),
                modifier = Modifier.weight(1f))
            if (!fallen) {
                val limit = rules.paidActionsPerTurn
                val available = (limit - paidCount).coerceIn(0, limit)
                Canvas(Modifier.padding(start = 6.dp).width(26.dp).height(8.dp).testTag("action-budget")
                    .semantics { contentDescription = "$available ações disponíveis" }) {
                    repeat(limit) { i ->
                        val cx = size.width * (i + .5f) / limit
                        val r = size.height * .46f
                        val diamond = androidx.compose.ui.graphics.Path().apply {
                            moveTo(cx, size.height/2-r); lineTo(cx+r, size.height/2)
                            lineTo(cx, size.height/2+r); lineTo(cx-r, size.height/2); close()
                        }
                        drawPath(diamond, world.onAccent.copy(alpha = if (i < available) 1f else .25f))
                    }
                }
            }
        }
    }
}

/** Optional public pings are edited separately from the card and plan dialogs. */
@Composable
private fun PingsSelectionModal(
    currentPlan: HeroTurnPlan,
    onTogglePing: (PingType) -> Unit,
    onDismiss: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    Dialog(onDismissRequest = onDismiss) {
        ExcludeDialogFromScrollCapture()
        GameSurface(
            color = world.surfaceRaised,
            shape = GameShapes.Panel,
            border = BorderStroke(1.dp, world.accent),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Qual é a nossa jogada?",
                    color = world.accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    text = "Mande até 2 sinais para combinar com sua dupla. No solo, o parceiro bot também leva esses sinais em conta. São intenções: escolham as cartas para agir.",
                    color = world.muted,
                    fontSize = 12.sp
                )
                for (ping in PingType.entries) {
                    val selected = ping in currentPlan.pings
                    GameFilterChip(
                        selected = selected,
                        onClick = { onTogglePing(ping) },
                        label = {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(ping.coopLabel, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                Text(ping.coopHint, fontSize = 12.sp, lineHeight = 17.sp,
                                    fontWeight = FontWeight.Normal, color = world.muted)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("coop-ping:${ping.name}")
                    )
                }
                GameButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = world.accent,
                        contentColor = contentOn(world.accent)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Concluir", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun CombatOptionsModal(
    combat: CombatState,
    onRetryFightWithFullHp: () -> Unit,
    onRestartAdventure: () -> Unit,
    onReturnHome: () -> Unit,
    onDismiss: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    Dialog(onDismissRequest = onDismiss) {
        ExcludeDialogFromScrollCapture()
        GameSurface(
            color = world.surfaceRaised,
            shape = GameShapes.Panel,
            border = BorderStroke(1.dp, world.muted),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Opções do Combate",
                    color = world.accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                if (PlaytestRules.isActive(combat.rulesetVersion)) {
                    PlaytestRulesBadge(combat.rulesetVersion)
                    Text(
                        text = "Recomeçar a aventura mantém estas regras de teste.",
                        color = world.muted,
                        fontSize = 12.sp
                    )
                }
                Text(
                    text = "Ao repetir, os dois voltam com Vida cheia e as mesmas cartas iniciais. As escolhas da aventura continuam valendo.",
                    color = world.muted,
                    fontSize = 12.sp
                )
                GameButton(
                    onClick = onRetryFightWithFullHp,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = world.secondary,
                        contentColor = contentOn(world.secondary)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Repetir esta luta com Vida cheia", fontWeight = FontWeight.Bold)
                }
                GameOutlinedButton(
                    onClick = onRestartAdventure,
                    border = BorderStroke(1.dp, world.text),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = world.text),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Recomeçar a aventura")
                }
                GameOutlinedButton(
                    onClick = onReturnHome,
                    border = BorderStroke(1.dp, world.muted),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = world.muted),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Voltar ao início · progresso salvo")
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Fechar", color = world.text)
                }
            }
        }
    }
}

@Composable
private fun MandatoryExcessDiscardModal(
    hero: HeroCombatState,
    rules: RulesetConfig,
    onSelectCardToDiscard: (String) -> Unit
) {
    val world = LocalWorldVisualTheme.current
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        ExcludeDialogFromScrollCapture()
        GameSurface(
            color = world.surfaceRaised,
            shape = GameShapes.Panel,
            border = BorderStroke(2.dp, world.secondary),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Abra espaço · ${hero.heroId.displayName}",
                    color = world.accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Text(
                    text = "São ${hero.hand.size} cartas na mão e cabem ${rules.handTargetPositions} ao fim do turno. Qual vai para o descarte? Se ela foi fundida, todas as cópias vão juntas.",
                    color = world.text,
                    fontSize = 13.sp
                )
                for ((idx, stack) in hero.hand.withIndex()) {
                    val def = RulesetCatalogue.cardDefinition(stack.abilityId, rules)
                    GameButton(
                        onClick = { onSelectCardToDiscard(stack.primaryPhysicalId) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = world.outline,
                            contentColor = contentOn(world.outline)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("${idx + 1} · ${rankStars(stack.rank)} ${def.namePt} · descartar")
                    }
                }
            }
        }
    }
}

@Composable
private fun VictoryOrDefeatDialog(
    combat: CombatState,
    progress: br.com.ressonancia.prototype.persistence.VictoryProgress,
    adventure: AdventureState,
    onConfirmVictory: () -> Unit,
    onRetryFightFullHp: () -> Unit,
    onRestartAdventure: () -> Unit,
    recordLocalProgress: Boolean = true,
    restartLabel: String = "Recomeçar a aventura",
    journeyReward: (@Composable () -> Unit)? = null
) {
    val world = LocalWorldVisualTheme.current
    val isVictory = combat.phase == CombatPhase.VICTORY
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        ExcludeDialogFromScrollCapture()
        GameSurface(
            color = world.surfaceRaised,
            shape = GameShapes.Panel,
            border = BorderStroke(2.dp, if (isVictory) world.accent else world.secondary),
            modifier = Modifier.fillMaxWidth().heightIn(max = 640.dp)
        ) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isVictory) "Juntos, vocês venceram!" else "A dupla caiu…",
                    color = if (isVictory) world.accent else world.secondary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 22.sp
                )
                if (isVictory) {
                    val fallenRecoveryNote = if (combat.rhen.isFallen || combat.ilsa.isFallen) {
                        "\nHerói Caído recupera ${RulesetCatalogue.configFor(combat).fallenPostVictoryRecoveryPct}% da Vida máxima antes da próxima cena."
                    } else {
                        ""
                    }
                    Text(
                        text = "Vocês venceram em ${combat.turnNumber} ${if (combat.turnNumber == 1) "turno" else "turnos"}.$fallenRecoveryNote",
                        color = world.text,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                    if (journeyReward != null) journeyReward()
                    else if (!combat.isReferenceScenario && recordLocalProgress) VictoryRewardSummary(progress, adventure = adventure)
                    GameButton(
                        onClick = onConfirmVictory,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = world.accent,
                            contentColor = contentOn(world.accent)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                    ) {
                        Text("Seguir juntos", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Text(
                        text = if (journeyReward != null) "Rhen e Ilsa merecem outra chance. Tentem um novo plano com Vida cheia e o mesmo deck. As escolhas da jornada ficam com vocês."
                        else "Rhen e Ilsa merecem outra chance. Tentem um novo plano com Vida cheia e as mesmas cartas iniciais. As escolhas da aventura ficam com vocês.",
                        color = world.text,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                    GameButton(
                        onClick = onRetryFightFullHp,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = world.accent,
                            contentColor = contentOn(world.accent)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                    ) {
                        Text("Repetir esta luta com Vida cheia", fontWeight = FontWeight.Bold)
                    }
                    GameOutlinedButton(
                        onClick = onRestartAdventure,
                        border = BorderStroke(1.dp, world.text),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = world.text),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(restartLabel)
                    }
                }
            }
        }
    }
}

@Composable
private fun FallenHeroCombatBanner(
    heroId: HeroId,
    isSoloMode: Boolean,
    onPassForBotToAct: () -> Unit,
    onRetryFight: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    GameSurface(
        color = world.dangerSurface,
        shape = GameShapes.Panel,
        border = BorderStroke(1.5.dp, world.secondary),
        modifier = Modifier.fillMaxWidth().testTag("fallen-hero-banner")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "${heroId.displayName} caiu · 0 de Vida",
                color = world.accent,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Text(
                text = "Sem cartas novas nem ações enquanto estiver sem Vida. ${heroId.partner().displayName} ainda pode vencer pela dupla!",
                color = world.text,
                fontSize = 12.sp
            )
            if (isSoloMode) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GameButton(
                        onClick = onPassForBotToAct,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = world.accent,
                            contentColor = contentOn(world.accent)
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Ver ${heroId.partner().displayName} agir", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    GameOutlinedButton(
                        onClick = onRetryFight,
                        border = BorderStroke(1.dp, world.text),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = world.text),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Repetir luta", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
