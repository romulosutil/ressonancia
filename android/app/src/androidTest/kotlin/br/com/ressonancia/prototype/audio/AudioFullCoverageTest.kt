package br.com.ressonancia.prototype.audio

import android.media.MediaPlayer
import androidx.test.platform.app.InstrumentationRegistry
import br.com.ressonancia.core.model.CardRank
import br.com.ressonancia.core.model.PlaybackSoundCue
import br.com.ressonancia.prototype.ui.BattleSignature
import br.com.ressonancia.prototype.ui.BattleSound
import br.com.ressonancia.prototype.ui.BattleSoundKind
import br.com.ressonancia.prototype.ui.NarrationAssets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CopyOnWriteArrayList

/**
 * P33: verificação em aparelho físico do sistema completo de áudio:
 * - Todos os 28 clipes de narração (Solvarra, Voltéria e prólogos) como recursos decodificáveis;
 * - Reprodução real de narração em Solvarra e Voltéria com avanço de posição;
 * - Transições musicais (Solvarra exploração/prova/combate/chefe Fase 1 & 2, Voltéria exploração/combate/Sobrecarga);
 * - Sinais de SFX e táticos + pausa/retomada de segundo plano.
 */
class AudioFullCoverageTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context get() = instrumentation.targetContext

    private fun onMain(block: () -> Unit) = instrumentation.runOnMainSync(block)

    @Test
    fun all28NarrationClipsAndAllMusicTracksAreDecodableOnDevice() {
        assertEquals("Esperados 28 clipes de narração", 28, NarrationAssets.clips.size)
        for ((key, clip) in NarrationAssets.clips) {
            val player: MediaPlayer? = MediaPlayer.create(context, clip.resource)
            assertNotNull("Clipe de narração '$key' deve abrir no MediaPlayer", player)
            val duration = player!!.duration
            player.release()
            assertTrue("Clipe '$key' deve ter duração positiva (foi $duration)", duration > 500)
        }

        val musicScenes = listOf(
            musicSceneFor(volteria = false, combat = false, trial = false, bossPhase = 0, overload = false),
            musicSceneFor(volteria = false, combat = false, trial = true, bossPhase = 0, overload = false),
            musicSceneFor(volteria = false, combat = true, trial = false, bossPhase = 1, overload = false),
            musicSceneFor(volteria = true, combat = false, trial = false, bossPhase = 0, overload = false),
            musicSceneFor(volteria = true, combat = true, trial = false, bossPhase = 2, overload = true)
        )
        for (scene in musicScenes) {
            val player = MediaPlayer.create(context, scene.bed)
            assertNotNull("Faixa de música ${scene.bed} deve abrir no MediaPlayer", player)
            assertTrue("Faixa ${scene.bed} deve ter duração > 0", player!!.duration > 0)
            player.release()
        }
    }

    @Test
    fun narrationVolteriaMusicTransitionsAndBackgroundLifecyclePlayWithoutErrors() {
        val narrationStates = CopyOnWriteArrayList<NarrationPlaybackState>()
        lateinit var manager: SoundEffectsManager

        onMain {
            manager = SoundEffectsManager(context)
            manager.onNarrationStateChanged = { narrationStates.add(it) }
            manager.updatePreferences(sfxEnabled = true, musicEnabled = true, voiceEnabled = true)
            manager.onAppForegrounded()
            manager.setMusicScene(musicSceneFor(volteria = false, combat = false, trial = false, bossPhase = 0, overload = false))
        }

        try {
            // Aguarda carregamento do SoundPool e início da trilha de Solvarra.
            Thread.sleep(500)

            val solvarraClip = NarrationAssets.clips.getValue("j_taverna")
            onMain { manager.playNarration(solvarraClip.id, solvarraClip.resource, restart = true) }
            Thread.sleep(750)
            assertTrue(
                "Narração de Solvarra deve iniciar reprodução (estados: $narrationStates)",
                narrationStates.any { it.key == "j_taverna" && it.isPlaying && it.durationMs > 0 }
            )
            assertTrue(
                "Narração de Solvarra deve avançar posição (estados: $narrationStates)",
                narrationStates.any { it.key == "j_taverna" && it.positionMs > 0 }
            )

            // Transição para Prova e depois Combate de Chefe (Fase 1 -> Fase 2).
            onMain {
                manager.stopNarration()
                manager.setMusicScene(musicSceneFor(volteria = false, combat = false, trial = true, bossPhase = 0, overload = false))
            }
            Thread.sleep(700)

            onMain {
                manager.setMusicScene(musicSceneFor(volteria = false, combat = true, trial = false, bossPhase = 1, overload = false))
                manager.playCue(PlaybackSoundCue.SELECT)
                manager.playTactical(BattleSound(BattleSoundKind.CUT_IN, BattleSignature.EMBER, CardRank.GOLD, frameIndex = 1))
                manager.playTactical(BattleSound(BattleSoundKind.HIT, BattleSignature.CRYSTAL, CardRank.SILVER, beat = 0, frameIndex = 2))
                manager.playNamed("sfx_juizo_charge")
            }
            Thread.sleep(700)

            onMain {
                manager.setMusicScene(musicSceneFor(volteria = false, combat = true, trial = false, bossPhase = 2, overload = false))
                manager.playCue(PlaybackSoundCue.PHASE_2)
                manager.playNamed("sfx_boss_heavy_hit")
            }
            Thread.sleep(700)

            // Transição para Voltéria (exploração + narração de Voltéria + combate em Sobrecarga + prólogo).
            onMain {
                manager.setMusicScene(musicSceneFor(volteria = true, combat = false, trial = false, bossPhase = 0, overload = false))
            }
            Thread.sleep(700)

            narrationStates.clear()
            val volteriaClip = NarrationAssets.clips.getValue("v_estacao")
            onMain { manager.playNarration(volteriaClip.id, volteriaClip.resource, restart = true) }
            Thread.sleep(750)
            assertTrue(
                "Narração de Voltéria deve iniciar e avançar posição (estados: $narrationStates)",
                narrationStates.any { it.key == "v_estacao" && it.isPlaying && it.positionMs > 0 }
            )

            onMain {
                manager.setMusicScene(musicSceneFor(volteria = true, combat = true, trial = false, bossPhase = 2, overload = true))
                manager.playTactical(BattleSound(BattleSoundKind.COOP, BattleSignature.DUET, CardRank.GOLD, frameIndex = 3))
                manager.playCue(PlaybackSoundCue.VICTORY)
            }
            Thread.sleep(700)

            // Ciclo de segundo plano / retomada.
            onMain { manager.onAppBackgrounded() }
            Thread.sleep(250)
            onMain { manager.onAppForegrounded() }
            Thread.sleep(400)
            assertTrue("Manager deve permanecer ativo após retornar ao primeiro plano", manager.isInForeground)
        } finally {
            onMain { manager.release() }
        }
    }
}
