package br.com.ressonancia.prototype.ui

import androidx.lifecycle.ViewModel
import br.com.ressonancia.prototype.BuildConfig
import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.chronicle.Chronicle
import br.com.ressonancia.core.chronicle.ChronicleRules
import br.com.ressonancia.core.chronicle.CodexRules
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.bot.BotPolicies
import br.com.ressonancia.core.bot.BotPolicyId
import br.com.ressonancia.core.bot.utility.BotDecisionTrace
import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.BotUtilityCatalogue
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.EraPayability
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyDefinition
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.content.VictoryRewardKind
import br.com.ressonancia.core.collection.CombatGrade
import br.com.ressonancia.core.collection.CombatGradeCalculator
import br.com.ressonancia.core.collection.MetaActionStatus
import br.com.ressonancia.core.collection.SavedDeckPreset
import br.com.ressonancia.core.wave2.BillingAvailability
import br.com.ressonancia.core.wave2.DailyChallengeCatalogue
import br.com.ressonancia.core.wave2.DailyLeaderboardEntry
import br.com.ressonancia.prototype.billing.BillingFlowResult
import br.com.ressonancia.prototype.billing.BillingGateway
import br.com.ressonancia.prototype.billing.LocalReadinessBillingGateway
import br.com.ressonancia.prototype.online.CloudSyncResult
import br.com.ressonancia.prototype.online.Wave2Repository
import br.com.ressonancia.core.content.CosmeticSlot
import br.com.ressonancia.core.content.MetaEconomyCatalogue
import br.com.ressonancia.core.content.RiftEscalationCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.*
import br.com.ressonancia.core.rules.GameEngine
import br.com.ressonancia.core.rules.TurnPlaybackBuilder
import br.com.ressonancia.prototype.economy.EconomyReport
import br.com.ressonancia.prototype.economy.ProfileEconomy
import br.com.ressonancia.prototype.economy.ProfileEntitlements
import br.com.ressonancia.prototype.economy.PurchaseResult
import br.com.ressonancia.prototype.economy.RewardResult
import br.com.ressonancia.prototype.economy.ShopPricing
import br.com.ressonancia.prototype.economy.ShopStatus
import br.com.ressonancia.prototype.economy.VolteriaAccess
import br.com.ressonancia.prototype.persistence.CollectionLoad
import br.com.ressonancia.prototype.persistence.CollectionProfile
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.LedgerEntry
import br.com.ressonancia.prototype.persistence.FirstMatchTipsProgress
import br.com.ressonancia.prototype.persistence.AppPreferencesSnapshot
import br.com.ressonancia.prototype.persistence.SaveLoadOutcome
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.persistence.SaveSnapshot
import br.com.ressonancia.prototype.persistence.VictoryProgress
import br.com.ressonancia.prototype.telemetry.ProductTelemetryStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

enum class AppScreen {
    HOME,
    MODE_SETUP,
    ADVENTURE_SCENE,
    COMBAT,
    REFERENCE_SCENARIOS,
    REPORT_AND_SETTINGS,
    VICTORY_JOURNAL,
    REMOTE_ROOM,
    MORE,
    /** "Coleção e loja" (jornada 0.3.0 sections 3-4). */
    COLLECTION
}

data class RessonanciaUiState(
    val currentScreen: AppScreen = AppScreen.HOME,
    val hasValidSave: Boolean = false,
    val incompatibleSaveNotice: String? = null,
    val salvagedReportFromIncompatibleSave: PlaytestReport? = null,
    val adventure: AdventureState? = null,
    val activeTurnResolutionModal: TurnResolutionResult? = null,
    val activeTurnPlaybackStepIndex: Int = 0,
    val lastCompletedTurnResult: TurnResolutionResult? = null,
    val playtestReport: PlaytestReport? = null,
    val reducedMotionEnabled: Boolean = false,
    val soundEffectsEnabled: Boolean = true,
    val musicAmbienceEnabled: Boolean = true,
    val narrationEnabled: Boolean = true,
    val playbackSpeedMultiplier: Int = 1,
    val accessibleHandListMode: Boolean = false,
    val firstMatchTips: FirstMatchTipsProgress = FirstMatchTipsProgress(),
    val victoryProgress: VictoryProgress = VictoryProgress(),
    /** Preference "Regras de teste (T.3 candidato)" for NEW local adventures (off by default; see [PlaytestRules]). */
    val playtestRulesEnabled: Boolean = false,
    /** "Conjunto 5.0-J.4 (padrão do Teste Fechado #1)" para NOVAS jornadas locais (ligado por padrão). */
    val j4TechniquesEnabled: Boolean = true,
    /** Modo aberto de teste (somente debug): empréstimo em memória das cartas aprovadas do ruleset. Desligado em release (AUT-1). */
    val j4UnlockAllTechniquesForTest: Boolean = false,
    /** "Quebra em Dupla (teste)": a próxima jornada nova de Solvarra neste aparelho usa o 5.0-J.5 (só em debug, desligado por padrão). */
    val duoBreakEnabled: Boolean = false,
    /** A dica do primeiro golpe carregado já foi vista neste aparelho ([duoBreakTip]). */
    val seenDuoBreakTip: Boolean = false,
    /** False em builds release: oculta controles internos de debug e trava regras padrão do Teste Fechado #1. */
    val debugToolsEnabled: Boolean = BuildConfig.DEBUG,
    val statusToastMessage: String? = null,
    /** Device profile (jornada 0.3.0): unlocked cards, Diamantes and last decks. Independent of the adventure save. */
    val collection: PlayerCollection = PlayerCollection(),
    /** Append-only Diamond ledger of the profile (origin jogo/conquista/ajuste/loja), for the test report. */
    val diamondLedger: List<LedgerEntry> = emptyList(),
    /** Startup notice about the collection file (newer version, restored copy, fresh start); kept for the whole session. */
    val collectionNotice: String? = null,
    /** True when the collection cannot be written this session: purchases, rewards, achievements and decks are refused. */
    val collectionReadOnly: Boolean = false,
    /** Journey (0.3.0): what the profile just received ("+5 ◆ por descoberta nova", achievements). Shown on the next journey screen; not saved. */
    val journeyNotice: String? = null,
    /** The profile's Crônica (0.6.0): what the local journeys confirmed (same file as the collection). Remote rooms never touch it. */
    val chronicle: Chronicle = Chronicle(),
    /** What the codex has seen and paid nothing (0.6.0 Etapa 4: [CollectionProfile.codexSeen], ascending). Remote rooms never touch it. */
    val codexSeen: List<String> = emptyList(),
    /**
     * The journey the "Nova jornada" setup screen starts ([JourneyDefinition.id]): the Presente's ([JourneyCatalogue.WORLD1_ID]) by
     * default, Voltéria after "Voltéria (piloto)" on the title screen ([RessonanciaViewModel.openJourneySetup]). Not saved.
     */
    val setupJourneyId: String = JourneyCatalogue.WORLD1_ID,
    /** Grau da Escada da Fenda selecionado no Hub para a próxima jornada (0 = padrão, 1..10 = Ascensão). */
    val setupRiftLevel: Int = 0,
    /**
     * One sentence on the setup screen about why it shows the Presente: Voltéria was asked for by a profile that no longer has it ("Regras
     * de teste" turned off after starting Voltéria by them): [VOLTERIA_LOCKED_SETUP_NOTICE_PT]. Null otherwise. Not saved.
     */
    val setupNoticePt: String? = null,
    /** Consumed by the first planning screen of a newly committed local fight. */
    val pendingEnemyEntranceAttemptId: String? = null,
    val seenSolvarraPrologue: Boolean = false,
    val seenVolteriaPrologue: Boolean = false,
    val activePrologueEraId: String? = null,
    /** MOB-5: "Vibração" no replay (só arquivo de preferências; ligada por padrão). */
    val hapticsEnabled: Boolean = true,
    /** MOB-2 (T, debug only): "Bot avisa antes (bridge-10, teste)". Always false in release ([setBotAnnouncesFirst]). */
    val botAnnouncesFirst: Boolean = false,
    /** MOB-2 / R4-2 (memory only): the resultId of the solo turn whose announcement the bot did not keep ("Ilsa mudou de plano"). */
    val botChangedPlanResultId: String? = null,
    /** Ritual visual celebratório ativo (Onda 1: compras, contratos, streak, Passe, nota S e fim de jornada). */
    val activeRewardRitual: RewardRitualData? = null,
    /** Onda 2: status de sincronização em nuvem / relógio confiável. */
    val cloudSyncStatusPt: String? = null,
    val dailyLeaderboard: List<DailyLeaderboardEntry> = emptyList(),
    val billingAvailability: BillingAvailability = BillingAvailability.MERCHANT_PENDING
) {
    val diamonds: Int get() = collection.diamonds

    /**
     * B4.2: this profile has Voltéria ([VolteriaAccess]); without it nothing of Voltéria shows, not even "Isto muda Voltéria". Desde a
     * Etapa 6, é o `WorldGrant` de Voltéria na posse do perfil ([ProfileEntitlements.ofCollection]: fonte `PILOT`, derivada e nunca
     * gravada). As telas leem a posse só por [ProfileEntitlements] (B6.5), nunca por um campo deste estado.
     */
    val volteriaUnlocked: Boolean get() = VolteriaAccess.isUnlocked(collection, playtestRulesEnabled)

    /** The journey the setup screen starts ([setupJourneyId]); an unknown id falls back to the Presente's. */
    val setupJourney: JourneyDefinition get() = JourneyCatalogue.definitionOrNull(setupJourneyId) ?: JourneyCatalogue.world1

    /**
     * Starting from the setup screen replaces an adventure that is still going (there is one save only): the screen asks first ("Substituir
     * a aventura salva?", B4.2). A journey that is over has nothing left to lose: no question.
     */
    val startReplacesSavedAdventure: Boolean get() = hasValidSave && adventure?.journey?.phase != JourneyPhase.FINISHED

    val activeCombat: CombatState?
        get() = adventure?.activeCombat

    fun activeHumanPlannerHero(): HeroId {
        val adv = adventure ?: return HeroId.RHEN
        val combat = adv.activeCombat ?: return adv.humanHero
        return when (adv.mode) {
            GameMode.SOLO_BOT -> adv.humanHero
            GameMode.LOCAL_DUO -> combat.activePlannerInDuo
        }
    }
}

/** Exact startup notices of the collection file (shown on the collection and merchant screens). Plain Portuguese, no file jargon. */
internal object CollectionNoticesPt {
    const val NEWER_VERSION =
        "Esta coleção foi salva por uma versão mais nova do jogo. Atualize o app para usar seus Diamantes e cartas. Nada foi apagado."
    const val RESTORED_FROM_BACKUP =
        "O arquivo da coleção estava ilegível. Uma cópia dele foi guardada e a coleção foi restaurada da última cópia boa."
    /** The v2 file (and its copy) were unusable and the profile came back from the file of before the 0.6.0 update. */
    const val RESTORED_FROM_V1 =
        "A coleção estava ilegível e foi recuperada da cópia anterior à atualização; Diamantes ganhos depois dela podem ter se perdido."
    const val RESTORED_FROM_V1_NOT_SAVED =
        "A coleção estava ilegível e foi recuperada da cópia anterior à atualização; Diamantes ganhos depois dela podem ter se perdido. " +
            "Nada será gravado nesta sessão para não perder o arquivo."
    /** Nunca houve v2: o arquivo de antes da atualização estava ilegível e a coleção veio da cópia de reserva dele (intacto). */
    const val RESTORED_FROM_RESERVE =
        "O arquivo da coleção estava ilegível e a coleção foi recuperada da cópia de reserva. Nada foi apagado."
    const val RESTORED_FROM_RESERVE_NOT_SAVED =
        "O arquivo da coleção estava ilegível e a coleção foi recuperada da cópia de reserva. " +
            "Nada será gravado nesta sessão para não perder o arquivo."
    const val STARTED_FRESH =
        "O arquivo da coleção estava ilegível e não havia cópia boa para restaurar. Uma cópia dele foi guardada e a coleção " +
            "recomeçou com as cartas iniciais."
    const val RESTORED_NOT_SAVED =
        "O arquivo da coleção estava ilegível e não foi possível guardar uma cópia dele. A última cópia boa está sendo mostrada, " +
            "mas nada será gravado nesta sessão para não perder o arquivo."
    const val FRESH_NOT_SAVED =
        "O arquivo da coleção estava ilegível e não foi possível guardar uma cópia dele. A coleção mostra só as cartas iniciais " +
            "e nada será gravado nesta sessão para não perder o arquivo."
}

/**
 * 0.6.0 Etapa 8 (B8.12, Implementação 04/11): the turn's bot decisions appended to the report, keeping only the
 * [BotUtilityCatalogue.TRACE_MAX_ENTRIES] most recent lines (the oldest are dropped), so the save does not grow without bound.
 */
internal fun PlaytestReport.withBotDecisions(traces: List<BotDecisionTrace>): PlaytestReport =
    if (traces.isEmpty()) this else copy(botDecisions = (botDecisions + traces).takeLast(BotUtilityCatalogue.TRACE_MAX_ENTRIES))

internal fun collectionNoticeFor(load: CollectionLoad): String? = when (load) {
    is CollectionLoad.Loaded, is CollectionLoad.Migrated -> null
    is CollectionLoad.NewerSchemaReadOnly -> CollectionNoticesPt.NEWER_VERSION
    is CollectionLoad.RestoredFromBackup -> when {
        // "Recuperada da cópia anterior à atualização" só quando um v2 existiu e se perdeu; sem v2, foi a cópia de reserva do v1.
        load.fromLegacyV1 && load.v2Lost -> if (load.corruptCopy != null) CollectionNoticesPt.RESTORED_FROM_V1 else CollectionNoticesPt.RESTORED_FROM_V1_NOT_SAVED
        load.fromLegacyV1 -> if (load.corruptCopy != null) CollectionNoticesPt.RESTORED_FROM_RESERVE else CollectionNoticesPt.RESTORED_FROM_RESERVE_NOT_SAVED
        load.corruptCopy != null -> CollectionNoticesPt.RESTORED_FROM_BACKUP
        else -> CollectionNoticesPt.RESTORED_NOT_SAVED
    }
    is CollectionLoad.StartedFresh ->
        if (load.corruptCopy != null) CollectionNoticesPt.STARTED_FRESH else CollectionNoticesPt.FRESH_NOT_SAVED
}

/** Semente padrão preservada para cenários de treino/referência. */
internal const val REFERENCE_SCENARIO_DEFAULT_SEED = 20261019L

private val defaultSeedRandom = java.security.SecureRandom()

/** Sorteia uma semente positiva não-zero para novas jornadas/aventuras sem código de teste fixo (PN-3). */
internal fun defaultRandomSeed(): Long {
    val candidate = defaultSeedRandom.nextLong() and Long.MAX_VALUE
    return if (candidate == 0L) 1L else candidate
}

