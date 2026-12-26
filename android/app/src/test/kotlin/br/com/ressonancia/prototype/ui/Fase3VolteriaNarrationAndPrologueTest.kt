package br.com.ressonancia.prototype.ui

import androidx.compose.ui.graphics.luminance
import br.com.ressonancia.core.content.EraCatalogue
import br.com.ressonancia.core.content.JourneyCatalogue
import br.com.ressonancia.core.model.EnemyKind
import br.com.ressonancia.core.model.GameMode
import br.com.ressonancia.core.model.HeroId
import br.com.ressonancia.prototype.persistence.CollectionRepository
import br.com.ressonancia.prototype.persistence.SaveRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class Fase3VolteriaNarrationAndPrologueTest {
    @get:Rule val temp = TemporaryFolder()

    @Test
    fun volteriaActsProvasEndingAndProloguesMapToValidKokoroClips() {
        val expectedIds = listOf(
            "v_estacao", "v_avenida", "v_oficina", "v_torre", "v_coracao",
            "v_circuito", "v_antenas", "v_antenas_falha", "v_bencao", "v_fim",
            "prologo_solvarra", "prologo_volteria"
        )
        for (id in expectedIds) {
            val clip = NarrationAssets.clips[id]
            assertNotNull("Clipe esperado em NarrationAssets: $id", clip)
            assertTrue("Duração positiva em $id", clip!!.durationMs > 0)
            assertTrue("Falas não vazias em $id", clip.lines.isNotEmpty())
        }
        for (act in JourneyCatalogue.volteria.acts) {
            val clipId = journeySceneClipId(act.sceneId)
            assertNotNull("Cena ${act.sceneId} deve ter clipe de narrador", clipId)
            assertNotNull(NarrationAssets.clips[clipId])
        }
        assertEquals("prologo_solvarra", prologueClipIdFor(EraCatalogue.PRESENTE))
        assertEquals("prologo_volteria", prologueClipIdFor(EraCatalogue.FUTURO_VOLTERIA))
    }

    @Test
    fun volteriaArenaAlignmentAndEnemyTintsProvideClearReadability() {
        for (backdrop in VolteriaBackdrop.entries) {
            assertEquals(0.62f, SolvarraVisualAssets.combatGroundFraction(backdrop.res), 0.001f)
            assertTrue(backdrop.combatPainting != 0)
        }
        val volteriaSkins = listOf(
            EnemyKind.DRONE_VARREDURA,
            EnemyKind.SEGURANCA_CROMADO,
            EnemyKind.EXECUTOR_CROMO,
            EnemyKind.AURORA_PERPETUA
        )
        for (kind in volteriaSkins) {
            val tint = VolteriaEnemyTints.byKind[kind]
            assertNotNull("Tint esperado para $kind", tint)
            assertTrue(
                "Destaque claro deve superar o tom escuro em $kind",
                tint!!.light.luminance() - tint.dark.luminance() >= 0.35f
            )
        }
    }

    @Test
    fun prologuesProvideThreeSlidesPerEraAndShowOnlyOnFirstSetupJourney() {
        for (era in listOf(EraCatalogue.PRESENTE, EraCatalogue.FUTURO_VOLTERIA)) {
            val slides = prologueSlidesFor(era)
            assertEquals(3, slides.size)
            assertTrue(slides.all { it.titlePt.isNotBlank() && it.bodyPt.isNotBlank() && it.backdropRes != 0 })
        }

        val dir = temp.newFolder("prologue_vm")
        val saveRepo = SaveRepository(dir)
        val colRepo = CollectionRepository(dir)
        val vm = RessonanciaViewModel(saveRepo, colRepo, debugToolsEnabled = false)

        // First Solvarra journey via Setup opens Solvarra prologue and marks preference as seen.
        vm.openJourneySetup(JourneyCatalogue.WORLD1_ID)
        vm.startSetupJourney(GameMode.SOLO_BOT, HeroId.RHEN)
        assertEquals(EraCatalogue.PRESENTE, vm.uiState.value.activePrologueEraId)
        assertTrue(vm.uiState.value.seenSolvarraPrologue)

        vm.dismissPrologue()
        assertNull(vm.uiState.value.activePrologueEraId)

        // Reloading from disk preserves seenSolvarraPrologue and does not auto-open prologue on next start.
        val vm2 = RessonanciaViewModel(saveRepo, colRepo, debugToolsEnabled = false)
        assertTrue(vm2.uiState.value.seenSolvarraPrologue)
        vm2.openJourneySetup(JourneyCatalogue.WORLD1_ID)
        vm2.startSetupJourney(GameMode.SOLO_BOT, HeroId.ILSA)
        assertNull(vm2.uiState.value.activePrologueEraId)

        // Manual "Rever prólogo" opens and dismisses cleanly for both eras.
        vm2.openPrologue(EraCatalogue.FUTURO_VOLTERIA)
        assertEquals(EraCatalogue.FUTURO_VOLTERIA, vm2.uiState.value.activePrologueEraId)
        vm2.dismissPrologue()
        assertNull(vm2.uiState.value.activePrologueEraId)
        assertFalse(vm2.uiState.value.seenVolteriaPrologue.not())
    }
}
