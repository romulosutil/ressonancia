package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import br.com.ressonancia.core.chronicle.Chronicle
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.CollectionCatalogue
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.CardAbilityId
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.prototype.economy.ProfileEconomy
import br.com.ressonancia.prototype.persistence.CollectionProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * D4-FIX (0.7.0-beta.2), defeito 2 da verificação D4: a 360 dp com a fonte do sistema em 1,3 e 1,5 o Android partia "Montar deck"
 * ("Mont/ar"), "Desbloquear" ("Desbloquea/r"), os nomes das cartas no deck ("Investid/a Rubra"), "Bronze" ("Bronz/e") e cortava o selo
 * "Alternativa" ("Alternativ"). Este teste renderiza a coleção/loja, o detalhe da carta e o "Montar deck" a 360 dp e trava, para cada
 * um desses rótulos: nenhum transbordo, nenhuma linha elidida e nenhuma palavra com pedaços em linhas diferentes. A 100 % trava que nada
 * mudou (escala 1 em todos). A verificação de palavra aqui é independente da do [WordSafeText] (por posição de cada palavra).
 */
class LargeFontWordSafeLabelsTest {
    @get:Rule val compose = createComposeRule()

    private val reports = mutableListOf<WordSafeTextReport>()

    /** Tamanho útil do emulador da D4 com `wm density 480` (1080 x 2400 px): 360 dp de largura, ~752 dp entre as barras. */
    @Composable private fun Phone(fontScale: Float, heightDp: Int = 752, content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale),
            LocalWordSafeTextAudit provides { reports += it }) {
            RessonanciaTheme { Box(Modifier.size(360.dp, heightDp.dp)) { content() } }
        }
    }

    @Composable private fun CollectionHost(fontScale: Float) {
        val economy = remember { ProfileEconomy(null, CollectionProfile(collection = PlayerCollection(diamonds = 50))) }
        var collection by remember { mutableStateOf(economy.collection) }
        Phone(fontScale) {
            // Como no app: com a Crônica e o Códex, "Montar deck" divide a linha com mais dois botões.
            CollectionScreen(
                collection = collection,
                onPurchase = { id, purchaseId -> economy.purchase(id, purchaseId).also { collection = economy.collection } },
                onSaveDeck = { _, _ -> },
                onBack = {},
                chronicle = Chronicle(),
                codexSeen = emptyList()
            )
        }
    }

    @Composable private fun DeckHost(fontScale: Float) {
        val ilsaLoaned = CollectionCatalogue.collectibleAbilities(HeroId.ILSA)[2]
        Phone(fontScale) {
            DeckSelectionScreen(
                heroes = HeroId.entries,
                unlocked = HeroId.entries.associateWith { CollectionCatalogue.initialUnlocked.getValue(it) + CollectionCatalogue.collectibleAbilities(it).take(2) },
                loaned = mapOf(HeroId.ILSA to setOf(ilsaLoaned)),
                initial = HeroId.entries.associateWith { CollectionCatalogue.baseAbilities(it) },
                onConfirm = { _, _ -> }
            )
        }
    }

    /** Como o deck do app na D4 (kit 5.0-J.4 do Teste Fechado): base J.4 + o kit antigo como alternativas + técnicas = 3 linhas. */
    private fun j4Pool(hero: HeroId) =
        (CollectionCatalogue.j4BaseAbilities(hero) + CollectionCatalogue.baseAbilities(hero) + CollectionCatalogue.j4TechniqueAbilities(hero)).distinct()

    @Composable private fun J4DeckHost(fontScale: Float) {
        Phone(fontScale) {
            DeckSelectionScreen(
                heroes = HeroId.entries,
                unlocked = HeroId.entries.associateWith { j4Pool(it).toSet() },
                initial = HeroId.entries.associateWith { CollectionCatalogue.j4BaseAbilities(it) },
                onConfirm = { _, _ -> },
                config = RulesetCatalogue.closedTestJourneyRuleset
            )
        }
    }

    // ------------------------------------------------------------------------------------------------------------ checks

    /** Palavras (sequências sem espaço) cujo primeiro e último caractere caem em linhas diferentes. */
    private fun brokenWords(layout: TextLayoutResult): List<String> {
        val text = layout.layoutInput.text.text
        return Regex("\\S+").findAll(text).filter { m ->
            layout.getLineForOffset(m.range.first) != layout.getLineForOffset(m.range.last)
        }.map { it.value }.toList()
    }

    private fun assertWhole(where: String, layout: TextLayoutResult) {
        val text = layout.layoutInput.text.text
        assertFalse("$where: \"$text\" transborda", layout.hasVisualOverflow)
        assertTrue("$where: \"$text\" tem linha elidida", (0 until layout.lineCount).none { layout.isLineEllipsized(it) })
        assertEquals("$where: \"$text\" parte palavra no meio", emptyList<String>(), brokenWords(layout))
    }

    /**
     * [strictAt100]: a 100 % todo rótulo sai na escala 1 (igual ao visual de hoje). O cenário J.4 com todas as técnicas desliga isso:
     * lá, com 4-5 linhas de cartas, alguns nomes já não cabiam a 100 % (o Text recebe as mesmas restrições de antes, então escala < 1
     * só acontece onde o rótulo antigo saía partido ou elidido); continua valendo que nada transborda nem parte.
     */
    private fun assertAudited(where: String, fontScale: Float, mustInclude: List<String>, strictAt100: Boolean = true) {
        compose.waitForIdle()
        val latest = reports.toList()
        val texts = latest.map { it.text }.toSet()
        for (label in mustInclude) assertTrue("$where: rótulo \"$label\" não passou pelo WordSafeText (vistos: $texts)",
            texts.any { it.startsWith(label) })
        for (r in latest) {
            assertWhole("$where x$fontScale", r.layout)
            if (fontScale == 1f && strictAt100) assertEquals("$where: a 100 % \"${r.text}\" deve sair no tamanho de hoje", 1f, r.scale, 0f)
        }
    }

    /** Verificação pela semântica (independente do gancho): o layout que o Text expõe ao teste. */
    private fun assertWholeBySemantics(where: String, node: SemanticsNodeInteraction) {
        node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { action ->
            val layouts = mutableListOf<TextLayoutResult>()
            assertTrue(action(layouts))
            layouts.forEach { assertWhole(where, it) }
        }
    }

    private fun closeOpeningDialogs() {
        if (compose.onAllNodesWithTag("insufficient-close").fetchSemanticsNodes().isNotEmpty())
            compose.onNodeWithTag("insufficient-close").performClick()
    }

    // ------------------------------------------------------------------------------------------------------------ scenarios

    private fun collectionAndShop(fontScale: Float) {
        reports.clear()
        compose.setContent { CollectionHost(fontScale) }
        closeOpeningDialogs()
        assertWholeBySemantics("Montar deck", compose.onNodeWithText("Montar deck", useUnmergedTree = true))
        // A loja: o primeiro botão de compra (preço reduzido da primeira compra, a linha mais longa) e o seguinte.
        for (id in listOf(CardAbilityId.CORTE_SOLAR, CardAbilityId.LAMINA_ASCENDENTE)) {
            compose.onNodeWithTag("collection-grid").performScrollToNode(hasTestTag("collection-buy:${id.name}"))
            compose.waitForIdle()
        }
        compose.onAllNodesWithText("Desbloquear", substring = true, useUnmergedTree = true).fetchSemanticsNodes().indices.forEach { i ->
            assertWholeBySemantics("Desbloquear #$i", compose.onAllNodesWithText("Desbloquear", substring = true, useUnmergedTree = true)[i])
        }
        assertAudited("Coleção e loja", fontScale, listOf("Montar deck", "Desbloquear"))
    }

    private fun cardDetail(fontScale: Float) {
        reports.clear()
        compose.setContent { CollectionHost(fontScale) }
        closeOpeningDialogs()
        compose.onNodeWithTag("collection-card:CORTE_SOLAR").performClick()
        compose.onNodeWithTag("card-detail:CORTE_SOLAR").assertExists()
        for (rank in listOf("Bronze", "Prata", "Ouro")) {
            val nodes = compose.onAllNodesWithText(rank, useUnmergedTree = true)
            assertTrue("Efeito por rank: \"$rank\" não aparece", nodes.fetchSemanticsNodes().isNotEmpty())
            nodes.fetchSemanticsNodes().indices.forEach { assertWholeBySemantics("Efeito por rank: $rank", nodes[it]) }
        }
        assertAudited("Detalhe da carta", fontScale, listOf("Bronze", "Prata", "Ouro"))
    }

    @androidx.compose.runtime.Composable
    private fun Phone360(fontScale: Float, content: @androidx.compose.runtime.Composable () -> Unit) {
        val baseDensity = androidx.compose.ui.platform.LocalDensity.current
        RessonanciaTheme {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides Density(baseDensity.density, fontScale)
            ) {
                androidx.compose.ui.layout.Layout(content = content) { measurables, _ ->
                    val w = 360.dp.roundToPx()
                    val h = 640.dp.roundToPx()
                    val c = androidx.compose.ui.unit.Constraints(minWidth = w, maxWidth = w, minHeight = h, maxHeight = h)
                    val placeables = measurables.map { it.measure(c) }
                    layout(w, h) { placeables.forEach { it.placeRelative(0, 0) } }
                }
            }
        }
    }

    private fun assertNoVisualOverflowAndFits(
        label: String,
        node: androidx.compose.ui.semantics.SemanticsNode,
        containerBounds: androidx.compose.ui.geometry.Rect? = null,
        maxLinesExpected: Int? = null
    ) {
        val action = if (androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult in node.config) {
            node.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult].action
        } else null
        val results = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        if (action != null && action(results) && results.isNotEmpty()) {
            val layout = results.first()
            org.junit.Assert.assertFalse("$label não deve cortar na largura", layout.didOverflowWidth)
            org.junit.Assert.assertFalse("$label não deve cortar na altura", layout.didOverflowHeight)
            org.junit.Assert.assertFalse("$label não deve ter overflow visual", layout.hasVisualOverflow)
            if (maxLinesExpected != null) {
                org.junit.Assert.assertTrue("$label esperava <= $maxLinesExpected linha(s), teve ${layout.lineCount}", layout.lineCount <= maxLinesExpected)
            }
        }
        if (containerBounds != null) {
            val b = node.boundsInRoot
            org.junit.Assert.assertTrue(
                "$label fora dos limites ($b vs $containerBounds)",
                b.left >= containerBounds.left - 1f && b.right <= containerBounds.right + 1f &&
                    b.top >= containerBounds.top - 1f && b.bottom <= containerBounds.bottom + 1f
            )
        }
    }

    private fun j4CollectionAlternativeLabel(fontScale: Float) {
        compose.setContent {
            Phone360(fontScale) {
                CollectionScreen(
                    collection = PlayerCollection(),
                    onPurchase = { _, _ -> br.com.ressonancia.prototype.economy.PurchaseResult(br.com.ressonancia.prototype.economy.ShopStatus.READ_ONLY, 0, 0) },
                    onSaveDeck = { _, _ -> },
                    onBack = {},
                    chronicle = Chronicle(),
                    codexSeen = emptyList(),
                    rules = RulesetCatalogue.closedTestJourneyRuleset
                )
            }
        }
        compose.onNodeWithTag("collection-tab:ILSA").performClick()
        val expected = "Alternativa a Agulha de Cristal"
        val nodes = compose.onAllNodesWithText(expected, useUnmergedTree = true)
        val semantics = nodes.fetchSemanticsNodes()
        assertTrue("\"$expected\" deve aparecer na aba da Ilsa em 5.0-J.4", semantics.isNotEmpty())
        semantics.indices.forEach { idx ->
            assertWholeBySemantics("Alternativa da coleção ($fontScale)", nodes[idx])
            assertNoVisualOverflowAndFits("Alternativa da coleção ($fontScale)", semantics[idx])
        }
    }

    private fun compactPlanFreeMoveLabel(fontScale: Float) {
        val combat = br.com.ressonancia.core.rules.GameEngine.setupCombat(
            combatId = "free-move-label",
            attemptId = "attempt_1",
            seed = 20261019L,
            enemiesToSpawn = listOf(br.com.ressonancia.core.model.EnemyKind.KAEL)
        )
        val freeMovePlan = br.com.ressonancia.core.model.HeroTurnPlan(
            heroId = HeroId.RHEN,
            freeMove = br.com.ressonancia.core.model.PlannedAction(
                verb = br.com.ressonancia.core.model.ActionVerb.FREE_MOVE,
                originPhysicalCardId = combat.rhen.hand.first().primaryPhysicalId,
                target = br.com.ressonancia.core.model.ActionTarget.MoveDestination(br.com.ressonancia.core.model.MoveTarget.ToStart)
            )
        )
        compose.setContent {
            Phone360(fontScale) {
                CompactPlanQueue(
                    combat = combat,
                    hero = combat.rhen,
                    plan = freeMovePlan,
                    onMove = {},
                    onClearMove = {},
                    onClearSlot = {},
                    onMoveBounds = {}
                )
            }
        }
        val button = compose.onNodeWithTag("plan-queue-free-move").assertIsDisplayed()
        val btnBounds = button.fetchSemanticsNode().boundsInRoot
        val undoNodes = compose.onAllNodesWithText("Desfazer", substring = true, useUnmergedTree = true)
        val semantics = undoNodes.fetchSemanticsNodes()
        assertTrue("Botão de movimento deve exibir 'Desfazer' completo (fontScale=$fontScale)", semantics.isNotEmpty())
        semantics.indices.forEach { idx ->
            assertWholeBySemantics("Mover / Desfazer ($fontScale)", undoNodes[idx])
            assertNoVisualOverflowAndFits("Mover / Desfazer ($fontScale)", semantics[idx], containerBounds = btnBounds)
        }
    }

    /** UX-6: the queued action names its enemy as the field does ("Eco-Lobo 2", never "Alvo 2"), with whole words in the 88 dp chip. */
    private fun compactPlanEnemyTargetLabel(fontScale: Float) {
        val combat = br.com.ressonancia.core.rules.GameEngine.setupCombat(
            combatId = "enemy-target-label",
            attemptId = "attempt_1",
            seed = 20261019L,
            enemiesToSpawn = listOf(br.com.ressonancia.core.model.EnemyKind.ECO_LOBO, br.com.ressonancia.core.model.EnemyKind.ECO_LOBO)
        )
        val enemy = combat.enemies.last()
        val plan = br.com.ressonancia.core.model.HeroTurnPlan(
            heroId = HeroId.RHEN,
            paidActions = listOf(br.com.ressonancia.core.model.PlannedAction(
                verb = br.com.ressonancia.core.model.ActionVerb.PLAY,
                originPhysicalCardId = combat.rhen.hand.first { it.cardType == br.com.ressonancia.core.model.CardType.ATTACK }.primaryPhysicalId,
                target = br.com.ressonancia.core.model.ActionTarget.EnemyTarget(enemy.instanceId)
            ))
        )
        compose.setContent {
            Phone360(fontScale) {
                CompactPlanQueue(combat = combat, hero = combat.rhen, plan = plan, onMove = {}, onClearMove = {}, onClearSlot = {},
                    onMoveBounds = {})
            }
        }
        val label = combatEnemyLabelsPt(combat.enemies).getValue(enemy.instanceId)
        val chip = compose.onNodeWithTag("queued-action:0").assertIsDisplayed()
        val chipBounds = chip.fetchSemanticsNode().boundsInRoot
        compose.onAllNodesWithText("Alvo", substring = true, useUnmergedTree = true).assertCountEquals(0)
        val nodes = compose.onAllNodesWithText(label, useUnmergedTree = true)
        val semantics = nodes.fetchSemanticsNodes()
        assertTrue("A fila deve dizer \"$label\" (fontScale=$fontScale)", semantics.isNotEmpty())
        semantics.indices.forEach { idx ->
            assertWholeBySemantics("Alvo da fila ($fontScale)", nodes[idx])
            assertNoVisualOverflowAndFits("Alvo da fila ($fontScale)", semantics[idx], containerBounds = chipBounds)
        }
    }

    private fun j4CardDetailThreeTierArtCaptions(fontScale: Float) {
        compose.setContent {
            Phone360(fontScale) {
                CollectionScreen(
                    collection = PlayerCollection(),
                    onPurchase = { _, _ -> br.com.ressonancia.prototype.economy.PurchaseResult(br.com.ressonancia.prototype.economy.ShopStatus.READ_ONLY, 0, 0) },
                    onSaveDeck = { _, _ -> },
                    onBack = {},
                    chronicle = Chronicle(),
                    codexSeen = emptyList(),
                    rules = RulesetCatalogue.closedTestJourneyRuleset
                )
            }
        }
        compose.onNodeWithTag("collection-card:MURALHA_RUBRA").performClick()
        val dialog = compose.onNodeWithTag("card-detail:MURALHA_RUBRA").assertIsDisplayed()
        captureJourneyScreen("colecao-niveis")
        val dialogBounds = dialog.fetchSemanticsNode().boundsInRoot
        for (rank in listOf(
            br.com.ressonancia.core.model.CardRank.BRONZE,
            br.com.ressonancia.core.model.CardRank.SILVER,
            br.com.ressonancia.core.model.CardRank.GOLD
        )) {
            val labelTag = "card-tier-art-label:${rank.name}"
            val caption = compose.onNodeWithTag(labelTag, useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode()
            assertEquals("Legenda inteira antes de rolar", caption.size.height.toFloat(), caption.boundsInRoot.height, 1f)
            val labelNode = compose.onNode(hasText(rank.displayName) and hasAnyAncestor(hasTestTag(labelTag)), useUnmergedTree = true)
            assertWholeBySemantics("Legenda 3-tier ${rank.name} ($fontScale)", labelNode)
            assertNoVisualOverflowAndFits(
                label = "Legenda 3-tier ${rank.name} ($fontScale)",
                node = labelNode.fetchSemanticsNode(),
                containerBounds = dialogBounds,
                maxLinesExpected = 1
            )
        }
    }

    private fun deckBuilder(fontScale: Float) {
        reports.clear()
        compose.setContent { DeckHost(fontScale) }
        val rhenNames = (CollectionCatalogue.baseAbilities(HeroId.RHEN) + CollectionCatalogue.collectibleAbilities(HeroId.RHEN).take(2))
            .map { RulesetCatalogue.cardDefinition(it, RulesetCatalogue.localJourneyRuleset).namePt }
        assertAudited("Montar deck (Rhen)", fontScale, listOf("Alternativa") + rhenNames)
        reports.clear()
        compose.onNodeWithTag("deck-tab:ILSA").performClick()
        assertAudited("Montar deck (Ilsa)", fontScale, listOf("Emprestada"))
    }

    private fun j4DeckBuilder(fontScale: Float) {
        val rules = RulesetCatalogue.closedTestJourneyRuleset
        reports.clear()
        compose.setContent { J4DeckHost(fontScale) }
        for (hero in HeroId.entries) {
            if (hero != HeroId.RHEN) { reports.clear(); compose.onNodeWithTag("deck-tab:${hero.name}").performClick() }
            // O kit J.4 sempre aparece; as demais cartas que a tela listar também passam pela auditoria (todas as reportadas são checadas).
            val names = CollectionCatalogue.j4BaseAbilities(hero).map { RulesetCatalogue.cardDefinition(it, rules).namePt }
            assertAudited("Montar deck J.4 (${hero.name})", fontScale, (if (hero == HeroId.RHEN) listOf("Alternativa") else emptyList()) + names,
                strictAt100 = false)
        }
    }

    private fun perkRewardScreenLabels(fontScale: Float) {
        reports.clear()
        val base = br.com.ressonancia.core.adventure.AdventureEngine.createNewJourney(
            "perk_ws", "sess_ws", 20261019L, br.com.ressonancia.core.model.GameMode.SOLO_BOT, HeroId.RHEN
        )
        val adventure = base.copy(journey = base.journey!!.copy(
            actIndex = 0,
            level = 2,
            phase = br.com.ressonancia.core.model.JourneyPhase.PERK_PICK,
            pendingPerkOffer = listOf(
                br.com.ressonancia.core.model.JourneyPerkId.DANO_RHEN,
                br.com.ressonancia.core.model.JourneyPerkId.DUPLA_GELO_E_BRASA,
                br.com.ressonancia.core.model.JourneyPerkId.LUZ_FATUA
            ),
            lastLevelUp = br.com.ressonancia.core.model.LevelUpRecord(2, 10, 8)
        ))
        compose.setContent {
            Phone(fontScale, heightDp = 640) {
                PerkRewardScreen(
                    adventure = adventure,
                    notice = null,
                    onSelectOption = {},
                    onUnlockDuoVotePass = {},
                    onReturnHome = {},
                    narration = NarrationHooks(reducedMotion = true)
                )
            }
        }
        compose.onNodeWithTag("scene-option:perk_dano_rhen").performClick()
        assertAudited("Recompensa de Bênçãos", fontScale, listOf("Escolha sua bênção", "Receber "), strictAt100 = false)
    }

    private fun postFightLoanScreenLabels(fontScale: Float) {
        reports.clear()
        val base = br.com.ressonancia.core.adventure.AdventureEngine.createNewJourney(
            "loan_ws", "sess_loan_ws", 42L, br.com.ressonancia.core.model.GameMode.SOLO_BOT,
            definition = br.com.ressonancia.core.content.JourneyCatalogue.volteria
        )
        val cards = CollectionCatalogue.collectibleAbilities(HeroId.RHEN)
            .filter { RulesetCatalogue.cardDefinitionOrNull(it)?.eraId == br.com.ressonancia.core.content.EraCatalogue.FUTURO_VOLTERIA }
            .take(2)
        val adventure = base.copy(journey = base.journey!!.copy(
            phase = br.com.ressonancia.core.model.JourneyPhase.POST_FIGHT_LOAN_PICK,
            pendingPostFightLoans = listOf(br.com.ressonancia.core.model.PostFightLoanOffer(HeroId.RHEN, cards))
        ))
        compose.setContent {
            Phone(fontScale, heightDp = 640) {
                RessonanciaTheme(VolteriaVisualTheme) {
                    JourneyPostFightLoanScreen(adventure, null, {}, {}, reducedMotion = true)
                }
            }
        }
        compose.onNodeWithTag("post-fight-loan-card:${cards.first().name}").performClick()
        assertAudited("Empréstimo pós-luta", fontScale, listOf("Prêmio da luta", "Rhen leva "), strictAt100 = false)
    }

    @Test fun j4DeckBuilderSealsAndNamesKeepWholeWordsAtFont100() = j4DeckBuilder(1f)
    @Test fun j4DeckBuilderSealsAndNamesKeepWholeWordsAtFont130() = j4DeckBuilder(1.3f)
    @Test fun j4DeckBuilderSealsAndNamesKeepWholeWordsAtFont150() = j4DeckBuilder(1.5f)

    @Test fun collectionAndShopKeepWholeWordsAtFont100() = collectionAndShop(1f)
    @Test fun collectionAndShopKeepWholeWordsAtFont130() = collectionAndShop(1.3f)
    @Test fun collectionAndShopKeepWholeWordsAtFont150() = collectionAndShop(1.5f)

    @Test fun cardDetailRankColumnKeepsWholeWordsAtFont100() = cardDetail(1f)
    @Test fun cardDetailRankColumnKeepsWholeWordsAtFont130() = cardDetail(1.3f)
    @Test fun cardDetailRankColumnKeepsWholeWordsAtFont150() = cardDetail(1.5f)

    @Test fun deckBuilderSealsAndNamesKeepWholeWordsAtFont100() = deckBuilder(1f)
    @Test fun deckBuilderSealsAndNamesKeepWholeWordsAtFont130() = deckBuilder(1.3f)
    @Test fun deckBuilderSealsAndNamesKeepWholeWordsAtFont150() = deckBuilder(1.5f)

    @Test fun collectionAlternativeLabelKeepsWholeWordsAtFont100() = j4CollectionAlternativeLabel(1f)
    @Test fun collectionAlternativeLabelKeepsWholeWordsAtFont150() = j4CollectionAlternativeLabel(1.5f)

    @Test fun combatPlanFreeMoveLabelDoesNotTruncateAtFont100() = compactPlanFreeMoveLabel(1f)
    @Test fun combatPlanEnemyTargetLabelKeepsWholeWordsAtFont100() = compactPlanEnemyTargetLabel(1f)
    @Test fun combatPlanEnemyTargetLabelKeepsWholeWordsAtFont150() = compactPlanEnemyTargetLabel(1.5f)

    @Test fun combatPlanFreeMoveLabelDoesNotTruncateAtFont150() = compactPlanFreeMoveLabel(1.5f)

    @Test fun j4CardDetailThreeTierArtCaptionsStayVisibleAtFont150() = j4CardDetailThreeTierArtCaptions(1.5f)

    @Test fun perkRewardKeepsWholeWordsAtFont100() = perkRewardScreenLabels(1f)
    @Test fun perkRewardKeepsWholeWordsAtFont150() = perkRewardScreenLabels(1.5f)
    @Test fun postFightLoanKeepsWholeWordsAtFont100() = postFightLoanScreenLabels(1f)
    @Test fun postFightLoanKeepsWholeWordsAtFont150() = postFightLoanScreenLabels(1.5f)
}
