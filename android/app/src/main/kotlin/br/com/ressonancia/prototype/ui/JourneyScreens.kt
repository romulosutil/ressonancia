package br.com.ressonancia.prototype.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.adventure.JourneyDirector
import br.com.ressonancia.core.chronicle.EchoRules
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.Achievement
import br.com.ressonancia.core.content.AchievementCatalogue
import br.com.ressonancia.core.content.AchievementKind
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.EnemySkinCatalogue
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.EraPayability
import br.com.ressonancia.core.content.JourneyBalance
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.JourneyDefinition
import br.com.ressonancia.core.content.JourneyConsequence
import br.com.ressonancia.core.content.JourneyPerk
import br.com.ressonancia.core.content.JourneyOption
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.VictoryRewardKind
import br.com.ressonancia.core.model.AdventureState
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.EnemyKind
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.model.JourneyPhase
import br.com.ressonancia.core.model.JourneyRewardEvent
import br.com.ressonancia.core.model.JourneyState
import br.com.ressonancia.core.model.LevelUpRecord
import br.com.ressonancia.core.model.PlaybackSoundCue
import br.com.ressonancia.core.model.SceneOptionProposal
import br.com.ressonancia.prototype.economy.DiscoveryView
import br.com.ressonancia.prototype.economy.ProfileEntitlements
import br.com.ressonancia.prototype.economy.PurchaseResult
import br.com.ressonancia.prototype.economy.deckOwnershipOf
import br.com.ressonancia.prototype.persistence.LedgerEntry
import br.com.ressonancia.prototype.persistence.VictoryProgress

// ---------------------------------------------------------------------------------------------------------------------------------
// Texts derived from the journey state. Numbers always come from the state and the catalogues; nothing is computed here.
// ---------------------------------------------------------------------------------------------------------------------------------

/** "Ato 2 de 5 · Nível 2" (the level is the engine's own, not derived from the act). */
internal fun journeyActHeaderPt(adventure: AdventureState): String {
    val journey = adventure.journey ?: return ""
    val total = JourneyDirector.definitionOf(adventure).acts.size
    val act = (journey.actIndex + 1).coerceAtMost(total)
    return "Ato $act de $total · Nível ${journey.level}"
}

/** "Nível 3 · Rhen +10 Vida máx., Ilsa +8" */
internal fun levelUpBannerPt(record: LevelUpRecord): String =
    "Nível ${record.newLevel} · Rhen +${record.rhenHpGain} Vida máx., Ilsa +${record.ilsaHpGain}"

// ---------------------------------------------------------------------------------------------------------------------------------
// Discoveries (0.6.0): what a journey's victories pay THIS profile. Every promise on screen goes through PlayerCollection.discoveryOf
// (the same function that pays) and DiscoveryView (the ledger line that says which victory redeemed a key); never a literal.
// ---------------------------------------------------------------------------------------------------------------------------------

/** How one discovery of a journey stands for this profile. */
internal enum class DiscoveryStatus {
    /** New for this profile: pays [DiscoveryLine.amount] once the step is saved. */
    NEW,
    /** Already paid to this profile by this very victory ([DiscoveryLine.amount] is what its ledger line says). */
    PAID_HERE,
    /** Already redeemed by another journey (or device): pays nothing. */
    KNOWN,
    /** No discovery behind this victory (outside the catalogue): pays nothing. */
    NONE,
    /** A discovery of an era that pays nothing yet (B4.3: Voltéria in pilot): only seen, never paid; [DiscoveryLine.amount] is 0. */
    PILOT,
    /**
     * B5.13: paid to this profile by the codex credit (a discovery seen while its era paid nothing, credited once by key when the era began
     * to pay; or an echo scene of Voltéria); [DiscoveryLine.amount] is what that ledger line says. Not tied to one victory.
     */
    PAID_BY_CODEX
}

/** One victory of the journey seen as a discovery: [amount] is what it pays (NEW) or paid (PAID_HERE), else 0. */
internal data class DiscoveryLine(val event: JourneyRewardEvent, val achievement: Achievement?, val status: DiscoveryStatus, val amount: Int)

/** [event] of a journey of [definition] for the profile ([collection] + its [ledger]); [payability]: which eras pay (tests inject). Pure. */
internal fun discoveryLineOf(
    event: JourneyRewardEvent,
    definition: JourneyDefinition,
    collection: PlayerCollection,
    ledger: List<LedgerEntry>,
    payability: EraPayability = EraCatalogue.payability
): DiscoveryLine {
    val discovery = collection.discoveryOf(event, definition, payability)
    val achievement = discovery.achievement ?: return DiscoveryLine(event, null, DiscoveryStatus.NONE, 0)
    if (!discovery.eraPays) return DiscoveryLine(event, achievement, DiscoveryStatus.PILOT, 0)
    if (!discovery.alreadyRedeemed) return DiscoveryLine(event, achievement, DiscoveryStatus.NEW, discovery.payable)
    // This victory's own line: the 0.6.0 one (entry id = the key) or, for a journey in progress at the update, its v1 line.
    val paidHere = DiscoveryView.paidEntry(ledger, event.victoryId)
        ?.takeIf { it.entryId == achievement.key || it.entryId == DiscoveryView.legacyEntryIdFor(event.victoryId) }
    if (paidHere != null) return DiscoveryLine(event, achievement, DiscoveryStatus.PAID_HERE, paidHere.amount)
    // B5.13: the codex credit's line has no victory id; it matches by the key (entry id = the key, reason `{kind}·codex`).
    val byCodex = DiscoveryView.codexCreditOf(ledger, achievement.key)
    return if (byCodex != null) DiscoveryLine(event, achievement, DiscoveryStatus.PAID_BY_CODEX, byCodex.amount)
    else DiscoveryLine(event, achievement, DiscoveryStatus.KNOWN, 0)
}

/** "+10 ◆ (descoberta nova)", "+10 ◆ recebidos (descoberta nova)", "Já descoberto, sem Diamantes". */
internal fun discoveryRewardPt(line: DiscoveryLine): String = when (line.status) {
    DiscoveryStatus.NEW -> "+${diamondsPt(line.amount)} (descoberta nova)"
    DiscoveryStatus.PAID_HERE -> "+${diamondsPt(line.amount)} recebidos (descoberta nova)"
    DiscoveryStatus.KNOWN -> "Já descoberto, sem Diamantes"
    DiscoveryStatus.NONE -> "Sem Diamantes"
    DiscoveryStatus.PILOT -> VOLTERIA_PILOT_NO_DIAMONDS_PT
    DiscoveryStatus.PAID_BY_CODEX -> "+${diamondsPt(line.amount)} recebidos pelo Códex"
}

