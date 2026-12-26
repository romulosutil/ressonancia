package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.ressonancia.core.collection.MetaProgressionState
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.CosmeticSlot
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.content.MetaEconomyCatalogue
import br.com.ressonancia.core.content.RiftEscalationCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.core.shop.ShopCatalogue
import br.com.ressonancia.prototype.R

/** As 5 abas persistentes do Hub "Taverna Viva" (Onda 1). */
enum class HubTab(val labelPt: String, val tag: String) {
    PLAY("Jogar", "hub-tab-play"),
    HEROES("Heróis", "hub-tab-heroes"),
    SHOP("Loja", "hub-tab-shop"),
    MISSIONS("Missões", "hub-tab-missions"),
    CHRONICLE("Crônica", "hub-tab-chronicle")
}

/**
 * Hub principal "Taverna Viva" — substitui a lista estática de launcher por uma experiência viva de RPG:
 * cabeçalho de Perfil/Nível/Diamantes/Cinzas/Streak + 5 abas persistentes.
 * Zero geometria vetorial chapada (`VfxStyleGuardrailTest` verde).
 */
@Composable
fun HomeHubScreen(
    uiState: RessonanciaUiState,
    playEntrance: Boolean,
    onContinueClick: () -> Unit,
    onStartJourneyClick: (eraId: String, riftLevel: Int) -> Unit,
    onOpenSettingsClick: () -> Unit,
    onOpenCollectionFull: () -> Unit,
    onOpenJournalClick: () -> Unit,
    onOpenCodexClick: () -> Unit,
    onBuyBundle: (packId: String) -> Unit,
    onBuyCosmetic: (cosmeticId: String) -> Unit,
    onEquipCosmetic: (CosmeticSlot, String?) -> Unit,
    onUnlockExtraDeckSlot: () -> Unit,
    onClaimDailyStreak: () -> Unit,
    onClaimDailyContract: (contractId: String) -> Unit,
    onClaimEloPassMilestone: (level: Int) -> Unit,
    onRewriteChronicle: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    var activeTab by rememberSaveable { mutableStateOf(HubTab.PLAY) }
    val meta = uiState.collection.meta
    val highestUnlockedRift = remember(meta.highestRiftClearedByEra) {
        (meta.highestRiftCleared(EraCatalogue.PRESENTE) + 1).coerceAtMost(RiftEscalationCatalogue.MAX_RIFT_LEVEL)
    }
    var selectedRift by rememberSaveable { mutableIntStateOf(0) }

    Box(Modifier.fillMaxSize().background(world.background).testTag("home-hub-screen")) {
        // Fundo vivo contínuo (Taverna em loop sutil, sem congelar após 2,8 s).
        Image(
            painter = painterResource(R.drawable.bg_tavern_heroes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to world.background.copy(alpha = 0.72f),
                    0.35f to world.background.copy(alpha = 0.56f),
                    1f to world.background.copy(alpha = 0.96f)
                )
            )
        )
        JourneyAtmosphere(Modifier.fillMaxSize(), uiState.reducedMotionEnabled)

        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            // Cabeçalho Persistente: Nível do Portador, Diamantes, Cinzas do Elo, Streak e Engrenagem.
            HubTopBar(
                meta = meta,
                diamonds = uiState.diamonds,
                onOpenSettingsClick = onOpenSettingsClick
            )

            // Conteúdo da aba ativa.
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (activeTab) {
                    HubTab.PLAY -> HubPlayTab(
                        uiState = uiState,
                        selectedRift = selectedRift.coerceAtMost(highestUnlockedRift),
                        highestUnlockedRift = highestUnlockedRift,
                        onSelectRift = { selectedRift = it },
                        onContinueClick = onContinueClick,
                        onStartSolvarra = { onStartJourneyClick(EraCatalogue.PRESENTE, selectedRift.coerceAtMost(highestUnlockedRift)) },
                        onStartVolteria = { onStartJourneyClick(EraCatalogue.FUTURO_VOLTERIA, selectedRift.coerceAtMost(highestUnlockedRift)) },
                        onOpenJournal = onOpenJournalClick,
                        onOpenFullCollection = onOpenCollectionFull
                    )
                    HubTab.HEROES -> HubHeroesTab(
                        uiState = uiState,
                        onEquipCosmetic = onEquipCosmetic,
                        onUnlockExtraDeckSlot = onUnlockExtraDeckSlot,
                        onOpenDeckAndCollection = onOpenCollectionFull
                    )
                    HubTab.SHOP -> HubShopTab(
                        uiState = uiState,
                        onBuyBundle = onBuyBundle,
                        onBuyCosmetic = onBuyCosmetic,
                        onEquipCosmetic = onEquipCosmetic,
                        onOpenFullShop = onOpenCollectionFull
                    )
                    HubTab.MISSIONS -> HubMissionsTab(
                        meta = meta,
                        onClaimStreak = onClaimDailyStreak,
                        onClaimContract = onClaimDailyContract,
                        onClaimPassMilestone = onClaimEloPassMilestone
                    )
                    HubTab.CHRONICLE -> HubChronicleTab(
                        uiState = uiState,
                        onOpenJournal = onOpenJournalClick,
                        onOpenCodex = onOpenCodexClick,
                        onRewriteChronicle = onRewriteChronicle
                    )
                }
            }

            // Barra inferior persistente com 5 abas.
            HubBottomBar(
                activeTab = activeTab,
                hasClaimableMission = meta.dailyContracts.any { it.isComplete && !it.claimed } ||
                    MetaEconomyCatalogue.eloPassMilestones.any {
                        meta.eloPassXp >= it.xpRequired && it.level !in meta.eloPassClaimedFreeMilestones
                    },
                onSelect = { activeTab = it }
            )
        }
    }
}

