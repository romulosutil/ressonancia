package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.horizontalScroll

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.content.RulesetConfig
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.replay.TelemetryRecorder
import br.com.ressonancia.prototype.BuildConfig
import br.com.ressonancia.prototype.ExcludeDialogFromScrollCapture
import br.com.ressonancia.prototype.R
import br.com.ressonancia.prototype.economy.EconomyReport
import br.com.ressonancia.prototype.export.ReportExporter
import br.com.ressonancia.prototype.persistence.CollectionProfile
import java.io.File

/** Reference scenarios always run under the default ruleset (T.2): the "Regras de teste" option only affects new adventures. */
private val referenceScenarioRules: RulesetConfig get() = RulesetCatalogue.defaultRuleset

/** Vazio por padrão (PN-3): novas jornadas sorteiam uma semente; preencher em "Mais › Código de teste" fixa a semente. */
internal const val DEFAULT_TEST_SEED_TEXT = ""

/** Title screen (spec 0.3.0 §5): fits a 360x640 dp portrait at 100% font without scrolling; the scroll is only a fallback. */
@Composable
fun HomeScreen(
    uiState: RessonanciaUiState,
    onContinueClick: () -> Unit,
    onNewAdventureClick: () -> Unit,
    onMoreClick: () -> Unit,
    onJournalClick: () -> Unit = {},
    /** Optional "Coleção e loja" entry; hidden while null (wired by the collection feature). */
    onOpenCollection: (() -> Unit)? = null,
    /** Diamond balance shown on the title screen; hidden while null. */
    diamonds: Int? = null,
    /** "Voltéria (piloto)" (B4.2): shown only to a profile that has Voltéria ([RessonanciaUiState.volteriaUnlocked]); null hides it. */
    onVolteriaClick: (() -> Unit)? = null,
    playEntrance: Boolean = true
) {
    HomeIntro(diamonds, playEntrance && !uiState.reducedMotionEnabled && !systemAnimationsOff()) {
        HomeMenu(uiState, onContinueClick, onNewAdventureClick, onMoreClick, onJournalClick, onOpenCollection,
            onVolteriaClick?.takeIf { uiState.volteriaUnlocked })
    }
}

@Composable
internal fun DiamondBalanceChip(
    diamonds: Int,
    modifier: Modifier = Modifier,
    tag: String = "home-diamonds",
    framed: Boolean = true
) {
    val world = LocalWorldVisualTheme.current
    val placement = modifier.testTag(tag).semantics(mergeDescendants = true) { contentDescription = "$diamonds Diamantes" }
    val balance: @Composable () -> Unit = {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Image(
                painter = painterResource(R.drawable.ic_currency_diamond),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(16.dp)
            )
            Text("$diamonds", color = world.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
    if (framed) {
        GameSurface(color = world.background.copy(alpha = .85f), border = BorderStroke(1.dp, world.gold.copy(alpha = .8f)),
            contentPadding = 0.dp, modifier = placement, content = balance)
    } else {
        Surface(modifier = placement, shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
            color = world.background.copy(alpha = .84f), border = BorderStroke(1.dp, world.gold.copy(alpha = .34f)), content = balance)
    }
}

private val LEGACY_RETRY_SUMMARY_REGEX = Regex("""^Nova tentativa \(attempt_(\d+)\) com Vida cheia\.$""")

private val retryId = Regex("""\battempt_(\d+)\b""")

/** D4-13: traduz resumos legados (`attempt_N` / "Vida cheia") para texto amigável na tela inicial. */
internal fun homeResumeSummaryPt(summaryPt: String): String =
    LEGACY_RETRY_SUMMARY_REGEX.matchEntire(summaryPt)?.let { match ->
        "Combate em andamento (tentativa ${match.groupValues[1]})."
    } ?: retryId.replace(summaryPt) { "tentativa ${it.groupValues[1]}" }

@Composable
private fun HomeMenu(
    uiState: RessonanciaUiState,
    onContinueClick: () -> Unit,
    onNewAdventureClick: () -> Unit,
    onMoreClick: () -> Unit,
    onJournalClick: () -> Unit,
    onOpenCollection: (() -> Unit)?,
    onVolteriaClick: (() -> Unit)? = null
) {
    val world = LocalWorldVisualTheme.current
    val adv = uiState.adventure?.takeIf { uiState.hasValidSave }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (uiState.incompatibleSaveNotice != null) {
            GamePanel(
                colors = CardDefaults.cardColors(containerColor = world.dangerSurface),
                border = BorderStroke(1.dp, world.secondary), modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(10.dp)) {
                    Text("Sua aventura salva precisa de atenção", color = world.accent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(uiState.incompatibleSaveNotice, color = world.text, fontSize = 12.sp, modifier = Modifier.padding(top = 3.dp))
                }
            }
        }
        val finished = adv != null && (adv.journey?.phase == br.com.ressonancia.core.model.JourneyPhase.FINISHED ||
            adv.currentNode == br.com.ressonancia.core.model.AdventureNodeId.ENCERRAMENTO ||
            adv.currentNode == br.com.ressonancia.core.model.AdventureNodeId.JOURNEY_END)
        if (adv != null && finished) {
            // A finished adventure is history, not something to "continue": keep a small way back to its closing screen/report.
            GameOutlinedButton(
                onClick = onContinueClick, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.fillMaxWidth().testTag("home-last-finished")
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Última jornada concluída", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Text("${adv.mode.displayName} · Rhen ${adv.rhenHp}/${adv.rhenMaxHp} · Ilsa ${adv.ilsaHp}/${adv.ilsaMaxHp} · ver relatório",
                        color = world.muted, fontSize = 11.sp, textAlign = TextAlign.Center)
                }
            }
        }
        if (adv != null && !finished) {
            val rulesNote = if (BuildConfig.DEBUG && PlaytestRules.isActive(adv.rulesetVersion)) " · Regras de teste" else ""
            GameButton(onClick = onContinueClick, modifier = Modifier.fillMaxWidth().testTag("home-continue")) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Continuar aventura", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("${adv.mode.displayName} · ${homeResumeSummaryPt(adv.resumeSummaryTextPt)}$rulesNote", fontSize = 12.sp, maxLines = 2,
                        overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                    Text("Rhen ${adv.rhenHp}/${adv.rhenMaxHp} · Ilsa ${adv.ilsaHp}/${adv.ilsaMaxHp}", fontSize = 12.sp)
                }
            }
        }
        GameButton(
            onClick = onNewAdventureClick,
            emphasis = if (adv != null && !finished) GameActionEmphasis.SECONDARY else GameActionEmphasis.PRIMARY,
            modifier = Modifier.fillMaxWidth().testTag("home-new-journey")
        ) { Text("Nova jornada", fontWeight = FontWeight.Bold, fontSize = 18.sp) }
        if (onVolteriaClick != null) GameOutlinedButton(
            onClick = onVolteriaClick, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("home-volteria")
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(VOLTERIA_PILOT_LABEL_PT, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(VOLTERIA_PILOT_TAGLINE_PT, color = world.muted, fontSize = 11.sp, textAlign = TextAlign.Center)
            }
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val small = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
            GameOutlinedButton(onClick = onJournalClick, contentPadding = small,
                modifier = Modifier.weight(1f).fillMaxHeight().testTag("home-journal")) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Diário", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    val count = uiState.victoryProgress.achievements.size
                    Text(if (count == 1) "1 conquista" else "$count conquistas", color = world.muted, fontSize = 11.sp)
                }
            }
            if (onOpenCollection != null) GameOutlinedButton(onClick = onOpenCollection, contentPadding = small,
                modifier = Modifier.weight(1f).fillMaxHeight().testTag("home-collection")) {
                Text("Coleção e loja", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, textAlign = TextAlign.Center)
            }
            GameOutlinedButton(onClick = onMoreClick, contentPadding = small,
                modifier = Modifier.weight(1f).fillMaxHeight().testTag("home-more")) {
                Text("Mais", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun HelpIconButton(description: String, tag: String, onClick: () -> Unit) {
    val world = LocalWorldVisualTheme.current
    Box(
        Modifier.size(48.dp).clip(androidx.compose.foundation.shape.CircleShape)
            .clickable(onClickLabel = description, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }.testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size(32.dp)
                .background(world.accentSurface.copy(alpha = .45f), androidx.compose.foundation.shape.CircleShape)
                .border(1.2.dp, world.accent.copy(alpha = .85f), androidx.compose.foundation.shape.CircleShape),
            contentAlignment = Alignment.Center
        ) {
            UiGlyphIcon(UiGlyph.HELP_QUESTION, world.accent, Modifier.size(16.dp))
        }
    }
}

@Composable
private fun SetupHelpDialog(title: String, tag: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val world = LocalWorldVisualTheme.current
    Dialog(onDismissRequest = onDismiss) {
        ExcludeDialogFromScrollCapture()
        GameSurface(color = world.surfaceRaised, border = BorderStroke(1.dp, world.muted), modifier = Modifier.fillMaxWidth().testTag(tag)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(title, color = world.accent, fontWeight = FontWeight.Bold, fontSize = 18.sp, fontFamily = GameDisplayFont)
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
                GameOutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Entendi") }
            }
        }
    }
}