/** The rule in one sentence, shown wherever a payment is promised. */
internal const val DISCOVERY_RULE_PT = "Cada descoberta paga uma vez por perfil; repetir o mesmo caminho não paga."

/**
 * What the journey pays this profile, by its reward events: [paid] = what it already paid ([DiscoveryStatus.PAID_HERE]), [pending] =
 * what it will still pay ([DiscoveryStatus.NEW], e.g. after a failed write or in a read-only session: not in the balance), each key
 * once; [knownRoutes] = victories that were already discovered (the ending is told apart in [ending]).
 */
internal data class JourneyRewardSummary(val lines: List<DiscoveryLine>) {
    val paid: Int get() = sumOf(DiscoveryStatus.PAID_HERE)
    val pending: Int get() = sumOf(DiscoveryStatus.NEW)
    /** B5.13: what the codex credit paid for the discoveries of this journey (seen in the pilot, paid once the era pays). */
    val byCodex: Int get() = sumOf(DiscoveryStatus.PAID_BY_CODEX)
    private fun sumOf(status: DiscoveryStatus) = lines.filter { it.status == status }.distinctBy { it.achievement?.key }.sumOf { it.amount }
    val knownRoutes: Int get() = lines.count { it.status == DiscoveryStatus.KNOWN && it.achievement?.kind != AchievementKind.ENDING }
    val ending: DiscoveryLine? get() = lines.firstOrNull { it.achievement?.kind == AchievementKind.ENDING }
}

/** [JourneyRewardSummary] of [adventure] (local or the remote room's view) for the profile ([collection] + [ledger]). */
internal fun journeyRewardSummary(
    adventure: AdventureState,
    collection: PlayerCollection,
    ledger: List<LedgerEntry>,
    payability: EraPayability = EraCatalogue.payability
): JourneyRewardSummary {
    val definition = adventure.journey?.let { JourneyCatalogue.definitionOrNull(it.definitionId) } ?: return JourneyRewardSummary(emptyList())
    return JourneyRewardSummary(JourneyDirector.rewardEvents(adventure).map { discoveryLineOf(it, definition, collection, ledger, payability) })
}

/** No lugar de "N Diamantes pela vitória", numa luta que este perfil já descobriu. */
internal const val FIGHT_ALREADY_DISCOVERED_PT = "já descoberto, sem Diamantes"

/** No lugar de "+N Diamantes extras ao concluir o ato", num bônus do ato que este perfil já descobriu. */
internal const val BONUS_ALREADY_DISCOVERED_PT = "bônus do ato já descoberto, sem Diamantes"

/**
 * O que a prévia de uma opção promete e este perfil já descobriu: a luta ([fight] com [fightKnown]) e os bônus do ato já resgatados
 * ([knownBonuses]). Nulo quando a opção não tem luta ou a jornada não está numa cena.
 */
internal data class OptionDiscoveryHint(
    val fight: JourneyConsequence.Combat,
    val fightKnown: Boolean,
    val knownBonuses: List<JourneyConsequence.BonusReward>
)

/**
 * Quais Diamantes citados na prévia da opção ([JourneyDirector.fightRewardPt], [JourneyDirector.bonusRewardPt]) este perfil já
 * descobriu. O motor não sabe do perfil; quem lê é a tela ([optionConsequencePt]).
 */
internal fun optionDiscoveryHintPt(adventure: AdventureState, optionId: String, collection: PlayerCollection): OptionDiscoveryHint? {
    val journey = adventure.journey ?: return null
    if (journey.phase != JourneyPhase.SCENE) return null
    val definition = JourneyCatalogue.definitionOrNull(journey.definitionId) ?: return null
    val option = JourneyDirector.visibleOptions(adventure).firstOrNull { it.optionId == optionId } ?: return null
    val fight = option.combat ?: return null
    fun known(key: String, kind: VictoryRewardKind) =
        collection.discoveryOf(JourneyRewardEvent(JourneyDirector.victoryId(adventure, journey.actIndex, key), kind), definition).alreadyRedeemed
    val knownBonuses = option.consequences.filterIsInstance<JourneyConsequence.BonusReward>()
        .filter { known(AchievementCatalogue.BONUS_PREFIX + it.rewardKey, it.kind) }
    return OptionDiscoveryHint(fight, known(fight.combatKey, fight.reward), knownBonuses)
}

/**
 * A linha "O que muda" de [option] para ESTE perfil: o texto do motor, com cada promessa de Diamantes que o perfil já descobriu trocada
 * por uma frase sem número ("Encontro contra 2 Eco-Lobos (…) · já descoberto, sem Diamantes"). Descoberta nova, sem luta ou sem perfil
 * ([collection] nulo): o texto do motor como está, com o valor do catálogo.
 */
internal fun optionConsequencePt(adventure: AdventureState, option: SceneOptionProposal, collection: PlayerCollection?): String {
    val text = option.mechanicalConsequencePt
    val hint = collection?.let { optionDiscoveryHintPt(adventure, option.optionId, it) } ?: return text
    // The same words the engine wrote for this act's era (Voltéria has its own values, B5.12; a pilot era promises nothing).
    val journey = adventure.journey ?: return text
    val eraId = JourneyDirector.definitionOf(adventure).eraIdOf(journey.actIndex)
    val eraPays = JourneyDirector.eraPays(adventure)
    var line = text
    if (hint.fightKnown) line = line.replaceFirst(JourneyDirector.fightRewardPt(hint.fight.reward, eraPays, eraId), FIGHT_ALREADY_DISCOVERED_PT)
    for (bonus in hint.knownBonuses) line = line.replaceFirst(JourneyDirector.bonusRewardPt(bonus.kind, eraPays, eraId), BONUS_ALREADY_DISCOVERED_PT)
    return line
}

/** The title screen's button of Voltéria (B4.2), for a profile that has it. */
internal const val VOLTERIA_PILOT_LABEL_PT = "Voltéria (piloto)"

/** The line under it: what Voltéria is, with no promise. */
internal const val VOLTERIA_PILOT_TAGLINE_PT = "Um futuro de Solvarra"

/** The setup of the Presente opened in place of Voltéria for a profile that no longer has it (B4.2: "Regras de teste" turned off). */
internal const val VOLTERIA_LOCKED_SETUP_NOTICE_PT = "Voltéria abre ao concluir a jornada do Presente."

/** B4.3: what a journey of Voltéria pays, in place of the value (result of the fight, the act's extras, the end of the journey). */
internal const val VOLTERIA_PILOT_NO_DIAMONDS_PT = "Voltéria em piloto: sem Diamantes nesta versão"

/** Lead of the line that says what confirming an option of the Presente changes in Voltéria (rule 4 of eras-e-economia §3.3). */
internal const val CHANGES_VOLTERIA_PT = "Isto muda Voltéria: "

