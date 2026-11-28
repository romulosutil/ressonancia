package br.com.ressonancia.prototype.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.content.RulesetCatalogue
import br.com.ressonancia.core.model.*
import br.com.ressonancia.prototype.persistence.SaveRepository
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File

class PaintedMaterialsTest {
    @get:Rule val compose = createComposeRule()
    private fun capture(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        Thread.sleep(700)
        val bitmap = requireNotNull(instrumentation.uiAutomation.takeScreenshot())
        val folder = File(instrumentation.targetContext.getExternalFilesDir(null), "painted-evidence").apply { mkdirs() }
        try { File(folder, "$name.png").outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
        finally { bitmap.recycle() }
    }

    @Test fun productionComponentsShowPaintedMaterialsAndLiveRules() {
        compose.setContent { RessonanciaTheme {
            val world = LocalWorldVisualTheme.current
            Column(Modifier.fillMaxSize().background(world.background).statusBarsPadding().navigationBarsPadding()
                .padding(18.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("RESSONÂNCIA", color = world.accent, fontFamily = FontFamily.Serif, fontSize = 24.sp)
                Text("Molduras, materiais e emblemas", color = world.muted, fontSize = 13.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GameCardFace(BattleCardVisual(CardAbilityId.CORTE_SOLAR, CardRank.SILVER, HeroId.RHEN, emptyList(), rules = RulesetCatalogue.defaultRuleset),
                        Modifier.weight(1f).aspectRatio(2f / 3f))
                    GameCardFace(BattleCardVisual(CardAbilityId.VEU_ESPELHADO, CardRank.GOLD, HeroId.ILSA, emptyList(), rules = RulesetCatalogue.defaultRuleset),
                        Modifier.weight(1f).aspectRatio(2f / 3f))
                }
                ParchmentPanel(Modifier.fillMaxWidth()) {
                    Text("CORTE SOLAR · PRATA", color = world.parchmentMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(RulesetCatalogue.cardDefinition(CardAbilityId.CORTE_SOLAR, RulesetCatalogue.defaultRuleset).spec(CardRank.SILVER).effectTextPt,
                        color = world.onParchment, fontSize = 16.sp, lineHeight = 22.sp)
                }
                GameButton(onClick = {}, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Lutar") }
                GameSurface(modifier = Modifier.fillMaxWidth()) {
                    Text("Moldura pintada · texto real · regras do catálogo", color = world.text,
                        fontSize = 12.sp, modifier = Modifier.padding(16.dp))
                }
            }
        } }
        compose.onNodeWithText("Lutar").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(RulesetCatalogue.cardDefinition(CardAbilityId.CORTE_SOLAR, RulesetCatalogue.defaultRuleset).spec(CardRank.SILVER).effectTextPt).performScrollTo().assertIsDisplayed()
        capture("materials")
    }

    @Test fun readerUsesTheSameFramedCardAndReadableParchmentWithoutChangingCombat() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val vm = RessonanciaViewModel(SaveRepository(File(context.cacheDir, "painted-${System.nanoTime()}").apply { mkdirs() }))
        vm.startReferenceScenario("VISUAL_COMBAT", humanHero = HeroId.RHEN)
        compose.setContent { val state by vm.uiState.collectAsState(); RessonanciaTheme { CombatScreen(state, vm) } }
        val before = vm.uiState.value.activeCombat!!
        val card = before.rhen.hand.first { it.abilityId == RulesetCatalogue.defaultRuleset.rhenAttackAbility }
        compose.onNodeWithTag("hand-card:${card.primaryPhysicalId}").performTouchInput { click(Offset(8f, height * .5f)) }
        compose.onNodeWithContentDescription("Ler carta e opções").performClick()
        capture("reader-card")
        compose.onNodeWithText("1 AÇÃO · VALORES BASE").performScrollTo().assertIsDisplayed()
        capture("reader-parchment")
        assertEquals(before, vm.uiState.value.activeCombat)
    }
}
