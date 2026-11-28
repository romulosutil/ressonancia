package br.com.ressonancia.prototype.ui

import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.model.*
import br.com.ressonancia.prototype.RessonanciaAppRoot
import br.com.ressonancia.prototype.persistence.SaveRepository
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class WorldVisualThemeTest {
    @get:Rule val compose = createComposeRule()

    private fun repository(): File = File(
        InstrumentationRegistry.getInstrumentation().targetContext.cacheDir,
        "world-ui-${System.nanoTime()}"
    ).apply { mkdirs() }

    private fun capture(name: String) {
        val directory = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null),
            "world-evidence").apply { mkdirs() }
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        // Wait for the window compositor as well as Compose before capturing dialogs.
        Thread.sleep(700)
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        try { File(directory, "$name.png").outputStream().use {
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
        } } finally { bitmap.recycle() }
    }

    private fun assertMenuPigment(color: Color) {
        val bitmap = compose.onNodeWithTag("combat-menu").captureToImage().asAndroidBitmap()
        try {
            var matches = 0
            for (y in 0 until bitmap.height) for (x in 0 until bitmap.width)
                if (bitmap.getPixel(x, y) == color.toArgb()) matches++
            assertTrue("The visible Menu icon must use the active world accent", matches > 5)
        } finally { bitmap.recycle() }
    }

    @Test fun runtimeWorldSwapRepaintsActualCombatAndPreservesPreparedPhysicalCard() {
        val vm = RessonanciaViewModel(SaveRepository(repository()))
        vm.startReferenceScenario("VISUAL_COMBAT", GameMode.SOLO_BOT, HeroId.RHEN)
        val requestedAssets = mutableSetOf<String>()
        val alternateAssets = object : WorldVisualAssets by SolvarraVisualAssets {
            override fun combatBackgroundRes(enemies: List<EnemyCombatState>): Int {
                requestedAssets += "arena"
                return SolvarraVisualAssets.combatBackgroundRes(enemies)
            }
            override fun cardArtRes(abilityId: CardAbilityId, rank: CardRank?): Int {
                requestedAssets += "card"
                return SolvarraVisualAssets.cardArtRes(abilityId, rank)
            }
            override fun heroPortraitRes(hero: HeroId): Int {
                requestedAssets += "hero"
                return SolvarraVisualAssets.heroPortraitRes(hero)
            }
        }
        val alternate = SolvarraVisualTheme.copy(name = "Teste de pigmentos",
            background = Color(0xFF21152D), surface = Color(0xF0332342), text = Color(0xFFFFF2FA),
            muted = Color(0xFFCEB9DD), accent = Color(0xFFFFB8DF), attack = Color(0xFFFF9B88),
            defense = Color(0xFFA9C1FF), control = Color(0xFF83DFC6), inspiration = Color(0xFFE7C6FF),
            bridge = Color(0xFFC7ECA0), bronze = Color(0xFFD5A586), silver = Color(0xFFD7D6F5),
            gold = Color(0xFFF4D0A9), secondary = Color(0xFFF5AF9B), recovery = Color(0xFFB7E5A3),
            assets = alternateAssets)
        var world by mutableStateOf(SolvarraVisualTheme)
        compose.setContent {
            val state by vm.uiState.collectAsState()
            RessonanciaTheme(world) { CombatScreen(state, vm) }
        }
        val before = vm.uiState.value.activeCombat!!
        val posture = before.rhen.hand.first { it.abilityId == CardAbilityId.POSTURA_LEAO }
        compose.onNodeWithTag("hand-card:${posture.primaryPhysicalId}")
            .performTouchInput { click(Offset(8f, height * .5f)) }
        compose.onNodeWithTag("battle-hero:RHEN").performClick()
        val prepared = vm.uiState.value.activeCombat!!
        assertMenuPigment(SolvarraVisualTheme.accent)
        compose.runOnIdle { world = alternate }
        compose.waitForIdle()
        assertMenuPigment(alternate.accent)
        compose.runOnIdle {
            assertEquals(prepared, vm.uiState.value.activeCombat)
            assertEquals(posture.primaryPhysicalId, prepared.planRhen.paidActions.first().originPhysicalCardId)
            assertTrue(requestedAssets.containsAll(listOf("arena", "card", "hero")))
        }
        capture("alternate-combat")
    }

    @Test fun homeHeroSelectionNarrativeAndSettingsCanBeReachedWithSharedTheme() {
        val storage = repository()
        val vm = RessonanciaViewModel(SaveRepository(storage))
        vm.setNarrationEnabled(false)
        vm.setMusicAmbienceEnabled(false)
        vm.setSoundEffectsEnabled(false)
        compose.setContent { RessonanciaTheme { RessonanciaAppRoot(vm, storage) } }
        compose.onNodeWithTag("home-new-journey").assertIsDisplayed()
        compose.onNodeWithText("Nova jornada").assertIsDisplayed()
        capture("home")
        compose.onNodeWithTag("home-new-journey").performClick()
        compose.onNodeWithText("Ilsa Marévia").performScrollTo().performClick()
        capture("hero-setup")
        compose.onNodeWithText("Entrar na Taverna do Elo").performClick()
        compose.onNodeWithTag("narrated-scene").assertIsDisplayed()
        compose.runOnIdle { assertEquals(HeroId.ILSA, vm.uiState.value.adventure!!.humanHero) }
        capture("scene")
        compose.runOnIdle { vm.navigateTo(AppScreen.REPORT_AND_SETTINGS) }
        compose.onNodeWithText("Movimento reduzido").assertExists()
        capture("settings")
    }

    @Test fun localHandoffAndCardReaderUseTheSharedFramesAndKeepChoicesReversible() {
        val vm = RessonanciaViewModel(SaveRepository(repository()))
        vm.startReferenceScenario("BRIDGE_PROMOTION", GameMode.LOCAL_DUO, HeroId.ILSA)
        compose.setContent {
            val state by vm.uiState.collectAsState()
            RessonanciaTheme { CombatScreen(state, vm) }
        }
        compose.onNodeWithText("Passe o aparelho").assertIsDisplayed()
        capture("pass-device")
        val hero = vm.uiState.value.activeHumanPlannerHero()
        compose.onNodeWithText("Sou ${hero.displayName} · Minha vez").performClick()
        val before = vm.uiState.value.activeCombat!!
        val card = before.hero(hero).hand.first()
        compose.onNodeWithTag("hand-card:${card.primaryPhysicalId}")
            .performTouchInput { click(Offset(8f, height * .5f)) }
        compose.onNodeWithContentDescription("Ler carta e opções").performClick()
        compose.onNodeWithText("Prévia", substring = true).assertExists()
        capture("card-reader")
        val enemy = before.enemies.last()
        val target = compose.onNodeWithText("Atacar ${enemy.kind.displayName}", useUnmergedTree = true)
        target.performScrollTo().assertIsDisplayed()
        capture("card-targets")
        target.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { layout ->
            val results = mutableListOf<TextLayoutResult>()
            assertTrue(layout(results))
            val result = results.single()
            assertEquals("The shorter target name must not break into fragments", 1, result.lineCount)
            // Text's intrinsic paragraph width can differ fractionally from its integer
            // measured box. Check the actual glyph line bounds rather than that flag.
            assertTrue("Target glyphs must fit the measured width", result.getLineLeft(0) >= 0f &&
                result.getLineRight(0) <= result.size.width)
            assertFalse("Target text must fit the measured height", result.didOverflowHeight)
        }
        compose.runOnIdle {
            assertEquals(before, vm.uiState.value.activeCombat)
        }
    }
}