/** The same lead when only some outcomes of the option's Prova decide it (ex.: the seals failed and the Sentinela wakes up). */
internal const val CHANGES_VOLTERIA_IF_PROVA_PT = "Isto muda Voltéria, conforme o desfecho da prova: "

/**
 * "Isto muda Voltéria: …" for [optionId] of the current act, or null. Only for a profile that has Voltéria ([volteriaUnlocked], B4.2:
 * the Presente finished once or "Regras de teste"; rule 7: an echo pointing at an era the person does not have never appears), only in a
 * journey outside Voltéria, and only when confirming the option decides a pivot an echo of Voltéria reads
 * ([EchoRules.echoesDecidedBy]); the sentence is the echo's, from the catalogue. The engine does not know the profile: the screen asks.
 * Remote rooms never pass [volteriaUnlocked] (their journey writes no Crônica, so it changes nothing).
 */
internal fun volteriaChangesPt(adventure: AdventureState, optionId: String, volteriaUnlocked: Boolean): String? {
    if (!volteriaUnlocked) return null
    val journey = adventure.journey ?: return null
    if (journey.phase != JourneyPhase.SCENE) return null
    val definition = JourneyCatalogue.definitionOrNull(journey.definitionId) ?: return null
    if (definition.eraIdOf(journey.actIndex) == EraCatalogue.FUTURO_VOLTERIA) return null
    val option = JourneyDirector.visibleOptions(adventure).firstOrNull { it.optionId == optionId } ?: return null
    val decided = EchoRules.echoesDecidedBy(option, journey.provasEnabled, EraCatalogue.FUTURO_VOLTERIA)
    if (decided.isEmpty()) return null
    return decided.joinToString(" ") { (if (it.always) CHANGES_VOLTERIA_PT else CHANGES_VOLTERIA_IF_PROVA_PT) + it.echo.changesPt + "." }
}

/**
 * The lines of the "Recompensa" section of the journey's end. [headline] counts only what this journey really put in the balance;
 * [pending] (null when nothing is) tells apart the new discoveries not credited yet (failed write, read-only collection).
 */
internal data class JourneyEndRewardTexts(
    val headline: String,
    val known: String?,
    val ending: String?,
    val pending: String? = null,
    /** B4.3: a journey of an era that pays nothing yet (Voltéria in pilot): [headline] says so, nothing else about Diamantes. */
    val pilot: Boolean = false,
    /** B5.13: "+N ◆ recebidos pelo Códex" when the codex credit paid discoveries of this journey; null otherwise. */
    val codex: String? = null
)

/** What a discovery of the pilot becomes (B4.3): seen in the codex, with no promise of payment. */
internal const val PILOT_CODEX_NOTE_PT = "As descobertas ficam registradas no Códex da Coleção."

internal fun journeyEndRewardTextsPt(
    adventure: AdventureState,
    collection: PlayerCollection,
    ledger: List<LedgerEntry>,
    payability: EraPayability = EraCatalogue.payability
): JourneyEndRewardTexts {
    val definition = adventure.journey?.let { JourneyCatalogue.definitionOrNull(it.definitionId) }
    if (definition != null && !payability.pays(definition.eraId)) {
        return JourneyEndRewardTexts(headline = VOLTERIA_PILOT_NO_DIAMONDS_PT, known = null, ending = null, pilot = true)
    }
    val summary = journeyRewardSummary(adventure, collection, ledger, payability)
    val known = summary.knownRoutes
    return JourneyEndRewardTexts(
        codex = summary.byCodex.takeIf { it > 0 }?.let { "+${diamondsPt(it)} recebidos pelo Códex (descobertas do piloto)" },
        headline = "+${diamondsPt(summary.paid)} nesta jornada · saldo ${diamondsPt(collection.diamonds)}",
        pending = summary.pending.takeIf { it > 0 }?.let { "+${diamondsPt(it)} ainda não creditados" },
        known = when {
            known <= 0 -> null
            known == 1 -> "1 caminho já descoberto, sem Diamantes"
            else -> "$known caminhos já descobertos, sem Diamantes"
        },
        ending = summary.ending?.let { "Final da jornada: " + discoveryRewardPt(it).replaceFirstChar { c -> c.lowercaseChar() } }
    )
}

/**
 * Label for the map strip: the title before " — " and, when a title continues with "antes das ...", "depois de ...", etc.,
 * only the leading noun ("Acampamento antes das Ruínas" becomes "Acampamento"). The full title stays in the scene header.
 */
internal fun actShortName(title: String) = title.substringBefore(" — ").split(Regex("\\s+(antes|depois|até|para)\\s+"), limit = 2).first().trim()

private fun cardNameOf(id: CardAbilityId) = RulesetCatalogue.cardDefinitionOrNull(id)?.namePt ?: id.code

// ---------------------------------------------------------------------------------------------------------------------------------
// Choice cards
// ---------------------------------------------------------------------------------------------------------------------------------

@Composable
private fun optionPainter(adventure: AdventureState, option: SceneOptionProposal, bridge: CardAbilityId): Painter {
    val world = LocalWorldVisualTheme.current
    val phase = adventure.journey?.phase
    if (phase == JourneyPhase.LOAN_PICK) {
        val card = CardAbilityId.entries.firstOrNull { JourneyDirector.LOAN_PREFIX + it.code == option.optionId }
        if (card != null) return worldArtPainter(world.assets.cardArtRes(card), world.assets.cardArtCrop(card))
    }
    val actOption: JourneyOption? = if (phase == JourneyPhase.SCENE) JourneyDirector.currentAct(adventure).options.firstOrNull { it.optionId == option.optionId } else null
    val consequences = actOption?.consequences.orEmpty()
    val combat = consequences.filterIsInstance<JourneyConsequence.Combat>().firstOrNull()
    val leader = combat?.let { c -> c.enemies.firstOrNull { EnemySkinCatalogue.profileOf(it) != EnemyKind.ECO_LOBO } ?: c.enemies.first() }
    val art: Int = when {
        leader != null -> world.assets.enemySpriteRes(leader)
        consequences.any { it is JourneyConsequence.OpenMerchant } -> world.assets.cardArtRes(CardAbilityId.CORTE_SOLAR)
        consequences.any { it is JourneyConsequence.BridgeBonus } -> world.assets.cardArtRes(bridge)
        else -> world.assets.cardArtRes(CardAbilityId.VEU_ESPELHADO)
    }
    val painter = painterResource(art)
    // A skin of Voltéria shows its profile's painting in its era's tint (B4.9).
    val tint = leader?.let { world.assets.enemyVisualSpec(it).tint } ?: return painter
    return remember(painter, tint) { TintedPainter(painter, tint.colorFilter) }
}