class RessonanciaViewModel(
    private val saveRepository: SaveRepository,
    /** Where the profile (collection + Diamantes) lives; null keeps it in memory only (tests, previews). */
    private val collectionRepository: CollectionRepository? = null,
    /** Which eras pay Diamantes: the catalogue's; a test injects Voltéria as paying to prove the codex credit (B5.13). */
    private val eraPayability: EraPayability = EraCatalogue.payability,
    /** Generates a fresh seed for new adventures/journeys without an explicit test seed (PN-3); injectable for deterministic tests. */
    private val seedGenerator: () -> Long = ::defaultRandomSeed,
    /** Em release (`false`), trava o app no recorte do Teste Fechado #1; em debug (`true`), permite alternar regras e seeds. */
    private val debugToolsEnabled: Boolean = BuildConfig.DEBUG,
    /** L1-4: registro local de ritmo e retenção (arquivo próprio). Só recebe chamadas; nada dele volta ao jogo. Null: desligado. */
    private val productTelemetry: ProductTelemetryStore? = null,
    /** Onda 2: repositório offline-first de Cloud Save, relógio confiável e Desafio Diário. */
    private val wave2Repository: Wave2Repository? = null,
    /** Onda 2: fronteira de cobrança real (Play Billing quando a conta Comerciante for ativada). */
    private val billingGateway: BillingGateway = LocalReadinessBillingGateway(),
    /** Last, so the tests' trailing lambda (`RessonanciaViewModel(repo) { clock }`) stays the clock. */
    private val monotonicClockMs: () -> Long = { System.nanoTime() / 1_000_000L }
) : ViewModel() {

    private val _uiState = MutableStateFlow(RessonanciaUiState())
    val uiState: StateFlow<RessonanciaUiState> = _uiState.asStateFlow()

    private var planningStartMonotonicMs: Long = monotonicClockMs()
    private var rhenLastPlanningDurationMs: Long = 0L
    private var ilsaLastPlanningDurationMs: Long = 0L

    private val collectionLoad: CollectionLoad = collectionRepository?.load() ?: CollectionLoad.Loaded(CollectionProfile())
    private val economy = ProfileEconomy(collectionRepository, collectionLoad.profile, eraPayability)
    private val collectionStartupNotice: String? = collectionNoticeFor(collectionLoad)
    /** Rewards whose write failed and were already announced in [RessonanciaUiState.journeyNotice] (memory only; avoids repeats). */
    private val unsavedRewardsAnnounced = mutableSetOf<String>()
    /** Lembra em memória se o J.4 estava ativo antes de ligar T.3 para restaurá-lo ao desligar T.3. */
    private var restoreJ4WhenPlaytestEnds: Boolean? = null

    init {
        reloadFromDisk()
        observeTelemetry()
    }

    /** L1-4: o app entrou/saiu do primeiro plano (sessões). Chamado pela Activity; não muda o estado do jogo. */
    fun onAppForegrounded() {
        productTelemetry?.onAppForeground()
        observeTelemetry()
    }

    fun onAppBackgrounded() {
        productTelemetry?.onAppBackground()
    }

    /** L1-4: entrega o estado já confirmado ao registro de produto (comparação em memória; grava só em marcos, fora desta thread). */
    private fun observeTelemetry() {
        productTelemetry?.observe(_uiState.value)
    }

    /** Re-reads the adventure save and preferences; the collection profile is kept as it is in memory (already on disk). */
    fun reloadFromDisk() {
        reloadAdventureFromDisk()
        // A crash between the adventure save and the profile save must not lose Diamantes: the journey keeps the reward events, the
        // profile pays each discovery once. The same for the Crônica: the saved journey's confirmed pivots are written again (a no-op
        // when they already are).
        _uiState.value.adventure?.takeIf { it.journey != null }?.let {
            syncJourneyProfile(it, announce = false)
            recordJourneyChronicle(it)
            recordJourneyCodex(it)
        }
        // B5.13 (D5): the discoveries seen while their era paid nothing pay once, by key, when the era pays (today: nothing to do).
        creditCodexKeys()
        publishProfile()
    }

    /**
     * B5.13: pays, once by key, the codex keys whose era pays now ([ProfileEconomy.creditCodexKeys]); a no-op while no era of a seen key
     * pays (Voltéria in pilot). Called on every start ([reloadFromDisk]) and at the end of each local journey ([persistAndCommitUiState]).
     */
    private fun creditCodexKeys(announce: Boolean = false) {
        val result = economy.creditCodexKeys()
        if (result.granted <= 0) return
        publishProfile()
        if (announce) addJourneyNotice("+${result.granted} ◆ pelo Códex")
    }

    private fun publishProfile() {
        _uiState.value = _uiState.value.copy(
            collection = economy.collection,
            diamondLedger = economy.profile.ledger,
            collectionNotice = collectionStartupNotice,
            collectionReadOnly = economy.isReadOnly,
            chronicle = economy.profile.chronicle,
            codexSeen = economy.profile.codexSeen
        )
    }

    /** The profile as saved (collection, balance, ledger): used by the report exporter. */
    fun economyReport(): EconomyReport = EconomyReport.from(economy.profile)

    /**
     * Buys a collectible card. [purchaseId] must be generated once per confirmation (the dialog does) so that a double tap or a
     * replayed call is [ShopStatus.ALREADY_PROCESSED] and never charges twice. Saved atomically before the balance changes.
     */
    fun purchaseCard(cardId: CardAbilityId, purchaseId: String = UUID.randomUUID().toString()): PurchaseResult {
        val result = economy.purchase(cardId, purchaseId)
        if (result.status == ShopStatus.PURCHASED) publishProfile()
        return result
    }

    /** Remembers the deck of [hero] for the next fight's deck screen. False if invalid or not saved. */
    fun saveLastDeck(
        hero: HeroId,
        abilities: List<CardAbilityId>,
        config: RulesetConfig = RulesetCatalogue.localJourneyRuleset
    ): Boolean {
        val ok = economy.saveLastDeck(hero, abilities, config)
        if (ok) publishProfile()
        return ok
    }

    /**
     * Remembers the decks and the pair's Ponte in the profile in one atomic write (the collection's deck screen, and the deck step of a
     * journey that offered a choice of Ponte). [bridge] null keeps the last one. The next new journey starts from them.
     */
    fun saveDeckChoice(
        decks: Map<HeroId, List<CardAbilityId>>,
        bridge: CardAbilityId?,
        config: RulesetConfig = RulesetCatalogue.localJourneyRuleset
    ): Boolean {
        val ok = economy.saveDeckChoice(decks, bridge, config)
        if (ok) publishProfile()
        return ok
    }

    /**
     * Pays the new discoveries of [events] (journeys of [definition]; the first world by default, the only one): once per achievement
     * key, so a replay or another journey of the same route pays 0. Meant to be called by the journey when a win is confirmed.
     */
    fun applyRewardEvents(events: List<JourneyRewardEvent>, definition: JourneyDefinition = JourneyCatalogue.world1): RewardResult {
        val result = economy.applyRewardEvents(events, definition)
        if (result.granted > 0) publishProfile()
        return result
    }

    /**
     * "Reescrever a Crônica": back to the start of the timeline, in one atomic write of the profile. Diamantes, cards, decks, redeemed
     * discoveries and the ledger stay as they are; a journey in progress keeps the Crônica it froze when it started. False when the write
     * failed (read-only collection included); nothing changed then.
     */
    fun rewriteChronicle(): Boolean {
        val before = economy.profile.chronicle
        val ok = economy.rewriteChronicle()
        if (ok && economy.profile.chronicle != before) publishProfile()
        return ok
    }

    /**
     * Writes to the profile's Crônica the pivots LOCAL journey [adventure] has confirmed ([ChronicleRules.confirmedPivots]: only
     * choices already committed, and a Prova only once it ended). Called only after a step of the journey was saved
     * ([persistAndCommitUiState]) or when a saved journey is read back ([reloadFromDisk]): never for a preview, a vote still open or a
     * scene on screen. Idempotent (each journey writes each pivot once); a failed write does not stop the journey and is retried on
     * the next step, since the writes are derived from the saved state. Remote rooms never get here.
     */
    private fun recordJourneyChronicle(adventure: AdventureState) {
        if (adventure.journey == null) return
        val before = economy.profile.chronicle
        economy.recordChronicle(ChronicleRules.confirmedPivots(adventure))
        if (economy.profile.chronicle != before) publishProfile()
    }

    /**
     * Writes to the profile's codex what LOCAL journey [adventure] has seen and paid nothing ([CodexRules.seenKeys]: the `SCENE` key of
     * each echo variant of an act whose choice was confirmed, and, in an era without payment, the keys of its reward events), in the same
     * atomic file as the collection ([ProfileEconomy.recordCodexSeen]). Called at the same moments as [recordJourneyChronicle]: after a
     * step was saved, or when a saved journey is read back; never for a preview or a scene still on screen. Idempotent; a failed write is
     * retried on the next step. Nothing goes to the redeemed (paid) keys. Remote rooms never get here.
     */
    private fun recordJourneyCodex(adventure: AdventureState) {
        if (adventure.journey == null) return
        val before = economy.profile.codexSeen
        economy.recordCodexSeen(CodexRules.seenKeys(adventure))
        if (economy.profile.codexSeen != before) publishProfile()
    }

    /** Hook for the one-off achievements ([ShopPricing.ACHIEVEMENT_FIRST_KAEL_VICTORY], [ShopPricing.ACHIEVEMENT_FIRST_UNISON]). Not wired to the fight yet. */
    fun grantAchievement(achievementId: String): RewardResult {
        val result = economy.grantAchievement(achievementId)
        if (result.granted > 0) publishProfile()
        return result
    }

    private fun reloadAdventureFromDisk() {
        val prefs = saveRepository.loadPreferencesOrDefault()
        val progress = economy.mergeVictoryProgress(saveRepository.loadVictoryProgressOrDefault())
        val effectivePlaytest = debugToolsEnabled && prefs.playtestRulesEnabled
        val effectiveJ4 = if (debugToolsEnabled) prefs.j4TechniquesEnabled else true
        val effectiveJ4Loan = debugToolsEnabled && prefs.j4UnlockAllTechniquesForTest
        val effectiveDuoBreak = debugToolsEnabled && prefs.duoBreakEnabled
        when (val outcome = saveRepository.load()) {
            is SaveLoadOutcome.NoSaveFound -> {
                _uiState.value = RessonanciaUiState(
                    currentScreen = AppScreen.HOME,
                    hasValidSave = false,
                    reducedMotionEnabled = prefs.reducedMotionEnabled,
                    soundEffectsEnabled = prefs.soundEffectsEnabled,
                    musicAmbienceEnabled = prefs.musicAmbienceEnabled,
                    narrationEnabled = prefs.narrationEnabled,
                    playbackSpeedMultiplier = prefs.playbackSpeedMultiplier,
                    firstMatchTips = prefs.firstMatchTips,
                    playtestRulesEnabled = effectivePlaytest,
                    j4TechniquesEnabled = effectiveJ4,
                    j4UnlockAllTechniquesForTest = effectiveJ4Loan,
                    duoBreakEnabled = effectiveDuoBreak,
                    seenDuoBreakTip = prefs.seenDuoBreakTip,
                    debugToolsEnabled = debugToolsEnabled,
                    victoryProgress = progress,
                    seenSolvarraPrologue = prefs.seenSolvarraPrologue,
                    seenVolteriaPrologue = prefs.seenVolteriaPrologue
                )
            }

            is SaveLoadOutcome.Loaded -> {
                val snap = outcome.snapshot
                var restoredAdventure = snap.adventure
                // Presentation only: steps saved by older builds are rebuilt from the confirmed events (0.2.3
                // showed the Double Resonance damage twice). The save is not rewritten for this.
                var pendingAnim = snap.pendingAnimationResult?.let(TurnPlaybackBuilder::withRebuiltPresentation)
                var pendingStepIdx = pendingAnim?.let { snap.pendingPlaybackStepIndex.coerceIn(0, it.causeAndEffectSteps.size) }
                    ?: snap.pendingPlaybackStepIndex
                var lastCompleted = snap.lastCompletedTurnResult?.let(TurnPlaybackBuilder::withRebuiltPresentation)
                var restoredReport = snap.playtestReport
                var restoredProgress = economy.mergeVictoryProgress(snap.victoryProgress)
                var reloadToast: String? = null

                // §4.1: If resuming a turn where both plans were confirmed and no result was saved yet, resolve once
                // and persist before exposing; if result was already saved in pendingAnimationResult, only display it!
                val combat = restoredAdventure.activeCombat
                if (combat != null &&
                    combat.phase == CombatPhase.PLANNING &&
                    combat.planRhen.isConfirmed &&
                    combat.planIlsa.isConfirmed &&
                    pendingAnim == null
                ) {
                    val resultId = "turn_${combat.combatId}_${combat.attemptId}_${combat.turnNumber}"
                    val autoDiscard = if (restoredAdventure.mode == GameMode.SOLO_BOT) {
                        setOf(restoredAdventure.humanHero.partner())
                    } else {
                        emptySet()
                    }
                    val turnRes = GameEngine.resolveTurn(
                        state = combat,
                        planRhen = combat.planRhen,
                        planIlsa = combat.planIlsa,
                        resultId = resultId,
                        autoDiscardExcessForHeroes = autoDiscard
                    )
                    val turnTelemetry = TelemetryRecorder.recordTurnTelemetry(
                        botHeroId = if (restoredAdventure.mode == GameMode.SOLO_BOT) restoredAdventure.humanHero.partner() else null,
                        botPolicyVersion = combat.planFor(restoredAdventure.humanHero.partner()).botPolicyVersion ?: "legacy-unknown",
                        preTurnState = combat,
                        postTurnResult = turnRes,
                        rhenPlanningMs = 0L,
                        ilsaPlanningMs = 0L
                    )
                    val nextCombat = if (restoredAdventure.mode == GameMode.LOCAL_DUO &&
                        turnRes.nextState.phase == CombatPhase.PLANNING
                    ) {
                        turnRes.nextState.copy(awaitingPassDeviceScreen = true)
                    } else {
                        turnRes.nextState
                    }
                    val candidateAdv = restoredAdventure.copy(
                        rhenHp = nextCombat.rhen.hp,
                        ilsaHp = nextCombat.ilsa.hp,
                        rng = nextCombat.rng,
                        activeCombat = nextCombat
                    )
                    val candidateReport = appendTurnTelemetryToReport(
                        resolution = turnRes,
                        report = restoredReport,
                        adventure = candidateAdv,
                        combatAfterTurn = nextCombat,
                        turnTelemetry = turnTelemetry
                    )
                    val candidateProgress = restoredProgress.recordConfirmedVictory(candidateAdv)
                    val saveRes = saveRepository.saveAtomic(
                        SaveSnapshot(
                            rulesetVersion = candidateAdv.rulesetVersion,
                            contentVersion = candidateAdv.contentVersion,
                            lastCommitId = resultId,
                            savedAtEpochMs = System.currentTimeMillis(),
                            adventure = candidateAdv,
                            pendingAnimationResult = turnRes,
                            pendingPlaybackStepIndex = 0,
                            lastCompletedTurnResult = turnRes,
                            playtestReport = candidateReport,
                            reducedMotionEnabled = snap.reducedMotionEnabled,
                            soundEffectsEnabled = snap.soundEffectsEnabled,
                            musicAmbienceEnabled = snap.musicAmbienceEnabled,
                            narrationEnabled = snap.narrationEnabled,
                            playbackSpeedMultiplier = snap.playbackSpeedMultiplier,
                            firstMatchTips = snap.firstMatchTips,
                            victoryProgress = candidateProgress
                        )
                    )
                    if (saveRes.isSuccess) {
                        restoredAdventure = candidateAdv
                        pendingAnim = turnRes
                        pendingStepIdx = 0
                        lastCompleted = turnRes
                        restoredReport = candidateReport
                        restoredProgress = candidateProgress
                    } else {
                        reloadToast = "Falha ao persistir a resolução pendente ao retomar."
                    }
                }

                // §4.1: In Local Duo, if resuming combat planning, ensure privacy pass screen is shown before exposing a hand
                val combatAfterCheck = restoredAdventure.activeCombat
                if (restoredAdventure.mode == GameMode.LOCAL_DUO &&
                    combatAfterCheck != null &&
                    combatAfterCheck.phase == CombatPhase.PLANNING &&
                    pendingAnim == null
                ) {
                    restoredAdventure = restoredAdventure.copy(
                        activeCombat = combatAfterCheck.copy(awaitingPassDeviceScreen = true)
                    )
                }

                _uiState.value = RessonanciaUiState(
                    currentScreen = AppScreen.HOME,
                    hasValidSave = true,
                    adventure = restoredAdventure,
                    activeTurnResolutionModal = pendingAnim,
                    activeTurnPlaybackStepIndex = pendingStepIdx,
                    lastCompletedTurnResult = lastCompleted,
                    playtestReport = restoredReport,
                    victoryProgress = restoredProgress,
                    reducedMotionEnabled = snap.reducedMotionEnabled,
                    soundEffectsEnabled = snap.soundEffectsEnabled,
                    musicAmbienceEnabled = snap.musicAmbienceEnabled,
                    narrationEnabled = snap.narrationEnabled,
                    playbackSpeedMultiplier = snap.playbackSpeedMultiplier,
                    firstMatchTips = if (snap.adventure.activeCombat?.isReferenceScenario == true || snap.adventure.adventureId.startsWith("ref_adv_")) snap.firstMatchTips else snap.firstMatchTips.bindFirstAdventure(snap.adventure.adventureId),
                    playtestRulesEnabled = effectivePlaytest,
                    j4TechniquesEnabled = effectiveJ4,
                    j4UnlockAllTechniquesForTest = effectiveJ4Loan,
                    duoBreakEnabled = effectiveDuoBreak,
                    seenDuoBreakTip = prefs.seenDuoBreakTip,
                    debugToolsEnabled = debugToolsEnabled,
                    statusToastMessage = reloadToast,
                    seenSolvarraPrologue = prefs.seenSolvarraPrologue,
                    seenVolteriaPrologue = prefs.seenVolteriaPrologue
                )
            }

            is SaveLoadOutcome.IncompatibleSave -> {
                _uiState.value = RessonanciaUiState(
                    currentScreen = AppScreen.HOME,
                    hasValidSave = false,
                    incompatibleSaveNotice = outcome.messagePt,
                    salvagedReportFromIncompatibleSave = outcome.salvagedReport,
                    playtestReport = outcome.salvagedReport,
                    reducedMotionEnabled = prefs.reducedMotionEnabled,
                    soundEffectsEnabled = prefs.soundEffectsEnabled,
                    musicAmbienceEnabled = prefs.musicAmbienceEnabled,
                    narrationEnabled = prefs.narrationEnabled,
                    playbackSpeedMultiplier = prefs.playbackSpeedMultiplier,
                    firstMatchTips = prefs.firstMatchTips,
                    playtestRulesEnabled = effectivePlaytest,
                    j4TechniquesEnabled = effectiveJ4,
                    j4UnlockAllTechniquesForTest = effectiveJ4Loan,
                    duoBreakEnabled = effectiveDuoBreak,
                    seenDuoBreakTip = prefs.seenDuoBreakTip,
                    debugToolsEnabled = debugToolsEnabled,
                    victoryProgress = progress,
                    seenSolvarraPrologue = prefs.seenSolvarraPrologue,
                    seenVolteriaPrologue = prefs.seenVolteriaPrologue
                )
            }

            is SaveLoadOutcome.CorruptedSave -> {
                _uiState.value = RessonanciaUiState(
                    currentScreen = AppScreen.HOME,
                    hasValidSave = false,
                    incompatibleSaveNotice = outcome.messagePt,
                    reducedMotionEnabled = prefs.reducedMotionEnabled,
                    soundEffectsEnabled = prefs.soundEffectsEnabled,
                    musicAmbienceEnabled = prefs.musicAmbienceEnabled,
                    narrationEnabled = prefs.narrationEnabled,
                    playbackSpeedMultiplier = prefs.playbackSpeedMultiplier,
                    firstMatchTips = prefs.firstMatchTips,
                    playtestRulesEnabled = effectivePlaytest,
                    j4TechniquesEnabled = effectiveJ4,
                    j4UnlockAllTechniquesForTest = effectiveJ4Loan,
                    duoBreakEnabled = effectiveDuoBreak,
                    seenDuoBreakTip = prefs.seenDuoBreakTip,
                    debugToolsEnabled = debugToolsEnabled,
                    victoryProgress = progress,
                    seenSolvarraPrologue = prefs.seenSolvarraPrologue,
                    seenVolteriaPrologue = prefs.seenVolteriaPrologue
                )
            }
        }
        // MOB-5: the vibration switch lives only in the preferences file, whatever the save outcome.
        _uiState.value = _uiState.value.copy(hapticsEnabled = prefs.hapticsEnabled, botAnnouncesFirst = debugToolsEnabled && prefs.botAnnouncesFirst)
    }

    fun navigateTo(screen: AppScreen) {
        val target = if (screen == AppScreen.REMOTE_ROOM && !debugToolsEnabled) AppScreen.MORE else screen
        _uiState.value = _uiState.value.copy(
            currentScreen = target,
            statusToastMessage = null
        )
        observeTelemetry()
    }

    fun clearToast() {
        _uiState.value = _uiState.value.copy(statusToastMessage = null)
    }

    /** Quebra em Dupla: a dica única foi vista. Só o arquivo de preferências muda, então vale para toda jornada deste aparelho. */
    private fun markDuoBreakTipSeen() {
        val current = _uiState.value
        if (current.seenDuoBreakTip) return
        val next = current.copy(seenDuoBreakTip = true)
        _uiState.value = next
        saveRepository.savePreferencesAtomic(preferencesSnapshotOf(next))
    }

    fun acknowledgeFirstMatchTip(key: String) {
        if (key == DUO_BREAK_TIP_KEY) return markDuoBreakTipSeen()
        val current = _uiState.value
        persistAndCommitUiState("tip_$key", current.copy(firstMatchTips = current.firstMatchTips.copy(
            acknowledged = current.firstMatchTips.acknowledged + key
        )), "Não foi possível salvar a dica lida.")
    }

    fun dismissFirstMatchTips() {
        if (duoBreakTip(_uiState.value) != null) markDuoBreakTipSeen()
        val current = _uiState.value
        persistAndCommitUiState("dismiss_tips", current.copy(firstMatchTips = current.firstMatchTips.copy(
            dismissed = true
        )), "Não foi possível salvar a preferência de dicas.")
    }

    fun restartFirstMatchTips() {
        val current = _uiState.value
        val adventure = current.adventure
        val id = adventure?.takeUnless { it.activeCombat?.isReferenceScenario == true || it.adventureId.startsWith("ref_adv_") }?.adventureId
        val restarted = persistAndCommitUiState("restart_tips", current.copy(firstMatchTips = FirstMatchTipsProgress(adventureId = id), seenDuoBreakTip = false),
            "Não foi possível reiniciar as dicas.")
        // A dica da Quebra em Dupla mora só nas preferências, que o save de uma jornada não grava.
        if (restarted && current.seenDuoBreakTip) saveRepository.savePreferencesAtomic(preferencesSnapshotOf(_uiState.value))
    }

    fun setReducedMotion(enabled: Boolean) {
        val current = _uiState.value
        val candidate = current.copy(
            reducedMotionEnabled = enabled,
            statusToastMessage = null
        )
        persistAndCommitUiState(
            commitId = "toggle_reduced_motion_$enabled",
            candidateState = candidate,
            failureMessagePt = "Falha ao salvar a preferência de movimento reduzido."
        )
    }

    fun setSoundEffectsEnabled(enabled: Boolean) {
        val current = _uiState.value
        val candidate = current.copy(
            soundEffectsEnabled = enabled,
            statusToastMessage = null
        )
        persistAndCommitUiState(
            commitId = "toggle_sfx_$enabled",
            candidateState = candidate,
            failureMessagePt = "Falha ao salvar a preferência de efeitos sonoros."
        )
    }

    fun setMusicAmbienceEnabled(enabled: Boolean) {
        val current = _uiState.value
        val candidate = current.copy(
            musicAmbienceEnabled = enabled,
            statusToastMessage = null
        )
        persistAndCommitUiState(
            commitId = "toggle_music_$enabled",
            candidateState = candidate,
            failureMessagePt = "Falha ao salvar a preferência de ambiência."
        )
    }

    /**
     * MOB-2 (T): "Bot avisa antes (bridge-10, teste)". Só em debug (release ignora) e só no arquivo de preferências. Ligada, o bot do solo
     * planeja com [BotPolicies.soloPolicyFor] (bridge-10) e publica o anúncio no plano não confirmado dele ([syncSoloBotAnnouncement]).
     */
    fun setBotAnnouncesFirst(enabled: Boolean) {
        if (!debugToolsEnabled) return
        val current = _uiState.value
        if (current.botAnnouncesFirst == enabled) return
        val candidate = current.copy(botAnnouncesFirst = enabled, statusToastMessage = null)
        if (saveRepository.savePreferencesAtomic(preferencesSnapshotOf(candidate)).isFailure) {
            _uiState.value = current.copy(statusToastMessage = "Falha ao salvar a preferência do aviso do bot.")
            return
        }
        _uiState.value = candidate
        syncSoloBotAnnouncement()
    }

    /** MOB-2: the debug key as the solo bot reads it; false in release whatever the preferences file says. */
    private fun soloBotAnnouncesFirst(): Boolean = debugToolsEnabled && _uiState.value.botAnnouncesFirst

    /**
     * R4-2: whether the bridge-10 PLAN kept the announcement, as the core says ([br.com.ressonancia.core.bot.BotPlanOutcome.announcementKept]:
     * null outside UTILITY_10 and for a Fallen bot). false → [RessonanciaUiState.botChangedPlanResultId] → strip "Ilsa mudou de plano".
     * What happens in the resolution (a target that falls first) is not judged here.
     */
    internal fun soloBotAnnouncementKept(outcome: br.com.ressonancia.core.bot.BotPlanOutcome?): Boolean? = outcome?.announcementKept

    /**
     * MOB-2 (T): with the key on, puts the solo bot's announcement ([BotPolicies.announce], pure; it ignores both plans) in the bot's
     * UNCONFIRMED plan, so the human sees it through the public view (chip by the portrait). On confirmation [confirmActiveHeroPlan]
     * recomputes the same announcement with the same policy and keeps it. Key off: clears a leftover announcement, so the bot's open plan
     * is empty as it always was. Memory only: the next save carries it, and a reload recomputes it. Idempotent; no-op outside a local solo
     * planning phase.
     */
    fun syncSoloBotAnnouncement() {
        val current = _uiState.value
        val adv = current.adventure ?: return
        if (adv.mode != GameMode.SOLO_BOT) return
        val combat = adv.activeCombat ?: return
        if (combat.phase != CombatPhase.PLANNING) return
        val botHero = adv.humanHero.partner()
        val botPlan = combat.planFor(botHero)
        if (botPlan.isConfirmed) return
        val signals = if (soloBotAnnouncesFirst() && !combat.hero(botHero).isFallen) {
            val config = RulesetCatalogue.configFor(combat)
            BotPolicies.announce(BotPolicies.soloPolicyFor(config, botAnnouncesFirst = true), combat, botHero, config)
        } else emptyList()
        if (botPlan.pings == signals) return
        _uiState.value = current.copy(adventure = adv.copy(activeCombat = combat.updatePlan(botHero) { it.copy(pings = signals) }))
    }

    /** MOB-5: interruptor "Vibração". Grava só o arquivo de preferências (o save da jornada não muda) antes de a tela mudar. */
    fun setHapticsEnabled(enabled: Boolean) {
        val current = _uiState.value
        val candidate = current.copy(hapticsEnabled = enabled, statusToastMessage = null)
        if (saveRepository.savePreferencesAtomic(preferencesSnapshotOf(candidate)).isFailure) {
            _uiState.value = current.copy(statusToastMessage = "Falha ao salvar a preferência de vibração.")
            return
        }
        _uiState.value = candidate
    }

    fun setNarrationEnabled(enabled: Boolean) {
        persistAndCommitUiState(
            commitId = "toggle_narration_$enabled",
            candidateState = _uiState.value.copy(narrationEnabled = enabled, statusToastMessage = null),
            failureMessagePt = "Falha ao salvar a preferência de narração."
        )
    }

    fun setPlaybackSpeedMultiplier(multiplier: Int) {
        val normalized = multiplier.coerceIn(1, 2)
        val current = _uiState.value
        val candidate = current.copy(
            playbackSpeedMultiplier = normalized,
            statusToastMessage = null
        )
        persistAndCommitUiState(
            commitId = "set_playback_speed_$normalized",
            candidateState = candidate,
            failureMessagePt = "Falha ao salvar a velocidade da sequência."
        )
    }

    /** FE-1: mantém o avanço do replay apenas em memória (elimina 2 fsyncs por passo na main thread). Persiste ao pular ou em ON_PAUSE. */
    fun updateTurnPlaybackStepIndex(stepIndex: Int) {
        val current = _uiState.value
        val modal = current.activeTurnResolutionModal ?: return
        val maxIdx = maxOf(0, modal.causeAndEffectSteps.size)
        val clamped = stepIndex.coerceIn(0, maxIdx)
        if (clamped == current.activeTurnPlaybackStepIndex) return
        _uiState.value = current.copy(
            activeTurnPlaybackStepIndex = clamped,
            statusToastMessage = null
        )
        observeTelemetry()
    }

    /** Persiste o índice atual de replay (chamado ao pular animação ou em ON_PAUSE). */
    fun persistPlaybackProgressIfNeeded() {
        val current = _uiState.value
        val modal = current.activeTurnResolutionModal ?: return
        persistAndCommitUiState(
            commitId = "${modal.resultId}_step_${current.activeTurnPlaybackStepIndex}",
            candidateState = current,
            failureMessagePt = "Falha ao salvar o progresso da apresentação."
        )
    }

    fun skipTurnPlaybackToEnd() {
        val current = _uiState.value
        val modal = current.activeTurnResolutionModal ?: return
        productTelemetry?.onReplaySkipped(current.activeTurnPlaybackStepIndex)
        updateTurnPlaybackStepIndex(modal.causeAndEffectSteps.size)
        persistPlaybackProgressIfNeeded()
    }

    fun setAccessibleHandListMode(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(accessibleHandListMode = enabled)
    }

    fun continueSavedAdventure() {
        val adv = _uiState.value.adventure ?: return
        val targetScreen = if (adv.activeCombat != null) {
            AppScreen.COMBAT
        } else {
            AppScreen.ADVENTURE_SCENE
        }
        planningStartMonotonicMs = monotonicClockMs()
        _uiState.value = _uiState.value.copy(
            currentScreen = targetScreen,
            statusToastMessage = null
        )
        observeTelemetry()
    }

    /** Saves the "Regras de teste" preference (preferences file only: never the save, so T.2 saves keep their bytes). */
    fun setPlaytestRulesEnabled(enabled: Boolean) {
        if (!debugToolsEnabled) return
        val current = _uiState.value
        val nextJ4 = if (enabled) {
            if (!current.playtestRulesEnabled) restoreJ4WhenPlaytestEnds = current.j4TechniquesEnabled
            false
        } else {
            val restored = restoreJ4WhenPlaytestEnds ?: current.j4TechniquesEnabled
            restoreJ4WhenPlaytestEnds = null
            restored
        }
        if (current.playtestRulesEnabled == enabled && current.j4TechniquesEnabled == nextJ4) return
        // Duas regras de teste nunca valem juntas: ligar o T.3 desliga a Quebra em Dupla.
        val nextDuoBreak = current.duoBreakEnabled && !enabled
        val result = saveRepository.savePreferencesAtomic(
            preferencesSnapshotOf(current).copy(playtestRulesEnabled = enabled, j4TechniquesEnabled = nextJ4, duoBreakEnabled = nextDuoBreak)
        )
        _uiState.value = if (result.isSuccess) {
            current.copy(playtestRulesEnabled = enabled, j4TechniquesEnabled = nextJ4, duoBreakEnabled = nextDuoBreak, statusToastMessage = null)
        } else {
            current.copy(statusToastMessage = "Falha ao salvar a preferência de regras de teste.")
        }
    }

    /**
     * "Quebra em Dupla (teste)": a próxima jornada NOVA de Solvarra (solo ou dupla no mesmo aparelho) começa no 5.0-J.5. Só em debug e só no
     * arquivo de preferências: a jornada em andamento segue nas regras dela. Ligar desliga o T.3 (e devolve o J.4 como estava antes dele).
     */
    fun setDuoBreakEnabled(enabled: Boolean) {
        if (!debugToolsEnabled) return
        if (_uiState.value.duoBreakEnabled == enabled) return
        if (enabled && _uiState.value.playtestRulesEnabled) setPlaytestRulesEnabled(false)
        val current = _uiState.value
        val result = saveRepository.savePreferencesAtomic(preferencesSnapshotOf(current).copy(duoBreakEnabled = enabled))
        _uiState.value = if (result.isSuccess) current.copy(duoBreakEnabled = enabled, statusToastMessage = null)
            else current.copy(statusToastMessage = "Falha ao salvar a preferência da Quebra em Dupla.")
    }

    /** Liga/desliga "Conjunto 5.0-J.4" para novas jornadas locais em debug; mutuamente exclusiva com T.3. */
    fun setJ4TechniquesEnabled(enabled: Boolean) {
        if (!debugToolsEnabled) return
        restoreJ4WhenPlaytestEnds = null
        val current = _uiState.value
        val nextT3 = if (enabled) false else current.playtestRulesEnabled
        if (current.j4TechniquesEnabled == enabled && current.playtestRulesEnabled == nextT3) return
        val result = saveRepository.savePreferencesAtomic(
            preferencesSnapshotOf(current).copy(j4TechniquesEnabled = enabled, playtestRulesEnabled = nextT3)
        )
        _uiState.value = if (result.isSuccess) {
            current.copy(j4TechniquesEnabled = enabled, playtestRulesEnabled = nextT3, statusToastMessage = null)
        } else {
            current.copy(statusToastMessage = "Falha ao salvar a preferência do conjunto J.4.")
        }
    }

    /** Liga/desliga no debug o empréstimo temporário de todas as cartas e Pontes válidas na jornada. */
    fun setJ4UnlockAllTechniquesForTest(enabled: Boolean) {
        if (!debugToolsEnabled) return
        val current = _uiState.value
        if (current.j4UnlockAllTechniquesForTest == enabled) return
        val result = saveRepository.savePreferencesAtomic(
            preferencesSnapshotOf(current).copy(j4UnlockAllTechniquesForTest = enabled)
        )
        _uiState.value = if (result.isSuccess) {
            current.copy(j4UnlockAllTechniquesForTest = enabled, statusToastMessage = null)
        } else {
            current.copy(statusToastMessage = "Falha ao salvar a opção de liberar cartas para teste.")
        }
    }

    /** Empréstimo em memória somente em debug quando ligado manualmente; exclui sempre cartas reprovadas (`unsoldAbilities`). */
    fun testLoanedCardsFor(
        adventure: AdventureState?,
        unlockAll: Boolean = _uiState.value.j4UnlockAllTechniquesForTest
    ): Set<CardAbilityId> =
        if (adventure?.journey != null && debugToolsEnabled && unlockAll) {
            val config = RulesetCatalogue.configFor(adventure)
            config.collectibleAbilities.intersect(RulesetCatalogue.cardsFor(config).keys)
        } else {
            emptySet()
        }

    private fun currentEpochDay(): Long =
        wave2Repository?.effectiveEpochDay(economy.collection.meta.maxEpochDaySeen)
            ?: java.time.LocalDate.now(java.time.ZoneId.systemDefault()).toEpochDay()

    fun todayEpochDay(): Long = currentEpochDay()

    fun saveDeckPresetFromCurrent(heroId: HeroId, name: String) {
        val cleanName = name.trim().take(24)
        if (cleanName.isEmpty()) {
            _uiState.value = _uiState.value.copy(statusToastMessage = "Informe um nome para o baralho.")
            return
        }
        val config = if (!debugToolsEnabled || _uiState.value.j4TechniquesEnabled)
            RulesetCatalogue.closedTestJourneyRuleset else RulesetCatalogue.localJourneyRuleset
        val abilities = economy.collection.deckSelection(config).abilities[heroId].orEmpty()
        if (abilities.size != 3) {
            _uiState.value = _uiState.value.copy(statusToastMessage = "Monte 3 técnicas válidas antes de salvar o preset.")
            return
        }
        val preset = SavedDeckPreset(
            name = cleanName,
            abilities = abilities,
            bridge = economy.collection.lastBridge
        )
        val out = economy.saveDeckPreset(heroId, preset)
        if (out.status == MetaActionStatus.SUCCESS) publishProfile()
        _uiState.value = _uiState.value.copy(statusToastMessage = out.messagePt)
    }

    fun applyDeckPreset(heroId: HeroId, preset: SavedDeckPreset) {
        val config = if (!debugToolsEnabled || _uiState.value.j4TechniquesEnabled)
            RulesetCatalogue.closedTestJourneyRuleset else RulesetCatalogue.localJourneyRuleset
        val currentDecks = economy.collection.deckSelection(config).abilities.toMutableMap()
        currentDecks[heroId] = preset.abilities
        saveDeckChoice(currentDecks, preset.bridge, config)
        _uiState.value = _uiState.value.copy(statusToastMessage = "Baralho \"${preset.name}\" aplicado para ${heroId.displayName}.")
    }

    fun setParentalPurchaseGuard(enabled: Boolean) {
        if (economy.setParentalPurchaseGuard(enabled)) {
            publishProfile()
            _uiState.value = _uiState.value.copy(
                statusToastMessage = if (enabled) "Confirmação parental ativada." else "Confirmação parental desativada."
            )
        }
    }

    fun applyVerifiedBillingPurchase(result: BillingFlowResult.Verified) {
        val out = when (result.productId) {
            br.com.ressonancia.core.wave2.BillingProductCatalogue.PRODUCT_ELO_PASS_GOLDEN ->
                economy.activateEloPassPremium(result.grantId)
            br.com.ressonancia.core.wave2.BillingProductCatalogue.PRODUCT_CLUB_SUPER_NARRATOR ->
                economy.activateClubSuperNarrator(result.grantId)
            else -> null
        }
        if (out != null && out.status == MetaActionStatus.SUCCESS) publishProfile()
        showRewardRitual(
            RewardRitualData(
                eyebrowPt = "Compra verificada",
                titlePt = "Item liberado!",
                subtitlePt = result.messagePt,
                isDiamondPurchase = true
            )
        )
    }

    fun postBillingStatusMessage(messagePt: String) {
        _uiState.value = _uiState.value.copy(
            billingAvailability = billingGateway.availability,
            statusToastMessage = messagePt
        )
    }

    fun attemptBillingPurchase(productId: String) {
        val result = billingGateway.launchPurchase(productId)
        _uiState.value = _uiState.value.copy(billingAvailability = billingGateway.availability)
        when (result) {
            is BillingFlowResult.Verified -> applyVerifiedBillingPurchase(result)
            is BillingFlowResult.PendingMerchantSetup -> {
                _uiState.value = _uiState.value.copy(statusToastMessage = result.messagePt)
            }
            is BillingFlowResult.Failed -> {
                _uiState.value = _uiState.value.copy(statusToastMessage = result.messagePt)
            }
        }
    }

    fun restoreBillingPurchases() {
        val restored = billingGateway.restorePurchases()
        if (restored.isEmpty()) {
            _uiState.value = _uiState.value.copy(
                billingAvailability = billingGateway.availability,
                statusToastMessage = "Nenhuma compra externa para restaurar (cobrança real aguarda ativação na Play Console)."
            )
            return
        }
        var count = 0
        for (item in restored.filterIsInstance<BillingFlowResult.Verified>()) {
            when (item.productId) {
                br.com.ressonancia.core.wave2.BillingProductCatalogue.PRODUCT_ELO_PASS_GOLDEN -> {
                    economy.activateEloPassPremium(item.grantId); count++
                }
                br.com.ressonancia.core.wave2.BillingProductCatalogue.PRODUCT_CLUB_SUPER_NARRATOR -> {
                    economy.activateClubSuperNarrator(item.grantId); count++
                }
            }
        }
        if (count > 0) publishProfile()
        _uiState.value = _uiState.value.copy(statusToastMessage = "$count compra(s) restaurada(s).")
    }

    fun refreshServerClock(): String {
        val repo = wave2Repository ?: return "Servidor não configurado (proteção monotônica local ativa)."
        val (snap, msg) = repo.refreshServerTime()
        if (snap != null) {
            economy.applyTrustedEpochDay(snap.serverEpochDay)
            publishProfile()
        }
        _uiState.value = _uiState.value.copy(cloudSyncStatusPt = msg, statusToastMessage = msg)
        return msg
    }

    fun syncCloudProfile(): String {
        val repo = wave2Repository ?: return "Servidor de nuvem não configurado. Save local seguro neste aparelho."
        return when (val out = repo.syncProfile(economy.toCloudPayload())) {
            is CloudSyncResult.Synced -> {
                economy.applyCloudSyncedRecord(out.record)
                publishProfile()
                _uiState.value = _uiState.value.copy(cloudSyncStatusPt = out.messagePt, statusToastMessage = out.messagePt)
                out.messagePt
            }
            is CloudSyncResult.Offline -> {
                _uiState.value = _uiState.value.copy(cloudSyncStatusPt = out.messagePt, statusToastMessage = out.messagePt)
                out.messagePt
            }
            is CloudSyncResult.Error -> {
                _uiState.value = _uiState.value.copy(cloudSyncStatusPt = out.messagePt, statusToastMessage = out.messagePt)
                out.messagePt
            }
        }
    }

    fun refreshDailyLeaderboard() {
        val repo = wave2Repository ?: return
        val (entries, err) = repo.fetchLeaderboard(currentEpochDay())
        _uiState.value = _uiState.value.copy(
            dailyLeaderboard = entries,
            cloudSyncStatusPt = err ?: _uiState.value.cloudSyncStatusPt
        )
    }

    fun startDailyChallenge() {
        val challenge = DailyChallengeCatalogue.forEpochDay(currentEpochDay())
        startNewJourney(
            mode = GameMode.SOLO_BOT,
            humanHero = HeroId.RHEN,
            customSeed = challenge.seed,
            definition = JourneyCatalogue.world1,
            config = RulesetCatalogue.closedTestJourneyRuleset,
            riftLevel = challenge.riftLevel
        )
    }

    fun claimEloPassMilestonePremium(level: Int) {
        val out = economy.claimEloPassMilestone(level, premium = true)
        if (out.status == MetaActionStatus.SUCCESS) {
            publishProfile()
            showRewardRitual(
                RewardRitualData(
                    eyebrowPt = "Trilha Dourada · Nv.$level",
                    titlePt = "Recompensa exclusiva!",
                    subtitlePt = out.messagePt,
                    badgeTextPt = if (out.embersDelta > 0) "+${out.embersDelta} Cinzas" else "Desbloqueado"
                )
            )
        }
    }

    private fun pickTrialCardFor(seed: Long, config: RulesetConfig): CardAbilityId? {
        val candidates = config.collectibleAbilities.filter {
            !economy.collection.isUnlocked(it) && it in RulesetCatalogue.cardsFor(config).keys
        }.sortedBy { it.code }
        if (candidates.isEmpty()) return null
        val idx = (kotlin.math.abs(seed % candidates.size.toLong())).toInt()
        return candidates[idx]
    }

    fun dismissRewardRitual() {
        _uiState.value = _uiState.value.copy(activeRewardRitual = null)
    }

    fun showRewardRitual(data: RewardRitualData) {
        _uiState.value = _uiState.value.copy(activeRewardRitual = data)
    }

    fun purchaseTechniqueBundle(packId: String): PurchaseResult {
        val result = economy.purchaseBundle(packId, UUID.randomUUID().toString())
        if (result.status == ShopStatus.PURCHASED) {
            publishProfile()
            val packName = CollectionCatalogue.j4TechniquePacks.firstOrNull { it.packId == packId }?.namePt ?: packId
            showRewardRitual(
                RewardRitualData(
                    eyebrowPt = "Pacote desbloqueado",
                    titlePt = packName,
                    subtitlePt = "Todas as técnicas do pacote foram adicionadas à sua coleção. Saldo: ${diamondsPt(result.balance)}.",
                    badgeTextPt = "−${result.charged} ◆",
                    primaryActionPt = "Continuar",
                    isDiamondPurchase = true
                )
            )
        }
        return result
    }

    fun purchaseCosmetic(cosmeticId: String) {
        val out = economy.purchaseCosmetic(cosmeticId)
        if (out.status == MetaActionStatus.SUCCESS) {
            publishProfile()
            val item = MetaEconomyCatalogue.cosmeticOf(cosmeticId)
            showRewardRitual(
                RewardRitualData(
                    eyebrowPt = "Cosmético equipado",
                    titlePt = item?.namePt ?: "Novo visual",
                    subtitlePt = out.messagePt,
                    badgeTextPt = "${out.embersDelta} Cinzas",
                    accentColorHex = item?.accentHex ?: 0xFFE9B949L
                )
            )
        } else if (out.messagePt.isNotEmpty()) {
            _uiState.value = _uiState.value.copy(statusToastMessage = out.messagePt)
        }
    }

    fun equipCosmetic(slot: CosmeticSlot, cosmeticId: String?) {
        val out = economy.equipCosmetic(slot, cosmeticId)
        if (out.status == MetaActionStatus.SUCCESS) publishProfile()
    }

    fun unlockExtraDeckSlot() {
        val out = economy.unlockExtraDeckSlot()
        if (out.status == MetaActionStatus.SUCCESS) {
            publishProfile()
            showRewardRitual(
                RewardRitualData(
                    eyebrowPt = "Baralho expandido",
                    titlePt = "Novo slot desbloqueado!",
                    subtitlePt = "Agora você pode salvar até ${economy.collection.meta.maxDeckPresetsPerHero()} baralhos por herói.",
                    badgeTextPt = "${out.embersDelta} Cinzas"
                )
            )
        } else if (out.messagePt.isNotEmpty()) {
            _uiState.value = _uiState.value.copy(statusToastMessage = out.messagePt)
        }
    }

    fun claimDailyStreak() {
        val out = economy.claimDailyStreak(currentEpochDay())
        if (out.status == MetaActionStatus.SUCCESS) {
            publishProfile()
            showRewardRitual(
                RewardRitualData(
                    eyebrowPt = "Vigília do Elo",
                    titlePt = "Dia ${economy.collection.meta.dailyStreakDays} resgatado!",
                    subtitlePt = out.messagePt,
                    badgeTextPt = "+${out.embersDelta} Cinzas"
                )
            )
        } else {
            _uiState.value = _uiState.value.copy(statusToastMessage = "Presença de hoje já resgatada.")
        }
    }

    fun claimDailyContract(contractId: String) {
        val out = economy.claimDailyContract(contractId)
        if (out.status == MetaActionStatus.SUCCESS) {
            publishProfile()
            showRewardRitual(
                RewardRitualData(
                    eyebrowPt = "Contrato concluído",
                    titlePt = "Recompensa da Ordem",
                    subtitlePt = out.messagePt,
                    badgeTextPt = "+${out.embersDelta} Cinzas"
                )
            )
        }
    }

    fun claimEloPassMilestone(level: Int) {
        val out = economy.claimEloPassMilestone(level)
        if (out.status == MetaActionStatus.SUCCESS) {
            publishProfile()
            showRewardRitual(
                RewardRitualData(
                    eyebrowPt = "Passe do Elo · Nv.$level",
                    titlePt = "Marco resgatado!",
                    subtitlePt = out.messagePt,
                    badgeTextPt = if (out.diamondsDelta > 0) "+${out.diamondsDelta} ◆ · +${out.embersDelta} Cinzas" else "+${out.embersDelta} Cinzas",
                    isDiamondPurchase = out.diamondsDelta > 0
                )
            )
        }
    }

    fun rewriteChronicleWithCycleReward() {
        val cycleNum = economy.collection.meta.completedChronicleCycles + 1
        val out = economy.recordChronicleCycle("chronicle_cycle_$cycleNum")
        economy.rewriteChronicle()
        publishProfile()
        if (out.status == MetaActionStatus.SUCCESS) {
            showRewardRitual(
                RewardRitualData(
                    eyebrowPt = "Ciclo da Crônica",
                    titlePt = "Linha do tempo reescrita!",
                    subtitlePt = out.messagePt,
                    badgeTextPt = "+${out.embersDelta} Cinzas"
                )
            )
        }
    }

    /**
     * [config] is the ruleset of the new adventure; null = from the saved "Regras de teste" preference (off = T.2). A restart passes
     * the ruleset of the adventure being restarted, so it never changes under the player's feet.
     */
    fun startNewAdventure(
        mode: GameMode,
        humanHero: HeroId,
        customSeed: Long? = null,
        config: RulesetConfig? = null
    ) {
        val seed = customSeed ?: seedGenerator()
        val sessionId = "sess_${UUID.randomUUID().toString().take(8)}"
        val adventureId = "adv_${UUID.randomUUID().toString().take(8)}"

        val newAdv = AdventureEngine.createNewAdventure(
            adventureId = adventureId,
            sessionId = sessionId,
            seed = seed,
            mode = mode,
            humanHero = humanHero,
            config = config ?: PlaytestRules.forNewAdventure(_uiState.value.playtestRulesEnabled)
        )
        val initialReport = PlaytestReport(
            appVersion = BuildConfig.VERSION_NAME,
            rulesetVersion = newAdv.rulesetVersion,
            contentVersion = newAdv.contentVersion,
            sessionId = sessionId,
            adventureId = adventureId,
            adventureSeed = seed,
            mode = mode,
            humanHero = humanHero
        )

        val candidate = _uiState.value.copy(
            currentScreen = AppScreen.ADVENTURE_SCENE,
            hasValidSave = true,
            incompatibleSaveNotice = null,
            adventure = newAdv,
            firstMatchTips = _uiState.value.firstMatchTips.bindFirstAdventure(adventureId),
            activeTurnResolutionModal = null,
            activeTurnPlaybackStepIndex = 0,
            lastCompletedTurnResult = null,
            playtestReport = initialReport,
            statusToastMessage = null
        )
        persistAndCommitUiState(
            commitId = "new_adventure_$adventureId",
            candidateState = candidate,
            failureMessagePt = "Falha ao salvar a nova aventura localmente. Tente novamente."
        )
    }

    /**
     * Launches one of the isolated Reference Scenarios (outside the natural campaign).
     */
    fun startReferenceScenario(
        scenarioType: String,
        mode: GameMode = GameMode.SOLO_BOT,
        humanHero: HeroId = HeroId.RHEN,
        seed: Long = REFERENCE_SCENARIO_DEFAULT_SEED
    ) {
        // A reference scenario is a new, isolated combat: it uses the creation ruleset and carries its version from there.
        val scenarioRules = RulesetCatalogue.defaultRuleset
        val combatState = when (scenarioType) {
            "IMPACTO_BRONZE" -> ReferenceScenarios.createImpactoScenario(CardRank.BRONZE, seed, config = scenarioRules)
            "IMPACTO_SILVER" -> ReferenceScenarios.createImpactoScenario(CardRank.SILVER, seed, config = scenarioRules)
            "IMPACTO_GOLD" -> ReferenceScenarios.createImpactoScenario(CardRank.GOLD, seed, config = scenarioRules)
            "VISUAL_COMBAT" -> ReferenceScenarios.createVisualCombatScenario(seed, config = scenarioRules)
            "RESONANCE" -> ReferenceScenarios.createDoubleResonanceReadyScenario(seed, config = scenarioRules)
            "BRIDGE_PROMOTION" -> ReferenceScenarios.createBridgeAndPromotionScenario(seed, config = scenarioRules)
            else -> ReferenceScenarios.createKaelPhase2TransitionScenario(seed, config = scenarioRules)
        }
        val currentAdv = _uiState.value.adventure
        val sessionId = currentAdv?.sessionId ?: "sess_ref_${UUID.randomUUID().toString().take(6)}"
        val advId = "ref_adv_${scenarioType.lowercase()}"

        val wrapperAdventure = AdventureState(
            rulesetVersion = combatState.rulesetVersion,
            contentVersion = combatState.contentVersion,
            adventureId = advId,
            sessionId = sessionId,
            seed = seed,
            rng = combatState.rng,
            mode = mode,
            humanHero = humanHero,
            currentNode = AdventureNodeId.COMBATE_KAEL,
            rhenHp = combatState.rhen.hp,
            ilsaHp = combatState.ilsa.hp,
            bridgeBonusDamageFixed = combatState.bridgeBonusDamageFixed,
            activeCombat = combatState.copy(
                awaitingPassDeviceScreen = mode == GameMode.LOCAL_DUO
            ),
            resumeSummaryTextPt = combatState.scenarioName ?: "Cenário de Referência"
        )

        val report = _uiState.value.playtestReport ?: PlaytestReport(
            appVersion = BuildConfig.VERSION_NAME,
            rulesetVersion = wrapperAdventure.rulesetVersion,
            contentVersion = wrapperAdventure.contentVersion,
            sessionId = sessionId,
            adventureId = advId,
            adventureSeed = seed,
            mode = mode,
            humanHero = humanHero
        )

        val candidate = _uiState.value.copy(
            currentScreen = AppScreen.COMBAT,
            hasValidSave = true,
            adventure = wrapperAdventure,
            activeTurnResolutionModal = null,
            activeTurnPlaybackStepIndex = 0,
            lastCompletedTurnResult = null,
            playtestReport = report,
            statusToastMessage = null
        )
        persistAndCommitUiState(
            commitId = "start_ref_$scenarioType",
            candidateState = candidate,
            failureMessagePt = "Falha ao salvar o cenário de referência localmente. Tente novamente."
        ) {
            planningStartMonotonicMs = monotonicClockMs()
        }
    }

    // --- Journey (0.3.0, ruleset 5.0-J.1) ---

    /**
     * Cards the profile owns, as the journey director wants them. B6.5 (a): read from the profile's entitlements (the same set as
     * `unlockedFor`); `JourneyState.owned` stays a copy of it, as in the saves and the goldens.
     */
    private fun ownedCards(config: RulesetConfig? = null): Map<HeroId, Set<CardAbilityId>> =
        ProfileEntitlements.ofCollection(economy.collection, config = config).let { rights ->
            HeroId.entries.associateWith { rights.ownedCards(it) }
        }

    /** A journey that knows what the profile owns right now (purchases made at the merchant or in the collection). */
    private fun withProfileCards(adventure: AdventureState): AdventureState =
        if (adventure.journey == null) adventure else JourneyDirector.withOwnedCards(
            adventure, ownedCards(RulesetCatalogue.configFor(adventure))
        )

    /**
     * Opens the setup screen for the journey [definitionId] ("Nova jornada" = the Presente; "Voltéria (piloto)" = Voltéria). Voltéria only
     * for a profile that has it ([RessonanciaUiState.volteriaUnlocked], B4.2): otherwise (e.g. "Nova jornada" at the end of a Voltéria
     * started by "Regras de teste", now turned off) the setup of the Presente opens, with one sentence saying when Voltéria opens.
     */
    fun openJourneySetup(definitionId: String = JourneyCatalogue.WORLD1_ID, riftLevel: Int = 0) {
        val current = _uiState.value
        val definition = JourneyCatalogue.definitionOrNull(definitionId) ?: return
        val safeRift = riftLevel.coerceIn(0, RiftEscalationCatalogue.MAX_RIFT_LEVEL)
        if (definition.id == JourneyCatalogue.VOLTERIA_ID && !current.volteriaUnlocked) {
            _uiState.value = current.copy(currentScreen = AppScreen.MODE_SETUP, setupJourneyId = JourneyCatalogue.WORLD1_ID,
                setupRiftLevel = safeRift, setupNoticePt = VOLTERIA_LOCKED_SETUP_NOTICE_PT, statusToastMessage = null)
            return
        }
        _uiState.value = current.copy(currentScreen = AppScreen.MODE_SETUP, setupJourneyId = definition.id,
            setupRiftLevel = safeRift, setupNoticePt = null, statusToastMessage = null)
    }

    /**
     * "Entrar" on the setup screen: the journey of [RessonanciaUiState.setupJourney]. The Presente with "Regras de teste" on keeps the
     * classic candidate adventure ([startNewAdventure]); Voltéria is always a journey under [RulesetCatalogue.localJourneyRuleset] (B4.2: the
     * switch only shows its button) and needs the access: without it (the switch was turned off on the way) the screen switches to the
     * Presente's setup with [VOLTERIA_LOCKED_SETUP_NOTICE_PT] and starts nothing. The screen already asked before replacing a saved adventure.
     */
    fun openPrologue(eraId: String) {
        _uiState.value = _uiState.value.copy(activePrologueEraId = eraId)
    }

    fun dismissPrologue() {
        val current = _uiState.value
        val era = current.activePrologueEraId ?: return
        val next = current.copy(
            activePrologueEraId = null,
            seenSolvarraPrologue = current.seenSolvarraPrologue || era == EraCatalogue.PRESENTE,
            seenVolteriaPrologue = current.seenVolteriaPrologue || era == EraCatalogue.FUTURO_VOLTERIA
        )
        _uiState.value = next
        saveRepository.savePreferencesAtomic(preferencesSnapshotOf(next))
    }

    fun startSetupJourney(mode: GameMode, humanHero: HeroId, customSeed: Long? = null, riftLevel: Int = 0) {
        val current = _uiState.value
        val definition = current.setupJourney
        val effectiveSeed = if (debugToolsEnabled) customSeed else null
        val effectiveRift = if (riftLevel > 0) riftLevel else current.setupRiftLevel
        when {
            definition.id == JourneyCatalogue.VOLTERIA_ID -> {
                if (current.volteriaUnlocked) startNewJourney(mode, humanHero, effectiveSeed, definition, riftLevel = effectiveRift)
                else _uiState.value = current.copy(currentScreen = AppScreen.MODE_SETUP, setupJourneyId = JourneyCatalogue.WORLD1_ID,
                    setupNoticePt = VOLTERIA_LOCKED_SETUP_NOTICE_PT, statusToastMessage = null)
            }
            debugToolsEnabled && current.playtestRulesEnabled -> startNewAdventure(mode, humanHero, effectiveSeed)
            debugToolsEnabled && current.duoBreakEnabled ->
                startNewJourney(mode, humanHero, effectiveSeed, definition, PlaytestRules.duoBreak, riftLevel = effectiveRift)
            !debugToolsEnabled || current.j4TechniquesEnabled ->
                startNewJourney(mode, humanHero, effectiveSeed, definition, RulesetCatalogue.closedTestJourneyRuleset, riftLevel = effectiveRift)
            else -> startNewJourney(mode, humanHero, effectiveSeed, definition, riftLevel = effectiveRift)
        }
        val after = _uiState.value
        val launchedEra = after.adventure?.takeIf { it.journey != null }?.journeyEraId() ?: return
        val showPrologue = when (launchedEra) {
            EraCatalogue.PRESENTE -> !after.seenSolvarraPrologue
            EraCatalogue.FUTURO_VOLTERIA -> !after.seenVolteriaPrologue
            else -> false
        }
        if (showPrologue) {
            val withPrologue = after.copy(
                activePrologueEraId = launchedEra,
                seenSolvarraPrologue = after.seenSolvarraPrologue || launchedEra == EraCatalogue.PRESENTE,
                seenVolteriaPrologue = after.seenVolteriaPrologue || launchedEra == EraCatalogue.FUTURO_VOLTERIA
            )
            _uiState.value = withPrologue
            saveRepository.savePreferencesAtomic(preferencesSnapshotOf(withPrologue))
        }
    }

    /**
     * A new journey of [definition] (the Presente by default; Voltéria from "Voltéria (piloto)" and from "Recomeçar" in Voltéria) under
     * [config] ([RulesetCatalogue.localJourneyRuleset] para chamadas programáticas/Voltéria, ou `5.0-J.4` via [startSetupJourney]), decks
     * pre-filled com os últimos jogados e as cartas do perfil. The classic candidate adventure stays in [startNewAdventure].
     */
    fun startNewJourney(
        mode: GameMode,
        humanHero: HeroId,
        customSeed: Long? = null,
        definition: JourneyDefinition = JourneyCatalogue.world1,
        config: RulesetConfig = RulesetCatalogue.localJourneyRuleset,
        riftLevel: Int = 0
    ) {
        val seed = customSeed ?: seedGenerator()
        val sessionId = "sess_${UUID.randomUUID().toString().take(8)}"
        val adventureId = "adv_${UUID.randomUUID().toString().take(8)}"
        val initialDecks = economy.collection.deckSelection(config)
        val trialCard = pickTrialCardFor(seed, config)
        val newAdv = AdventureEngine.createNewJourney(
            adventureId = adventureId,
            sessionId = sessionId,
            seed = seed,
            mode = mode,
            humanHero = humanHero,
            definition = definition,
            config = config,
            owned = ownedCards(config),
            decks = initialDecks,
            provasEnabled = true,
            chronicle = economy.profile.chronicle,
            riftLevel = riftLevel,
            trialCardId = trialCard,
            metaRewardsEnabled = true
        )
        // B7.12: o relatório já nasce com a decisão do ato 1, que está no estado devolvido pelo motor (gravado pelo mesmo save).
        val initialReport = syncReportWithAdventure(PlaytestReport(
            appVersion = BuildConfig.VERSION_NAME,
            rulesetVersion = newAdv.rulesetVersion,
            contentVersion = newAdv.contentVersion,
            sessionId = sessionId,
            adventureId = adventureId,
            adventureSeed = seed,
            mode = mode,
            humanHero = humanHero
        ), newAdv)
        val candidate = _uiState.value.copy(
            currentScreen = AppScreen.ADVENTURE_SCENE,
            hasValidSave = true,
            incompatibleSaveNotice = null,
            adventure = newAdv,
            firstMatchTips = _uiState.value.firstMatchTips.bindFirstAdventure(adventureId),
            activeTurnResolutionModal = null,
            activeTurnPlaybackStepIndex = 0,
            lastCompletedTurnResult = null,
            playtestReport = initialReport,
            statusToastMessage = null,
            journeyNotice = null
        )
        persistAndCommitUiState(
            commitId = "new_journey_$adventureId",
            candidateState = candidate,
            failureMessagePt = "Falha ao salvar a nova jornada localmente. Tente novamente."
        )
    }

    /**
     * Step DECK: records the decks chosen for both heroes and the pair's Ponte ([bridge]; null keeps the journey's) and starts the fight.
     * Refuses (with a toast, nothing changed) when the engine does not accept a deck or the Ponte. The last decks (and the Ponte, when this
     * journey offered more than one) are remembered in the profile, in one write, only after the journey was saved.
     */
    fun confirmJourneyDeck(decks: Map<HeroId, List<CardAbilityId>>, bridge: CardAbilityId? = null) {
        val current = _uiState.value
        val adv = current.adventure ?: return
        val journey = adv.journey ?: return
        if (current.currentScreen != AppScreen.ADVENTURE_SCENE || journey.phase != JourneyPhase.DECK) return
        val config = RulesetCatalogue.configFor(adv)
        val owned = ownedCards(config)
        val extraLoaned = testLoanedCardsFor(adv)
        val stamp = "${adv.adventureId}_a${journey.actIndex}"
        var staged = adv
        for ((hero, abilities) in decks) {
            staged = JourneyDirector.selectDeck(staged, hero, abilities, "deck_${stamp}_${hero.name.lowercase()}", owned, extraLoaned)
        }
        if (bridge != null) staged = JourneyDirector.selectBridge(staged, bridge, "deck_${stamp}_bridge", owned, extraLoaned)
        // Only the profile's Ponte can replace its remembered choice.
        val bridgeChoice = bridge?.takeIf { current.collection.isUnlocked(it) && JourneyDirector.availableBridges(staged, owned, extraLoaned).size > 1 }
        val accepted = HeroId.entries.all { hero ->
            decks[hero]?.let { JourneyDirector.effectiveDeck(staged, hero, extraLoaned).toSet() == it.toSet() } ?: true
        } && (bridge == null || JourneyDirector.effectiveBridge(staged, extraLoaned) == bridge)
        val started = if (accepted) JourneyDirector.confirmDeck(staged, "deck_confirm_$stamp", owned, extraLoaned) else staged
        val combat = started.activeCombat
        if (combat == null) {
            _uiState.value = current.copy(statusToastMessage = "Esse deck não pôde ser usado. Confira as 3 habilidades de cada herói.")
            return
        }
        val finalAdv = if (started.mode == GameMode.LOCAL_DUO) started.copy(activeCombat = combat.copy(awaitingPassDeviceScreen = true)) else started
        val candidate = current.copy(
            currentScreen = AppScreen.COMBAT,
            adventure = finalAdv,
            playtestReport = syncReportWithAdventure(current.playtestReport, finalAdv),
            statusToastMessage = null,
            journeyNotice = null
        )
        val saved = persistAndCommitUiState(
            commitId = "deck_confirm_$stamp",
            candidateState = candidate,
            failureMessagePt = "Falha ao salvar os decks localmente. Tente confirmar novamente."
        ) {
            planningStartMonotonicMs = monotonicClockMs()
        }
        if (saved) saveDeckChoice(decks, bridgeChoice, config)
    }

    // --- Provas (0.5.0): one save per step, like every other journey step -------------------------------------------------------

    /** The Prova in progress for the screen (null outside the PUZZLE step). [withHint] runs the partner hint solver. */
    fun currentPuzzle(withHint: Boolean = false): br.com.ressonancia.core.puzzle.PuzzleSnapshot? =
        _uiState.value.adventure?.let { JourneyDirector.currentPuzzle(it, withHint = withHint) }

    /** "Pedir dica": what the partner hero suggests now (the bot's hero in solo; in the pair, the hero whose power the move uses). */
    fun puzzleHint(): br.com.ressonancia.core.puzzle.PuzzleHint? = currentPuzzle(withHint = true)?.hint

    /** Freeze / burn / rotate. Illegal moves change nothing and save nothing. */
    fun puzzleMove(move: PuzzleMove): Boolean = persistPuzzleStep("move") { adv, id -> JourneyDirector.puzzleMove(adv, move, id) }

    /** Undo the last swamp step (the seals have no undo). */
    fun puzzleUndo(): Boolean = persistPuzzleStep("undo") { adv, id -> JourneyDirector.puzzleUndo(adv, id) }

    /** Back to the start of the swamp layout. */
    fun puzzleReset(): Boolean = persistPuzzleStep("reset") { adv, id -> JourneyDirector.puzzleReset(adv, id) }

    /**
     * Ends the Prova: [giveUp] false crosses / opens the gate when possible; true takes the failure branch (the swamp's Vida loss, or the
     * Sentinela). The engine applies the outcome once (the finish id is stable per act), then the act goes on (loan, deck, blessing).
     */
    fun puzzleFinish(giveUp: Boolean): Boolean {
        val adv = _uiState.value.adventure ?: return false
        val journey = adv.journey ?: return false
        val saved = persistPuzzleStep("finish", commandId = "puzzle_finish_${adv.adventureId}_a${journey.actIndex}") { a, id ->
            JourneyDirector.puzzleFinish(a, giveUp, id)
        }
        if (saved && !giveUp) {
            val outcome = _uiState.value.adventure?.journey?.provaResults?.lastOrNull()?.outcome
            val optimal = outcome == PuzzleOutcome.CROSSED_WITH_RELIC || outcome == PuzzleOutcome.SEALS_ALIGNED
            economy.recordProvaCompleted("prova_${adv.adventureId}_a${journey.actIndex}", currentEpochDay(), optimal = optimal)
            publishProfile()
        }
        return saved
    }

    /**
     * Applies one Prova command and saves before showing it. Moves get a fresh sequential id per act (an undone move may be played
     * again, so the id cannot be the move itself); the engine ignores an id it already confirmed.
     */
    private fun persistPuzzleStep(
        label: String,
        commandId: String? = null,
        step: (AdventureState, String) -> AdventureState
    ): Boolean {
        val current = _uiState.value
        val adv = current.adventure ?: return false
        val journey = adv.journey ?: return false
        if (current.currentScreen != AppScreen.ADVENTURE_SCENE || journey.phase != JourneyPhase.PUZZLE) return false
        val prefix = "puzzle_${adv.adventureId}_a${journey.actIndex}_"
        val id = commandId ?: (prefix + (adv.confirmedCommandIds.count { it.startsWith(prefix) } + 1) + "_" + label)
        val next = step(adv, id)
        if (next == adv) return false
        val candidate = current.copy(
            adventure = next,
            playtestReport = syncReportWithAdventure(current.playtestReport, next),
            statusToastMessage = null,
            journeyNotice = null
        )
        return persistAndCommitUiState(
            commitId = id,
            candidateState = candidate,
            failureMessagePt = "Falha ao salvar a prova localmente. Tente novamente."
        )
    }

    /**
     * Step POST_FIGHT_LOAN_PICK (B5.9): the hero of the turn borrows [card], one of its 1 or 2 técnicas on offer, until the end of the
     * journey; then the next hero picks (the local pair: Ilsa after Rhen) or the act goes on (level up, blessing). Only the human hero's
     * pick reaches here in solo (the engine already picked for the bot). The command id is stable per act and hero
     * (`postloan_{adventureId}_a{act}_{hero}`), so a double tap or a replay after reopening the app lends once; it never shares the
     * `choice_` ids of the scene votes. Saved before it shows; a failed save changes nothing.
     */
    fun confirmPostFightLoan(card: CardAbilityId) {
        val current = _uiState.value
        val adv = current.adventure?.let(::withProfileCards) ?: return
        val journey = adv.journey ?: return
        if (current.currentScreen != AppScreen.ADVENTURE_SCENE || journey.phase != JourneyPhase.POST_FIGHT_LOAN_PICK) return
        val hero = JourneyDirector.postFightLoanHero(adv) ?: return
        if (adv.mode == GameMode.SOLO_BOT && hero != adv.humanHero) return
        val commandId = "postloan_${adv.adventureId}_a${journey.actIndex}_${hero.name.lowercase()}"
        val next = JourneyDirector.commitPostFightLoan(adv, hero, card, commandId, botPolicy = soloBotPolicyOf(adv))
        if (next == adv) return
        val candidate = current.copy(
            currentScreen = if (next.activeCombat != null) AppScreen.COMBAT else AppScreen.ADVENTURE_SCENE,
            adventure = next,
            playtestReport = syncReportWithAdventure(current.playtestReport, next),
            statusToastMessage = null,
            journeyNotice = null
        )
        persistAndCommitUiState(
            commitId = commandId,
            candidateState = candidate,
            failureMessagePt = "Falha ao salvar a técnica emprestada localmente. Tente confirmar novamente."
        )
    }

    /** Step MERCHANT: leaves the shop (cards bought stay in the collection) and goes on. */
    fun finishJourneyMerchant() = selectNarrativeOptionInSoloOrConfirm(JourneyDirector.OPT_MERCHANT_DONE)

    /**
     * Pays the profile for the new discoveries of what the journey says was won (idempotent by achievement key) and grants the one-off
     * achievements the journey state proves. [announce] puts the result in [RessonanciaUiState.journeyNotice].
     */
    private fun syncJourneyProfile(adventure: AdventureState, announce: Boolean = true) {
        val journey = adventure.journey ?: return
        // Local journey: its own definition (JourneyDirector.definitionOf), looked up without throwing on an unknown id.
        val definition = JourneyCatalogue.definitionOrNull(journey.definitionId) ?: return
        syncJourneyRewards(JourneyDirector.rewardEvents(adventure), definition, announce)
    }

    /**
     * Remote duo (0.3.0): the room's journey view lists the reward events of the shared journey; each device pays its own profile
     * with them, by the discoveries that are new for THAT profile. A redeemed key pays 0, so calling this on every poll is safe.
     * [definitionId] is the view's ([br.com.ressonancia.core.remote.RemoteJourneyView.definitionId]); an unknown one pays nothing.
     * Only Diamantes: a remote journey never reads nor writes the profile's Crônica (the room's journey is not this device's
     * timeline), so nothing here calls [recordJourneyChronicle].
     */
    fun applyRemoteJourneyRewards(events: List<JourneyRewardEvent>, definitionId: String) {
        val definition = JourneyCatalogue.definitionOrNull(definitionId) ?: return
        if (events.isNotEmpty()) syncJourneyRewards(events, definition, announce = true, remote = true)
    }

    /** [remote]: the room's journey (not saved on this device), which changes only the wording of the "not credited" notice. */
    private fun syncJourneyRewards(events: List<JourneyRewardEvent>, definition: JourneyDefinition, announce: Boolean, remote: Boolean = false) {
        val reward = applyRewardEvents(events, definition)
        val paid = reward.granted
        // B4.3: an era without payment (Voltéria in pilot) credits no key and no one-off feat (the Aurora is not a victory over Kael).
        val kaelResult = if (AchievementCatalogue.paysIn(definition) && events.any { it.kind == VictoryRewardKind.BOSS })
            grantAchievement(ShopPricing.ACHIEVEMENT_FIRST_KAEL_VICTORY) else null
        val kael = kaelResult?.granted ?: 0
        if (!announce) return
        // A failed write (read-only collection included) changed nothing: the journey still lists these victories, so a later sync
        // (next step, next start, or the updated app) pays their discoveries by key. Announce each key once.
        val unsaved = buildSet {
            if (!reward.saved) events.mapNotNull { economy.collection.discoveryOf(it, definition).takeIf { d -> d.payable > 0 }?.achievement?.key }
                .forEach(::add)
            if (kaelResult?.saved == false) add(AchievementCatalogue.ONEOFF_PREFIX + ShopPricing.ACHIEVEMENT_FIRST_KAEL_VICTORY)
        }
        val freshUnsaved = unsaved - unsavedRewardsAnnounced
        unsavedRewardsAnnounced += freshUnsaved
        val parts = buildList {
            if (paid > 0) add("+$paid ◆ por descoberta nova")
            if (kael > 0) add("Conquista: primeira vitória sobre Kael +$kael ◆")
            if (freshUnsaved.isNotEmpty()) add(unsavedVictoryRewardNoticePt(remote))
        }
        if (parts.isNotEmpty()) addJourneyNotice(parts.joinToString(" · "))
    }

    /**
     * Why the Diamantes of a victory were not credited and when they will be. A local journey is saved here, so continuing it pays them;
     * a remote room is not, so the honest promise is that the discovery still counts (retried while the room goes on, else paid by a
     * later journey that passes by it).
     */
    private fun unsavedVictoryRewardNoticePt(remote: Boolean = false): String = if (remote) when {
        collectionLoad is CollectionLoad.NewerSchemaReadOnly ->
            "Diamantes da vitória não creditados: a coleção está em somente leitura. A descoberta continua valendo: atualize o app e ela será paga numa próxima jornada que passar por ela."
        economy.isReadOnly ->
            "Diamantes da vitória não creditados: a coleção está em somente leitura nesta sessão. A descoberta continua valendo: será paga numa próxima jornada que passar por ela."
        else -> "Não foi possível gravar os Diamantes da vitória agora. A descoberta continua valendo: o app tenta de novo durante esta sala; se não der, ela será paga numa próxima jornada que passar por ela."
    } else when {
        collectionLoad is CollectionLoad.NewerSchemaReadOnly ->
            "Diamantes da vitória não creditados: a coleção está em somente leitura. Atualize o app e continue esta jornada para recebê-los."
        economy.isReadOnly ->
            "Diamantes da vitória não creditados: a coleção está em somente leitura nesta sessão. Eles serão pagos ao continuar esta jornada com a coleção liberada."
        else -> "Não foi possível gravar os Diamantes da vitória agora. Eles serão pagos ao continuar esta jornada."
    }

    private fun addJourneyNotice(text: String) {
        val now = _uiState.value
        _uiState.value = now.copy(journeyNotice = listOfNotNull(now.journeyNotice, text).joinToString(" · "))
    }

    // --- Adventure Narrative Choices & Duo Voting ---

    fun selectNarrativeOptionInSoloOrConfirm(optionId: String) {
        val current = _uiState.value
        // B5.9: a post-fight loan option (`postloan_{code}`) goes through its own command, whose ids never collide with the votes' `choice_` ids.
        if (current.adventure?.journey?.phase == JourneyPhase.POST_FIGHT_LOAN_PICK) {
            current.adventure?.let(JourneyDirector::postFightLoanCandidates)
                ?.firstOrNull { JourneyDirector.POST_LOAN_PREFIX + it.code == optionId }?.let(::confirmPostFightLoan)
            return
        }
        val adv = current.adventure?.let(::withProfileCards) ?: return
        if (current.currentScreen != AppScreen.ADVENTURE_SCENE ||
            (adv.mode == GameMode.LOCAL_DUO && adv.duoVoteState.awaitingPassDeviceForVote)
        ) return
        val baseCommitId = "choice_${adv.adventureId}_${adv.currentNode.code}_${adv.committedChoices.size + 1}"
        val effectiveCommitId = if (adv.mode == GameMode.LOCAL_DUO) {
            "${baseCommitId}_${adv.duoVoteState.currentVoter.name.lowercase()}"
        } else {
            baseCommitId
        }

        val nextAdv = if (adv.mode == GameMode.LOCAL_DUO) {
            AdventureEngine.submitDuoSceneVote(
                adventure = adv,
                voter = adv.duoVoteState.currentVoter,
                optionId = optionId,
                commitId = effectiveCommitId
            )
        } else {
            AdventureEngine.commitChoice(
                adventure = adv,
                chosenOptionId = optionId,
                commitId = effectiveCommitId,
                botPolicy = soloBotPolicyOf(adv)
            )
        }

        val updatedReport = syncReportWithAdventure(current.playtestReport, nextAdv)
        val nextScreen = if (nextAdv.activeCombat != null) {
            AppScreen.COMBAT
        } else {
            AppScreen.ADVENTURE_SCENE
        }

        val nextActiveCombat = nextAdv.activeCombat
        val finalAdv = if (nextAdv.mode == GameMode.LOCAL_DUO && nextActiveCombat != null) {
            nextAdv.copy(
                activeCombat = nextActiveCombat.copy(awaitingPassDeviceScreen = true)
            )
        } else {
            nextAdv
        }

        val candidate = current.copy(
            currentScreen = nextScreen,
            adventure = finalAdv,
            playtestReport = updatedReport,
            statusToastMessage = null,
            journeyNotice = null
        )
        persistAndCommitUiState(
            commitId = effectiveCommitId,
            candidateState = candidate,
            failureMessagePt = "Falha ao salvar a escolha localmente. Tente confirmar novamente."
        ) {
            if (nextAdv.activeCombat != null) {
                planningStartMonotonicMs = monotonicClockMs()
            }
        }
    }

    fun unlockDuoNarrativeVotePassScreen() {
        val current = _uiState.value
        val adv = current.adventure ?: return
        if (current.currentScreen != AppScreen.ADVENTURE_SCENE ||
            adv.mode != GameMode.LOCAL_DUO || !adv.duoVoteState.awaitingPassDeviceForVote
        ) return
        val unlocked = AdventureEngine.unlockDuoVotePassScreen(adv)
        val candidate = current.copy(
            adventure = unlocked,
            statusToastMessage = null
        )
        persistAndCommitUiState(
            commitId = "unlock_duo_vote_${adv.currentNode.code}",
            candidateState = candidate,
            failureMessagePt = "Falha ao salvar a passagem do aparelho. Tente novamente."
        )
    }

    // --- Combat Planning Commands ---

    fun unlockDuoCombatPassScreen() {
        val current = _uiState.value
        val adv = current.adventure ?: return
        val combat = adv.activeCombat ?: return
        if (adv.mode != GameMode.LOCAL_DUO || combat.phase != CombatPhase.PLANNING || !combat.awaitingPassDeviceScreen) return
        val updatedCombat = combat.copy(awaitingPassDeviceScreen = false)
        val candidate = current.copy(
            adventure = adv.copy(activeCombat = updatedCombat),
            statusToastMessage = null
        )
        persistAndCommitUiState(
            commitId = "unlock_duo_combat_t${combat.turnNumber}_${combat.activePlannerInDuo.name}",
            candidateState = candidate,
            failureMessagePt = "Falha ao salvar a passagem do aparelho. Tente novamente."
        ) {
            planningStartMonotonicMs = monotonicClockMs()
        }
    }

    fun updateActiveHeroPlan(transform: (HeroTurnPlan) -> HeroTurnPlan): Boolean {
        val current = _uiState.value
        val adv = current.adventure ?: return false
        val combat = adv.activeCombat ?: return false
        if (combat.phase != CombatPhase.PLANNING) return false
        if (adv.mode == GameMode.LOCAL_DUO && combat.awaitingPassDeviceScreen) return false

        val heroId = current.activeHumanPlannerHero()
        val currentPlan = combat.planFor(heroId)
        if (currentPlan.isConfirmed) return false

        val nextPlan = transform(currentPlan)
        val updatedCombat = combat.updatePlan(heroId) { nextPlan }
        val candidate = current.copy(
            adventure = adv.copy(activeCombat = updatedCombat),
            statusToastMessage = null
        )
        return persistAndCommitUiState(
            commitId = "draft_plan_${combat.combatId}_t${combat.turnNumber}_${heroId.name}",
            candidateState = candidate,
            failureMessagePt = "Falha ao salvar o plano localmente. Tente novamente."
        )
    }

    fun setPlannedActionInFirstAvailablePaidSlot(action: PlannedAction): ValidationResult {
        val current = _uiState.value
        val adv = current.adventure ?: return ValidationResult(false, null, "Sem aventura ativa.")
        val combat = adv.activeCombat ?: return ValidationResult(false, null, "Sem combate ativo.")
        val heroId = current.activeHumanPlannerHero()
        val plan = combat.planFor(heroId)
        val paid = plan.normalizedPaidActions().toMutableList()

        // Check if this card is already planned to leave hand in a paid slot; if so, replace that slot.
        // Never overwrite an earlier PAID_MOVE on the same card/stack (e.g. a manual merge before playing it).
        val leavesHand = action.verb == ActionVerb.PLAY || action.verb == ActionVerb.BRIDGE
        val existingIdx = if (action.originPhysicalCardId != null && leavesHand) {
            paid.indexOfFirst {
                it.originPhysicalCardId == action.originPhysicalCardId &&
                    (it.verb == ActionVerb.PLAY || it.verb == ActionVerb.BRIDGE)
            }
        } else if (action.verb == ActionVerb.ULTIMATE) {
            paid.indexOfFirst { it.verb == ActionVerb.ULTIMATE }
        } else {
            -1
        }
        val targetSlotIdx = if (existingIdx != -1) {
            existingIdx
        } else {
            paid.indexOfFirst { it.verb == ActionVerb.PASS }
        }

        if (targetSlotIdx == -1) {
            val msg = "Você já escolheu suas ações"
            _uiState.value = current.copy(statusToastMessage = msg)
            return ValidationResult(false, null, msg)
        }

        return setPlannedActionInSlot(targetSlotIdx, action)
    }

    /** Sets an explicit paid slot. A populated slot can only be replaced by its own card. */
    fun setPlannedActionInSlot(slotIndex: Int, action: PlannedAction): ValidationResult {
        val current = _uiState.value
        val adv = current.adventure ?: return ValidationResult(false, null, "Sem aventura ativa.")
        val combat = adv.activeCombat ?: return ValidationResult(false, null, "Sem combate ativo.")
        if (combat.phase != CombatPhase.PLANNING ||
            (adv.mode == GameMode.LOCAL_DUO && combat.awaitingPassDeviceScreen)
        ) return ValidationResult(false, null, "Aguarde sua vez de planejar.")
        if (slotIndex !in 0..2 || action.verb == ActionVerb.PASS || action.verb == ActionVerb.FREE_MOVE) {
            return ValidationResult(false, null, "Escolha uma ação de 1 a 3.")
        }
        val heroId = current.activeHumanPlannerHero()
        val plan = combat.planFor(heroId)
        if (plan.isConfirmed) return ValidationResult(false, null, "Este plano já foi confirmado.")
        val paid = plan.normalizedPaidActions().toMutableList()
        val occupied = paid[slotIndex]
        val sameOrigin = action.originPhysicalCardId != null &&
            occupied.originPhysicalCardId == action.originPhysicalCardId
        val sameUltimate = action.verb == ActionVerb.ULTIMATE && occupied.verb == ActionVerb.ULTIMATE
        if (occupied.verb != ActionVerb.PASS && !sameOrigin && !sameUltimate) {
            return ValidationResult(false, null, "Já há uma carta aqui. Toque nela para desfazer e escolher outra.")
        }
        val simHeroAtSlot = GameEngine.stateBeforePaidSlot(combat, plan, slotIndex).hero(heroId)
        val stackAtSlot = action.originPhysicalCardId?.let { id ->
            simHeroAtSlot.findStackByPhysicalId(id) ?: combat.hero(heroId).findStackByPhysicalId(id)
        }
        val conflict = paid.withIndex().any { (index, planned) ->
            if (index == slotIndex || planned.verb == ActionVerb.PASS) return@any false
            if (action.verb == ActionVerb.ULTIMATE && planned.verb == ActionVerb.ULTIMATE) return@any true
            val plannedOrigin = planned.originPhysicalCardId ?: return@any false
            val sameCardOrStack = plannedOrigin == action.originPhysicalCardId ||
                (stackAtSlot != null && stackAtSlot.containsPhysicalId(plannedOrigin))
            if (!sameCardOrStack) return@any false
            when {
                planned.verb == ActionVerb.PAID_MOVE && index < slotIndex -> false
                else -> true
            }
        }
        if (conflict) {
            return ValidationResult(false, null, "Você já escolheu esta carta ou Supremo para outra ação.")
        }

        val validation = GameEngine.validatePlannedAction(combat, heroId, plan, slotIndex, action)
        if (!validation.isValid) {
            _uiState.value = current.copy(statusToastMessage = validation.messagePt)
            return validation
        }

        paid[slotIndex] = action
        // If Ilsa planned an Elo promotion (Silver/Gold), automatically update her public PromotionRequest
        val actionTarget = action.target
        val updatedPromoReq = if (heroId == HeroId.ILSA && actionTarget is ActionTarget.PromotionTargets) {
            PromotionRequest(
                actionSlotNumber = slotIndex + 1,
                targetPhysicalCardIds = actionTarget.targetPhysicalCardIds
            )
        } else if (plan.promotionRequest?.actionSlotNumber == slotIndex + 1) {
            null
        } else {
            plan.promotionRequest
        }

        val saved = updateActiveHeroPlan {
            it.copy(
                paidActions = paid,
                promotionRequest = updatedPromoReq
            )
        }
        if (!saved) {
            val msg = _uiState.value.statusToastMessage ?: "Falha ao salvar o plano localmente."
            return ValidationResult(false, null, msg)
        }
        return ValidationResult(true)
    }

    fun setFreeMoveAction(moveTarget: MoveTarget, originPhysicalCardId: String): ValidationResult {
        val current = _uiState.value
        val adv = current.adventure ?: return ValidationResult(false, null, "Sem aventura ativa.")
        val combat = adv.activeCombat ?: return ValidationResult(false, null, "Sem combate ativo.")
        val heroId = current.activeHumanPlannerHero()
        val plan = combat.planFor(heroId)

        val candidate = PlannedAction(
            verb = ActionVerb.FREE_MOVE,
            originPhysicalCardId = originPhysicalCardId,
            target = ActionTarget.MoveDestination(moveTarget)
        )
        val validation = GameEngine.validatePlannedAction(combat, heroId, plan, null, candidate)
        if (!validation.isValid) {
            _uiState.value = current.copy(statusToastMessage = validation.messagePt)
            return validation
        }
        val saved = updateActiveHeroPlan { it.copy(freeMove = candidate) }
        if (!saved) {
            val msg = _uiState.value.statusToastMessage ?: "Falha ao salvar o movimento localmente."
            return ValidationResult(false, null, msg)
        }
        return ValidationResult(true)
    }

    fun setPaidMoveAction(moveTarget: MoveTarget, originPhysicalCardId: String): ValidationResult {
        return setPlannedActionInFirstAvailablePaidSlot(
            PlannedAction(
                verb = ActionVerb.PAID_MOVE,
                originPhysicalCardId = originPhysicalCardId,
                target = ActionTarget.MoveDestination(moveTarget)
            )
        )
    }

    fun clearAllPlannedActionsInTurn() {
        updateActiveHeroPlan { plan ->
            plan.copy(
                freeMove = null,
                paidActions = listOf(PlannedAction.pass(), PlannedAction.pass(), PlannedAction.pass()),
                freeDiscardPhysicalCardId = null,
                promotionRequest = null
            )
        }
    }

    fun clearFreeMoveAction() {
        updateActiveHeroPlan { it.copy(freeMove = null) }
    }

    fun clearPaidSlot(slotIndex: Int) {
        if (slotIndex !in 0..2) return
        updateActiveHeroPlan { plan ->
            val paid = plan.normalizedPaidActions().toMutableList()
            val removed = paid[slotIndex]
            paid[slotIndex] = PlannedAction.pass()
            val nextPromo = if (removed.target is ActionTarget.PromotionTargets &&
                plan.promotionRequest?.actionSlotNumber == slotIndex + 1
            ) {
                null
            } else {
                plan.promotionRequest
            }
            plan.copy(paidActions = paid, promotionRequest = nextPromo)
        }
    }

    fun removeCardFromPlan(physicalCardId: String) {
        val current = _uiState.value
        val combat = current.adventure?.activeCombat
        val heroId = current.activeHumanPlannerHero()
        val stackMemberIds = if (combat != null) {
            val plan = combat.planFor(heroId)
            val hands = buildList {
                add(combat.hero(heroId).hand)
                for (slot in 0..2) {
                    add(GameEngine.stateBeforePaidSlot(combat, plan, slot).hero(heroId).hand)
                }
                add(GameEngine.preview(combat, plan).simulatedHandAfterPlan)
            }
            val ids = linkedSetOf(physicalCardId)
            hands.forEach { hand ->
                hand.firstOrNull { it.containsPhysicalId(physicalCardId) }
                    ?.members
                    ?.forEach { ids.add(it.id) }
            }
            ids
        } else {
            setOf(physicalCardId)
        }
        updateActiveHeroPlan { plan ->
            val nextFree = if (plan.freeMove?.originPhysicalCardId in stackMemberIds) null else plan.freeMove
            var nextPromo = plan.promotionRequest
            val nextPaid = plan.normalizedPaidActions().mapIndexed { idx, act ->
                if (act.originPhysicalCardId in stackMemberIds) {
                    if (act.target is ActionTarget.PromotionTargets && nextPromo?.actionSlotNumber == idx + 1) {
                        nextPromo = null
                    }
                    PlannedAction.pass()
                } else {
                    act
                }
            }
            val nextDiscard = if (plan.freeDiscardPhysicalCardId in stackMemberIds) null else plan.freeDiscardPhysicalCardId
            plan.copy(
                freeMove = nextFree,
                paidActions = nextPaid,
                freeDiscardPhysicalCardId = nextDiscard,
                promotionRequest = nextPromo
            )
        }
    }

    fun toggleFreeDiscardCard(physicalCardId: String) {
        updateActiveHeroPlan { plan ->
            val next = if (plan.freeDiscardPhysicalCardId == physicalCardId) null else physicalCardId
            plan.copy(freeDiscardPhysicalCardId = next)
        }
    }

    fun togglePing(ping: PingType) {
        val combat = _uiState.value.activeCombat ?: return
        // Um sinal que não vale agora (Quebrar sem golpe carregado) nunca entra no plano; tirar um que ficou é sempre possível.
        if (ping !in combat.planFor(_uiState.value.activeHumanPlannerHero()).pings && ping !in offeredPings(combat)) return
        updateActiveHeroPlan { plan ->
            val currentPings = plan.pings.toMutableList()
            if (ping in currentPings) {
                currentPings.remove(ping)
            } else {
                if (currentPings.size >= CoopSignalsCatalogue.MAX_PINGS_PER_PLAN) {
                    currentPings.removeAt(0)
                }
                currentPings.add(ping)
            }
            plan.copy(pings = currentPings)
        }
    }

    /**
     * Confirms the active planner's turn plan.
     * - In SOLO_BOT: generates the Bot's plan AFTER the human's public pings/intentions are set,
     *   without giving the Bot access to the human's secret plan, then resolves the turn and persists atomically!
     * - In LOCAL_DUO: if first planner, transitions to Pass Device screen for the second planner
     *   (or resolves immediately if the second hero is Fallen).
     */
    fun confirmActiveHeroPlan() {
        val current = _uiState.value
        if (current.activeTurnResolutionModal != null) return
        val adv = current.adventure ?: return
        val combat = adv.activeCombat ?: return
        if (combat.phase != CombatPhase.PLANNING) return
        if (adv.mode == GameMode.LOCAL_DUO && combat.awaitingPassDeviceScreen) return

        val elapsedMs = maxOf(0L, monotonicClockMs() - planningStartMonotonicMs)
        val activeHero = current.activeHumanPlannerHero()
        if (combat.planFor(activeHero).isConfirmed) return
        val candidateRhenDurationMs = if (activeHero == HeroId.RHEN) elapsedMs else rhenLastPlanningDurationMs
        val candidateIlsaDurationMs = if (activeHero == HeroId.ILSA) elapsedMs else ilsaLastPlanningDurationMs

        // Quebra em Dupla: um sinal Quebrar que deixou de valer não segue com o plano.
        val confirmedHumanPlan = combat.planFor(activeHero).withOfferedPings(combat).copy(isConfirmed = true)
        val showedDuoBreakTip = duoBreakTip(current) != null
        var updatedCombat = combat.updatePlan(activeHero) { confirmedHumanPlan }

        if (adv.mode == GameMode.SOLO_BOT) {
            val botHero = activeHero.partner()
            // 0.6.0 Etapa 8 (B8.10): the solo bot plans with the policy of the fight's ruleset (bridge-8-utilidade; bridge-9-quebra in the
            // 5.0-J.5); the trace (B8.12) goes to the report only, never to the plan (wire) nor on screen.
            // MOB-2 (debug key): the bridge-10 keeps what it announced at the start of the turn; key off = soloDefaultFor, as before.
            val botPolicy = BotPolicies.soloPolicyFor(RulesetCatalogue.configFor(updatedCombat), soloBotAnnouncesFirst())
            val botOutcome = if (updatedCombat.hero(botHero).isFallen) {
                null
            } else {
                // Bot receives only its own state and the public view of the human (including human's public pings/promotion request, NEVER secret actions!)
                val publicHumanState = updatedCombat.publicPartnerStateFor(botHero)
                BotPolicies.planWithTrace(botPolicy, updatedCombat, botHero, publicHumanState)
            }
            val botPlan = botOutcome?.plan
                ?: HeroTurnPlan(heroId = botHero, isConfirmed = true, botPolicyVersion = botPolicy.version)
            updatedCombat = updatedCombat.updatePlan(botHero) { botPlan }
            resolveAndPersistTurn(
                adventure = adv.copy(activeCombat = updatedCombat),
                autoDiscardExcessHeroes = setOf(botHero),
                rhenDurationMs = candidateRhenDurationMs,
                ilsaDurationMs = candidateIlsaDurationMs,
                botDecisionTraces = botOutcome?.traces.orEmpty()
            )
            // MOB-2 / R4-2: remember (memory only) the turn whose announcement the bot did not keep, for the discreet "mudou de plano".
            if (botPolicy.announcesFirst && soloBotAnnouncementKept(botOutcome) == false) {
                _uiState.value.activeTurnResolutionModal?.resultId?.let { _uiState.value = _uiState.value.copy(botChangedPlanResultId = it) }
            }
        } else {
            // LOCAL_DUO
            val partnerHero = activeHero.partner()
            val partnerState = updatedCombat.hero(partnerHero)
            val partnerPlan = updatedCombat.planFor(partnerHero)

            if (partnerState.isFallen || partnerPlan.isConfirmed) {
                val finalCombat = if (partnerState.isFallen) {
                    updatedCombat.updatePlan(partnerHero) { it.copy(isConfirmed = true) }
                } else {
                    updatedCombat
                }
                resolveAndPersistTurn(
                    adventure = adv.copy(activeCombat = finalCombat),
                    autoDiscardExcessHeroes = emptySet(),
                    rhenDurationMs = candidateRhenDurationMs,
                    ilsaDurationMs = candidateIlsaDurationMs
                )
            } else {
                // First planner confirmed; switch to partner behind the Pass Device screen ONLY after saving succeeds!
                val duoNextCombat = updatedCombat.copy(
                    activePlannerInDuo = partnerHero,
                    awaitingPassDeviceScreen = true
                )
                val candidate = current.copy(
                    adventure = adv.copy(activeCombat = duoNextCombat),
                    statusToastMessage = null
                )
                persistAndCommitUiState(
                    commitId = "duo_first_plan_confirmed_${combat.combatId}_t${combat.turnNumber}_${activeHero.name}",
                    candidateState = candidate,
                    failureMessagePt = "Falha ao salvar a confirmação do plano localmente. Tente novamente."
                ) {
                    rhenLastPlanningDurationMs = candidateRhenDurationMs
                    ilsaLastPlanningDurationMs = candidateIlsaDurationMs
                }
            }
        }
        // A dica é única: quem resolveu o turno com ela na tela já a viu (na dupla local, só depois que os dois planejaram).
        if (showedDuoBreakTip && _uiState.value.activeTurnResolutionModal != null) markDuoBreakTipSeen()
    }

    /**
     * When the human hero is Fallen in SOLO_BOT mode, allows advancing the turn so the Bot can act.
     */
    fun passTurnWhenHumanFallenInSolo() {
        val current = _uiState.value
        val adv = current.adventure ?: return
        val combat = adv.activeCombat ?: return
        val humanHero = adv.humanHero
        if (!combat.hero(humanHero).isFallen) return

        val botHero = humanHero.partner()
        // B8.10: same policy as confirmActiveHeroPlan (the solo policy of the fight's ruleset), with its trace for the report (B8.12).
        val botOutcome = BotPolicies.planWithTrace(BotPolicies.soloPolicyFor(RulesetCatalogue.configFor(combat), soloBotAnnouncesFirst()), combat, botHero)
        val updatedCombat = combat
            .updatePlan(humanHero) { HeroTurnPlan(humanHero, isConfirmed = true) }
            .updatePlan(botHero) { botOutcome.plan }

        resolveAndPersistTurn(
            adventure = adv.copy(activeCombat = updatedCombat),
            autoDiscardExcessHeroes = setOf(botHero),
            rhenDurationMs = rhenLastPlanningDurationMs,
            ilsaDurationMs = ilsaLastPlanningDurationMs,
            botDecisionTraces = botOutcome.traces
        )
    }

    private fun resolveAndPersistTurn(
        adventure: AdventureState,
        autoDiscardExcessHeroes: Set<HeroId>,
        rhenDurationMs: Long,
        ilsaDurationMs: Long,
        /** B8.12: the trace of the bot's paid decisions of this turn (empty in duo, for a Fallen bot and for the bridge-7). */
        botDecisionTraces: List<BotDecisionTrace> = emptyList()
    ) {
        val combat = adventure.activeCombat ?: return
        val resultId = "turn_${combat.combatId}_${combat.attemptId}_${combat.turnNumber}"
        val resolution = GameEngine.resolveTurn(
            state = combat,
            planRhen = combat.planRhen,
            planIlsa = combat.planIlsa,
            resultId = resultId,
            autoDiscardExcessForHeroes = autoDiscardExcessHeroes
        )

        val turnTelemetry = TelemetryRecorder.recordTurnTelemetry(
            botHeroId = if (adventure.mode == GameMode.SOLO_BOT) adventure.humanHero.partner() else null,
            botPolicyVersion = combat.planFor(adventure.humanHero.partner()).botPolicyVersion ?: "legacy-unknown",
            preTurnState = combat,
            postTurnResult = resolution,
            rhenPlanningMs = rhenDurationMs,
            ilsaPlanningMs = ilsaDurationMs
        )

        val nextCombatState = if (adventure.mode == GameMode.LOCAL_DUO &&
            resolution.nextState.phase == CombatPhase.PLANNING
        ) {
            resolution.nextState.copy(awaitingPassDeviceScreen = true)
        } else {
            resolution.nextState
        }

        val updatedAdventure = adventure.copy(
            rhenHp = nextCombatState.rhen.hp,
            ilsaHp = nextCombatState.ilsa.hp,
            rng = nextCombatState.rng,
            activeCombat = nextCombatState
        )

        val updatedReport = appendTurnTelemetryToReport(
            resolution = resolution,
            report = _uiState.value.playtestReport,
            adventure = updatedAdventure,
            combatAfterTurn = nextCombatState,
            turnTelemetry = turnTelemetry
        ).withBotDecisions(botDecisionTraces)

        val candidate = _uiState.value.copy(
            hasValidSave = true,
            adventure = updatedAdventure,
            activeTurnResolutionModal = resolution,
            activeTurnPlaybackStepIndex = 0,
            lastCompletedTurnResult = resolution,
            playtestReport = updatedReport,
            statusToastMessage = null
        )

        // §4.1: Persist atomically BEFORE showing the turn animation/summary modal!
        persistAndCommitUiState(
            commitId = resultId,
            candidateState = candidate,
            failureMessagePt = "Falha ao salvar o resultado localmente. Tente confirmar novamente."
        ) {
            rhenLastPlanningDurationMs = 0L
            ilsaLastPlanningDurationMs = 0L
            planningStartMonotonicMs = monotonicClockMs()
        }
    }

    fun dismissTurnResolutionModal() {
        val current = _uiState.value
        val lastRes = current.activeTurnResolutionModal ?: return
        val candidate = current.copy(
            activeTurnResolutionModal = null,
            activeTurnPlaybackStepIndex = 0,
            lastCompletedTurnResult = lastRes,
            statusToastMessage = null
        )
        // Persist that the animation/summary modal was acknowledged BEFORE dismissing it in UI
        persistAndCommitUiState(
            commitId = "${lastRes.resultId}_ack",
            candidateState = candidate,
            failureMessagePt = "Falha ao salvar a confirmação do resultado. Tente novamente."
        )
    }

    fun chooseMandatoryExcessDiscard(physicalCardId: String) {
        val current = _uiState.value
        val adv = current.adventure ?: return
        val combat = adv.activeCombat ?: return
        if (combat.phase != CombatPhase.AWAITING_EXCESS_DISCARD) return
        val pendingHero = combat.pendingExcessDiscardHero ?: return
        if (combat.hero(pendingHero).findStackByPhysicalId(physicalCardId) == null) return
        val commandId = "excess_${combat.combatId}_${combat.attemptId}_t${combat.turnNumber}_${pendingHero.name}_$physicalCardId"

        val res = GameEngine.resolveMandatoryExcessDiscard(
            state = combat,
            heroId = pendingHero,
            physicalCardIdToDiscard = physicalCardId,
            commandId = commandId
        )
        val nextCombat = if (adv.mode == GameMode.LOCAL_DUO && res.nextState.phase == CombatPhase.PLANNING) {
            res.nextState.copy(awaitingPassDeviceScreen = true)
        } else {
            res.nextState
        }
        val nextAdv = adv.copy(
            rhenHp = nextCombat.rhen.hp,
            ilsaHp = nextCombat.ilsa.hp,
            rng = nextCombat.rng,
            activeCombat = nextCombat
        )
        val candidate = current.copy(
            adventure = nextAdv,
            statusToastMessage = null
        )
        persistAndCommitUiState(
            commitId = commandId,
            candidateState = candidate,
            failureMessagePt = "Falha ao salvar o descarte obrigatório localmente. Tente novamente."
        ) {
            if (nextCombat.phase == CombatPhase.PLANNING) {
                planningStartMonotonicMs = monotonicClockMs()
            }
        }
    }

    // --- Victory, Defeat, Retry & Restart (§10) ---

    fun confirmVictoryAndContinueAdventure() {
        val current = _uiState.value
        val adv = current.adventure ?: return
        val combat = adv.activeCombat ?: return
        if (combat.phase != CombatPhase.VICTORY) return

        if (combat.isReferenceScenario) {
            _uiState.value = current.copy(
                currentScreen = AppScreen.REFERENCE_SCENARIOS,
                activeTurnResolutionModal = null,
                activeTurnPlaybackStepIndex = 0,
                statusToastMessage = null
            )
            return
        }

        val commitId = "victory_${combat.combatId}_${combat.attemptId}"
        val nextAdv = AdventureEngine.confirmCombatVictoryAndAdvance(adv, commitId, botPolicy = soloBotPolicyOf(adv))
        val updatedReport = syncReportWithAdventure(current.playtestReport, nextAdv)

        val candidate = current.copy(
            currentScreen = AppScreen.ADVENTURE_SCENE,
            adventure = nextAdv,
            activeTurnResolutionModal = null,
            activeTurnPlaybackStepIndex = 0,
            playtestReport = updatedReport,
            statusToastMessage = null
        )
        val saved = persistAndCommitUiState(
            commitId = commitId,
            candidateState = candidate,
            failureMessagePt = "Falha ao salvar o avanço da aventura localmente. Tente novamente."
        )
        // Journey only: the first Ressonância Dupla that won a fight pays the one-off achievement, only in an era that pays (B4.3).
        val paysHere = nextAdv.journey?.let { JourneyCatalogue.definitionOrNull(it.definitionId) }?.let { AchievementCatalogue.paysIn(it) } == true
        if (saved && paysHere && combat.resonanceTriggeredThisCombat) {
            val result = grantAchievement(ShopPricing.ACHIEVEMENT_FIRST_UNISON)
            val unison = result.granted
            if (unison > 0) addJourneyNotice("Conquista: primeira vez em uníssono +$unison ◆")
            // This hook is not replayed later (unlike victories): a failed write only gets an honest notice.
            else if (!result.saved && unsavedRewardsAnnounced.add(AchievementCatalogue.ONEOFF_PREFIX + ShopPricing.ACHIEVEMENT_FIRST_UNISON)) {
                addJourneyNotice(
                    if (economy.isReadOnly) "Conquista em uníssono não creditada: a coleção está em somente leitura."
                    else "Não foi possível gravar a conquista em uníssono agora."
                )
            }
        }
        val nextJourney = nextAdv.journey
        val grade = nextJourney?.lastCombatGrade
        if (saved && nextJourney != null && grade != null && (nextJourney.metaRewardsEnabled || nextJourney.riftLevel > 0)) {
            val fallenCount = (if (combat.rhen.hp <= 0) 1 else 0) + (if (combat.ilsa.hp <= 0) 1 else 0)
            val maxHpSum = (adv.rhenMaxHp + adv.ilsaMaxHp).coerceAtLeast(1)
            val hpPct = (((if (combat.rhen.hp <= 0) 0 else combat.rhen.hp) + (if (combat.ilsa.hp <= 0) 0 else combat.ilsa.hp)) * 100 / maxHpSum).coerceIn(0, 100)
            val fightReward = adv.journey?.let { JourneyDirector.currentCombat(adv)?.reward }
            val isBoss = fightReward == VictoryRewardKind.BOSS
            val isElite = fightReward == VictoryRewardKind.ELITE
            val gradeResult = CombatGradeCalculator.evaluate(
                turnsTaken = combat.turnNumber,
                targetTurns = CombatGradeCalculator.defaultTargetTurns(isElite = isElite, isBoss = isBoss),
                heroHpPctRemaining = hpPct,
                fallenCount = fallenCount,
                retriesUsedInFight = adv.journey?.retriesUsedInCurrentFight ?: 0,
                resonanceCount = if (combat.resonanceTriggeredThisCombat) 1 else 0,
                duoBreakCount = combat.duoBreak.brokenEnemyIds.size,
                isElite = isElite,
                isBoss = isBoss,
                eloStreak = adv.journey?.eloStreak ?: 0,
                riftLevel = nextJourney.riftLevel
            )
            val epochDay = currentEpochDay()
            val usedDecks = HeroId.entries.associateWith { JourneyDirector.effectiveDeck(adv, it, testLoanedCardsFor(adv)) }
            val bridgesPlayed = updatedReport.naturalAttempts
                .firstOrNull { it.combatId == combat.combatId && it.attemptId == combat.attemptId }
                ?.heroTurnLogs?.count { it.bridgeSent } ?: 0
            val metaOut = economy.recordCombatMeta(
                grantId = "combat_${combat.combatId}_${combat.attemptId}",
                epochDay = epochDay,
                gradeResult = gradeResult,
                embersToCreditNow = nextJourney.lastCombatEmbersEarned,
                usedCardsByHero = usedDecks,
                bridgesPlayed = bridgesPlayed,
                resonancesTriggered = if (combat.resonanceTriggeredThisCombat) 1 else 0
            )
            if (nextJourney.actIndex > (adv.journey?.actIndex ?: 0)) {
                economy.recordActAdvanced("act_${adv.adventureId}_${nextJourney.actIndex}", epochDay)
            }
            if (nextJourney.phase == JourneyPhase.FINISHED) {
                val endOut = economy.recordJourneyCompleted(
                    grantId = "journey_end_${adv.adventureId}",
                    eraId = adv.journeyEraId() ?: EraCatalogue.PRESENTE,
                    riftLevel = nextJourney.riftLevel,
                    emberPotReleased = nextJourney.emberPot
                )
                publishProfile()
                val gradeHex = when (grade) {
                    CombatGrade.S -> 0xFFFACC15L
                    CombatGrade.A -> 0xFF38BDF8L
                    CombatGrade.B -> 0xFFD97736L
                    CombatGrade.C -> 0xFF9CA3AFL
                }
                showRewardRitual(
                    RewardRitualData(
                        eyebrowPt = if (nextJourney.riftLevel > 0) "Fenda Grau ${nextJourney.riftLevel} vencida!" else "Jornada concluída!",
                        titlePt = "Nota ${grade.labelPt} · Vitória da Dupla",
                        subtitlePt = buildString {
                            append("Pote da Jornada liberado: +${nextJourney.emberPot} Cinzas")
                            if (endOut.diamondsDelta > 0) append(" · +${endOut.diamondsDelta} ◆ da 1ª vitória na Fenda!")
                            append(".")
                        },
                        badgeTextPt = if (endOut.diamondsDelta > 0) "+${endOut.diamondsDelta} ◆ · +${endOut.embersDelta} Cinzas" else "+${endOut.embersDelta} Cinzas",
                        primaryActionPt = "Ver resumo",
                        accentColorHex = gradeHex,
                        isDiamondPurchase = endOut.diamondsDelta > 0
                    )
                )
            } else {
                publishProfile()
                if (grade == CombatGrade.S) {
                    showRewardRitual(
                        RewardRitualData(
                            eyebrowPt = "Combate impecável",
                            titlePt = "Nota S!",
                            subtitlePt = "${metaOut.messagePt.ifBlank { "Vitória perfeita sem repetir a luta." }} Chama do Elo: ${nextJourney.eloStreak}.",
                            badgeTextPt = "+${nextJourney.lastCombatEmbersEarned} Cinzas",
                            primaryActionPt = "Avançar",
                            accentColorHex = 0xFFFACC15L
                        )
                    )
                }
            }
        }
    }

    fun retryCurrentFightWithFullHp() {
        val current = _uiState.value
        val adv = current.adventure ?: return
        val combat = adv.activeCombat ?: return
        val commandId = "retry_${combat.combatId}_attempt_${adv.attemptCounter + 1}"

        val nextAdv = AdventureEngine.retryCurrentCombatWithFullHp(adv, commandId, extraLoaned = testLoanedCardsFor(adv))
        val retryCombat = nextAdv.activeCombat
        val finalAdv = if (nextAdv.mode == GameMode.LOCAL_DUO && retryCombat != null) {
            nextAdv.copy(activeCombat = retryCombat.copy(awaitingPassDeviceScreen = true))
        } else {
            nextAdv
        }
        val updatedReport = syncReportWithAdventure(current.playtestReport, finalAdv)

        val candidate = current.copy(
            currentScreen = AppScreen.COMBAT,
            adventure = finalAdv,
            activeTurnResolutionModal = null,
            activeTurnPlaybackStepIndex = 0,
            playtestReport = updatedReport,
            statusToastMessage = "Vida cheia, mesmas cartas iniciais. Vamos tentar outra jogada juntos!"
        )
        persistAndCommitUiState(
            commitId = commandId,
            candidateState = candidate,
            failureMessagePt = "Falha ao salvar a nova tentativa localmente. Tente novamente."
        ) {
            planningStartMonotonicMs = monotonicClockMs()
        }
    }

    fun restartEntireAdventure() {
        val adv = _uiState.value.adventure ?: return
        val journey = adv.journey
        if (journey != null) {
            // The same journey again (Voltéria stays Voltéria, J.4 stays J.4), from the definition and ruleset the save names. A release build
            // finishes a save of a test candidate (5.0-J.5), but never starts a new journey with it.
            val saved = RulesetCatalogue.configFor(adv)
            startNewJourney(
                adv.mode,
                adv.humanHero,
                adv.seed,
                JourneyCatalogue.definitionOrNull(journey.definitionId) ?: JourneyCatalogue.world1,
                config = if (!debugToolsEnabled && PlaytestRules.isActive(adv.rulesetVersion)) RulesetCatalogue.closedTestJourneyRuleset else saved
            )
            return
        }
        startNewAdventure(
            mode = adv.mode,
            humanHero = adv.humanHero,
            customSeed = adv.seed,
            config = PlaytestRules.forRestart(adv)
        )
    }

    private fun preferencesSnapshotOf(state: RessonanciaUiState) = AppPreferencesSnapshot(
        reducedMotionEnabled = state.reducedMotionEnabled,
        soundEffectsEnabled = state.soundEffectsEnabled,
        musicAmbienceEnabled = state.musicAmbienceEnabled,
        narrationEnabled = state.narrationEnabled,
        playbackSpeedMultiplier = state.playbackSpeedMultiplier,
        firstMatchTips = state.firstMatchTips,
        playtestRulesEnabled = state.playtestRulesEnabled,
        j4TechniquesEnabled = state.j4TechniquesEnabled,
        j4UnlockAllTechniquesForTest = state.j4UnlockAllTechniquesForTest,
        duoBreakEnabled = state.duoBreakEnabled,
        seenDuoBreakTip = state.seenDuoBreakTip,
        seenSolvarraPrologue = state.seenSolvarraPrologue,
        seenVolteriaPrologue = state.seenVolteriaPrologue,
        hapticsEnabled = state.hapticsEnabled,
        botAnnouncesFirst = state.botAnnouncesFirst
    )

    private fun persistAndCommitUiState(
        commitId: String,
        candidateState: RessonanciaUiState,
        failureMessagePt: String,
        onSuccessSideEffects: () -> Unit = {}
    ): Boolean {
        val adv = candidateState.adventure
        if (adv == null) {
            val preferenceSave = saveRepository.savePreferencesAtomic(preferencesSnapshotOf(candidateState))
            if (preferenceSave.isFailure) {
                _uiState.value = _uiState.value.copy(statusToastMessage = failureMessagePt)
                return false
            }
            onSuccessSideEffects()
            _uiState.value = candidateState
            observeTelemetry()
            return true
        }
        val report = candidateState.playtestReport ?: PlaytestReport(
            appVersion = BuildConfig.VERSION_NAME,
            rulesetVersion = adv.rulesetVersion,
            contentVersion = adv.contentVersion,
            sessionId = adv.sessionId,
            adventureId = adv.adventureId,
            adventureSeed = adv.seed,
            mode = adv.mode,
            humanHero = adv.humanHero
        )
        val combat = adv.activeCombat
        val previousCombat = _uiState.value.activeCombat
        val combatChanged = combat?.combatId != previousCombat?.combatId || combat?.attemptId != previousCombat?.attemptId
        val normalizedCandidate = candidateState.copy(
            hasValidSave = true,
            playtestReport = report,
            victoryProgress = candidateState.victoryProgress.recordConfirmedVictory(adv),
            pendingEnemyEntranceAttemptId = if (combatChanged) combat?.attemptId else candidateState.pendingEnemyEntranceAttemptId
        )
        val snapshot = SaveSnapshot(
            rulesetVersion = adv.rulesetVersion,
            contentVersion = adv.contentVersion,
            lastCommitId = commitId,
            savedAtEpochMs = System.currentTimeMillis(),
            adventure = adv,
            pendingAnimationResult = normalizedCandidate.activeTurnResolutionModal,
            pendingPlaybackStepIndex = normalizedCandidate.activeTurnPlaybackStepIndex,
            lastCompletedTurnResult = normalizedCandidate.lastCompletedTurnResult,
            playtestReport = report,
            reducedMotionEnabled = normalizedCandidate.reducedMotionEnabled,
            soundEffectsEnabled = normalizedCandidate.soundEffectsEnabled,
            musicAmbienceEnabled = normalizedCandidate.musicAmbienceEnabled,
            narrationEnabled = normalizedCandidate.narrationEnabled,
            playbackSpeedMultiplier = normalizedCandidate.playbackSpeedMultiplier,
            firstMatchTips = normalizedCandidate.firstMatchTips,
            victoryProgress = normalizedCandidate.victoryProgress
        )
        // Etapa 7 (regra de ouro 4): o estado vai para o disco ANTES de a tela recebê-lo. O passo que entra num ato ou abre a oferta de
        // bênçãos leva a decisão que o motor gravou na mesma transição; assim a cena nunca mostra uma decisão que não está salva.
        val saveOutcome = saveRepository.saveAtomic(snapshot)
        if (saveOutcome.isFailure) {
            _uiState.value = _uiState.value.copy(
                statusToastMessage = failureMessagePt
            )
            return false
        }
        onSuccessSideEffects()
        economy.mergeVictoryProgress(normalizedCandidate.victoryProgress)
        _uiState.value = normalizedCandidate
        if (adv.journey != null) {
            // Only after the step is on disk: what the profile receives (Diamantes, Crônica) is derived from a saved journey.
            syncJourneyProfile(adv)
            recordJourneyChronicle(adv)
            recordJourneyCodex(adv)
            // B5.13: at the end of each journey, the codex keys of an era that pays now are credited once (a no-op in the pilot).
            if (adv.journey?.phase == JourneyPhase.FINISHED) creditCodexKeys(announce = true)
        }
        observeTelemetry()
        return true
    }

    internal fun consumeEnemyEntrance(attemptId: String) {
        val current = _uiState.value
        if (current.pendingEnemyEntranceAttemptId == attemptId) {
            _uiState.value = current.copy(pendingEnemyEntranceAttemptId = null)
        }
    }

    /**
     * 0.6.0 Etapa 8 (B8.9, B8.10): the policy of the bot's post-fight loan pick. Only the solo has a bot ([BotPolicies.soloDefaultFor]);
     * the local duo keeps the engine's default (it never picks for a hero there).
     */
    private fun soloBotPolicyOf(adventure: AdventureState): BotPolicyId =
        if (adventure.mode == GameMode.SOLO_BOT) BotPolicies.soloDefaultFor(RulesetCatalogue.configFor(adventure)) else BotPolicyId.BRIDGE_7

    private fun syncReportWithAdventure(
        existing: PlaytestReport?,
        adventure: AdventureState
    ): PlaytestReport {
        val base = existing ?: PlaytestReport(
            appVersion = BuildConfig.VERSION_NAME,
            rulesetVersion = adventure.rulesetVersion,
            contentVersion = adventure.contentVersion,
            sessionId = adventure.sessionId,
            adventureId = adventure.adventureId,
            adventureSeed = adventure.seed,
            mode = adventure.mode,
            humanHero = adventure.humanHero
        )
        return base.copy(
            chosenRoute = adventure.chosenRoute?.code,
            chosenCampfire = adventure.chosenCampfire?.code,
            committedChoices = adventure.committedChoices,
            // B7.12: as decisões das cenas preparadas, como a jornada as gravou (vazio fora de jornada e num save da dev.6).
            narratorDecisions = adventure.journey?.narratorDecisions ?: emptyList()
        )
    }

    private fun appendTurnTelemetryToReport(
        resolution: TurnResolutionResult,
        report: PlaytestReport?,
        adventure: AdventureState,
        combatAfterTurn: CombatState,
        turnTelemetry: List<HeroTurnTelemetry>
    ): PlaytestReport {
        val base = syncReportWithAdventure(report, adventure)
        val outcomeLabel = when (combatAfterTurn.phase) {
            CombatPhase.VICTORY -> "VICTORY"
            CombatPhase.DEFEAT -> "DEFEAT"
            else -> "IN_PROGRESS"
        }

        val listToUpdate = if (combatAfterTurn.isReferenceScenario) {
            base.referenceScenarioAttempts.toMutableList()
        } else {
            base.naturalAttempts.toMutableList()
        }

        val existingIdx = listToUpdate.indexOfFirst {
            it.combatId == combatAfterTurn.combatId && it.attemptId == combatAfterTurn.attemptId
        }

        val previousLogs = if (existingIdx != -1) listToUpdate[existingIdx].heroTurnLogs else emptyList()
        val updatedAttempt = CombatAttemptReport(
            combatId = combatAfterTurn.combatId,
            attemptId = combatAfterTurn.attemptId,
            isReferenceScenario = combatAfterTurn.isReferenceScenario,
            scenarioName = combatAfterTurn.scenarioName,
            combatSeed = combatAfterTurn.rng.initialSeed,
            outcome = outcomeLabel,
            totalTurns = combatAfterTurn.turnNumber,
            resonanceTriggered = combatAfterTurn.resonanceTriggeredThisCombat,
            rhenFirstUltimateReadyTurn = combatAfterTurn.rhen.firstUltimateReadyTurn,
            rhenFirstUltimateUsedTurn = combatAfterTurn.rhen.firstUltimateUsedTurn,
            rhenUltimateExpiredCount = combatAfterTurn.rhen.ultimateExpiredCount,
            ilsaFirstUltimateReadyTurn = combatAfterTurn.ilsa.firstUltimateReadyTurn,
            ilsaFirstUltimateUsedTurn = combatAfterTurn.ilsa.firstUltimateUsedTurn,
            ilsaUltimateExpiredCount = combatAfterTurn.ilsa.ultimateExpiredCount,
            heroTurnLogs = previousLogs + turnTelemetry,
            sharedTurnDamageLogs = (if (existingIdx != -1) listToUpdate[existingIdx].sharedTurnDamageLogs else emptyList()) +
                TelemetryRecorder.recordSharedTurnDamage(resolution),
            // Sobrecarga (0.6.0 Etapa 4): the Rede of each confirmed turn, only in a fight with the era rule.
            overloadLogs = (if (existingIdx != -1) listToUpdate[existingIdx].overloadLogs else emptyList()) +
                listOfNotNull(TelemetryRecorder.recordOverloadTurn(resolution))
        )

        if (existingIdx != -1) {
            listToUpdate[existingIdx] = updatedAttempt
        } else {
            listToUpdate.add(updatedAttempt)
        }

        return if (combatAfterTurn.isReferenceScenario) {
            base.copy(referenceScenarioAttempts = listToUpdate)
        } else {
            base.copy(naturalAttempts = listToUpdate)
        }
    }
}