@Composable
private fun ScreenHeader(
    title: String,
    onBack: () -> Unit,
    backTag: String? = null,
    titleSize: TextUnit = 22.sp,
    trailingAction: (@Composable () -> Unit)? = null
) {
    val world = LocalWorldVisualTheme.current
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp).let { if (backTag != null) it.testTag(backTag) else it }) {
            Text("Voltar", color = world.text)
        }
        Text(
            title,
            color = world.accent,
            fontSize = titleSize,
            fontWeight = FontWeight.Bold,
            fontFamily = GameDisplayFont,
            modifier = Modifier.weight(1f).padding(end = if (trailingAction == null) 12.dp else 4.dp),
            textAlign = TextAlign.End
        )
        trailingAction?.invoke()
    }
}

/** New journey: mode and hero on one screen, primary action pinned at the bottom. */
@Composable
fun ModeAndHeroSetupScreen(
    onStartAdventure: (GameMode, HeroId, Long?) -> Unit,
    onBack: () -> Unit,
    onPlaySoundCue: (PlaybackSoundCue) -> Unit = {},
    hasValidSave: Boolean = false,
    playtestRulesEnabled: Boolean = false,
    /** Advanced option from "Mais › Código de teste"; the next new journey starts with it. */
    seedText: String = DEFAULT_TEST_SEED_TEXT,
    /** The journey this screen starts ([RessonanciaUiState.setupJourney]): the Presente's, or Voltéria from "Voltéria (piloto)". */
    journey: br.com.ressonancia.core.content.JourneyDefinition = br.com.ressonancia.core.content.JourneyCatalogue.world1,
    /** One sentence above the choices ([RessonanciaUiState.setupNoticePt]), e.g. why the Presente opened in place of Voltéria. */
    notice: String? = null,
    j4TechniquesEnabled: Boolean = false,
    showDebugTools: Boolean = false,
    onReplayPrologue: (() -> Unit)? = null,
    /** "Quebra em Dupla (teste)" (5.0-J.5): só em debug e só nas jornadas novas de Solvarra. */
    duoBreakEnabled: Boolean = false,
    /** Grau da Escada da Fenda selecionado no Hub (0 = padrão, 1..10 = Ascensão). */
    riftLevel: Int = 0
) {
    val world = LocalWorldVisualTheme.current
    val volteria = journey.eraId == br.com.ressonancia.core.content.EraCatalogue.FUTURO_VOLTERIA
    // What the NEW adventure will use (in release: 5.0-J.4 por padrão; in debug, "Regras de teste" podem escolher J.2 ou T.3).
    // Voltéria always runs the local journey ruleset (B4.2).
    val testRules = showDebugTools && playtestRulesEnabled && !j4TechniquesEnabled && !volteria
    val duoBreakRules = showDebugTools && duoBreakEnabled && !playtestRulesEnabled && !volteria
    val j4Rules = (!showDebugTools || j4TechniquesEnabled) && !volteria && !duoBreakRules
    val newAdventureRules = when {
        duoBreakRules -> PlaytestRules.duoBreak
        j4Rules -> PlaytestRules.j4
        testRules -> PlaytestRules.candidate
        else -> br.com.ressonancia.core.content.RulesetCatalogue.localJourneyRuleset
    }
    var selectedMode by remember { mutableStateOf(GameMode.SOLO_BOT) }
    var selectedHero by remember { mutableStateOf(HeroId.RHEN) }
    var help by remember { mutableStateOf<String?>(null) }
    var confirmReplaceSave by remember { mutableStateOf(false) }
    val startAdventure = {
        onStartAdventure(selectedMode, selectedHero, seedText.trim().toLongOrNull())
    }
    if (confirmReplaceSave) ReplaceSaveDialog(
        onCancel = { confirmReplaceSave = false },
        onConfirm = {
            confirmReplaceSave = false
            startAdventure()
        }
    )
    if (help == "modes") SetupHelpDialog("Como funcionam os modos?", "setup-help-modes", { help = null }) {
        Text("Solo com Bot", color = world.accent, fontWeight = FontWeight.Bold)
        Text("Escolha seu herói. O bot cuida do parceiro e acompanha seus sinais, sem espiar seu plano.", color = world.text, fontSize = 14.sp)
        Text("Dupla no mesmo aparelho", color = world.accent, fontWeight = FontWeight.Bold)
        Text("Cada pessoa cuida de um herói. Combinem a estratégia, escolham suas cartas e passem o aparelho quando a tela pedir.", color = world.text, fontSize = 14.sp)
        // Voltéria has no Kael (the Aurora is a skin): the Presente's line about him stays in the Presente.
        Text(if (volteria) "As descobertas de Voltéria ficam registradas no Códex da Coleção."
            else "Ganhe selos por vencer os encontros e concluir cada rota. Vencer Kael também revela seu registro no bestiário. As conquistas permanecem no Diário da dupla.",
            color = world.muted, fontSize = 13.sp)
    }
    if (help == "heroes") SetupHelpDialog("Habilidades dos heróis", "setup-help-heroes", { help = null }) {
        for (hero in HeroId.entries) {
            Text(if (hero == HeroId.RHEN) "Rhen Solbrand" else "Ilsa Marévia", color = world.accent, fontWeight = FontWeight.Bold)
            Text(heroSummaryPt(hero, newAdventureRules), color = world.text, fontSize = 13.sp)
        }
    }
    if (help == "duo") SetupHelpDialog("Como funciona a dupla local?", "setup-help-duo", { help = null }) {
        Text("Cada um tem sua vez. O plano é dos dois.", color = world.accent, fontWeight = FontWeight.Bold)
        Text(
            "• Conversem sobre o que a dupla precisa: atacar, proteger ou preparar um combo.\n" +
                "• Cada pessoa escolhe suas próprias cartas. Ilsa começa o primeiro turno; depois, sigam a Iniciativa.\n" +
                "• Passem o aparelho na tela indicada. O plano já confirmado fica oculto.\n" +
                "• Na aventura, cada um vota na sua vez. Se os votos forem diferentes, decide o líder anunciado. Ilsa lidera primeiro; a liderança alterna a cada escolha.",
            color = world.text, fontSize = 13.sp
        )
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(world.background).statusBarsPadding().navigationBarsPadding().testTag("mode-setup-screen")
    ) {
        val tallScreen = maxHeight >= 720.dp && LocalDensity.current.fontScale <= 1.15f
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).testTag("mode-setup-scroll")
                    .padding(horizontal = 16.dp).selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(if (tallScreen) 10.dp else 6.dp)
            ) {
                ScreenHeader(if (volteria) VOLTERIA_PILOT_LABEL_PT else "Nova jornada", onBack, titleSize = if (tallScreen) 24.sp else 22.sp)
                if (testRules) Text("Regras de teste ativas (Mais › Regras de teste)", color = world.muted, fontSize = 11.sp,
                    modifier = Modifier.testTag("setup-playtest-note"))
                if (showDebugTools && j4Rules) Text("Conjunto 5.0-J.4 ativo (Mais › Para sessões de teste)", color = world.muted, fontSize = 11.sp,
                    modifier = Modifier.testTag("setup-j4-note"))
                if (duoBreakRules) Text("${PlaytestRules.DUO_BREAK_TOGGLE_LABEL} ativa · ${PlaytestRules.duoBreak.rulesetVersion}", color = world.muted,
                    fontSize = 11.sp, modifier = Modifier.testTag("setup-duo-break-note"))
                if (notice != null) Text(notice, color = world.text, fontSize = 13.sp, modifier = Modifier.testTag("setup-notice"))
                if (riftLevel > 0) {
                    val spec = br.com.ressonancia.core.content.RiftEscalationCatalogue.specOf(riftLevel)
                    GameSurface(
                        color = world.surfaceRaised.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, androidx.compose.ui.graphics.Color(0xFFF59E0BL)),
                        contentPadding = 10.dp,
                        modifier = Modifier.fillMaxWidth().testTag("setup-rift-banner")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "Escada da Fenda · ${spec.namePt}",
                                color = androidx.compose.ui.graphics.Color(0xFFF59E0BL),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(spec.summaryPt, color = world.text, fontSize = 11.5.sp, lineHeight = 15.sp)
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Como vocês vão jogar?", color = world.text, fontWeight = FontWeight.Bold, fontSize = if (tallScreen) 18.sp else 16.sp,
                        fontFamily = GameDisplayFont, modifier = Modifier.weight(1f))
                    HelpIconButton("Como funcionam os modos", "setup-help-modes-button") { help = "modes" }
                }
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (mode in GameMode.entries) {
                        val isSelected = selectedMode == mode
                        val hint = if (mode == GameMode.SOLO_BOT) "Você e um bot parceiro" else "Duas pessoas, um aparelho"
                        GamePanel(
                            colors = CardDefaults.cardColors(containerColor = if (isSelected) world.accentSurface else world.surface),
                            border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) world.accent else world.muted.copy(alpha = .4f)),
                            fillHeight = true,
                            modifier = Modifier.weight(1f).fillMaxHeight().testTag("mode-choice:${mode.name}")
                                .selectable(selected = isSelected, role = Role.RadioButton, onClick = {
                                    onPlaySoundCue(PlaybackSoundCue.SELECT)
                                    selectedMode = mode
                                })
                        ) {
                            Column(
                                Modifier.padding(horizontal = 10.dp, vertical = if (tallScreen) 12.dp else 8.dp)
                                    .heightIn(min = if (tallScreen) 72.dp else 56.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(mode.displayName, color = world.text, fontFamily = GameDisplayFont, fontWeight = FontWeight.Bold,
                                        fontSize = if (tallScreen) 16.sp else 15.sp, lineHeight = if (tallScreen) 20.sp else 18.sp, modifier = Modifier.weight(1f))
                                    UiGlyphIcon(
                                        glyph = if (isSelected) UiGlyph.CHECK else UiGlyph.RADIO_UNSELECTED,
                                        tint = if (isSelected) world.accent else world.muted,
                                        modifier = Modifier.padding(start = 6.dp).size(16.dp)
                                    )
                                }
                                Text(hint, color = world.muted, fontSize = 12.sp, lineHeight = 15.sp)
                            }
                        }
                    }
                }

                if (selectedMode == GameMode.SOLO_BOT) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("Quem você vai ser?", color = world.text, fontWeight = FontWeight.Bold, fontSize = if (tallScreen) 18.sp else 16.sp,
                            fontFamily = GameDisplayFont, modifier = Modifier.weight(1f))
                        HelpIconButton("Ver habilidades dos heróis", "setup-help-heroes-button") { help = "heroes" }
                    }
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (hero in HeroId.entries) {
                            HeroSelectionCard(hero, newAdventureRules, selectedHero == hero, null, Modifier.weight(1f).fillMaxHeight(),
                                portraitHeight = if (tallScreen) 140.dp else 106.dp, compact = !tallScreen) {
                                onPlaySoundCue(PlaybackSoundCue.SELECT)
                                selectedHero = hero
                            }
                        }
                    }
                } else {
                    GamePanel(
                        colors = CardDefaults.cardColors(containerColor = world.surfaceRaised),
                        border = BorderStroke(1.dp, world.gold), modifier = Modifier.fillMaxWidth().testTag("duo-summary")
                    ) {
                        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Cada um tem sua vez. O plano é dos dois.", color = world.accent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Uma pessoa cuida de Rhen, a outra de Ilsa. Passem o aparelho quando a tela pedir; Ilsa começa.",
                                    color = world.text, fontSize = 13.sp)
                            }
                            HelpIconButton("Como funciona a dupla local", "setup-help-duo-button") { help = "duo" }
                        }
                    }
                }
                if (onReplayPrologue != null) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(
                            onClick = {
                                onPlaySoundCue(PlaybackSoundCue.SELECT)
                                onReplayPrologue()
                            },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("setup-replay-prologue")
                        ) {
                            Text("Rever prólogo", fontSize = 13.sp, color = world.accent, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                GameButton(
                    onClick = { if (hasValidSave) confirmReplaceSave = true else startAdventure() },
                    modifier = Modifier.fillMaxWidth().testTag("setup-start")
                ) { Text(if (volteria) "Entrar em Voltéria" else "Entrar na Taverna do Elo", fontWeight = FontWeight.Bold, fontSize = 17.sp) }
            }
        }
    }
}