private val consequenceAccents = Regex("""(\+?\d+ Diamantes|Atravessou:|Com a relíquia:|Restaura toda a Vida|Cura \d+%)|Desistir:|Cada herói perde \d+%|Encontro contra""")

/**
 * One choice of the scene. Tapping selects it; what it changes and the "Confirmar" button are pinned under the scrolling cards, so the choice is always one tap from commit. Used by the act
 * scene, the loaned-card pick and the blessing pick, so every choice states its consequence before it is final.
 */
@Composable
private fun JourneyChoiceCard(
    tag: String,
    title: String,
    description: String,
    painter: Painter,
    selected: Boolean,
    badge: String?,
    caption: String?,
    onSelect: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    GameSurface(
        color = if (selected) world.accentSurface else world.surface.copy(alpha = .95f), shape = GameShapes.Panel,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) world.accent else world.outline),
        modifier = Modifier.fillMaxWidth().testTag("scene-option:$tag").semantics { this.selected = selected }.clickable(onClick = onSelect)
    ) {
        Column(Modifier.journeyInlay(world.accent, selected).padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Image(painter, null, contentScale = ContentScale.Crop, modifier = Modifier.size(44.dp).clip(GameShapes.Card))
                Column(Modifier.weight(1f)) {
                    Text(title, fontFamily = GameDisplayFont, color = if (selected) world.accent else world.text, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 19.sp)
                    if (caption != null) Text(caption, color = world.muted, fontSize = 11.sp, lineHeight = 13.sp)
                }
                if (badge != null) Text(badge, color = world.onAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.background(world.accent, GameShapes.Button).padding(horizontal = 6.dp, vertical = 2.dp)
                        .testTag("scene-option-badge:$tag"))
                if (selected) Text("✓", color = world.accent, fontWeight = FontWeight.Bold)
            }
            if (description.isNotBlank()) Text(description, color = world.text, fontSize = 12.sp, lineHeight = 15.sp)
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------------------------
// Scene screen (act scene, loaned card pick, blessing pick)
// ---------------------------------------------------------------------------------------------------------------------------------

/**
 * The journey scene: act header, map, narration and the options with their consequences. Steps SCENE, LOAN_PICK and PERK_PICK of
 * [JourneyPhase]; the merchant, the deck and the end have their own screens. In the local pair the vote goes through the same
 * pass-the-device screen as the classic adventure.
 */
@Composable
internal fun JourneySceneScreen(
    adventure: AdventureState,
    notice: String?,
    onSelectOption: (String) -> Unit,
    onUnlockDuoVotePass: () -> Unit,
    onReturnHome: () -> Unit,
    /** Remote duo: false while the vote is already sent or the connection is down (the cards stay readable, only "Confirmar" is off). */
    choicesEnabled: Boolean = true,
    /** Remote duo: where the room stands ("Escolha enviada · esperando Ilsa"), shown above the options. */
    status: String? = null,
    /** The narrator (0.5.0): the act scene and the blessing pick speak with a synchronized caption. */
    narration: NarrationHooks = NarrationHooks(),
    /** This device's profile (0.6.0): an option whose fight it already discovered says so in "O que muda" ([optionConsequencePt]); null says nothing. */
    collection: PlayerCollection? = null,
    /** B4.2: this profile has Voltéria, so an option that decides a pivot says what it changes there ([volteriaChangesPt]). Remote: false. */
    volteriaUnlocked: Boolean = false,
    testLoanedCards: Set<CardAbilityId> = emptySet(),
    mapProgress: MutableIntState? = null,
    onPlaySoundCue: (PlaybackSoundCue) -> Unit = {}
) {
    val world = LocalWorldVisualTheme.current
    val journey = adventure.journey ?: return
    if (adventure.mode == GameMode.LOCAL_DUO && adventure.duoVoteState.awaitingPassDeviceForVote) {
        PassDeviceScreen(adventure.duoVoteState.currentVoter, subtitlePt = "Vez de escolher o caminho.",
            leaderNotePt = "Desempate: ${adventure.narrativeLeader.displayName}", onReadyClick = onUnlockDuoVotePass)
        return
    }
    val scene = remember(adventure, testLoanedCards) { AdventureEngine.currentValidatedScene(adventure, extraLoaned = testLoanedCards) }
    val bridge = JourneyDirector.effectiveBridge(adventure, testLoanedCards)
    val bridgeName = JourneyDirector.bridgeNamePt(adventure, testLoanedCards)
    val act = JourneyDirector.currentAct(adventure)
    val sceneKey = "${adventure.adventureId}:${journey.actIndex}:${journey.phase}:${adventure.duoVoteState.currentVoter}:${adventure.committedChoices.size}"
    var selectedId by remember(sceneKey) { mutableStateOf<String?>(null) }
    var showStory by rememberSaveable(sceneKey) { mutableStateOf(false) }
    val duo = adventure.mode == GameMode.LOCAL_DUO
    val confirmLabel = if (duo) "Confirmar voto de ${adventure.duoVoteState.currentVoter.displayName}" else "Confirmar escolha"
    val isActScene = journey.phase == JourneyPhase.SCENE
    val motionReduced = battleMotionReduced(narration.reducedMotion, systemAnimationsOff())
    val previousAct = mapProgress?.intValue ?: journey.actIndex
    val travelling = isActScene && !motionReduced && previousAct < journey.actIndex
    var showMap by rememberSaveable(adventure.adventureId, journey.actIndex) { mutableStateOf(false) }
    LaunchedEffect(journey.actIndex, travelling, isActScene) {
        if (isActScene && !travelling) mapProgress?.intValue = journey.actIndex
    }
    val openingCharge = if (isActScene) JourneyDirector.openingChargeLinePt(adventure).trim() else ""
    val narrativeText = when (journey.phase) {
        JourneyPhase.SCENE -> act.narrativePt
        JourneyPhase.PERK_PICK -> "Escolha uma bênção para o resto da jornada."
        else -> scene.narrativeTextPt
    }
    val title = when (journey.phase) {
        JourneyPhase.PERK_PICK -> "Bênção da jornada"
        JourneyPhase.LOAN_PICK -> "Carta emprestada"
        else -> act.titlePt
    }

    Box(Modifier.fillMaxSize().background(world.background).testTag("narrated-scene")) {
        Image(backdropPainter(world.assets.journeySceneBackgroundRes(act.sceneId)), null, contentScale = ContentScale.Crop, alignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize())
        JourneyAtmosphere(Modifier.fillMaxSize(), motionReduced || showMap || travelling)
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp).testTag("journey-scene"),
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // The narrator (0.5.0) must not push the options below the fold at 360x640 dp: its play/pause and "Voz" share the header row (already
            // 48 dp tall for "Início"; the blessings move under the act line) and the caption shares the Vida row, so it costs no extra row.
            val narrator = rememberJourneyNarrator(sceneKey, if (travelling) null else journeyNarrationClipId(adventure), narration)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(journeyActHeaderPt(adventure), color = world.accent, fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = GameDisplayFont,
                        modifier = Modifier.testTag("journey-act-header").semantics { heading() })
                    JourneyPerkStrip(journey.perks, size = 18.dp)
                }
                if (narrator != null) JourneyNarratorControls(narrator, compactVoice = true)
                TextButton(onClick = onReturnHome, modifier = Modifier.heightIn(min = 48.dp)) { Text("Início") }
            }
            JourneyMapStrip(adventure, reducedMotion = motionReduced, showMap = showMap || travelling) {
                onPlaySoundCue(PlaybackSoundCue.SELECT)
                showMap = true
            }
            val rhenLife = "Rhen ${adventure.rhenHp}/${adventure.rhenMaxHp}"
            val ilsaLife = "Ilsa ${adventure.ilsaHp}/${adventure.ilsaMaxHp}"
            if (narrator != null) {
                Row(Modifier.fillMaxWidth().testTag("journey-narrator"), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column {
                        Text(rhenLife, fontSize = 12.sp, lineHeight = 15.sp, color = world.text, maxLines = 1)
                        Text(ilsaLife, fontSize = 12.sp, lineHeight = 15.sp, color = world.text, maxLines = 1)
                    }
                    JourneyNarratorCaption(narrator, Modifier.weight(1f), fontSize = 12.sp, lineHeight = 15.sp)
                }
            } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(rhenLife, fontSize = 12.sp, color = world.text)
                Text(ilsaLife, fontSize = 12.sp, color = world.text)
            }
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (journey.phase == JourneyPhase.PERK_PICK && journey.lastLevelUp != null) LevelUpBanner(journey.lastLevelUp!!)
                if (notice != null) NoticeBanner(notice)
                if (status != null) NoticeBanner(status, "journey-remote-status")
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, color = world.accent, fontSize = 22.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold, fontFamily = GameDisplayFont,
                        modifier = Modifier.weight(1f).semantics { heading() }.testTag("journey-scene-title"))
                    if (isActScene) TextButton(
                        onClick = { showStory = !showStory },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("journey-story-toggle")
                    ) { Text(if (showStory) "Ocultar cena" else "Ler cena") }
                }
                if (!isActScene || showStory) {
                    GameSurface(color = world.background.copy(alpha = .78f), border = BorderStroke(1.dp, world.outline), modifier = Modifier.fillMaxWidth()) {
                        Text(narrativeText, color = world.text, fontSize = 14.sp, lineHeight = 20.sp,
                            modifier = Modifier.padding(8.dp).testTag("journey-narration"))
                    }
                } else if (narrator == null) {
                    val firstSentenceEnd = narrativeText.indexOf(". ")
                    val introduction = if (firstSentenceEnd < 0) narrativeText else narrativeText.take(firstSentenceEnd + 1)
                    Text(introduction, color = world.text, fontSize = 13.sp, lineHeight = 18.sp)
                }
                if (openingCharge.isNotEmpty()) {
                    Text(openingCharge, color = world.accent, fontSize = 13.sp, lineHeight = 17.sp,
                        modifier = Modifier.testTag("journey-opening-charge"))
                }
                if (duo && scene.options.size > 1) Text(
                    "${adventure.duoVoteState.currentVoter.displayName} escolhe · desempate: ${adventure.narrativeLeader.displayName}",
                    color = world.accent, fontSize = 12.sp)
                adventure.committedChoices.lastOrNull()?.takeIf { it.tieBrokenByLeader }?.let {
                    Text("${it.narrativeLeader.displayName} desempatou a última escolha.", color = world.muted, fontSize = 11.sp)
                }
                scene.options.forEach { option ->
                    val perk = if (journey.phase == JourneyPhase.PERK_PICK) JourneyBalance.perks.firstOrNull { JourneyDirector.PERK_PREFIX + it.id.code == option.optionId } else null
                    if (perk != null) {
                        PerkBlessingCard(option.optionId, perk, selectedId == option.optionId, bridgeName) { selectedId = option.optionId }
                        return@forEach
                    }
                    val loanCard = if (journey.phase == JourneyPhase.LOAN_PICK) CardAbilityId.entries.firstOrNull { JourneyDirector.LOAN_PREFIX + it.code == option.optionId } else null
                    val selected = selectedId == option.optionId
                    JourneyChoiceCard(
                        tag = option.optionId,
                        title = option.labelPt,
                        description = if (!isActScene || selected) option.narrativeDescriptionPt else "",
                        painter = optionPainter(adventure, option, bridge),
                        selected = selected,
                        badge = if (loanCard != null) "emprestada" else null,
                        caption = loanCard?.let { CollectionCatalogue.ownerOf(it)?.displayName?.let { hero -> "Carta de $hero · até o fim da jornada" } },
                        onSelect = { selectedId = option.optionId }
                    )
                }
            }
            // Pinned below the scrolling content (like the new-journey start button): never hidden under the cards, whatever the screen height.
            scene.options.firstOrNull { it.optionId == selectedId }?.let { chosen ->
                Column(Modifier.fillMaxWidth().background(world.background.copy(alpha = .88f), GameShapes.Panel).padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Column(Modifier.fillMaxWidth().heightIn(max = 110.dp).verticalScroll(rememberScrollState())
                        .journeyInlay(world.gold, true).padding(horizontal = 6.dp, vertical = 3.dp)) {
                        val consequence = optionConsequencePt(adventure, chosen, collection)
                        Text(buildAnnotatedString {
                            withStyle(SpanStyle(color = world.gold, fontWeight = FontWeight.Bold)) { append("O que muda: ") }
                            append(consequence)
                            val start = length - consequence.length
                            for (match in consequenceAccents.findAll(consequence)) {
                                val color = if (match.groups[1] != null) world.gold else world.secondary
                                addStyle(SpanStyle(color = color, fontWeight = FontWeight.Bold),
                                    start + match.range.first, start + match.range.last + 1)
                            }
                        }, color = world.text, fontSize = 12.sp, lineHeight = 16.sp,
                            modifier = Modifier.fillMaxWidth().testTag("journey-consequence"))
                        volteriaChangesPt(adventure, chosen.optionId, volteriaUnlocked)?.let {
                            Text(it, color = world.accent, fontSize = 12.sp, lineHeight = 16.sp,
                                modifier = Modifier.fillMaxWidth().testTag("journey-volteria-change"))
                        }
                    }
                    GameButton(onClick = { onSelectOption(chosen.optionId) }, enabled = choicesEnabled,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("journey-confirm:${chosen.optionId}")) { Text(confirmLabel) }
                }
            }
        }
    }
    if (travelling) {
        JourneyMapTraversal(adventure, journey.actIndex - 1, onPlaySoundCue) {
            mapProgress?.intValue = journey.actIndex
        }
    } else if (showMap) {
        JourneyMapDialog(adventure, motionReduced) { showMap = false }
    }
}

