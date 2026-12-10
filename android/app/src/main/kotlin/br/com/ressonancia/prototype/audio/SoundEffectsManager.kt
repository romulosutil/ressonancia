package br.com.ressonancia.prototype.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import br.com.ressonancia.core.model.PlaybackSoundCue
import br.com.ressonancia.prototype.R
import br.com.ressonancia.prototype.ui.BattleSound
import br.com.ressonancia.prototype.ui.BattleSoundKind
import br.com.ressonancia.prototype.ui.BattleSignature
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class NarrationPlaybackState(val key: String? = null, val positionMs: Int = 0, val durationMs: Int = 0, val isPlaying: Boolean = false)

/** Local assets only. Audio never controls the engine or its playback cursor. */
class SoundEffectsManager(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val handler = Handler(Looper.getMainLooper())
    private val audioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val musicAttributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    private val speechAttributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
    private var soundPool: SoundPool? = null
    private val cueToSoundId = mutableMapOf<PlaybackSoundCue, Int>()
    private val loadedSoundIds: MutableSet<Int> = ConcurrentHashMap.newKeySet()
    /** Named effects of [br.com.ressonancia.prototype.ui.EnemySounds] (sfx resource names) loaded into the pool. */
    private val namedToSoundId = mutableMapOf<String, Int>()
    private val tacticalIds = mutableMapOf<Int, Int>()
    private val streams = IntArray(12)
    private var streamSlot = 0
    private var musicScene = musicSceneFor(false, false, false, 0, false)
    private var dronePlayer: MediaPlayer? = null
    private var pulsePlayer: MediaPlayer? = null
    private var droneGain = 0f
    private var pulseGain = 0f
    private var duckGain = 1f
    private var currentGain = 0f
    private var previousStartGain = 0f
    private var mixUpdatedAt = 0L
    private var musicPlayer: MediaPlayer? = null
    private var previousPlayer: MediaPlayer? = null
    private var currentTrack = 0
    private var fadeStartedAt = 0L
    private var duckUntil = 0L
    private var narrationPlayer: MediaPlayer? = null
    private var narrationKey: String? = null
    private var narrationShouldResume = false
    private val bedGeneration = AtomicInteger(0)
    private val droneGeneration = AtomicInteger(0)
    private val pulseGeneration = AtomicInteger(0)
    private val narrationGeneration = AtomicInteger(0)
    private var pendingBedTrack = 0
    private var droneLoading = false
    private var pulseLoading = false
    var onNarrationStateChanged: (NarrationPlaybackState) -> Unit = {}
    var narrationEnabled = true
        private set
    private val narrationTick = object : Runnable {
        override fun run() {
            val player = narrationPlayer ?: return
            runCatching {
                onNarrationStateChanged(NarrationPlaybackState(narrationKey, player.currentPosition, player.duration, player.isPlaying))
                if (player.isPlaying) handler.postDelayed(this, 50)
            }
        }
    }
    private var hasFocus = false
    private var focusSuspended = false
    @Volatile
    private var released = false

    var soundEffectsEnabled = true
        private set
    var musicAmbienceEnabled = true
        private set
    var isInForeground = false
        private set

    private val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(musicAttributes)
        .setOnAudioFocusChangeListener({ change ->
            when (change) {
                AudioManager.AUDIOFOCUS_GAIN -> {
                    hasFocus = true
                    focusSuspended = false
                    syncAmbiencePlayback()
                    resumeNarration()
                }
                AudioManager.AUDIOFOCUS_LOSS, AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
                AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                    hasFocus = false
                    focusSuspended = true
                    pauseAll()
                }
            }
        }, handler).build()

    private val mixTick = object : Runnable {
        override fun run() {
            if (released || !isInForeground || !hasFocus || !musicAmbienceEnabled) return
            val now = SystemClock.uptimeMillis()
            val delta = (now - mixUpdatedAt).coerceIn(1L, 50L) / MUSIC_FADE_MS
            mixUpdatedAt = now
            val fade = ((now - fadeStartedAt) / MUSIC_FADE_MS).coerceIn(0f, 1f)
            val duck = musicDuck(narrationPlayer?.isPlaying == true, now < duckUntil)
            duckGain = approach(duckGain, duck, delta * if (duck < duckGain) 6f else 1.8f)
            val droneTarget = if (dronePlayer != null) musicScene.drone else 0f
            val pulseTarget = if (pulsePlayer != null && musicScene.pulse) .29f else 0f
            droneGain = approach(droneGain, droneTarget, delta * .38f)
            pulseGain = approach(pulseGain, pulseTarget, delta * .44f)
            currentGain = approach(currentGain, musicScene.volume * fade, delta)
            runCatching {
                musicPlayer?.mixVolume(currentGain * duckGain)
                previousPlayer?.mixVolume(previousStartGain * (1f - fade) * duckGain)
                dronePlayer?.mixVolume(droneGain * duckGain)
                pulsePlayer?.mixVolume(pulseGain * duckGain)
                if (fade >= 1f) releasePrevious()
                if (droneTarget == 0f && droneGain == 0f) { dronePlayer?.release(); dronePlayer = null }
                if (pulseTarget == 0f && pulseGain == 0f) { pulsePlayer?.release(); pulsePlayer = null }
            }
            if (fade < 1f || currentGain != musicScene.volume || duckGain != duck || now < duckUntil ||
                droneGain != droneTarget || pulseGain != pulseTarget) handler.postDelayed(this, 20)

        }
    }

    init {
        loadSoundPoolAsync()
    }

    private fun loadSoundPoolAsync() {
        audioScope.launch {
            if (released || !isActive) return@launch
            var pool: SoundPool? = null
            try {
                val created = SoundPool.Builder().setMaxStreams(6).setAudioAttributes(
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
                ).build()
                pool = created
                created.setOnLoadCompleteListener { _, sampleId, status ->
                    if (status == 0 && !released) loadedSoundIds.add(sampleId)
                }
                val cueResources = mapOf(
                    PlaybackSoundCue.SELECT to R.raw.sfx_select,
                    PlaybackSoundCue.CONFIRM to R.raw.sfx_confirm,
                    PlaybackSoundCue.DRAW to R.raw.sfx_draw,
                    PlaybackSoundCue.MERGE to R.raw.sfx_merge,
                    PlaybackSoundCue.BRIDGE to R.raw.sfx_bridge,
                    PlaybackSoundCue.PROMOTE to R.raw.sfx_promote,
                    PlaybackSoundCue.ATTACK to R.raw.sfx_attack,
                    PlaybackSoundCue.ENEMY_HIT to R.raw.sfx_enemy_hit,
                    PlaybackSoundCue.DEFENSE to R.raw.sfx_defense,
                    PlaybackSoundCue.CONTROL to R.raw.sfx_control,
                    PlaybackSoundCue.ULTIMATE_RESONANCE to R.raw.sfx_ultimate,
                    PlaybackSoundCue.PHASE_2 to R.raw.sfx_phase_2,
                    PlaybackSoundCue.VICTORY to R.raw.sfx_victory,
                    PlaybackSoundCue.DEFEAT to R.raw.sfx_defeat
                )
                val loadedCues = HashMap<PlaybackSoundCue, Int>(cueResources.size)
                for ((cue, resource) in cueResources) {
                    if (released || !isActive) {
                        runCatching { created.release() }
                        return@launch
                    }
                    loadedCues[cue] = created.load(appContext, resource, 1)
                }
                val tacticalResources = intArrayOf(
                    R.raw.sfx_e3_rhen_cut, R.raw.sfx_e3_ilsa_cut, R.raw.sfx_e3_crystal_hit,
                    R.raw.sfx_e3_coop, R.raw.sfx_e3_rank, R.raw.sfx_e3_mark
                )
                val loadedTactical = HashMap<Int, Int>(tacticalResources.size + 1)
                loadedTactical[R.raw.sfx_attack] = loadedCues.getValue(PlaybackSoundCue.ATTACK)
                for (resource in tacticalResources) {
                    if (released || !isActive) {
                        runCatching { created.release() }
                        return@launch
                    }
                    loadedTactical[resource] = created.load(appContext, resource, 1)
                }
                val namedResources = mapOf(
                    "sfx_juizo_charge" to R.raw.sfx_juizo_charge,
                    "sfx_boss_heavy_hit" to R.raw.sfx_boss_heavy_hit,
                    "sfx_boss_intro_boom" to R.raw.sfx_boss_intro_boom,
                    "sfx_boss_fall" to R.raw.sfx_boss_fall,
                    "sfx_stone_slam" to R.raw.sfx_stone_slam,
                    "sfx_wolf_snarl" to R.raw.sfx_wolf_snarl
                )
                val loadedNamed = HashMap<String, Int>(namedResources.size)
                for ((name, resource) in namedResources) {
                    if (released || !isActive) {
                        runCatching { created.release() }
                        return@launch
                    }
                    loadedNamed[name] = created.load(appContext, resource, 1)
                }
                if (released || !isActive) {
                    runCatching { created.release() }
                    return@launch
                }
                postToMain(onDropped = { runCatching { created.release() } }) {
                    if (released) {
                        runCatching { created.release() }
                        return@postToMain
                    }
                    soundPool = created
                    cueToSoundId.putAll(loadedCues)
                    tacticalIds.putAll(loadedTactical)
                    namedToSoundId.putAll(loadedNamed)
                }
            } catch (e: CancellationException) {
                runCatching { pool?.release() }
                throw e
            } catch (t: Throwable) {
                runCatching { pool?.release() }
                Log.w("RessonanciaAudio", "Efeitos indisponíveis", t)
            }
        }
    }

    private fun postToMain(onDropped: () -> Unit = {}, block: () -> Unit) {
        if (!handler.post(block)) onDropped()
    }

    internal fun setMusicScene(scene: MusicScene) {
        if (scene == musicScene) return
        musicScene = scene
        syncAmbiencePlayback()
    }

    private fun approach(value: Float, target: Float, amount: Float): Float =
        if (abs(target - value) <= amount) target else value + if (target > value) amount else -amount

    private fun MediaPlayer.mixVolume(volume: Float) = setVolume(volume, volume)

    private fun requestMix() {
        if (released) return
        handler.removeCallbacks(mixTick)
        handler.post(mixTick)
    }

    private fun preparePlayer(resource: Int, attributes: AudioAttributes, looping: Boolean, volume: Float): MediaPlayer? {
        if (resource == 0) return null
        var player: MediaPlayer? = null
        return try {
            val afd = appContext.resources.openRawResourceFd(resource) ?: return null
            afd.use { descriptor ->
                val created = MediaPlayer()
                player = created
                created.setAudioAttributes(attributes)
                created.setDataSource(descriptor.fileDescriptor, descriptor.startOffset, descriptor.length)
                created.isLooping = looping
                created.prepare()
                created.setVolume(volume, volume)
                created
            }
        } catch (e: CancellationException) {
            runCatching { player?.release() }
            throw e
        } catch (t: Throwable) {
            runCatching { player?.release() }
            val message = if (looping) "Faixa indisponível" else "Narração indisponível"
            Log.w("RessonanciaAudio", message, t)
            null
        }
    }

    private fun ensureFocus(): Boolean {
        if (released || !isInForeground || (!soundEffectsEnabled && !musicAmbienceEnabled && !narrationEnabled)) return false
        if (hasFocus) return true
        if (focusSuspended) return false
        hasFocus = audioManager == null || audioManager.requestAudioFocus(focusRequest) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        return hasFocus
    }

    fun updatePreferences(sfxEnabled: Boolean, musicEnabled: Boolean, voiceEnabled: Boolean = true) {
        val wasSilent = !soundEffectsEnabled && !musicAmbienceEnabled && !narrationEnabled
        soundEffectsEnabled = sfxEnabled
        musicAmbienceEnabled = musicEnabled
        narrationEnabled = voiceEnabled
        if (!voiceEnabled) stopNarration()
        if (!sfxEnabled) stopTactical()
        if (wasSilent && (sfxEnabled || musicEnabled || voiceEnabled)) focusSuspended = false
        if (!sfxEnabled && !musicEnabled && !voiceEnabled) abandonFocus()
        syncAmbiencePlayback()
    }

    fun onAppForegrounded() {
        if (released) return
        isInForeground = true
        focusSuspended = false
        syncAmbiencePlayback()
        if (narrationShouldResume) ensureFocus()
        resumeNarration()
    }

    fun onAppBackgrounded() {
        isInForeground = false
        pauseAll()
        abandonFocus()
    }

    private fun playSample(soundId: Int?, volume: Float, priority: Int, rate: Float): Boolean {
        if (!soundEffectsEnabled || soundId == null || soundId !in loadedSoundIds || !ensureFocus()) return false
        val stream = runCatching { soundPool?.play(soundId, volume, volume, priority, 0, rate) ?: 0 }.getOrDefault(0)
        if (stream == 0) return false
        streams[streamSlot] = stream
        streamSlot = (streamSlot + 1) % streams.size
        return true
    }

    internal fun stopTactical() {
        val pool = soundPool ?: return
        for (i in streams.indices) {
            if (streams[i] != 0) runCatching { pool.stop(streams[i]) }
            streams[i] = 0
        }
    }

    internal fun playTactical(sound: BattleSound): Boolean {
        val sample = tacticalSample(sound)
        val played = playSample(tacticalIds[sample.resource], sample.volume, sample.priority, sample.rate)
        if (played && sound.kind == BattleSoundKind.RANK_UP && sound.signature == BattleSignature.DUET) {
            playSample(tacticalIds[R.raw.sfx_e3_coop], .28f, sample.priority, .98f)
        }
        return played
    }

    fun playNamed(name: String) {
        val volume = when (name) { "sfx_wolf_snarl" -> .65f; "sfx_stone_slam" -> .74f; else -> .83f }
        if (playSample(namedToSoundId[name], volume, 4, 1f)) {
            duckUntil = SystemClock.uptimeMillis() + if (name == "sfx_boss_intro_boom" || name == "sfx_boss_fall") 720 else 360
            requestMix()
        }
    }

    fun playCue(cue: PlaybackSoundCue) {
        if (cue == PlaybackSoundCue.PHASE_2 && musicScene.drone > 0f) {
            setMusicScene(musicScene.copy(drone = .25f))
        }
        val stinger = cue == PlaybackSoundCue.VICTORY || cue == PlaybackSoundCue.DEFEAT
        val priority = when (cue) {
            PlaybackSoundCue.SELECT, PlaybackSoundCue.CONFIRM, PlaybackSoundCue.DRAW -> 1
            PlaybackSoundCue.ULTIMATE_RESONANCE, PlaybackSoundCue.PHASE_2,
            PlaybackSoundCue.VICTORY, PlaybackSoundCue.DEFEAT -> 5
            else -> 2
        }
        val volume = when {
            priority == 1 -> .48f
            priority == 5 -> .85f
            else -> .68f
        }
        if (playSample(cueToSoundId[cue], volume, priority, 1f) && (stinger || priority == 5)) {
            duckUntil = SystemClock.uptimeMillis() + if (stinger) 1000 else 470
            requestMix()
        }
    }

    fun playNarration(key: String, resource: Int, restart: Boolean = false) {
        if (released || !narrationEnabled || !ensureFocus()) return
        if (narrationKey == key && !restart) {
            if (narrationPlayer != null) {
                if (narrationPlayer?.isPlaying == true) { narrationShouldResume = false; pauseNarration(false) }
                else { narrationShouldResume = true; resumeNarration() }
            }
            return
        }
        stopNarration()
        val generation = narrationGeneration.incrementAndGet()
        narrationKey = key
        narrationShouldResume = true
        audioScope.launch {
            if (released || !isActive || narrationGeneration.get() != generation) return@launch
            val player = preparePlayer(resource, speechAttributes, looping = false, volume = .94f)
            if (released || !isActive || narrationGeneration.get() != generation) {
                runCatching { player?.release() }
                return@launch
            }
            postToMain(onDropped = { runCatching { player?.release() } }) {
                if (released || narrationGeneration.get() != generation || !narrationEnabled || !isInForeground || !hasFocus) {
                    runCatching { player?.release() }
                    return@postToMain
                }
                if (player == null) {
                    if (narrationKey == key && narrationPlayer == null) {
                        narrationKey = null
                        narrationShouldResume = false
                        onNarrationStateChanged(NarrationPlaybackState())
                    }
                    return@postToMain
                }
                runCatching {
                    narrationPlayer = player
                    narrationKey = key
                    narrationShouldResume = true
                    player.setOnCompletionListener {
                        if (player !== narrationPlayer) return@setOnCompletionListener
                        narrationShouldResume = false
                        onNarrationStateChanged(NarrationPlaybackState(key, it.duration, it.duration, false))
                        handler.removeCallbacks(narrationTick)
                        requestMix()
                    }
                    player.start()
                    handler.removeCallbacks(narrationTick)
                    handler.post(narrationTick)
                    requestMix()
                }.onFailure {
                    Log.w("RessonanciaAudio", "Narração indisponível", it)
                    runCatching { player.release() }
                    if (narrationPlayer === player) narrationPlayer = null
                    narrationKey = null
                    narrationShouldResume = false
                    onNarrationStateChanged(NarrationPlaybackState())
                }
            }
        }
    }

    private fun pauseNarration(rememberResume: Boolean) {
        narrationGeneration.incrementAndGet()
        if (narrationPlayer == null) {
            narrationKey = null
            narrationShouldResume = false
        }
        runCatching {
            narrationPlayer?.let { player ->
                if (player.isPlaying) {
                    if (rememberResume) narrationShouldResume = true
                    player.pause()
                }
                handler.removeCallbacks(narrationTick)
                onNarrationStateChanged(NarrationPlaybackState(narrationKey, player.currentPosition, player.duration, false))
            }
        }
        requestMix()
    }

    private fun resumeNarration() {
        if (released || !narrationEnabled || !isInForeground || !hasFocus || !narrationShouldResume) return
        runCatching {
            narrationPlayer?.let { player ->
                if (!player.isPlaying) player.start()
                handler.removeCallbacks(narrationTick)
                handler.post(narrationTick)
                requestMix()
            }
        }
    }

    fun stopNarration() {
        narrationGeneration.incrementAndGet()
        handler.removeCallbacks(narrationTick)
        narrationShouldResume = false
        runCatching { narrationPlayer?.release() }
        narrationPlayer = null
        narrationKey = null
        onNarrationStateChanged(NarrationPlaybackState())
        requestMix()
    }

    fun syncAmbiencePlayback() {
        if (released) return
        if (!musicAmbienceEnabled || !ensureFocus()) {
            pauseMusic()
            return
        }
        runCatching {
            if (musicScene.bed != currentTrack || musicPlayer == null) {
                if (pendingBedTrack != musicScene.bed) {
                    loadBedAsync()
                }
            } else if (pendingBedTrack != 0) {
                bedGeneration.incrementAndGet()
                pendingBedTrack = 0
            }
            musicPlayer?.let { if (!it.isPlaying) it.start() }
            previousPlayer?.let { if (!it.isPlaying) it.start() }
            if (musicScene.drone > 0f) {
                if (dronePlayer == null && !droneLoading) loadDroneAsync()
            } else if (droneLoading) {
                droneGeneration.incrementAndGet()
                droneLoading = false
            }
            maybeStartPulse()
            requestMix()
        }.onFailure { Log.w("RessonanciaAudio", "Trilha indisponível", it) }
    }

    private fun loadBedAsync() {
        val sceneSnapshot = musicScene
        val currentSnapshot = currentTrack
        val generation = bedGeneration.incrementAndGet()
        pendingBedTrack = sceneSnapshot.bed
        audioScope.launch {
            if (released || !isActive || bedGeneration.get() != generation) return@launch
            var loaded: MediaPlayer? = null
            val track = availableMusic(sceneSnapshot, currentSnapshot) { resource ->
                if (released || !isActive || bedGeneration.get() != generation) return@availableMusic false
                loaded = preparePlayer(resource, musicAttributes, looping = true, volume = 0f)
                loaded != null
            }
            val next = loaded
            if (released || !isActive || bedGeneration.get() != generation) {
                runCatching { next?.release() }
                return@launch
            }
            postToMain(onDropped = { runCatching { next?.release() } }) {
                if (bedGeneration.get() == generation) pendingBedTrack = 0
                if (released || bedGeneration.get() != generation || !musicAmbienceEnabled || !isInForeground || !hasFocus) {
                    runCatching { next?.release() }
                    return@postToMain
                }
                if (next != null && (track != currentTrack || musicPlayer == null)) {
                    runCatching {
                        releasePrevious()
                        previousPlayer = musicPlayer
                        previousStartGain = currentGain
                        musicPlayer = next
                        currentTrack = track
                        currentGain = 0f
                        fadeStartedAt = SystemClock.uptimeMillis()
                        musicPlayer?.let { if (!it.isPlaying) it.start() }
                        previousPlayer?.let { if (!it.isPlaying) it.start() }
                        maybeStartPulse()
                        requestMix()
                    }.onFailure {
                        Log.w("RessonanciaAudio", "Trilha indisponível", it)
                        runCatching { next.release() }
                        if (musicPlayer === next) musicPlayer = null
                    }
                } else {
                    runCatching { next?.release() }
                }
            }
        }
    }

    private fun loadDroneAsync() {
        val generation = droneGeneration.incrementAndGet()
        droneLoading = true
        audioScope.launch {
            if (released || !isActive || droneGeneration.get() != generation) return@launch
            val player = preparePlayer(R.raw.music_boss_drone, musicAttributes, looping = true, volume = 0f)
            if (released || !isActive || droneGeneration.get() != generation) {
                runCatching { player?.release() }
                return@launch
            }
            postToMain(onDropped = { runCatching { player?.release() } }) {
                if (droneGeneration.get() == generation) droneLoading = false
                if (released || droneGeneration.get() != generation || !musicAmbienceEnabled || !isInForeground || !hasFocus || musicScene.drone <= 0f || dronePlayer != null) {
                    runCatching { player?.release() }
                    return@postToMain
                }
                if (player != null) {
                    dronePlayer = player
                    runCatching { player.start() }.onFailure {
                        Log.w("RessonanciaAudio", "Trilha indisponível", it)
                        runCatching { player.release() }
                        if (dronePlayer === player) dronePlayer = null
                    }
                    requestMix()
                }
            }
        }
    }

    private fun maybeStartPulse() {
        if (musicScene.pulse && currentTrack == R.raw.music_volteria_battle_loop) {
            if (pulsePlayer == null && !pulseLoading) loadPulseAsync()
        } else if (pulseLoading) {
            pulseGeneration.incrementAndGet()
            pulseLoading = false
        }
    }

    private fun loadPulseAsync() {
        val generation = pulseGeneration.incrementAndGet()
        pulseLoading = true
        audioScope.launch {
            if (released || !isActive || pulseGeneration.get() != generation) return@launch
            val player = preparePlayer(R.raw.music_volteria_pulse, musicAttributes, looping = true, volume = 0f)
            if (released || !isActive || pulseGeneration.get() != generation) {
                runCatching { player?.release() }
                return@launch
            }
            postToMain(onDropped = { runCatching { player?.release() } }) {
                if (pulseGeneration.get() == generation) pulseLoading = false
                if (released || pulseGeneration.get() != generation || !musicAmbienceEnabled || !isInForeground || !hasFocus ||
                    !musicScene.pulse || currentTrack != R.raw.music_volteria_battle_loop || pulsePlayer != null) {
                    runCatching { player?.release() }
                    return@postToMain
                }
                if (player != null) {
                    pulsePlayer = player
                    runCatching {
                        player.setOnSeekCompleteListener { p ->
                            if (!released && p === pulsePlayer && musicScene.pulse && isInForeground && hasFocus && musicAmbienceEnabled) p.start()
                        }
                        player.seekTo((musicPlayer?.currentPosition ?: 0).toLong(), MediaPlayer.SEEK_CLOSEST)
                        requestMix()
                    }.onFailure {
                        Log.w("RessonanciaAudio", "Trilha indisponível", it)
                        runCatching { player.release() }
                        if (pulsePlayer === player) pulsePlayer = null
                    }
                }
            }
        }
    }

    private fun releasePrevious() {
        previousPlayer?.release()
        previousPlayer = null
    }

    private fun pauseMusic() {
        bedGeneration.incrementAndGet()
        droneGeneration.incrementAndGet()
        pulseGeneration.incrementAndGet()
        pendingBedTrack = 0
        droneLoading = false
        pulseLoading = false
        handler.removeCallbacks(mixTick)
        runCatching { dronePlayer?.release() }
        runCatching { pulsePlayer?.release() }
        dronePlayer = null
        pulsePlayer = null
        droneGain = 0f
        pulseGain = 0f
        runCatching { musicPlayer?.let { if (it.isPlaying) it.pause() } }
        runCatching { releasePrevious() }
    }

    private fun pauseAll() {
        stopTactical()
        pauseMusic()
        pauseNarration(true)
    }

    private fun abandonFocus() {
        if (hasFocus || focusSuspended) runCatching { audioManager?.abandonAudioFocusRequest(focusRequest) }
        hasFocus = false
        focusSuspended = false
    }

    fun release() {
        if (released) return
        released = true
        bedGeneration.incrementAndGet()
        droneGeneration.incrementAndGet()
        pulseGeneration.incrementAndGet()
        narrationGeneration.incrementAndGet()
        pendingBedTrack = 0
        droneLoading = false
        pulseLoading = false
        audioScope.cancel()
        onAppBackgrounded()
        stopNarration()
        handler.removeCallbacks(mixTick)
        handler.removeCallbacks(narrationTick)
        runCatching { musicPlayer?.release() }
        musicPlayer = null
        runCatching { releasePrevious() }
        runCatching { dronePlayer?.release() }
        dronePlayer = null
        runCatching { pulsePlayer?.release() }
        pulsePlayer = null
        runCatching { soundPool?.release() }
        soundPool = null
        loadedSoundIds.clear()
        cueToSoundId.clear()
        tacticalIds.clear()
        namedToSoundId.clear()
    }

}
