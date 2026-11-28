package br.com.ressonancia.prototype

import br.com.ressonancia.core.adventure.AdventureEngine
import br.com.ressonancia.core.model.*
import br.com.ressonancia.core.remote.*
import br.com.ressonancia.core.replay.PlaytestReport
import br.com.ressonancia.prototype.persistence.SaveRepository
import br.com.ressonancia.prototype.persistence.SaveSnapshot
import br.com.ressonancia.prototype.remote.RemoteCombatPresentation
import br.com.ressonancia.prototype.ui.RessonanciaViewModel
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * T2-DUO B1: 0.2.3 saved (and its server sent) playback steps that showed the Double Resonance damage twice.
 * 0.2.4 rebuilds the presentation from the confirmed events when it reads them, without touching the save.
 */
class LegacyResonancePlaybackContinuityTest {
    @get:Rule val temp = TemporaryFolder()
    private val json = Json { ignoreUnknownKeys = true }

    private fun fixture(): JsonObject = json.parseToJsonElement(
        javaClass.getResourceAsStream("/t2duo/save-023-seed412-ressonancia-pendente.json")!!.reader(Charsets.UTF_8).use { it.readText() }
    ).jsonObject

    private fun shownResonanceDamage(result: TurnResolutionResult): Int {
        val target = result.events.filterIsInstance<CombatDomainEvent.DoubleResonanceTriggered>().single().targetEnemyId
        return result.causeAndEffectSteps
            .filter { it.targetEnemyId == target && it.soundCue == PlaybackSoundCue.ULTIMATE_RESONANCE }.sumOf { it.damageToHp }
    }

    private fun realResonanceDamage(result: TurnResolutionResult) =
        result.events.filterIsInstance<CombatDomainEvent.DamageDealtToEnemy>().single { it.isResonance }.hpLost

    @Test fun `a 023 save with a pending resonance playback shows the real damage once and is not rewritten`() {
        val f = fixture()
        val result = json.decodeFromJsonElement(TurnResolutionResult.serializer(), f.getValue("pendingAnimationResult"))
        val adventure = json.decodeFromJsonElement(AdventureState.serializer(), f.getValue("adventure"))
        val report = json.decodeFromJsonElement(PlaytestReport.serializer(), f.getValue("playtestReport"))
        assertEquals(2 * realResonanceDamage(result), shownResonanceDamage(result)) // as 0.2.3 stored it
        val dir = temp.newFolder()
        assertTrue(SaveRepository(dir).saveAtomic(SaveSnapshot(rulesetVersion = "5.0-T.1", contentVersion = "0.2.0",
            lastCommitId = result.resultId, savedAtEpochMs = 1L, adventure = adventure, pendingAnimationResult = result,
            pendingPlaybackStepIndex = 3, lastCompletedTurnResult = result, playtestReport = report)).isSuccess)
        val saveFile = File(dir, "ressonancia_save_v1.json")
        val bytesBefore = saveFile.readBytes()

        val state = RessonanciaViewModel(SaveRepository(dir)).uiState.value
        val modal = state.activeTurnResolutionModal!!
        assertEquals(realResonanceDamage(result), shownResonanceDamage(modal))
        assertEquals(realResonanceDamage(result), shownResonanceDamage(state.lastCompletedTurnResult!!)) // "Rever último turno"
        assertEquals(3, state.activeTurnPlaybackStepIndex)
        // Presentation only: same events, state and IDs; the adventure and the file are the stored ones.
        assertEquals(result.events, modal.events)
        assertEquals(result.nextState, modal.nextState)
        assertEquals(result.resultId, modal.resultId)
        assertEquals(adventure, state.adventure)
        assertArrayEquals(bytesBefore, saveFile.readBytes())
    }

    @Test fun `a resonance playback sent by a 023 server shows the real damage once`() {
        val result = json.decodeFromJsonElement(TurnResolutionResult.serializer(), fixture().getValue("pendingAnimationResult"))
        val observer = HeroId.RHEN
        fun snapshot(s: CombatState) = RemoteBattleSnapshot(s.combatId, s.attemptId, s.turnNumber, s.phase, s.initiative,
            s.hero(observer).copy(drawPile = emptyList()), s.publicPartnerStateFor(observer), s.enemies)
        val playback = RemotePlayback(result.resultId, result.turnNumber, snapshot(result.presentationStartState ?: result.nextState),
            snapshot(result.nextState), result.events, listOf("Turno ${result.turnNumber} confirmado."),
            result.causeAndEffectSteps, result.contributionSummary)
        val adventure = AdventureEngine.createNewAdventure("remote", "remote", 1L, GameMode.LOCAL_DUO)
        val room = RemoteRoomView("ABCDEFGH", 7, "result/${result.resultId}", observer, true,
            result.nextState.rulesetVersion, result.nextState.contentVersion,
            scene = AdventureEngine.currentValidatedScene(adventure), narrativeLeader = HeroId.ILSA, playback = playback)

        val shown = RemoteCombatPresentation.playback(room)!!
        assertEquals(realResonanceDamage(result), shownResonanceDamage(shown))
        assertEquals(result.causeAndEffectSteps.size, shown.causeAndEffectSteps.size) // stored step index stays valid
        assertEquals(result.events, shown.events)
    }
}