/** One blessing on offer: the drawn emblem in the affinity colour, the name, the lore line in italic and the rule. */
@Composable
/** [bridgeNamePt]: the Ponte da dupla of the journey, named by the Ponte blessings. */
private fun PerkBlessingCard(tag: String, perk: JourneyPerk, selected: Boolean, bridgeNamePt: String, onSelect: () -> Unit) {
    val world = LocalWorldVisualTheme.current
    val color = perkAffinityColor(perk.affinity)
    GameSurface(
        color = if (selected) androidx.compose.ui.graphics.lerp(world.background, color, .2f) else world.surface.copy(alpha = .95f), shape = GameShapes.Panel,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) color else color.copy(alpha = .55f)),
        modifier = Modifier.fillMaxWidth().testTag("scene-option:$tag").semantics { this.selected = selected }.clickable(onClick = onSelect)
    ) {
        Row(Modifier.journeyInlay(color, selected).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            PerkEmblem(perk, 52.dp, Modifier.testTag("perk-emblem:${perk.emblemKey}"))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(perk.namePt, color = color, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 19.sp, fontFamily = GameDisplayFont,
                        modifier = Modifier.weight(1f))
                    if (selected) Text("✓", color = color, fontWeight = FontWeight.Bold)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(perkAffinityLabelPt(perk.affinity) + if (perk.trigger) " · age no combate" else "", color = world.muted, fontSize = 10.sp)
                    if (perk.cooperative) Text("Só em cooperação", color = contentOn(color), fontSize = 10.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.background(color, GameShapes.Button).padding(horizontal = 6.dp, vertical = 2.dp).testTag("scene-option-badge:$tag"))
                }
                if (perk.lorePt.isNotBlank()) Text(perk.lorePt, color = world.text.copy(alpha = .82f), fontSize = 12.sp, lineHeight = 15.sp,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
                Text(perk.descriptionFor(bridgeNamePt), color = world.text, fontSize = 12.sp, lineHeight = 15.sp)
            }
        }
    }
}