@Composable
private fun HubTopBar(
    meta: MetaProgressionState,
    diamonds: Int,
    onOpenSettingsClick: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    val levelPct = (meta.bearerXpIntoLevel.toFloat() / MetaProgressionState.XP_PER_BEARER_LEVEL.toFloat()).coerceIn(0f, 1f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Nível do Portador
        GameSurface(
            color = world.surfaceRaised.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, world.gold.copy(alpha = 0.65f)),
            contentPadding = 6.dp,
            modifier = Modifier.weight(1f)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Image(
                    painter = painterResource(R.drawable.vfx_blessing_seal),
                    contentDescription = null,
                    modifier = Modifier.size(28.dp)
                )
                Column(Modifier.weight(1f)) {
                    WordSafeText(
                        "Portador Nv.${meta.bearerLevel}",
                        color = world.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    LinearProgressIndicator(
                        progress = { levelPct },
                        color = world.gold,
                        trackColor = world.background.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp))
                    )
                }
            }
        }
        // Diamantes
        CurrencyPill(iconRes = R.drawable.ic_currency_diamond, value = diamonds.toString(), tag = "hub-diamonds", accent = Color(0xFF7DD3FCL))
        // Cinzas do Elo
        CurrencyPill(iconRes = R.drawable.vfx_ember_burst, value = meta.masteryEmbers.toString(), tag = "hub-embers", accent = Color(0xFFF59E0BL))
        // Configurações / Mais
        GameSurface(
            color = world.surfaceRaised.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, world.muted.copy(alpha = 0.5f)),
            contentPadding = 8.dp,
            modifier = Modifier
                .size(44.dp)
                .clickable(onClick = onOpenSettingsClick)
                .testTag("home-more")
        ) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("•••", color = world.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CurrencyPill(iconRes: Int, value: String, tag: String, accent: Color) {
    val world = LocalWorldVisualTheme.current
    GameSurface(
        color = world.surfaceRaised.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
        contentPadding = 6.dp,
        modifier = Modifier.heightIn(min = 38.dp).testTag(tag)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Image(painterResource(iconRes), null, modifier = Modifier.size(18.dp), contentScale = ContentScale.Fit)
            Text(value, color = world.text, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun HubPlayTab(
    uiState: RessonanciaUiState,
    selectedRift: Int,
    highestUnlockedRift: Int,
    onSelectRift: (Int) -> Unit,
    onContinueClick: () -> Unit,
    onStartSolvarra: () -> Unit,
    onStartVolteria: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenFullCollection: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    val adv = uiState.adventure?.takeIf { uiState.hasValidSave }
    val finished = adv != null && (adv.journey?.phase == br.com.ressonancia.core.model.JourneyPhase.FINISHED ||
        adv.currentNode == br.com.ressonancia.core.model.AdventureNodeId.ENCERRAMENTO ||
        adv.currentNode == br.com.ressonancia.core.model.AdventureNodeId.JOURNEY_END)
    val meta = uiState.collection.meta
    val riftSpec = RiftEscalationCatalogue.specOf(selectedRift)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "RESSONÂNCIA",
                color = world.gold,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = GameDisplayFont,
                letterSpacing = 2.sp
            )
            Text(
                "Sequência: ${meta.dailyStreakDays} dia(s) · Chama recorde: Fenda ${meta.highestRiftCleared(EraCatalogue.PRESENTE)}",
                color = world.muted,
                fontSize = 11.sp
            )
        }

        if (adv != null && !finished) {
            GamePanel(
                colors = CardDefaults.cardColors(containerColor = world.surfaceRaised.copy(alpha = 0.94f)),
                border = BorderStroke(1.5.dp, world.gold),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Jornada em andamento", color = world.gold, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    WordSafeText(
                        "${adv.mode.displayName} · ${homeResumeSummaryPt(adv.resumeSummaryTextPt)}",
                        color = world.text,
                        fontSize = 13.sp,
                        maxLines = 2
                    )
                    Text(
                        "Rhen ${adv.rhenHp}/${adv.rhenMaxHp} · Ilsa ${adv.ilsaHp}/${adv.ilsaMaxHp}",
                        color = world.muted,
                        fontSize = 12.sp
                    )
                    GameButton(onClick = onContinueClick, modifier = Modifier.fillMaxWidth().testTag("home-continue")) {
                        Text("Continuar aventura", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }

        // Cartão de Escada da Fenda (Ascensão 0..10)
        GamePanel(
            colors = CardDefaults.cardColors(containerColor = world.surfaceRaised.copy(alpha = 0.88f)),
            border = BorderStroke(1.dp, if (selectedRift > 0) Color(0xFFF59E0BL) else world.muted.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    WordSafeText("Escada da Fenda", color = world.accent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(riftSpec.namePt, color = world.gold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (lvl in 0..RiftEscalationCatalogue.MAX_RIFT_LEVEL) {
                        val unlocked = lvl <= highestUnlockedRift
                        val selected = lvl == selectedRift
                        GameSurface(
                            color = when {
                                selected -> world.gold.copy(alpha = 0.25f)
                                unlocked -> world.background.copy(alpha = 0.72f)
                                else -> world.background.copy(alpha = 0.35f)
                            },
                            border = BorderStroke(1.dp, if (selected) world.gold else world.muted.copy(alpha = if (unlocked) 0.55f else 0.22f)),
                            contentPadding = 8.dp,
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clickable(enabled = unlocked) { onSelectRift(lvl) }
                                .testTag("hub-rift-$lvl")
                        ) {
                            Text(
                                if (lvl == 0) "Padrão" else "F$lvl",
                                color = if (unlocked) world.text else world.muted.copy(alpha = 0.45f),
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
                WordSafeText(riftSpec.summaryPt, color = world.muted, fontSize = 11.sp, lineHeight = 15.sp)
            }
        }

        // Era Presente — Solvarra
        GameButton(
            onClick = onStartSolvarra,
            emphasis = if (adv != null && !finished) GameActionEmphasis.SECONDARY else GameActionEmphasis.PRIMARY,
            modifier = Modifier.fillMaxWidth().testTag("home-new-journey")
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Nova jornada · Solvarra", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text("5 atos · Notas S/A/B/C · Chama do Elo", fontSize = 11.sp)
            }
        }

        // Era Futuro — Voltéria (testTag "home-volteria" existe apenas quando desbloqueada, preservando VolteriaArenaAndCodexTest)
        if (uiState.volteriaUnlocked) {
            GameOutlinedButton(
                onClick = onStartVolteria,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("home-volteria")
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Voltéria · Era Futura", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("5 atos · Sobrecarga · 13 técnicas em empréstimo", color = world.muted, fontSize = 11.sp, textAlign = TextAlign.Center)
                }
            }
        } else {
            GameSurface(
                color = world.surfaceRaised.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, world.muted.copy(alpha = 0.3f)),
                contentPadding = 10.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Voltéria · Era Futura", color = world.muted, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Vença Kael em Solvarra para abrir o futuro de Ecos.", color = world.muted, fontSize = 11.sp, textAlign = TextAlign.Center)
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GameOutlinedButton(onClick = onOpenJournal, modifier = Modifier.weight(1f).testTag("home-journal")) {
                val count = uiState.victoryProgress.achievements.size
                Text("Diário ($count)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
            GameOutlinedButton(onClick = onOpenFullCollection, modifier = Modifier.weight(1f).testTag("home-collection")) {
                Text("Coleção e loja", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        if (meta.lastCombatGrade != null) {
            GameSurface(
                color = world.surfaceRaised.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, combatGradeAccent(meta.lastCombatGrade!!)),
                contentPadding = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Última nota: ${meta.lastCombatGrade!!.labelPt} · ${meta.totalSGrades} nota(s) S",
                    color = combatGradeAccent(meta.lastCombatGrade!!),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun HubHeroesTab(
    uiState: RessonanciaUiState,
    onEquipCosmetic: (CosmeticSlot, String?) -> Unit,
    onUnlockExtraDeckSlot: () -> Unit,
    onOpenDeckAndCollection: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    val meta = uiState.collection.meta
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Heróis & Maestria", color = world.accent, fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = GameDisplayFont)
        for (hero in HeroId.entries) {
            val lvl = meta.heroLevel(hero)
            val xp = meta.heroXpIntoLevel(hero)
            val ownedCount = CollectionCatalogue.forSale().count { CollectionCatalogue.ownerOf(it) == hero && uiState.collection.isUnlocked(it) }
            val totalCount = CollectionCatalogue.forSale().count { CollectionCatalogue.ownerOf(it) == hero }
            GamePanel(
                colors = CardDefaults.cardColors(containerColor = world.surfaceRaised.copy(alpha = 0.92f)),
                border = BorderStroke(1.dp, heroSignature(hero).tint.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Image(
                        painter = painterResource(world.assets.heroPortraitRes(hero)),
                        contentDescription = hero.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp))
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(hero.displayName, color = world.text, fontWeight = FontWeight.Bold, fontSize = 16.sp, fontFamily = GameDisplayFont)
                            Text("Maestria Nv.$lvl", color = world.gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        LinearProgressIndicator(
                            progress = { (xp.toFloat() / MetaProgressionState.XP_PER_HERO_LEVEL.toFloat()).coerceIn(0f, 1f) },
                            color = heroSignature(hero).tint,
                            trackColor = world.background,
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp))
                        )
                        Text("Técnicas: $ownedCount/$totalCount · ${meta.maxDeckPresetsPerHero()} slots de baralho", color = world.muted, fontSize = 11.sp)
                    }
                }
            }
        }

        val nextSlotPrice = MetaEconomyCatalogue.nextDeckSlotPrice(meta.extraDeckSlotsUnlocked)
        if (nextSlotPrice != null) {
            GameOutlinedButton(onClick = onUnlockExtraDeckSlot, modifier = Modifier.fillMaxWidth()) {
                Text("Desbloquear slot de baralho extra · $nextSlotPrice Cinzas", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        Text("Cosméticos Equipados", color = world.accent, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        for (slot in CosmeticSlot.entries) {
            val equippedId = when (slot) {
                CosmeticSlot.CARD_BACK -> meta.equippedCardBackId
                CosmeticSlot.HERO_FRAME -> meta.equippedFrameId
                CosmeticSlot.BRIDGE_TRAIL -> meta.equippedBridgeTrailId
            }
            val ownedInSlot = MetaEconomyCatalogue.cosmeticsBySlot(slot).filter { it.id in meta.unlockedCosmetics }
            GameSurface(
                color = world.surfaceRaised.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, world.muted.copy(alpha = 0.35f)),
                contentPadding = 10.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("${slot.labelPt}: ${MetaEconomyCatalogue.cosmeticOf(equippedId)?.namePt ?: "Padrão"}",
                        color = world.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    if (ownedInSlot.isNotEmpty()) {
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (item in ownedInSlot) {
                                val sel = item.id == equippedId
                                GameOutlinedButton(onClick = { onEquipCosmetic(slot, if (sel) null else item.id) }) {
                                    Text(if (sel) "✓ ${item.namePt}" else item.namePt, fontSize = 11.sp)
                                }
                            }
                        }
                    } else {
                        Text("Adquira na aba Loja usando Cinzas do Elo.", color = world.muted, fontSize = 11.sp)
                    }
                }
            }
        }

        GameButton(onClick = onOpenDeckAndCollection, modifier = Modifier.fillMaxWidth()) {
            Text("Abrir Coleção e Montar Deck", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun HubShopTab(
    uiState: RessonanciaUiState,
    onBuyBundle: (packId: String) -> Unit,
    onBuyCosmetic: (cosmeticId: String) -> Unit,
    onEquipCosmetic: (CosmeticSlot, String?) -> Unit,
    onOpenFullShop: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    val meta = uiState.collection.meta
    var filter by rememberSaveable { mutableIntStateOf(0) } // 0 = Pacotes, 1 = Cosméticos
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Loja da Ordem", color = world.accent, fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = GameDisplayFont)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GameButton(
                onClick = { filter = 0 },
                emphasis = if (filter == 0) GameActionEmphasis.PRIMARY else GameActionEmphasis.SECONDARY,
                modifier = Modifier.weight(1f)
            ) { Text("Pacotes (◆)", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            GameButton(
                onClick = { filter = 1 },
                emphasis = if (filter == 1) GameActionEmphasis.PRIMARY else GameActionEmphasis.SECONDARY,
                modifier = Modifier.weight(1f)
            ) { Text("Cosméticos (Cinzas)", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        }

        if (filter == 0) {
            WordSafeText(
                "Pacotes com desconto proporcional: você paga 20 ◆ apenas por cada técnica que ainda não possui.",
                color = world.muted,
                fontSize = 12.sp
            )
            for (pack in CollectionCatalogue.j4TechniquePacks) {
                val missing = pack.abilities.count { !uiState.collection.isUnlocked(it) }
                val price = ShopCatalogue.diamondBundlePrice(pack.packId, uiState.collection) ?: 0
                GamePanel(
                    colors = CardDefaults.cardColors(containerColor = world.surfaceRaised.copy(alpha = 0.92f)),
                    border = BorderStroke(1.dp, if (missing == 0) world.muted.copy(alpha = 0.35f) else world.gold.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${pack.namePt} (${pack.heroId.displayName})", color = world.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                pack.abilities.joinToString(" · ") { RulesetCatalogue.cardDefinitionOrNull(it)?.namePt ?: it.code },
                                color = world.muted,
                                fontSize = 11.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                if (missing == 0) "Pacote completo" else "Faltam $missing/3 técnicas",
                                color = if (missing == 0) world.muted else world.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (missing > 0) {
                            GameButton(onClick = { onBuyBundle(pack.packId) }, enabled = uiState.diamonds >= price) {
                                Text("$price ◆", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
            GameOutlinedButton(onClick = onOpenFullShop, modifier = Modifier.fillMaxWidth()) {
                Text("Ver cartas avulsas na Coleção", fontSize = 12.sp)
            }
        } else {
            WordSafeText(
                "Zero vantagem em combate: itens visuais de prestígio comprados exclusivamente com Cinzas do Elo.",
                color = world.muted,
                fontSize = 12.sp
            )
            for (item in MetaEconomyCatalogue.cosmetics) {
                val owned = item.id in meta.unlockedCosmetics
                val equipped = item.id == meta.equippedCardBackId || item.id == meta.equippedFrameId || item.id == meta.equippedBridgeTrailId
                val lockedByLevel = !owned && meta.bearerLevel < item.requiredBearerLevel
                GamePanel(
                    colors = CardDefaults.cardColors(containerColor = world.surfaceRaised.copy(alpha = 0.92f)),
                    border = BorderStroke(1.dp, Color(item.accentHex).copy(alpha = if (owned) 0.9f else 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${item.namePt} · ${item.slot.labelPt}", color = world.text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(item.descriptionPt, color = world.muted, fontSize = 11.sp)
                            if (lockedByLevel) {
                                Text("Exige Portador Nv.${item.requiredBearerLevel}", color = Color(0xFFF59E0BL), fontSize = 11.sp)
                            }
                        }
                        when {
                            equipped -> GameOutlinedButton(onClick = { onEquipCosmetic(item.slot, null) }) { Text("Equipado", fontSize = 11.sp) }
                            owned -> GameOutlinedButton(onClick = { onEquipCosmetic(item.slot, item.id) }) { Text("Equipar", fontSize = 11.sp) }
                            else -> GameButton(
                                onClick = { onBuyCosmetic(item.id) },
                                enabled = !lockedByLevel && meta.masteryEmbers >= item.emberPrice
                            ) { Text("${item.emberPrice}", fontWeight = FontWeight.Bold, fontSize = 12.sp) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HubMissionsTab(
    meta: MetaProgressionState,
    onClaimStreak: () -> Unit,
    onClaimContract: (String) -> Unit,
    onClaimPassMilestone: (Int) -> Unit
) {
    val world = LocalWorldVisualTheme.current
    val passLevel = MetaEconomyCatalogue.passLevelForXp(meta.eloPassXp)
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Streak Diário (7 dias)
        GamePanel(
            colors = CardDefaults.cardColors(containerColor = world.surfaceRaised.copy(alpha = 0.92f)),
            border = BorderStroke(1.dp, world.gold.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Vigília do Elo · ${meta.dailyStreakDays} dia(s)", color = world.gold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Brasas de Proteção: ${meta.streakShields}", color = world.muted, fontSize = 11.sp)
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (day in MetaEconomyCatalogue.dailyStreakRewards) {
                        val reached = meta.dailyStreakDays >= day.day
                        GameSurface(
                            color = if (reached) world.gold.copy(alpha = 0.22f) else world.background.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, if (reached) world.gold else world.muted.copy(alpha = 0.3f)),
                            contentPadding = 6.dp
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("D${day.day}", color = world.text, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("+${day.rewardEmbers}", color = world.accent, fontSize = 10.sp)
                            }
                        }
                    }
                }
                GameButton(onClick = onClaimStreak, modifier = Modifier.fillMaxWidth().testTag("hub-claim-streak")) {
                    Text("Resgatar presença diária", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        // Contratos Diários (prévia local somente leitura antes da primeira gravação de progresso no perfil)
        Text("Contratos Diários", color = world.accent, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = GameDisplayFont)
        val contractsToShow = if (meta.dailyContracts.isNotEmpty()) meta.dailyContracts
        else remember {
            MetaEconomyCatalogue.generateDailyContracts(
                java.time.LocalDate.now(java.time.ZoneId.systemDefault()).toEpochDay()
            )
        }
        for (c in contractsToShow) {
            GamePanel(
                colors = CardDefaults.cardColors(containerColor = world.surfaceRaised.copy(alpha = 0.90f)),
                border = BorderStroke(1.dp, if (c.isComplete && !c.claimed) world.gold else world.muted.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        WordSafeText(c.titlePt, color = world.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        LinearProgressIndicator(
                            progress = { (c.current.toFloat() / c.target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) },
                            color = if (c.isComplete) world.gold else world.accent,
                            trackColor = world.background,
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp))
                        )
                        Text("${c.current}/${c.target} · +${c.rewardEmbers} Cinzas · +${c.rewardPassXp} XP Passe", color = world.muted, fontSize = 11.sp)
                    }
                    when {
                        c.claimed -> Text("Feito", color = world.muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        c.isComplete -> GameButton(onClick = { onClaimContract(c.id) }) { Text("Resgatar", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        else -> Text("Em curso", color = world.muted, fontSize = 11.sp)
                    }
                }
            }
        }

        // Passe do Elo Permanente (sem expiração/FOMO)
        Text("Passe do Elo Permanente · Nv.$passLevel/25", color = world.accent, fontSize = 16.sp, fontWeight = FontWeight.Bold, fontFamily = GameDisplayFont)
        WordSafeText("Sem prazo nem FOMO: seu progresso nunca expira. Trilha Dourada chega com cobrança oficial na próxima fase.",
            color = world.muted, fontSize = 11.sp)
        for (m in MetaEconomyCatalogue.eloPassMilestones.take(10)) {
            val unlocked = meta.eloPassXp >= m.xpRequired
            val claimed = m.level in meta.eloPassClaimedFreeMilestones
            GameSurface(
                color = world.surfaceRaised.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, if (unlocked && !claimed) world.gold else world.muted.copy(alpha = 0.3f)),
                contentPadding = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Nv.${m.level}", color = world.gold, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.width(38.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Grátis: ${m.freeTitlePt}", color = world.text, fontSize = 12.sp)
                        Text("Dourada (prévia): ${m.premiumTitlePt}", color = world.muted, fontSize = 10.sp)
                    }
                    when {
                        claimed -> Text("✓", color = world.gold, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        unlocked -> GameButton(onClick = { onClaimPassMilestone(m.level) }) { Text("Coletar", fontSize = 11.sp) }
                        else -> Text("${m.xpRequired} XP", color = world.muted, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun HubChronicleTab(
    uiState: RessonanciaUiState,
    onOpenJournal: () -> Unit,
    onOpenCodex: () -> Unit,
    onRewriteChronicle: () -> Unit
) {
    val world = LocalWorldVisualTheme.current
    val meta = uiState.collection.meta
    val entries = remember(uiState.chronicle) { chronicleEntriesPt(uiState.chronicle) }
    val allDecided = entries.all { it.decided }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Crônica & Diário", color = world.accent, fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = GameDisplayFont)
        GamePanel(
            colors = CardDefaults.cardColors(containerColor = world.surfaceRaised.copy(alpha = 0.92f)),
            border = BorderStroke(1.dp, world.gold.copy(alpha = 0.6f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Ciclos concluídos: ${meta.completedChronicleCycles}", color = world.gold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                for (e in entries) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        WordSafeText(e.label, color = world.text, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Text(e.outcome, color = if (e.decided) world.accent else world.muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (allDecided) {
                    GameButton(onClick = onRewriteChronicle, modifier = Modifier.fillMaxWidth()) {
                        Text("Fechar ciclo (+200 Cinzas) e reescrever", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GameButton(onClick = onOpenCodex, modifier = Modifier.weight(1f).testTag("home-codex")) {
                Text("Abrir Códex", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            GameOutlinedButton(onClick = onOpenJournal, modifier = Modifier.weight(1f).testTag("home-journal")) {
                val count = uiState.victoryProgress.achievements.size
                Text("Diário ($count)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun HubBottomBar(
    activeTab: HubTab,
    hasClaimableMission: Boolean,
    onSelect: (HubTab) -> Unit
) {
    val world = LocalWorldVisualTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(world.background.copy(alpha = 0.96f))
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (tab in HubTab.entries) {
            val selected = tab == activeTab
            val showBadge = tab == HubTab.MISSIONS && hasClaimableMission
            GameSurface(
                color = if (selected) world.gold.copy(alpha = 0.22f) else world.surfaceRaised.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, if (selected) world.gold else world.muted.copy(alpha = 0.28f)),
                contentPadding = 6.dp,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clickable { onSelect(tab) }
                    .testTag(tab.tag)
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    WordSafeText(
                        text = if (showBadge) "${tab.labelPt} •" else tab.labelPt,
                        color = if (selected) world.gold else world.text,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
