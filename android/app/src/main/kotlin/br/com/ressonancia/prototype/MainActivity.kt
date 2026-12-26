package br.com.ressonancia.prototype

import android.os.Bundle
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import br.com.ressonancia.core.model.CombatDomainEvent
import br.com.ressonancia.core.model.JourneyPhase
import br.com.ressonancia.core.model.PlaybackSoundCue
import br.com.ressonancia.prototype.audio.SoundEffectsManager
import br.com.ressonancia.prototype.audio.musicSceneFor
import br.com.ressonancia.prototype.audio.NarrationPlaybackState
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.telemetry.ProductTelemetryStore
import br.com.ressonancia.prototype.ui.*
import java.io.File
import br.com.ressonancia.prototype.remote.RemoteViewModel
import br.com.ressonancia.prototype.remote.RemoteSessionRepository
import br.com.ressonancia.prototype.online.Wave2Repository
import br.com.ressonancia.prototype.billing.PlayBillingGateway
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var billingGateway: PlayBillingGateway? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val storageDir = File(filesDir, "ressonancia_data")
        val saveRepository = SaveRepository(storageDir)
        val collectionRepository = CollectionRepository(storageDir)
        val wave2Repository = Wave2Repository(
            directory = File(noBackupFilesDir, "wave2"),
            allowLoopbackHttp = BuildConfig.DEBUG
        )

        setContent {
            RessonanciaTheme {
                val vmRef = remember { arrayOfNulls<RessonanciaViewModel>(1) }
                val gateway = remember {
                    PlayBillingGateway(
                        context = applicationContext,
                        wave2Repository = wave2Repository,
                        onPurchaseVerified = { verified ->
                            runOnUiThread { vmRef[0]?.applyVerifiedBillingPurchase(verified) }
                        },
                        onBillingStatusMessage = { msg ->
                            runOnUiThread { vmRef[0]?.postBillingStatusMessage(msg) }
                        }
                    ).also {
                        billingGateway = it
                        it.attachActivity(this@MainActivity)
                    }
                }
                val vm: RessonanciaViewModel = viewModel(
                    factory = object : ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : ViewModel> create(modelClass: Class<T>): T {
                            return RessonanciaViewModel(
                                saveRepository,
                                collectionRepository,
                                // L1-4: ritmo e retenção num arquivo próprio do aparelho (sem rede); um registro por processo.
                                productTelemetry = ProductTelemetryStore.obtain(storageDir),
                                wave2Repository = wave2Repository,
                                billingGateway = gateway
                            ).also { vmRef[0] = it } as T
                        }
                    }
                )
                // R-6: o pedido de exportação só em debug (ou quando o extra pedir explicitamente); evita diálogo de dev no release.
                RessonanciaAppRoot(viewModel = vm, storageDir = storageDir,
                    exportPromptEnabled = intent?.getBooleanExtra(EXTRA_EXPORT_PROMPT, BuildConfig.DEBUG) ?: BuildConfig.DEBUG)
            }
        }
        // D4-FIX: o "Capturar mais" do sistema derrubava o app dentro do ComposeScrollCaptureCallback (Compose 1.7); ver o guarda.
        findViewById<android.view.View>(android.R.id.content).excludeDescendantsFromScrollCapture()
    }

    override fun onResume() {
        super.onResume()
        billingGateway?.attachActivity(this)
    }

    override fun onPause() {
        billingGateway?.detachActivity(this)
        super.onPause()
    }

    override fun onDestroy() {
        billingGateway?.release()
        billingGateway = null
        super.onDestroy()
    }

    companion object {
        /** R-6: `false` desliga o pedido de exportação (PR-2) nesta Activity; para testes instrumentados. */
        const val EXTRA_EXPORT_PROMPT = "br.com.ressonancia.prototype.EXPORT_PROMPT"
    }
}