internal fun provaOutcomePt(outcome: br.com.ressonancia.core.model.PuzzleOutcome): String = when (outcome) {
    br.com.ressonancia.core.model.PuzzleOutcome.CROSSED -> "pântano atravessado sem perder Vida"
    br.com.ressonancia.core.model.PuzzleOutcome.CROSSED_WITH_RELIC -> "pântano atravessado com a relíquia (Luz-fátua)"
    br.com.ressonancia.core.model.PuzzleOutcome.GAVE_UP -> "pântano atravessado no fôlego"
    br.com.ressonancia.core.model.PuzzleOutcome.SEALS_ALIGNED -> "selos alinhados, portão aberto sem luta"
    br.com.ressonancia.core.model.PuzzleOutcome.SENTINEL_AWAKENED -> "os selos rangeram e a Sentinela despertou"
}

/**
 * The outcome of the Prova [record] of [adventure] for the end of the journey: the skin's own line (B4.6: the Circuito, the Antenas) when
 * the option played had one, else the Presente's ([provaOutcomePt]).
 */
internal fun provaResultPt(adventure: AdventureState, record: br.com.ressonancia.core.model.ProvaResultRecord): String {
    val choice = adventure.journey?.choices?.firstOrNull { it.actIndex == record.actIndex }
    val skin = choice?.let { c ->
        runCatching { JourneyDirector.effectiveAct(adventure, record.actIndex) }.getOrNull()?.options?.firstOrNull { it.optionId == c.optionId }?.prova?.skin
    }
    return skin?.outcomeSummaryPt?.get(record.outcome)?.removeSuffix(".")?.replaceFirstChar { it.lowercaseChar() } ?: provaOutcomePt(record.outcome)
}