/** Passive and ultimate text for the hero help dialog (numbers come from the active ruleset catalogue). */
private fun heroSummaryPt(hero: HeroId, rules: RulesetConfig): String =
    if (hero == HeroId.RHEN) {
        "${rules.rhenMaxHp} de Vida · Ataque e Postura\nPassiva: Brasa Crescente (+${rules.rhenBrasaPctPerSpark}% nas cartas de Ataque por Centelha ganha na luta, até +${rules.rhenBrasaMaxPct}%).\nSupremo: ${RulesetCatalogue.ultimateDefinition(HeroId.RHEN, rules).effectTextPt}"
    } else {
        "${rules.ilsaMaxHp} de Vida · Controle, Inspiração e Guarda\nPassiva: Calmaria (+${rules.ilsaCalmariaSparks} Centelha no início se ninguém perdeu Vida no turno anterior).\nSupremo: ${RulesetCatalogue.ultimateDefinition(HeroId.ILSA, rules).effectTextPt}"
    }

/** "Mais": guide, training, report/options, remote pair test and the test-only options (rules switch and seed). */
@Composable
fun MoreScreen(
    playtestRulesEnabled: Boolean,
    onBack: () -> Unit,
    onReferenceScenariosClick: () -> Unit,
    onReportAndSettingsClick: () -> Unit,
    onRemoteClick: () -> Unit,
    onPlaytestRulesChange: (Boolean) -> Unit,
    seedText: String = DEFAULT_TEST_SEED_TEXT,
    onSeedChange: (String) -> Unit = {},
    onPlaySoundCue: (PlaybackSoundCue) -> Unit = {},
    j4TechniquesEnabled: Boolean = true,
    onJ4TechniquesChange: (Boolean) -> Unit = {},
    j4UnlockAllTechniquesForTest: Boolean = true,
    onJ4UnlockAllTechniquesChange: (Boolean) -> Unit = {},
    showRemoteMultiplayer: Boolean = BuildConfig.DEBUG,
    showDebugTools: Boolean = BuildConfig.DEBUG,
    duoBreakEnabled: Boolean = false,
    onDuoBreakChange: (Boolean) -> Unit = {},
    botAnnouncesFirst: Boolean = false,
    onBotAnnouncesFirstChange: (Boolean) -> Unit = {}
) {
    val world = LocalWorldVisualTheme.current
    var showGuide by remember { mutableStateOf(false) }
    var showAboutPrivacy by remember { mutableStateOf(false) }
    if (showGuide) HowToPlayGuide(
        rules = if (showDebugTools) PlaytestRules.forNewAdventure(playtestRulesEnabled, j4TechniquesEnabled, duoBreakEnabled)
        else br.com.ressonancia.core.content.RulesetCatalogue.closedTestJourneyRuleset,
        onDismiss = { showGuide = false }
    )
    if (showAboutPrivacy) AboutAndPrivacyDialog(onDismiss = { showAboutPrivacy = false })
    BoxWithConstraints(Modifier.fillMaxSize().background(world.background).statusBarsPadding().navigationBarsPadding().testTag("more-screen")) {
        val spacious = maxHeight >= 720.dp
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.padding(horizontal = 16.dp)) {
                ScreenHeader(
                    title = "Mais",
                    onBack = onBack,
                    backTag = "more-back",
                    trailingAction = {
                        TextButton(
                            onClick = { onPlaySoundCue(PlaybackSoundCue.SELECT); showAboutPrivacy = true },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .semantics { contentDescription = "Sobre e privacidade" }
                                .testTag("more-about-privacy")
                        ) {
                            Text("Sobre", color = world.accent, fontWeight = FontWeight.SemiBold)
                        }
                    }
                )
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).testTag("more-scroll")
                    .padding(horizontal = 16.dp, vertical = if (spacious) 8.dp else if (showDebugTools) 0.dp else 4.dp),
                verticalArrangement = Arrangement.spacedBy(if (spacious) 8.dp else if (showDebugTools) 2.dp else 6.dp)
            ) {
                GameOutlinedButton(onClick = { onPlaySoundCue(PlaybackSoundCue.SELECT); showGuide = true },
                    modifier = Modifier.fillMaxWidth().testTag("more-guide")) { Text("Como jogar", fontWeight = FontWeight.SemiBold) }
                GameOutlinedButton(onClick = onReferenceScenariosClick, modifier = Modifier.fillMaxWidth().testTag("more-training")) {
                    Text(
                        if (showDebugTools) "Treinar combos · Cenários de teste" else "Treinar combos",
                        fontWeight = FontWeight.SemiBold
                    )
                }
                GameOutlinedButton(onClick = onReportAndSettingsClick, modifier = Modifier.fillMaxWidth().testTag("more-report")) {
                    Text(
                        if (showDebugTools) "Opções · Exportar relatório de feedback" else "Configurações",
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (!showDebugTools) {
                    GameOutlinedButton(
                        onClick = { onPlaySoundCue(PlaybackSoundCue.SELECT); showAboutPrivacy = true },
                        modifier = Modifier.fillMaxWidth().testTag("more-about-privacy-card")
                    ) {
                        Text("Sobre e privacidade · v${BuildConfig.VERSION_NAME}", fontWeight = FontWeight.SemiBold)
                    }
                }
                if (showRemoteMultiplayer) {
                    GameOutlinedButton(onClick = onRemoteClick, modifier = Modifier.fillMaxWidth().testTag("home-remote")) {
                        Text("Dupla online · teste local", fontWeight = FontWeight.SemiBold)
                    }
                }
                if (showDebugTools) {
                    EloDivider(Modifier.fillMaxWidth().height(if (spacious) 12.dp else 6.dp))
                    Text("Para sessões de teste", color = world.accent, fontWeight = FontWeight.Bold, fontSize = 15.sp, fontFamily = GameDisplayFont)
                    // Local test option (solo and pair on one device): remembered, never affects an adventure in progress.
                    SettingToggleRow(
                        label = PlaytestRules.TOGGLE_LABEL,
                        detail = null,
                        checked = playtestRulesEnabled,
                        onCheckedChange = {
                            onPlaySoundCue(PlaybackSoundCue.SELECT)
                            onPlaytestRulesChange(it)
                        },
                        tag = PlaytestRules.TOGGLE_TAG,
                        minHeight = 48.dp
                    )
                    SettingToggleRow(
                        label = PlaytestRules.J4_TOGGLE_LABEL,
                        detail = null,
                        checked = j4TechniquesEnabled,
                        onCheckedChange = {
                            onPlaySoundCue(PlaybackSoundCue.SELECT)
                            onJ4TechniquesChange(it)
                        },
                        tag = PlaytestRules.J4_TOGGLE_TAG,
                        minHeight = 48.dp
                    )
                    SettingToggleRow(
                        label = PlaytestRules.DUO_BREAK_TOGGLE_LABEL,
                        detail = PlaytestRules.DUO_BREAK_TOGGLE_DETAIL,
                        checked = duoBreakEnabled,
                        onCheckedChange = {
                            onPlaySoundCue(PlaybackSoundCue.SELECT)
                            onDuoBreakChange(it)
                        },
                        tag = PlaytestRules.DUO_BREAK_TOGGLE_TAG,
                        minHeight = 48.dp
                    )
                    // MOB-2 (T): only here, inside the debug block; a release build has no way to turn it on.
                    SettingToggleRow(
                        label = PlaytestRules.BOT_ANNOUNCE_TOGGLE_LABEL,
                        detail = PlaytestRules.BOT_ANNOUNCE_TOGGLE_DETAIL,
                        checked = botAnnouncesFirst,
                        onCheckedChange = {
                            onPlaySoundCue(PlaybackSoundCue.SELECT)
                            onBotAnnouncesFirstChange(it)
                        },
                        tag = PlaytestRules.BOT_ANNOUNCE_TOGGLE_TAG,
                        minHeight = 48.dp
                    )
                    SettingToggleRow(
                        label = PlaytestRules.J4_LOAN_TOGGLE_LABEL,
                        detail = null,
                        checked = j4UnlockAllTechniquesForTest,
                        onCheckedChange = {
                            onPlaySoundCue(PlaybackSoundCue.SELECT)
                            onJ4UnlockAllTechniquesChange(it)
                        },
                        tag = PlaytestRules.J4_LOAN_TOGGLE_TAG,
                        minHeight = 48.dp
                    )
                    // Caption instead of OutlinedTextField(label=): the label lerps bodySmall (sp line height) with bodyLarge (1.25.em in
                    // RessonanciaTheme) and Compose throws "Cannot perform operation for Em and Sp" on open.
                    Text("Código de teste (seed) · vazio para sortear", color = world.muted, fontSize = 11.sp, lineHeight = 13.sp)
                    OutlinedTextField(
                        value = seedText,
                        onValueChange = { onSeedChange(it.filter { ch -> ch.isDigit() || ch == '-' }) },
                        placeholder = { Text("Aleatória", color = world.muted) },
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("more-seed")
                    )
                }
            }
        }
    }
}