/** [exportPromptEnabled]: o pedido de exportação (PR-2); desligado por padrão, ligado só pela [MainActivity] (R-6). */
@Composable
fun RessonanciaAppRoot(
    viewModel: RessonanciaViewModel,
    storageDir: File,
    exportPromptEnabled: Boolean = false
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val liveUiState by viewModel.uiState.collectAsState()
    val mapProgress = rememberJourneyMapProgress(liveUiState.adventure?.adventureId, liveUiState.adventure?.journey?.actIndex)
    val remoteVm: RemoteViewModel = viewModel(factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            RemoteViewModel(RemoteSessionRepository(File(context.noBackupFilesDir, "remote"))) as T
    })
    val remoteUiState by remoteVm.state.collectAsState()

    val soundManager = remember(context) {
        SoundEffectsManager(context.applicationContext)
    }

    var narrationPlayback by remember { mutableStateOf(NarrationPlaybackState()) }
    DisposableEffect(soundManager) {
        soundManager.onNarrationStateChanged = { narrationPlayback = it }
        onDispose { soundManager.onNarrationStateChanged = {} }
    }
    LaunchedEffect(liveUiState.currentScreen, liveUiState.adventure?.duoVoteState?.awaitingPassDeviceForVote, remoteUiState.room?.combat?.combatId) {
        if ((liveUiState.currentScreen != AppScreen.ADVENTURE_SCENE && liveUiState.currentScreen != AppScreen.REMOTE_ROOM) ||
            liveUiState.adventure?.duoVoteState?.awaitingPassDeviceForVote == true ||
            (liveUiState.currentScreen == AppScreen.REMOTE_ROOM && remoteUiState.room?.combat != null))
            soundManager.stopNarration()
    }

    val inLocalCombat = liveUiState.currentScreen == AppScreen.COMBAT && liveUiState.activeCombat != null
    val remoteCombat = remoteUiState.room?.combat?.takeIf { liveUiState.currentScreen == AppScreen.REMOTE_ROOM }
    val pending = liveUiState.activeTurnResolutionModal?.takeIf { inLocalCombat }
    val cursor = liveUiState.activeTurnPlaybackStepIndex
    val inPlayback = pending != null && cursor < pending.causeAndEffectSteps.size
    val fight = if (inLocalCombat) {
        pending?.presentationStartState?.takeIf { inPlayback } ?: liveUiState.activeCombat
    } else null
    val bossEnemies = fight?.enemies ?: remoteCombat?.enemies.orEmpty()
    val bossAlive = bossEnemies.any { it.isAlive && EnemyVisualRegistry.of(it.kind).role == EnemyRole.CHEFE }
    val playedBossPhase2 = inPlayback && pending?.causeAndEffectSteps.orEmpty().take(cursor)
        .any { it.confirmedEvent is CombatDomainEvent.BossPhase2Entered }
    val bossPhase = when {
        !bossAlive -> 0
        playedBossPhase2 || bossEnemies.any { it.isAlive && it.isPhase2 && EnemyVisualRegistry.of(it.kind).role == EnemyRole.CHEFE } -> 2
        else -> 1
    }
    val eraId = when (liveUiState.currentScreen) {
        AppScreen.ADVENTURE_SCENE, AppScreen.COMBAT, AppScreen.REMOTE_ROOM -> liveUiState.adventure?.journeyEraId()
        AppScreen.MODE_SETUP -> liveUiState.setupJourney.eraId
        else -> null
    }
    val isTrial = liveUiState.currentScreen == AppScreen.ADVENTURE_SCENE && liveUiState.adventure?.journey?.phase == JourneyPhase.PUZZLE
    val music = musicSceneFor(eraId == EraCatalogue.FUTURO_VOLTERIA, inLocalCombat || remoteCombat != null,
        isTrial, bossPhase, fight?.overloadThisTurn == true)
    LaunchedEffect(music) { soundManager.setMusicScene(music) }

    LaunchedEffect(liveUiState.soundEffectsEnabled, liveUiState.musicAmbienceEnabled, liveUiState.narrationEnabled) {
        soundManager.updatePreferences(
            sfxEnabled = liveUiState.soundEffectsEnabled,
            musicEnabled = liveUiState.musicAmbienceEnabled,
            voiceEnabled = liveUiState.narrationEnabled
        )
    }

    DisposableEffect(lifecycleOwner, soundManager) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> soundManager.onAppForegrounded()
                Lifecycle.Event.ON_PAUSE -> {
                    viewModel.persistPlaybackProgressIfNeeded()
                    soundManager.onAppBackgrounded()
                }
                Lifecycle.Event.ON_STOP -> soundManager.onAppBackgrounded()
                Lifecycle.Event.ON_DESTROY -> soundManager.release()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) soundManager.onAppForegrounded()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            soundManager.release()
        }
    }

    // L1-4: sessões do registro de produto (ON_START abre ou retoma, ON_STOP fecha e grava). Ao registrar, o observador recebe o
    // ON_START do estado atual; nada disso muda o jogo.
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.onAppForegrounded()
                Lifecycle.Event.ON_STOP -> viewModel.onAppBackgrounded()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val playCue: (PlaybackSoundCue) -> Unit = remember(soundManager) {
        { cue -> soundManager.playCue(cue) }
    }
    val enemySfx: (String) -> Unit = remember(soundManager) { { name -> soundManager.playNamed(name) } }

    // Test-only advanced option from "Mais": the seed the next new journey starts with.
    var testSeedText by rememberSaveable { mutableStateOf(DEFAULT_TEST_SEED_TEXT) }
    var homeEntranceSeen by rememberSaveable { mutableStateOf(false) }
    var showHubCodex by rememberSaveable { mutableStateOf(false) }
    val ioScope = rememberCoroutineScope()
    // Training, report/options and the remote pair test are opened from "Mais" and return there.
    val backTarget = when (liveUiState.currentScreen) {
        AppScreen.REFERENCE_SCENARIOS, AppScreen.REPORT_AND_SETTINGS, AppScreen.REMOTE_ROOM -> AppScreen.MORE
        else -> AppScreen.HOME
    }
    BackHandler(enabled = liveUiState.currentScreen != AppScreen.HOME) {
        playCue(PlaybackSoundCue.SELECT)
        viewModel.navigateTo(backTarget)
    }

    // The boss entrance only plays in the real app (UI tests that compose screens directly never see it); named sounds go to the manager.
    // The world of the era on screen (B4.9): a journey of Voltéria (and its setup screen) wears Voltéria's palette; the rest is Solvarra.
    val densityDpi = androidx.compose.ui.platform.LocalConfiguration.current.densityDpi
    val artwork = remember(context.resources, densityDpi) { BattleArtwork(context.resources) }
    val replay = liveUiState.activeTurnResolutionModal
    val nextBattle = replay?.presentationStartState ?: liveUiState.activeCombat
    val battleAssets = worldThemeForEra(liveUiState.adventure?.journeyEraId()).assets
    val battleArtworkReady = prepareBattleArtwork(artwork, battleAssets, nextBattle, liveUiState.adventure?.journeySceneId(), replay)
    val replayArtwork = replay?.let {
        prepareSavedReplayArtwork(context.resources, battleAssets, it, liveUiState.activeHumanPlannerHero())
    }
    val battleSfx = remember(soundManager) { soundManager::playTactical }
    val stopBattleSfx = remember(soundManager) { soundManager::stopTactical }
    var initialHome by remember { mutableStateOf(liveUiState.currentScreen == AppScreen.HOME) }
    if (initialHome && liveUiState.currentScreen != AppScreen.HOME) {
        SideEffect { initialHome = false }
    }
    CompositionLocalProvider(LocalBossIntroEnabled provides true, LocalEnemySfx provides enemySfx,
        LocalBattleHapticsEnabled provides liveUiState.hapticsEnabled,
        LocalBattleSfx provides battleSfx, LocalStopBattleSfx provides stopBattleSfx,
        LocalBattleArtwork provides artwork, LocalPreparedReplayArtwork provides replayArtwork) {
    val reduced = battleMotionReduced(liveUiState.reducedMotionEnabled, systemAnimationsOff())
    val navigation = updateTransition(liveUiState.currentScreen, label = "app-navigation")
    val playCombat = liveUiState.currentScreen == AppScreen.COMBAT
    val showCombat = playCombat || navigation.currentState == AppScreen.COMBAT
    var departingCombat by remember { mutableStateOf<RessonanciaUiState?>(null) }
    if (playCombat && liveUiState.activeCombat != null) {
        SideEffect { departingCombat = liveUiState }
    } else if (!showCombat && departingCombat != null) {
        SideEffect { departingCombat = null }
    }
    val prepareEligible = initialHome && liveUiState.currentScreen == AppScreen.HOME && liveUiState.activeCombat != null &&
        replay != null && cursor < replay.causeAndEffectSteps.size && battleArtworkReady && replayArtwork?.ready == true
    var prepareCombat by remember { mutableStateOf(false) }
    LaunchedEffect(prepareEligible, reduced) {
        if (!prepareEligible) {
            prepareCombat = false
        } else {
            if (!reduced) kotlinx.coroutines.delay(350L)
            prepareCombat = true
        }
    }
    val combatScene = when {
        playCombat || prepareCombat -> liveUiState.takeIf { it.activeCombat != null }
        showCombat -> departingCombat
        else -> null
    }
    Box(Modifier.fillMaxSize()) {
    if (combatScene != null) {
        // Keep the same node when resuming. A measured, unplaced scene stays out of input and drawing.
        Layout(
            modifier = Modifier.matchParentSize(),
            content = {
                RessonanciaTheme(worldThemeForEra(combatScene.adventure?.journeyEraId())) {
                    Box(Modifier.fillMaxSize().departingScene(playCombat)) {
                        CombatScreen(combatScene, viewModel, playCue, sceneActive = playCombat)
                    }
                }
            }
        ) { measurables, constraints ->
            val scene = measurables.single().measure(constraints)
            layout(scene.width, scene.height) {
                if (showCombat) scene.placeRelative(0, 0)
            }
        }
    }
    navigation.AnimatedContent(
        transitionSpec = { gameSceneTransition(reduced, 220, if (targetState == backTarget) -1 else 1, animateSize = false) }
    ) { screen ->
    val active = screen == liveUiState.currentScreen
    var lastState by remember { mutableStateOf(liveUiState) }
    if (active) SideEffect { lastState = liveUiState }
    val uiState = if (active) liveUiState else lastState
    val eraTheme = worldThemeForEra(when (screen) {
        AppScreen.ADVENTURE_SCENE, AppScreen.COMBAT -> uiState.adventure?.journeyEraId()
        AppScreen.MODE_SETUP -> uiState.setupJourney.eraId
        else -> null
    })
    RessonanciaTheme(eraTheme) {
    val screenSurface = if (screen == AppScreen.COMBAT) Modifier else Modifier.background(eraTheme.background)
    Box(Modifier.fillMaxSize().then(screenSurface).departingScene(active)) {
    when (screen) {
        AppScreen.REMOTE_ROOM -> {
            if (!uiState.debugToolsEnabled) {
                viewModel.navigateTo(AppScreen.MORE)
            } else {
                RemoteRoomScreen(remoteVm, viewModel,
                    onBack = { viewModel.navigateTo(AppScreen.MORE) }, onPlaySoundCue = playCue,
                    narration = narrationPlayback, onNarrate = soundManager::playNarration, onStopNarration = soundManager::stopNarration)
            }
        }
        AppScreen.HOME -> {
            val playEntrance = remember { !homeEntranceSeen }
            LaunchedEffect(Unit) { homeEntranceSeen = true }
            HomeHubScreen(
                uiState = uiState,
                playEntrance = playEntrance,
                onContinueClick = {
                    playCue(PlaybackSoundCue.CONFIRM)
                    viewModel.continueSavedAdventure()
                },
                onStartJourneyClick = { eraId, riftLevel ->
                    playCue(PlaybackSoundCue.SELECT)
                    val targetId = if (eraId == EraCatalogue.FUTURO_VOLTERIA) {
                        br.com.ressonancia.core.content.JourneyCatalogue.VOLTERIA_ID
                    } else {
                        br.com.ressonancia.core.content.JourneyCatalogue.WORLD1_ID
                    }
                    viewModel.openJourneySetup(targetId, riftLevel)
                },
                onOpenSettingsClick = {
                    playCue(PlaybackSoundCue.SELECT)
                    viewModel.navigateTo(AppScreen.MORE)
                },
                onOpenCollectionFull = {
                    playCue(PlaybackSoundCue.SELECT)
                    viewModel.navigateTo(AppScreen.COLLECTION)
                },
                onOpenJournalClick = {
                    playCue(PlaybackSoundCue.SELECT)
                    viewModel.navigateTo(AppScreen.VICTORY_JOURNAL)
                },
                onOpenCodexClick = {
                    playCue(PlaybackSoundCue.SELECT)
                    showHubCodex = true
                },
                onBuyBundle = { packId ->
                    playCue(PlaybackSoundCue.CONFIRM)
                    viewModel.purchaseTechniqueBundle(packId)
                },
                onBuyCosmetic = { cosmeticId ->
                    playCue(PlaybackSoundCue.CONFIRM)
                    viewModel.purchaseCosmetic(cosmeticId)
                },
                onEquipCosmetic = { slot, cosmeticId ->
                    playCue(PlaybackSoundCue.SELECT)
                    viewModel.equipCosmetic(slot, cosmeticId)
                },
                onUnlockExtraDeckSlot = {
                    playCue(PlaybackSoundCue.CONFIRM)
                    viewModel.unlockExtraDeckSlot()
                },
                onClaimDailyStreak = {
                    playCue(PlaybackSoundCue.CONFIRM)
                    viewModel.claimDailyStreak()
                },
                onClaimDailyContract = { contractId ->
                    playCue(PlaybackSoundCue.CONFIRM)
                    viewModel.claimDailyContract(contractId)
                },
                onClaimEloPassMilestone = { level ->
                    playCue(PlaybackSoundCue.CONFIRM)
                    viewModel.claimEloPassMilestone(level)
                },
                onRewriteChronicle = {
                    playCue(PlaybackSoundCue.CONFIRM)
                    viewModel.rewriteChronicleWithCycleReward()
                },
                todayEpochDay = viewModel.todayEpochDay(),
                onSaveDeckPreset = viewModel::saveDeckPresetFromCurrent,
                onApplyDeckPreset = viewModel::applyDeckPreset,
                onClaimEloPassMilestonePremium = { level ->
                    playCue(PlaybackSoundCue.CONFIRM)
                    viewModel.claimEloPassMilestonePremium(level)
                },
                onStartDailyChallenge = {
                    playCue(PlaybackSoundCue.CONFIRM)
                    viewModel.startDailyChallenge()
                },
                onRefreshLeaderboard = {
                    playCue(PlaybackSoundCue.SELECT)
                    ioScope.launch(Dispatchers.IO) { viewModel.refreshDailyLeaderboard() }
                },
                onSyncCloud = {
                    playCue(PlaybackSoundCue.SELECT)
                    ioScope.launch(Dispatchers.IO) { viewModel.syncCloudProfile() }
                },
                onRefreshServerClock = {
                    playCue(PlaybackSoundCue.SELECT)
                    ioScope.launch(Dispatchers.IO) { viewModel.refreshServerClock() }
                },
                onLaunchBillingProduct = { productId ->
                    playCue(PlaybackSoundCue.SELECT)
                    viewModel.attemptBillingPurchase(productId)
                },
                onRestoreBillingPurchases = {
                    playCue(PlaybackSoundCue.SELECT)
                    viewModel.restoreBillingPurchases()
                },
                onToggleParentalGuard = { enabled ->
                    playCue(PlaybackSoundCue.SELECT)
                    viewModel.setParentalPurchaseGuard(enabled)
                }
            )
            if (showHubCodex) {
                CodexDialog(
                    view = remember(uiState.collection, uiState.codexSeen, uiState.chronicle, uiState.volteriaUnlocked) {
                        codexViewOf(uiState.collection, uiState.codexSeen, uiState.chronicle, uiState.volteriaUnlocked)
                    },
                    onClose = { showHubCodex = false }
                )
            }
        }

        AppScreen.COLLECTION -> {
            val collectionRules = when {
                uiState.playtestRulesEnabled && uiState.debugToolsEnabled -> br.com.ressonancia.core.content.RulesetCatalogue.localJourneyRuleset
                // O 5.0-J.5 tem o mesmo catálogo de cartas do 5.0-J.4.
                uiState.j4TechniquesEnabled || uiState.duoBreakEnabled || !uiState.debugToolsEnabled -> br.com.ressonancia.core.content.RulesetCatalogue.closedTestJourneyRuleset
                else -> br.com.ressonancia.core.content.RulesetCatalogue.localJourneyRuleset
            }
            CollectionScreen(
                collection = uiState.collection,
                notice = uiState.collectionNotice,
                onPurchase = viewModel::purchaseCard,
                onSaveDeck = { decks, bridge -> viewModel.saveDeckChoice(decks, bridge, collectionRules) },
                readOnly = uiState.collectionReadOnly,
                onBack = {
                    playCue(PlaybackSoundCue.SELECT)
                    viewModel.navigateTo(AppScreen.HOME)
                },
                onPlaySoundCue = playCue,
                chronicle = uiState.chronicle,
                onRewriteChronicle = viewModel::rewriteChronicle,
                codexSeen = uiState.codexSeen,
                volteriaUnlocked = uiState.volteriaUnlocked,
                rules = collectionRules
            )
        }

        AppScreen.MORE -> {
            MoreScreen(
                playtestRulesEnabled = uiState.playtestRulesEnabled,
                onBack = {
                    playCue(PlaybackSoundCue.SELECT)
                    viewModel.navigateTo(AppScreen.HOME)
                },
                onReferenceScenariosClick = {
                    playCue(PlaybackSoundCue.SELECT)
                    viewModel.navigateTo(AppScreen.REFERENCE_SCENARIOS)
                },
                onReportAndSettingsClick = {
                    playCue(PlaybackSoundCue.SELECT)
                    viewModel.navigateTo(AppScreen.REPORT_AND_SETTINGS)
                },
                onRemoteClick = { viewModel.navigateTo(AppScreen.REMOTE_ROOM) },
                onPlaytestRulesChange = viewModel::setPlaytestRulesEnabled,
                seedText = testSeedText,
                onSeedChange = { testSeedText = it },
                onPlaySoundCue = playCue,
                j4TechniquesEnabled = uiState.j4TechniquesEnabled,
                onJ4TechniquesChange = viewModel::setJ4TechniquesEnabled,
                j4UnlockAllTechniquesForTest = uiState.j4UnlockAllTechniquesForTest,
                onJ4UnlockAllTechniquesChange = viewModel::setJ4UnlockAllTechniquesForTest,
                duoBreakEnabled = uiState.duoBreakEnabled,
                onDuoBreakChange = viewModel::setDuoBreakEnabled,
                botAnnouncesFirst = uiState.botAnnouncesFirst,
                onBotAnnouncesFirstChange = viewModel::setBotAnnouncesFirst,
                showRemoteMultiplayer = uiState.debugToolsEnabled,
                showDebugTools = uiState.debugToolsEnabled
            )
        }

        AppScreen.MODE_SETUP -> {
            ModeAndHeroSetupScreen(
                onStartAdventure = { mode, hero, seed ->
                    playCue(PlaybackSoundCue.CONFIRM)
                    // "Nova jornada" inicia 5.0-J.4 por padrão no Teste Fechado #1 (em debug, chaves alternam J.2/T.3); Voltéria segue em J.2.
                    viewModel.startSetupJourney(mode, hero, seed)
                },
                onBack = {
                    playCue(PlaybackSoundCue.SELECT)
                    viewModel.navigateTo(AppScreen.HOME)
                },
                onPlaySoundCue = playCue,
                // A journey that is over has nothing left to lose: no "replace the save" question (one save only, B4.2).
                hasValidSave = uiState.startReplacesSavedAdventure,
                playtestRulesEnabled = uiState.playtestRulesEnabled,
                seedText = if (uiState.debugToolsEnabled) testSeedText else "",
                journey = uiState.setupJourney,
                notice = uiState.setupNoticePt,
                j4TechniquesEnabled = uiState.j4TechniquesEnabled,
                duoBreakEnabled = uiState.duoBreakEnabled,
                showDebugTools = uiState.debugToolsEnabled,
                onReplayPrologue = {
                    playCue(PlaybackSoundCue.SELECT)
                    viewModel.openPrologue(uiState.setupJourney.eraId)
                },
                riftLevel = uiState.setupRiftLevel
            )
        }

        AppScreen.ADVENTURE_SCENE -> {
            val adv = uiState.adventure
            if (adv == null) {
                viewModel.navigateTo(AppScreen.HOME)
            } else if (adv.journey != null) {
                JourneyAdventureHost(uiState, viewModel, playCue, NarrationHooks(
                    state = narrationPlayback,
                    enabled = uiState.narrationEnabled,
                    reducedMotion = uiState.reducedMotionEnabled,
                    autoPlay = liveUiState.activePrologueEraId == null,
                    onNarrate = soundManager::playNarration,
                    onStop = soundManager::stopNarration,
                    onToggle = viewModel::setNarrationEnabled
                ), mapProgress = mapProgress)
            } else {
                AdventureSceneScreen(
                    adventure = adv,
                    tipContent = {
                        FirstMatchTipPrompt(nextAdventureTip(uiState), viewModel::acknowledgeFirstMatchTip, viewModel::dismissFirstMatchTips)
                    },
                    endingContent = {
                        if (adv.currentNode == br.com.ressonancia.core.model.AdventureNodeId.ENCERRAMENTO) {
                            VictoryRewardSummary(uiState.victoryProgress, adventure = adv)
                            GameOutlinedButton(onClick = { viewModel.navigateTo(AppScreen.VICTORY_JOURNAL) }) {
                                androidx.compose.material3.Text("Abrir Diário da dupla")
                            }
                        }
                    },
                    reducedMotionEnabled = uiState.reducedMotionEnabled,
                    narrationEnabled = uiState.narrationEnabled,
                    narration = narrationPlayback,
                    onNarrate = soundManager::playNarration,
                    onStopNarration = soundManager::stopNarration,
                    onToggleNarration = viewModel::setNarrationEnabled,
                    onSelectOption = { optId ->
                        playCue(PlaybackSoundCue.CONFIRM)
                        viewModel.selectNarrativeOptionInSoloOrConfirm(optId)
                    },
                    onUnlockDuoVotePass = {
                        playCue(PlaybackSoundCue.CONFIRM)
                        viewModel.unlockDuoNarrativeVotePassScreen()
                    },
                    onStartNewAdventureFromEnding = {
                        playCue(PlaybackSoundCue.CONFIRM)
                        viewModel.restartEntireAdventure()
                    },
                    onReturnHome = {
                        playCue(PlaybackSoundCue.SELECT)
                        viewModel.navigateTo(AppScreen.HOME)
                    }
                )
            }
        }

        AppScreen.COMBAT -> {
            if (active && uiState.activeCombat == null) {
                viewModel.navigateTo(AppScreen.ADVENTURE_SCENE)
            }
        }

        AppScreen.REFERENCE_SCENARIOS -> {
            ReferenceScenariosScreen(
                onLaunchScenario = { scenarioCode, mode, hero ->
                    playCue(PlaybackSoundCue.CONFIRM)
                    viewModel.startReferenceScenario(scenarioCode, mode, hero)
                },
                onBack = {
                    playCue(PlaybackSoundCue.SELECT)
                    viewModel.navigateTo(AppScreen.MORE)
                },
                onPlaySoundCue = playCue,
                hasValidSave = uiState.hasValidSave
            )
        }

        AppScreen.VICTORY_JOURNAL -> VictoryJournalScreen(
            uiState.victoryProgress,
            // Profile screen: the bestiary quotes the ruleset of the adventure in progress, or the one a new adventure would use.
            uiState.adventure?.let { RulesetCatalogue.configFor(it) }
                ?: PlaytestRules.forNewAdventure(uiState.playtestRulesEnabled, uiState.j4TechniquesEnabled, uiState.duoBreakEnabled)
        ) {
            viewModel.navigateTo(AppScreen.HOME)
        }

        AppScreen.REPORT_AND_SETTINGS -> {
            ReportAndSettingsScreen(
                uiState = uiState,
                onRestartTips = viewModel::restartFirstMatchTips,
                storageDir = storageDir,
                onToggleReducedMotion = {
                    playCue(PlaybackSoundCue.SELECT)
                    viewModel.setReducedMotion(it)
                },
                onToggleAccessibleHandList = {
                    playCue(PlaybackSoundCue.SELECT)
                    viewModel.setAccessibleHandListMode(it)
                },
                onToggleSoundEffects = { enabled ->
                    viewModel.setSoundEffectsEnabled(enabled)
                    if (enabled) playCue(PlaybackSoundCue.SELECT)
                },
                onToggleMusicAmbience = { enabled ->
                    viewModel.setMusicAmbienceEnabled(enabled)
                },
                onToggleNarration = viewModel::setNarrationEnabled,
                onToggleHaptics = { enabled ->
                    playCue(PlaybackSoundCue.SELECT)
                    viewModel.setHapticsEnabled(enabled)
                },
                onChangePlaybackSpeed = { speed ->
                    playCue(PlaybackSoundCue.SELECT)
                    viewModel.setPlaybackSpeedMultiplier(speed)
                },
                onBack = {
                    playCue(PlaybackSoundCue.SELECT)
                    viewModel.navigateTo(AppScreen.MORE)
                }
            )
        }
    }
    }
    }
    }
    liveUiState.activePrologueEraId?.let { prologueEra ->
        RessonanciaTheme(worldThemeForEra(prologueEra)) {
            PrologueScreen(
                eraId = prologueEra,
                narration = NarrationHooks(
                    state = narrationPlayback,
                    enabled = liveUiState.narrationEnabled,
                    reducedMotion = liveUiState.reducedMotionEnabled,
                    onNarrate = soundManager::playNarration,
                    onStop = soundManager::stopNarration,
                    onToggle = viewModel::setNarrationEnabled
                ),
                onFinish = {
                    playCue(PlaybackSoundCue.CONFIRM)
                    viewModel.dismissPrologue()
                }
            )
        }
    }
    liveUiState.activeRewardRitual?.let { ritual ->
        RessonanciaTheme(worldThemeForEra(liveUiState.adventure?.journeyEraId())) {
            RewardRitualOverlay(
                data = ritual,
                reducedMotion = liveUiState.reducedMotionEnabled,
                onPrimaryAction = {
                    playCue(PlaybackSoundCue.CONFIRM)
                    viewModel.dismissRewardRitual()
                },
                onDismiss = { viewModel.dismissRewardRitual() }
            )
        }
    }
    // PR-2: o pedido de exportação (fim da 1ª jornada, D7), uma vez por gatilho; nunca sobre o prólogo nem numa luta.
    if (exportPromptEnabled && liveUiState.activePrologueEraId == null && liveUiState.activeRewardRitual == null) {
        RessonanciaTheme(worldThemeForEra(liveUiState.adventure?.journeyEraId()?.takeIf { liveUiState.currentScreen == AppScreen.ADVENTURE_SCENE })) {
            br.com.ressonancia.prototype.ui.ExportFeedbackPromptHost(liveUiState, storageDir)
        }
    }
    }
    }
}