@Composable
internal fun LevelUpBanner(record: LevelUpRecord) {
    val world = LocalWorldVisualTheme.current
    GameSurface(color = world.accentSurface, border = BorderStroke(1.5.dp, world.accent),
        modifier = Modifier.fillMaxWidth().testTag("level-up-banner").semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("▲", color = world.accent, fontSize = 18.sp, fontWeight = FontWeight.Black)
            Text(levelUpBannerPt(record), color = world.accent, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

@Composable
internal fun NoticeBanner(text: String, tag: String = "journey-notice") {
    val world = LocalWorldVisualTheme.current
    GameSurface(color = world.background.copy(alpha = .85f), border = BorderStroke(1.dp, world.gold.copy(alpha = .8f)),
        modifier = Modifier.fillMaxWidth().testTag(tag).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
        Text(text, color = world.gold, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
    }
}

// ---------------------------------------------------------------------------------------------------------------------------------
// Deck step and merchant step
// ---------------------------------------------------------------------------------------------------------------------------------

/** Step DECK: both heroes' decks (pre-filled with the last valid ones), unlocked cards from the profile, loaned ones from the journey. */
@Composable
internal fun JourneyDeckStep(
    adventure: AdventureState,
    collection: PlayerCollection,
    testLoanedCards: Set<CardAbilityId> = emptySet(),
    onConfirm: (Map<HeroId, List<CardAbilityId>>, CardAbilityId) -> Unit
) {
    val journey = adventure.journey ?: return
    val fight = JourneyDirector.currentCombat(adventure)
    val config = RulesetCatalogue.configFor(adventure)
    // B6.5 c + B11 (0.7.0): a posse e os empréstimos (jornada e empréstimo de teste em memória) vêm de ProfileEntitlements.
    val own = remember(collection, journey, testLoanedCards, config) {
        deckOwnershipOf(ProfileEntitlements.ofJourney(collection, journey, testLoanedCards = testLoanedCards, config = config))
    }
    key("${adventure.adventureId}:${journey.actIndex}") {
        DeckSelectionScreen(
            heroes = HeroId.entries,
            unlocked = own.unlocked,
            loaned = own.loaned,
            initial = HeroId.entries.associateWith { JourneyDirector.effectiveDeck(adventure, it, testLoanedCards) },
            // What the save's ruleset allows (a J.1 save keeps J.1 cards and the base Ponte) and the journey's Ponte da dupla.
            config = config,
            initialBridge = JourneyDirector.effectiveBridge(adventure, testLoanedCards),
            // B5.10: the Ponte the workshop lent (Alvorada Dupla) is in the selector, marked "Emprestada".
            loanedBridges = own.loanedBridges,
            showOpenTestNotice = journey.actIndex == 0 && testLoanedCards.isNotEmpty(),
            onConfirm = onConfirm,
            onBack = null,
            title = fight?.let { "Ato ${journey.actIndex + 1} · ${it.encounterTitlePt}" } ?: "Montar decks",
            confirmLabel = "Confirmar decks e lutar",
            backgroundRes = LocalWorldVisualTheme.current.assets.journeySceneBackgroundRes(JourneyDirector.currentAct(adventure).sceneId)
        )
    }
}

/** Step MERCHANT: the collection screen as "Mercador da estrada" (same purchases and confirmation); leaving it commits "seguir viagem". */
@Composable
internal fun JourneyMerchantStep(
    collection: PlayerCollection,
    notice: String?,
    onPurchase: (CardAbilityId, String) -> PurchaseResult,
    onContinue: () -> Unit,
    onPlaySoundCue: (PlaybackSoundCue) -> Unit,
    backgroundRes: Int? = null,
    /** B6.9: a jornada do mercador, para o rótulo "Emprestada até o fim desta jornada" (a compra continua lendo só a coleção). */
    journey: JourneyState? = null,
    rules: br.com.ressonancia.core.content.RulesetConfig = RulesetCatalogue.localJourneyRuleset,
    testLoanedCards: Set<CardAbilityId> = emptySet()
) {
    CollectionScreen(
        collection = collection,
        notice = notice,
        onPurchase = onPurchase,
        onSaveDeck = { _, _ -> },
        onBack = onContinue,
        onPlaySoundCue = onPlaySoundCue,
        merchant = true,
        backgroundRes = backgroundRes,
        journeyEntitlements = remember(collection, journey, testLoanedCards, rules) {
            journey?.let { ProfileEntitlements.ofJourney(collection, it, testLoanedCards = testLoanedCards, config = rules) }
        },
        rules = rules
    )
}

// ---------------------------------------------------------------------------------------------------------------------------------
// End of the journey
// ---------------------------------------------------------------------------------------------------------------------------------

/**
 * FINISHED: what the journey was (acts, choices, blessings, loaned cards) and what it paid THIS profile ([collection] + its [ledger]):
 * the new discoveries, the ending's, and how many victories were already discovered ([journeyEndRewardTextsPt]).
 */
@Composable
internal fun JourneyEndScreen(
    adventure: AdventureState,
    collection: PlayerCollection,
    ledger: List<LedgerEntry>,
    notice: String?,
    progress: VictoryProgress,
    onNewJourney: () -> Unit,
    onOpenJournal: () -> Unit,
    onReturnHome: () -> Unit,
    narration: NarrationHooks = NarrationHooks()
) {
    val world = LocalWorldVisualTheme.current
    val journey = adventure.journey ?: return
    val definition = JourneyDirector.definitionOf(adventure)
    val scene = remember(adventure) { AdventureEngine.currentValidatedScene(adventure) }
    Box(Modifier.fillMaxSize().background(world.background).testTag("journey-end")) {
        Image(backdropPainter(world.assets.journeySceneBackgroundRes(definition.acts.last().sceneId)), null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(world.background.copy(alpha = .7f), world.background.copy(alpha = .95f)))))
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Jornada concluída", color = world.accent, fontSize = 26.sp, fontWeight = FontWeight.Bold, fontFamily = GameDisplayFont,
                    modifier = Modifier.semantics { heading() }.testTag("journey-end-title"))
                Text(definition.titlePt, color = world.muted, fontSize = 12.sp)
                JourneyNarratorBar("${adventure.adventureId}:fim", journeyNarrationClipId(adventure), narration)
                Text(scene.narrativeTextPt, color = world.text, fontSize = 14.sp, lineHeight = 20.sp)
                if (notice != null) NoticeBanner(notice)
                EndSection("Recompensa") {
                    val texts = journeyEndRewardTextsPt(adventure, collection, ledger)
                    Text(texts.headline, color = world.gold, fontWeight = FontWeight.Bold,
                        fontSize = 15.sp, modifier = Modifier.testTag("journey-end-diamonds"))
                    texts.pending?.let { Text(it, color = world.text, fontSize = 13.sp, modifier = Modifier.testTag("journey-end-pending")) }
                    texts.codex?.let { Text(it, color = world.text, fontSize = 13.sp, modifier = Modifier.testTag("journey-end-codex")) }
                    texts.ending?.let { Text(it, color = world.text, fontSize = 13.sp, modifier = Modifier.testTag("journey-end-ending")) }
                    texts.known?.let { Text(it, color = world.muted, fontSize = 13.sp, modifier = Modifier.testTag("journey-end-known")) }
                    Text(if (texts.pilot) PILOT_CODEX_NOTE_PT else DISCOVERY_RULE_PT, color = world.muted, fontSize = 12.sp, lineHeight = 15.sp)
                    progress.lastAchievements.forEach { Text("✦ ${it.titlePt}", color = world.text, fontSize = 13.sp) }
                }
                EndSection("Atos vencidos: ${definition.acts.size} de ${definition.acts.size}") {
                    definition.acts.forEachIndexed { index, act ->
                        val choice = journey.choices.firstOrNull { it.actIndex == index }
                        // The act as this journey played it (an option an echo created has its label there).
                        val label = JourneyDirector.effectiveAct(adventure, index).options.firstOrNull { it.optionId == choice?.optionId }?.labelPt
                        Text("${index + 1}. ${actShortName(act.titlePt)}" + (label?.let { " · $it" } ?: ""), color = world.text, fontSize = 13.sp, lineHeight = 17.sp)
                    }
                }
                EndSection("Bênçãos") {
                    if (journey.perks.isEmpty()) Text("Nenhuma bênção escolhida.", color = world.muted, fontSize = 13.sp)
                    journey.perks.forEach { id ->
                        val perk = JourneyBalance.perk(id)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PerkEmblem(perk, 24.dp, describe = false)
                            Text(perk.namePt + if (perk.relic) " (relíquia)" else if (perk.cooperative) " (de dupla)" else "", color = perkAffinityColor(perk.affinity),
                                fontSize = 13.sp, lineHeight = 17.sp)
                        }
                    }
                    journey.provaResults.forEach { r ->
                        Text("Prova: " + provaResultPt(adventure, r), color = world.muted, fontSize = 12.sp, lineHeight = 15.sp)
                    }
                }
                EndSection("Cartas emprestadas") {
                    val loaned = loanedCardsEndLinesPt(adventure)
                    loaned.lines.forEach { Text(it, color = world.text, fontSize = 13.sp) }
                    loaned.note?.let { Text(it, color = world.muted, fontSize = 13.sp, lineHeight = 17.sp, modifier = Modifier.testTag("journey-end-loan-note")) }
                }
            }
            GameButton(onClick = onNewJourney, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("journey-end-new")) {
                Text("Nova jornada", fontWeight = FontWeight.Bold)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GameOutlinedButton(onClick = onOpenJournal, modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("journey-end-journal")) { Text("Diário da dupla") }
                GameOutlinedButton(onClick = onReturnHome, modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("journey-end-home")) { Text("Início") }
            }
        }
    }
}