@Composable
fun PassDeviceScreen(
    nextHero: HeroId,
    titlePt: String = "Passe o aparelho",
    subtitlePt: String,
    leaderNotePt: String? = null,
    skippedFallenHeroNotePt: String? = null,
    /** L1-3 (UX-3): the public signals of whoever just planned ("Rhen sinalizou"); the plan itself stays secret. Empty: no panel. */
    signalsFromHero: HeroId? = null,
    signalLinesPt: List<String> = emptyList(),
    onReadyClick: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(world.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        GamePanel(
            colors = CardDefaults.cardColors(containerColor = world.surfaceRaised),
            border = BorderStroke(2.dp, world.accent),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Only the explanatory text scrolls (large fonts, small screens); the confirm button stays pinned
                // at the bottom so the hot-seat can never lock. The panel stays centred when everything fits.
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .testTag("pass-device-scroll"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = titlePt,
                        color = world.accent,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Vez de ${nextHero.displayName}",
                        color = world.text,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = subtitlePt,
                        color = world.text.copy(alpha = 0.9f),
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                    if (leaderNotePt != null) {
                        Text(
                            text = leaderNotePt,
                            color = world.muted,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                    if (signalsFromHero != null && signalLinesPt.isNotEmpty()) {
                        GameSurface(
                            color = world.surface,
                            shape = GameShapes.Panel,
                            border = BorderStroke(1.dp, world.accent.copy(alpha = .7f)),
                            modifier = Modifier.fillMaxWidth().testTag("pass-device-signals")
                                .semantics(mergeDescendants = true) {}
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "${signalsFromHero.displayName} sinalizou",
                                    color = world.accent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                signalLinesPt.forEach { line ->
                                    Text(text = line, color = world.text, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                    if (skippedFallenHeroNotePt != null) {
                        GameSurface(
                            color = world.dangerSurface,
                            shape = GameShapes.Panel,
                            border = BorderStroke(1.dp, world.secondary)
                        ) {
                            Text(
                                text = skippedFallenHeroNotePt,
                                color = world.text,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }
                GameButton(
                    onClick = onReadyClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = world.accent,
                        contentColor = contentOn(world.accent)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                ) {
                    Text(
                        text = "Sou ${nextHero.displayName} · Minha vez",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
fun ReferenceScenariosScreen(
    onLaunchScenario: (String, GameMode, HeroId) -> Unit,
    onBack: () -> Unit,
    onPlaySoundCue: (PlaybackSoundCue) -> Unit = {},
    hasValidSave: Boolean = false
) {
    val world = LocalWorldVisualTheme.current
    var selectedMode by remember { mutableStateOf(GameMode.SOLO_BOT) }
    var selectedHero by remember { mutableStateOf(HeroId.RHEN) }
    var pendingScenario by remember { mutableStateOf<String?>(null) }
    pendingScenario?.let { code ->
        ReplaceSaveDialog(
            titlePt = "Treinar e substituir a aventura salva?",
            messagePt = "O treino usa o mesmo espaço de salvamento. Se continuar, a aventura em andamento será substituída e o progresso atual será perdido.",
            confirmLabelPt = "Substituir e treinar",
            onCancel = { pendingScenario = null },
            onConfirm = {
                pendingScenario = null
                onLaunchScenario(code, selectedMode, selectedHero)
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(world.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(18.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Treinar combos",
                color = world.accent,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = GameDisplayFont
            )
            TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Voltar", color = world.text)
            }
        }

        Text(
            text = "Experimentem um combo sem esperar a aventura inteira. Estes cenários de teste têm mãos e inimigos preparados; os resultados ficam separados das partidas da aventura.",
            color = world.muted,
            fontSize = 13.sp
        )

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GameFilterChip(
                selected = selectedMode == GameMode.SOLO_BOT,
                onClick = {
                    onPlaySoundCue(PlaybackSoundCue.SELECT)
                    selectedMode = GameMode.SOLO_BOT
                },
                label = { Text("Solo com Bot") }
            )
            GameFilterChip(
                selected = selectedMode == GameMode.LOCAL_DUO,
                onClick = {
                    onPlaySoundCue(PlaybackSoundCue.SELECT)
                    selectedMode = GameMode.LOCAL_DUO
                },
                label = { Text("Dupla no aparelho") }
            )
            if (selectedMode == GameMode.SOLO_BOT) {
                GameFilterChip(
                    selected = selectedHero == HeroId.RHEN,
                    onClick = {
                        onPlaySoundCue(PlaybackSoundCue.SELECT)
                        selectedHero = if (selectedHero == HeroId.RHEN) HeroId.ILSA else HeroId.RHEN
                    },
                    label = { Text("Herói: ${selectedHero.displayName}") }
                )
            }
        }

        val scenarios = listOf(
            Triple("IMPACTO_BRONZE", "Impacto do Alvorecer · Bronze", "${RulesetCatalogue.cardDefinition(CardAbilityId.IMPACTO_ALVORECER, referenceScenarioRules).spec(CardRank.BRONZE).effectTextPt} Treino experimental, sem recompensas."),
            Triple("IMPACTO_SILVER", "Impacto do Alvorecer · Prata", "${RulesetCatalogue.cardDefinition(CardAbilityId.IMPACTO_ALVORECER, referenceScenarioRules).spec(CardRank.SILVER).effectTextPt} Treino experimental, sem recompensas."),
            Triple("IMPACTO_GOLD", "Impacto do Alvorecer · Ouro", "${RulesetCatalogue.cardDefinition(CardAbilityId.IMPACTO_ALVORECER, referenceScenarioRules).spec(CardRank.GOLD).effectTextPt} Treino experimental, sem recompensas."),
            Triple(
                "VISUAL_COMBAT",
                "Fusão e impacto · Comece aqui",
                "Mãos de seis cartas com pares separados. Aproxime dois Impactos com Mover grátis, escolha o golpe e confirme para ver a fusão e o impacto em Kael. Teste separado da aventura."
            ),
            Triple(
                "RESONANCE",
                "1. Supremos Prontos e Ressonância Dupla",
                "Rhen e Ilsa começam com Supremo pronto (${referenceScenarioRules.sparkMeterMax}/${referenceScenarioRules.sparkMeterMax} Centelhas) e Brasa em +${referenceScenarioRules.rhenBrasaMaxPct}% contra Kael com Carga 3 (Juízo anunciado). Ideal para testar Sol Absoluto, Reescrever Destino, mitigação de Carga e Ressonância Dupla (+${referenceScenarioRules.resonanceFixedDamage} fixos e Atordoar ignorando Resistência). Não concede recompensas."
            ),
            Triple(
                "BRIDGE_PROMOTION",
                "2. Ponte Flamejante e Elo de Inspiração",
                "Mãos preparadas com Ponte Flamejante na borda esquerda e Elo de Inspiração Prata/Bronze contra Sentinela de Lasca + Eco-Lobo. Ideal para testar transferência de Ponte, Em trânsito, promoção e Inspirada."
            ),
            Triple(
                "KAEL_PHASE2",
                "3. Kael — Transição para Fase 2 e Ponte Preparada",
                "Kael começa com ${referenceScenarioRules.kaelPhase2ThresholdHp + 5} de Vida (próximo ao limiar de ${referenceScenarioRules.kaelPhase2ThresholdHp} da Fase 2) e bônus de +4 em Ponte Flamejante ativo."
            )
        )

        for ((code, title, desc) in scenarios) {
            GamePanel(
                colors = CardDefaults.cardColors(containerColor = world.surfaceRaised),
                border = BorderStroke(1.dp, world.gold),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = title,
                        color = world.accent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        fontFamily = GameDisplayFont
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = desc,
                        color = world.text,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    GameButton(
                        onClick = { if (hasValidSave) pendingScenario = code else onLaunchScenario(code, selectedMode, selectedHero) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = world.accent,
                            contentColor = contentOn(world.accent)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("reference-scenario:$code")
                    ) {
                        Text("Experimentar este combo", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ReportAndSettingsScreen(
    uiState: RessonanciaUiState,
    storageDir: File,
    onToggleReducedMotion: (Boolean) -> Unit,
    onToggleAccessibleHandList: (Boolean) -> Unit,
    onToggleSoundEffects: (Boolean) -> Unit = {},
    onToggleMusicAmbience: (Boolean) -> Unit = {},
    onChangePlaybackSpeed: (Int) -> Unit = {},
    onToggleNarration: (Boolean) -> Unit = {},
    onRestartTips: () -> Unit = {},
    onToggleHaptics: (Boolean) -> Unit = {},
    onBack: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    val context = LocalContext.current
    val report = uiState.playtestReport
    // "economia" section of the exported report: Diamantes balance, totals by origin and the ledger (profile file).
    val economy = remember(uiState.collection, uiState.diamondLedger) {
        EconomyReport.from(CollectionProfile(collection = uiState.collection, ledger = uiState.diamondLedger))
    }
    var exportFeedback by remember { mutableStateOf<String?>(null) }
    var showSettingsDetails by remember { mutableStateOf(false) }
    var showReportDetails by remember { mutableStateOf(false) }
    var showJsonPreview by remember { mutableStateOf(false) }
    val jsonPreview = remember(report, economy) {
        report?.let { ReportExporter.reportJson(it, economy) } ?: "Nenhum relatório registrado nesta sessão ainda."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(world.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(18.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Opções e relatório",
                color = world.accent,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = GameDisplayFont
            )
            TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Voltar", color = world.text)
            }
        }

        // Audio, Playback Speed & Accessibility Settings (§5, §12)
        GamePanel(
            colors = CardDefaults.cardColors(containerColor = world.surfaceRaised),
            border = BorderStroke(1.dp, world.muted.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Do seu jeito",
                    color = world.accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    fontFamily = GameDisplayFont
                )
                TextButton(onClick = onRestartTips) { Text("Reiniciar dicas da primeira partida") }
                TextButton(onClick = { showSettingsDetails = !showSettingsDetails }) {
                    Text(if (showSettingsDetails) "Ocultar explicações" else "Como funcionam estas opções?", color = world.accent)
                }
                SettingToggleRow(
                    label = "Sons das cartas e golpes",
                    detail = "Sons locais para cartas, fusão, Ponte, golpes, defesa, controle e Supremos.".takeIf { showSettingsDetails },
                    checked = uiState.soundEffectsEnabled,
                    onCheckedChange = onToggleSoundEffects,
                    tag = "setting-toggle:sound-effects"
                )

                SettingToggleRow(
                    label = "Trilha sonora",
                    detail = "Temas de aventura e batalha offline; pausa ao sair do aplicativo.".takeIf { showSettingsDetails },
                    checked = uiState.musicAmbienceEnabled,
                    onCheckedChange = onToggleMusicAmbience,
                    tag = "setting-toggle:music"
                )

                SettingToggleRow(
                    label = "Voz do mestre",
                    detail = "Ouça as cenas da aventura em português, mesmo sem internet.".takeIf { showSettingsDetails },
                    checked = uiState.narrationEnabled,
                    onCheckedChange = onToggleNarration,
                    tag = "setting-toggle:narration"
                )

                SettingToggleRow(
                    label = "Vibração",
                    detail = "Um toque curto nos grandes momentos da luta. Desliga junto com o movimento reduzido.".takeIf { showSettingsDetails },
                    checked = uiState.hapticsEnabled,
                    onCheckedChange = onToggleHaptics,
                    tag = "setting-toggle:haptics"
                )
                if (showSettingsDetails) Text(
                    "Áudio: Battle Theme I — HydroGene (CC0); SNES RPG Overworld II — Emma_MA (CC0); Cursor/Confirm — KillaMaaki (CC BY 3.0). Ganhos e formatos adaptados.\n" +
                    "Fontes: opengameart.org/content/16-bit-battle-theme-i · opengameart.org/node/63525 · opengameart.org/content/jrpg-style-ui-sounds\n" +
                    "Licenças: creativecommons.org/publicdomain/zero/1.0/ · creativecommons.org/licenses/by/3.0/\n" +
                    "Voz local Kokoro-82M (Apache-2.0), pm_santa. Créditos completos também incluídos em AUDIO_CREDITS.txt no APK.\nÍcones: Lorc / Game-icons.net, CC BY 3.0; convertidos em vetores Android. Atribuição e links em ICON_CREDITS.txt no APK.",
                    color = world.muted, fontSize = 11.sp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Ritmo da batalha", color = world.text, fontWeight = FontWeight.SemiBold)
                        if (showSettingsDetails) Text("Veja cada jogada em ritmo normal ou acelere a sequência.", color = world.muted, fontSize = 12.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GameFilterChip(
                            selected = uiState.playbackSpeedMultiplier == 1,
                            onClick = { onChangePlaybackSpeed(1) },
                            label = { Text("1x") },
                            modifier = Modifier.widthIn(min = 56.dp)
                        )
                        GameFilterChip(
                            selected = uiState.playbackSpeedMultiplier == 2,
                            onClick = { onChangePlaybackSpeed(2) },
                            label = { Text("2x") },
                            modifier = Modifier.widthIn(min = 56.dp)
                        )
                    }
                }

                SettingToggleRow(
                    label = "Movimento reduzido",
                    detail = "Substitui animações intensas por transições calmas e diretas na mão e na resolução.".takeIf { showSettingsDetails },
                    checked = uiState.reducedMotionEnabled,
                    onCheckedChange = onToggleReducedMotion,
                    tag = "setting-toggle:reduced-motion"
                )

                SettingToggleRow(
                    label = "Cartas em lista",
                    detail = "Prefere ler uma carta por linha? Troque o leque por uma lista.".takeIf { showSettingsDetails },
                    checked = uiState.accessibleHandListMode,
                    onCheckedChange = onToggleAccessibleHandList,
                    tag = "setting-toggle:hand-list"
                )
            }
        }

        // Export Report Section (§14) — oculta em release (desprototipação Onda 1)
        if (uiState.debugToolsEnabled) GamePanel(
            colors = CardDefaults.cardColors(containerColor = world.surfaceRaised),
            border = BorderStroke(1.dp, world.gold),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Exportar relatório de feedback",
                    color = world.accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    fontFamily = GameDisplayFont
                )
                TextButton(onClick = { showReportDetails = !showReportDetails }) {
                    Text(if (showReportDetails) "Ocultar conteúdo do relatório" else "O que consta no relatório?", color = world.accent)
                }
                if (BuildConfig.DEBUG && report != null) PlaytestRulesBadge(report.rulesetVersion)
                if (showReportDetails) Text(
                    text = "Guarda o caminho da aventura, as tentativas e o que aconteceu nas jogadas: Centelhas, Supremos, combos e ações que falharam. Você escolhe quando compartilhar o relatório.",
                    color = world.text,
                    fontSize = 12.sp
                )

                if (report != null) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GameButton(
                            onClick = {
                                val files = ReportExporter.writeExportFiles(storageDir, report, economy)
                                ReportExporter.shareReportAsText(context, report, economy)
                                exportFeedback = "Salvo em ${files.jsonFile.name} e aberto para compartilhamento."
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = world.accent,
                                contentColor = contentOn(world.accent)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Exportar relatório de feedback", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        GameOutlinedButton(
                            onClick = {
                                val files = ReportExporter.writeExportFiles(storageDir, report, economy)
                                val copied = ReportExporter.copyReportToClipboard(context, report, economy)
                                exportFeedback = if (copied) {
                                    "JSON copiado para a área de transferência e salvo em ${files.jsonFile.absolutePath}"
                                } else {
                                    "Relatório salvo em ${files.jsonFile.absolutePath}"
                                }
                            },
                            border = BorderStroke(1.dp, world.text),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = world.text),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Copiar JSON / Salvar", fontSize = 13.sp)
                        }
                    }
                }

                if (exportFeedback != null) {
                    Text(
                        text = exportFeedback!!,
                        color = world.accent,
                        fontSize = 12.sp
                    )
                }

                TextButton(onClick = { showJsonPreview = !showJsonPreview }) {
                    Text(if (showJsonPreview) "Ocultar JSON" else "Ver JSON bruto", color = world.accent)
                }
                if (showJsonPreview) {
                    GameSurface(
                        color = world.background,
                        shape = GameShapes.Panel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                    ) {
                        Text(
                            text = jsonPreview,
                            color = world.text,
                            fontSize = 11.sp,
                            modifier = Modifier
                                .padding(10.dp)
                                .verticalScroll(rememberScrollState())
                        )
                    }
                }
            }
        }
    }
}

/**
 * A whole-row switch: the label and the Switch merge into one accessibility node ("Movimento reduzido, interruptor, ligado")
 * and the entire row is the touch target.
 */
@Composable
internal fun SettingToggleRow(
    label: String,
    detail: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
    minHeight: androidx.compose.ui.unit.Dp = 56.dp
) {
    val world = LocalWorldVisualTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .testTag(tag),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, color = world.text, fontWeight = FontWeight.SemiBold)
            if (detail != null) Text(detail, color = world.muted, fontSize = 12.sp)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}
