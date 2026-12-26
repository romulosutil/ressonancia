package br.com.ressonancia.prototype.ui

import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.collection.CombatGrade
import br.com.ressonancia.core.collection.MetaProgressionState
import br.com.ressonancia.core.collection.PlayerCollection
import br.com.ressonancia.core.content.MetaEconomyCatalogue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class Wave1And2HubUiTest {

    @get:Rule
    val compose = createComposeRule()

    private fun capture(name: String) {
        compose.waitForIdle()
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        Thread.sleep(250)
        val folder = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), "wave12").apply { mkdirs() }
        val bmp = deviceScreenshot()
        File(folder, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
    }

    private fun sampleState() = RessonanciaUiState(
        collection = PlayerCollection(
            diamonds = 90,
            meta = MetaProgressionState(
                masteryEmbers = 340,
                bearerXp = 320,
                dailyStreakDays = 3,
                streakShields = 1,
                eloPassXp = 220,
                highestRiftClearedByEra = mapOf("presente" to 3),
                lastCombatGrade = CombatGrade.S,
                totalSGrades = 2,
                dailyContracts = MetaEconomyCatalogue.generateDailyContracts(20813L)
            )
        ),
        reducedMotionEnabled = true,
        cloudSyncStatusPt = "Pronto para sincronizar (offline-first)."
    )

    @Test
    fun hubTabsRenderAndCaptureScreenshots() {
        val state = sampleState()
        compose.setContent {
            RessonanciaTheme {
                HomeHubScreen(
                    uiState = state,
                    playEntrance = false,
                    onContinueClick = {},
                    onStartJourneyClick = { _, _ -> },
                    onOpenSettingsClick = {},
                    onOpenCollectionFull = {},
                    onOpenJournalClick = {},
                    onOpenCodexClick = {},
                    onBuyBundle = {},
                    onBuyCosmetic = {},
                    onEquipCosmetic = { _, _ -> },
                    onUnlockExtraDeckSlot = {},
                    onClaimDailyStreak = {},
                    onClaimDailyContract = {},
                    onClaimEloPassMilestone = {},
                    onRewriteChronicle = {},
                    todayEpochDay = 20813L
                )
            }
        }
        compose.onNodeWithTag("home-hub-screen").assertIsDisplayed()
        compose.onNodeWithTag("home-new-journey").performScrollTo().assertIsDisplayed()
        capture("wave_hub_play")

        compose.onNodeWithTag("hub-tab-heroes").performClick()
        compose.onNodeWithText("Heróis & Maestria").assertIsDisplayed()
        capture("wave_hub_heroes")

        compose.onNodeWithTag("hub-tab-shop").performClick()
        compose.onNodeWithText("Oficial").performClick()
        compose.onNodeWithTag("hub-restore-purchases").performScrollTo().assertIsDisplayed()
        capture("wave_hub_shop_official")

        compose.onNodeWithTag("hub-tab-missions").performClick()
        compose.onNodeWithTag("hub-daily-challenge").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("hub-claim-streak").performScrollTo().assertIsDisplayed()
        capture("wave_hub_missions")

        compose.onNodeWithTag("hub-tab-chronicle").performClick()
        compose.onNodeWithTag("hub-cloud-panel").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("home-codex").performScrollTo().assertIsDisplayed()
        capture("wave_hub_chronicle")
    }

    @Test
    fun rewardRitualAndRiftSetupRenderCleanly() {
        compose.setContent {
            RessonanciaTheme {
                RewardRitualOverlay(
                    data = RewardRitualData(
                        eyebrowPt = "Combate impecável",
                        titlePt = "Nota S!",
                        subtitlePt = "Vitória limpa sem repetir a luta. Chama do Elo: 3.",
                        badgeTextPt = "+45 Cinzas",
                        primaryActionPt = "Avançar"
                    ),
                    reducedMotion = true,
                    onPrimaryAction = {},
                    onDismiss = {}
                )
            }
        }
        compose.onNodeWithTag("reward-ritual-overlay").assertIsDisplayed()
        capture("wave_reward_ritual")
    }

    @Test
    fun riftSetupBannerRendersCleanly() {
        compose.setContent {
            RessonanciaTheme {
                ModeAndHeroSetupScreen(
                    onStartAdventure = { _, _, _ -> },
                    onBack = {},
                    riftLevel = 3
                )
            }
        }
        compose.onNodeWithTag("setup-rift-banner").assertIsDisplayed()
        capture("wave_setup_rift")
    }
}