@Composable
private fun EndSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    val world = LocalWorldVisualTheme.current
    GameSurface(color = world.surface.copy(alpha = .92f), border = BorderStroke(1.dp, world.outline), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = world.accent, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.semantics { heading() })
            content()
        }
    }
}

// ---------------------------------------------------------------------------------------------------------------------------------
// Host: picks the screen of the journey step
// ---------------------------------------------------------------------------------------------------------------------------------

/** The ADVENTURE_SCENE route of a journey: one screen per [JourneyPhase] (the fight itself is the COMBAT route). */
@Composable
internal fun JourneyAdventureHost(
    uiState: RessonanciaUiState,
    viewModel: RessonanciaViewModel,
    onPlaySoundCue: (PlaybackSoundCue) -> Unit,
    narration: NarrationHooks = NarrationHooks(),
    mapProgress: MutableIntState? = null
) {
    val adventure = uiState.adventure ?: return
    val journey = adventure.journey ?: return
    val reduced = battleMotionReduced(narration.reducedMotion, systemAnimationsOff())
    val route = journey.actIndex to journey.phase
    AnimatedContent(route, transitionSpec = { gameSceneTransition(reduced, 210, 1) }, label = "journey-phase") { scene ->
        val active = scene == route
        var cached by remember { mutableStateOf(uiState) }
        if (active) androidx.compose.runtime.SideEffect { cached = uiState }
        Box(Modifier.fillMaxSize().departingScene(active)) {
            JourneyPhaseContent(if (active) uiState else cached, viewModel, onPlaySoundCue,
                if (active) narration else narration.copy(enabled = false), mapProgress)
        }
    }
}

@Composable
private fun JourneyPhaseContent(
    uiState: RessonanciaUiState,
    viewModel: RessonanciaViewModel,
    onPlaySoundCue: (PlaybackSoundCue) -> Unit,
    narration: NarrationHooks,
    mapProgress: MutableIntState?
) {
    val adventure = uiState.adventure ?: return
    val journey = adventure.journey ?: return
    val testLoanedCards = viewModel.testLoanedCardsFor(adventure, uiState.j4UnlockAllTechniquesForTest)
    when (journey.phase) {
        JourneyPhase.PUZZLE -> ProvaScreen(
            adventure = adventure,
            onMove = { viewModel.puzzleMove(it) },
            onUndo = { viewModel.puzzleUndo() },
            onReset = { viewModel.puzzleReset() },
            onFinish = { giveUp -> viewModel.puzzleFinish(giveUp) },
            onReturnHome = {
                onPlaySoundCue(PlaybackSoundCue.SELECT)
                viewModel.navigateTo(AppScreen.HOME)
            },
            narration = narration,
            onHint = viewModel::puzzleHint,
            onPlaySoundCue = onPlaySoundCue
        )
        JourneyPhase.MERCHANT -> JourneyMerchantStep(
            collection = uiState.collection,
            notice = uiState.collectionNotice,
            onPurchase = viewModel::purchaseCard,
            onContinue = viewModel::finishJourneyMerchant,
            onPlaySoundCue = onPlaySoundCue,
            backgroundRes = LocalWorldVisualTheme.current.assets.journeySceneBackgroundRes(JourneyDirector.currentAct(adventure).sceneId),
            journey = journey,
            rules = RulesetCatalogue.configFor(adventure),
            testLoanedCards = testLoanedCards
        )
        JourneyPhase.DECK -> JourneyDeckStep(
            adventure = adventure,
            collection = uiState.collection,
            testLoanedCards = testLoanedCards
        ) { decks, bridge ->
            onPlaySoundCue(PlaybackSoundCue.CONFIRM)
            viewModel.confirmJourneyDeck(decks, bridge)
        }
        JourneyPhase.FINISHED -> JourneyEndScreen(
            adventure = adventure,
            collection = uiState.collection,
            ledger = uiState.diamondLedger,
            notice = uiState.journeyNotice,
            progress = uiState.victoryProgress,
            onNewJourney = {
                onPlaySoundCue(PlaybackSoundCue.SELECT)
                // The same journey again (Voltéria from the end of Voltéria), like "Recomeçar".
                viewModel.openJourneySetup(journey.definitionId)
            },
            onOpenJournal = { viewModel.navigateTo(AppScreen.VICTORY_JOURNAL) },
            onReturnHome = {
                onPlaySoundCue(PlaybackSoundCue.SELECT)
                viewModel.navigateTo(AppScreen.HOME)
            },
            narration = narration
        )
        // B5.9: the hero of the turn picks its técnica de Voltéria (Rhen, then Ilsa; in solo only the human hero).
        JourneyPhase.POST_FIGHT_LOAN_PICK -> JourneyPostFightLoanScreen(
            reducedMotion = uiState.reducedMotionEnabled,
            adventure = adventure,
            notice = uiState.journeyNotice,
            onConfirm = { card ->
                onPlaySoundCue(PlaybackSoundCue.CONFIRM)
                viewModel.confirmPostFightLoan(card)
            },
            onReturnHome = {
                onPlaySoundCue(PlaybackSoundCue.SELECT)
                viewModel.navigateTo(AppScreen.HOME)
            }
        )
        JourneyPhase.SCENE, JourneyPhase.LOAN_PICK, JourneyPhase.PERK_PICK, JourneyPhase.COMBAT -> JourneySceneScreen(
            adventure = adventure,
            notice = uiState.journeyNotice,
            onSelectOption = { optionId ->
                onPlaySoundCue(PlaybackSoundCue.CONFIRM)
                viewModel.selectNarrativeOptionInSoloOrConfirm(optionId)
            },
            onUnlockDuoVotePass = {
                onPlaySoundCue(PlaybackSoundCue.CONFIRM)
                viewModel.unlockDuoNarrativeVotePassScreen()
            },
            onReturnHome = {
                onPlaySoundCue(PlaybackSoundCue.SELECT)
                viewModel.navigateTo(AppScreen.HOME)
            },
            narration = narration,
            collection = uiState.collection,
            volteriaUnlocked = uiState.volteriaUnlocked,
            testLoanedCards = testLoanedCards,
            mapProgress = mapProgress,
            onPlaySoundCue = onPlaySoundCue
        )
    }
}
