package com.somnia.orbit.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.util.Log
import com.somnia.orbit.core.common.DispatcherProvider
import com.somnia.orbit.domain.model.AudioPlaybackSnapshot
import com.somnia.orbit.domain.model.CuratedSoundScenes
import com.somnia.orbit.domain.model.InteractiveChimeType
import com.somnia.orbit.domain.model.SoundChannelId
import com.somnia.orbit.domain.model.SoundChannelState
import com.somnia.orbit.domain.model.SoundScenePreset
import com.somnia.orbit.domain.repository.PreferencesRepository
import com.somnia.orbit.domain.repository.SleepSoundController
import com.somnia.orbit.service.SleepAudioService
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val LOG_TAG = "SomniaAudioEngine"
private const val SAMPLE_RATE_HZ = 44_100
private const val FRAMES_PER_BUFFER = 2048
private const val SILENT_TAIL_BUFFER_COUNT = 28

/**
 * Production [SleepSoundController] synthesizing multi-channel ambient audio over Android [AudioTrack]
 * with sleep-timer fade-out, audio-focus management, and foreground playback service coordination.
 */
class AndroidAudioEngineController(
    context: Context,
    private val preferencesRepository: PreferencesRepository,
    dispatchers: DispatcherProvider
) : SleepSoundController {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(SupervisorJob() + dispatchers.default)
    private val renderer = AmbientMixRenderer(SAMPLE_RATE_HZ)

    private val _playbackState = MutableStateFlow(AudioPlaybackSnapshot())
    override val playbackState: StateFlow<AudioPlaybackSnapshot> = _playbackState.asStateFlow()

    private val engineLock = Any()
    private var audioThread: Thread? = null

    @Volatile
    private var isThreadRequested = false

    @Volatile
    private var focusMultiplier = 1f

    private var pausedByTransientFocusLoss = false
    private var timerJob: Job? = null
    private var driftAccumulatorSeconds = 0

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                focusMultiplier = 1f
                syncRendererEnvelope()
                if (pausedByTransientFocusLoss) {
                    pausedByTransientFocusLoss = false
                    play()
                }
            }
            AudioManager.AUDIOFOCUS_LOSS -> {
                pausedByTransientFocusLoss = false
                focusMultiplier = 1f
                pause()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (_playbackState.value.isPlaying) {
                    pausedByTransientFocusLoss = true
                    pauseInternal(keepServiceNotification = false)
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                focusMultiplier = 0.35f
                syncRendererEnvelope()
            }
        }
    }

    private val audioFocusRequest: AudioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        )
        .setAcceptsDelayedFocusGain(true)
        .setOnAudioFocusChangeListener(focusListener)
        .build()

    init {
        renderer.updateChannels(_playbackState.value.channels)
        syncRendererEnvelope()
    }

    override fun play() {
        val current = _playbackState.value
        val hasAnyActiveChannel = current.channels.any { it.isActive && it.volume > 0.01f }
        if (!hasAnyActiveChannel) {
            applyPreset(CuratedSoundScenes.ALL.first(), shouldAutoPlay = true)
            return
        }
        val focusOutcome = audioManager.requestAudioFocus(audioFocusRequest)
        if (focusOutcome == AudioManager.AUDIOFOCUS_REQUEST_FAILED) {
            Log.w(LOG_TAG, "Audio focus request failed; starting playback quietly without focus.")
        }
        focusMultiplier = 1f
        pausedByTransientFocusLoss = false
        _playbackState.update { it.copy(isPlaying = true) }
        syncRendererEnvelope()
        ensureAudioThreadRunning()
        SleepAudioService.startOrUpdate(
            context = appContext,
            sceneName = _playbackState.value.activeSceneName,
            remainingSeconds = _playbackState.value.timerRemainingSeconds,
            isPlaying = true
        )
        ensureTimerLoopRunning()
    }

    override fun pause() {
        pausedByTransientFocusLoss = false
        pauseInternal(keepServiceNotification = false)
        audioManager.abandonAudioFocusRequest(audioFocusRequest)
    }

    override fun togglePlayPause() {
        if (_playbackState.value.isPlaying) {
            pause()
        } else {
            play()
        }
    }

    override fun toggleChannel(channelId: SoundChannelId) {
        val updatedChannels = _playbackState.value.channels.map { channel ->
            if (channel.id != channelId) {
                channel
            } else {
                val nextActive = !channel.isActive
                val nextVolume = if (nextActive && channel.volume <= 0.02f) 0.50f else channel.volume
                channel.copy(isActive = nextActive, volume = nextVolume)
            }
        }
        applyUpdatedChannels(updatedChannels, sceneId = null, sceneName = "自由星轨混音")
    }

    override fun setChannelVolume(channelId: SoundChannelId, volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        val updatedChannels = _playbackState.value.channels.map { channel ->
            if (channel.id == channelId) {
                channel.copy(volume = clamped, isActive = clamped > 0.01f)
            } else {
                channel
            }
        }
        applyUpdatedChannels(updatedChannels, sceneId = null, sceneName = "自由星轨混音")
    }

    override fun setChannelPan(channelId: SoundChannelId, pan: Float) {
        val clamped = pan.coerceIn(-1f, 1f)
        val updatedChannels = _playbackState.value.channels.map { channel ->
            if (channel.id == channelId) channel.copy(pan = clamped) else channel
        }
        applyUpdatedChannels(updatedChannels, sceneId = _playbackState.value.activeSceneId, sceneName = _playbackState.value.activeSceneName)
    }

    override fun setMasterVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        _playbackState.update { it.copy(masterVolume = clamped) }
        syncRendererEnvelope()
    }

    override fun applyPreset(preset: SoundScenePreset, shouldAutoPlay: Boolean) {
        val nextChannels = SoundChannelId.entries.map { channel ->
            val vol = (preset.channelVolumes[channel] ?: 0f).coerceIn(0f, 1f)
            val pan = (preset.channelPans[channel] ?: 0f).coerceIn(-1f, 1f)
            SoundChannelState(
                id = channel,
                volume = vol,
                pan = pan,
                isActive = vol > 0.01f
            )
        }
        renderer.updateChannels(nextChannels)
        _playbackState.update { state ->
            state.copy(
                activeSceneId = preset.id,
                activeSceneName = preset.name,
                channels = nextChannels
            )
        }
        if (shouldAutoPlay) {
            play()
        } else {
            syncRendererEnvelope()
        }
    }

    override fun applyInspireRandomMix() {
        val random = Random(System.currentTimeMillis())
        val weatherOrWater = SoundChannelId.entries.filter {
            it.category == com.somnia.orbit.domain.model.SoundCategory.WEATHER ||
                it.category == com.somnia.orbit.domain.model.SoundCategory.WATER
        }.random(random)
        val cozy = SoundChannelId.entries.filter {
            it.category == com.somnia.orbit.domain.model.SoundCategory.COZY
        }.random(random)
        val tonal = SoundChannelId.entries.filter {
            it.category == com.somnia.orbit.domain.model.SoundCategory.TONAL
        }.random(random)

        val picked = mutableListOf(weatherOrWater, cozy, tonal)
        if (random.nextBoolean()) {
            val extra = SoundChannelId.entries.filterNot { it in picked }.random(random)
            picked.add(extra)
        }
        val volumes = picked.associateWith { channel ->
            when (channel) {
                SoundChannelId.BINAURAL_DELTA -> 0.34f + random.nextFloat() * 0.14f
                SoundChannelId.DISTANT_THUNDER -> 0.28f + random.nextFloat() * 0.22f
                else -> 0.40f + random.nextFloat() * 0.38f
            }
        }
        val pans = picked.associateWith { (random.nextFloat() - 0.5f) * 0.7f }
        applyPreset(
            SoundScenePreset(
                id = "random_inspire",
                name = "星际灵感混音",
                subtitle = picked.joinToString(" · ") { it.title },
                badge = "灵感组合",
                accentHex = 0xFF5CE1E6,
                channelVolumes = volumes,
                channelPans = pans
            ),
            shouldAutoPlay = true
        )
    }

    override fun setSleepTimer(durationMinutes: Int?, fadeOutSeconds: Int?) {
        val nextFade = fadeOutSeconds?.coerceIn(10, 300) ?: _playbackState.value.fadeOutDurationSeconds
        val totalSeconds = durationMinutes?.coerceIn(1, 240)?.times(60)
        _playbackState.update { state ->
            state.copy(
                timerRemainingSeconds = totalSeconds,
                timerTotalSeconds = totalSeconds,
                fadeOutDurationSeconds = nextFade
            )
        }
        syncRendererEnvelope()
        if (_playbackState.value.isPlaying) {
            SleepAudioService.startOrUpdate(
                context = appContext,
                sceneName = _playbackState.value.activeSceneName,
                remainingSeconds = totalSeconds,
                isPlaying = true
            )
            ensureTimerLoopRunning()
        }
    }

    override fun setFadeOutDuration(seconds: Int) {
        _playbackState.update { it.copy(fadeOutDurationSeconds = seconds.coerceIn(10, 300)) }
        syncRendererEnvelope()
    }

    override fun playInteractiveChime(type: InteractiveChimeType, normalizedPitch: Float) {
        renderer.triggerChime(type, normalizedPitch)
        ensureAudioThreadRunning()
    }

    override fun release() {
        timerJob?.cancel()
        pauseInternal(keepServiceNotification = false)
        isThreadRequested = false
        audioManager.abandonAudioFocusRequest(audioFocusRequest)
        scope.cancel()
    }

    private fun pauseInternal(keepServiceNotification: Boolean) {
        _playbackState.update { state ->
            state.copy(
                isPlaying = false,
                rmsEnergy = 0f,
                spectrumBands = List(16) { 0f }
            )
        }
        syncRendererEnvelope()
        if (!keepServiceNotification) {
            SleepAudioService.stopService(appContext)
        }
    }

    private fun applyUpdatedChannels(
        updatedChannels: List<SoundChannelState>,
        sceneId: String?,
        sceneName: String
    ) {
        renderer.updateChannels(updatedChannels)
        _playbackState.update { state ->
            state.copy(
                activeSceneId = sceneId,
                activeSceneName = sceneName,
                channels = updatedChannels
            )
        }
        if (_playbackState.value.isPlaying && updatedChannels.none { it.isActive }) {
            pause()
        } else {
            syncRendererEnvelope()
        }
    }

    private fun syncRendererEnvelope() {
        val snapshot = _playbackState.value
        val fadeMultiplier = SleepTimerFadeCalculator.computeFadeMultiplier(
            remainingSeconds = snapshot.timerRemainingSeconds,
            fadeOutDurationSeconds = snapshot.fadeOutDurationSeconds
        )
        renderer.updatePlaybackEnvelope(
            isAmbientPlaying = snapshot.isPlaying,
            masterVolume = snapshot.masterVolume * focusMultiplier,
            timerFadeMultiplier = fadeMultiplier
        )
    }

    private fun ensureTimerLoopRunning() {
        if (timerJob?.isActive == true) return
        timerJob = scope.launch {
            while (isActive) {
                delay(1000L)
                val snapshot = _playbackState.value
                if (!snapshot.isPlaying) {
                    break
                }
                driftAccumulatorSeconds++
                if (driftAccumulatorSeconds >= 60) {
                    driftAccumulatorSeconds = 0
                    try {
                        preferencesRepository.addDriftMinutes(1)
                    } catch (exception: Exception) {
                        Log.w(LOG_TAG, "Unable to record drift minute.", exception)
                    }
                }
                val currentRemaining = snapshot.timerRemainingSeconds
                if (currentRemaining != null) {
                    val nextRemaining = (currentRemaining - 1).coerceAtLeast(0)
                    _playbackState.update { it.copy(timerRemainingSeconds = nextRemaining) }
                    syncRendererEnvelope()
                    if (nextRemaining % 15 == 0 || nextRemaining <= 10) {
                        SleepAudioService.startOrUpdate(
                            context = appContext,
                            sceneName = _playbackState.value.activeSceneName,
                            remainingSeconds = nextRemaining,
                            isPlaying = true
                        )
                    }
                    if (nextRemaining <= 0) {
                        _playbackState.update {
                            it.copy(timerRemainingSeconds = null, timerTotalSeconds = null)
                        }
                        pause()
                        break
                    }
                }
            }
        }
    }

    private fun ensureAudioThreadRunning() {
        synchronized(engineLock) {
            if (isThreadRequested && audioThread?.isAlive == true) return
            isThreadRequested = true
            audioThread = Thread(::runAudioLoop, "SomniaAudioThread").apply {
                priority = Thread.MAX_PRIORITY - 1
                isDaemon = true
                start()
            }
        }
    }

    private fun runAudioLoop() {
        val minBufferBytes = AudioTrack.getMinBufferSize(
            SAMPLE_RATE_HZ,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(FRAMES_PER_BUFFER * 4)

        val pcmBuffer = ShortArray(FRAMES_PER_BUFFER * 2)
        var track: AudioTrack? = null
        try {
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(SAMPLE_RATE_HZ)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(minBufferBytes * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            track.play()
            var silentTailBuffers = 0

            while (isThreadRequested) {
                val metrics = renderer.renderBuffer(pcmBuffer, FRAMES_PER_BUFFER)
                val written = track.write(pcmBuffer, 0, pcmBuffer.size)
                if (written < 0) {
                    Log.w(LOG_TAG, "AudioTrack write error code: $written")
                    break
                }

                val isAmbientPlaying = _playbackState.value.isPlaying
                if (isAmbientPlaying) {
                    silentTailBuffers = 0
                    _playbackState.update { state ->
                        if (!state.isPlaying) state else state.copy(
                            rmsEnergy = metrics.rmsEnergy,
                            spectrumBands = metrics.spectrumBands
                        )
                    }
                } else {
                    val chimesActive = metrics.hadChimeAudio || renderer.hasPendingChimes()
                    silentTailBuffers = if (chimesActive) 0 else silentTailBuffers + 1
                    if (silentTailBuffers >= SILENT_TAIL_BUFFER_COUNT) {
                        break
                    }
                }
            }
        } catch (exception: IllegalStateException) {
            Log.e(LOG_TAG, "AudioTrack state failure during render loop.", exception)
        } catch (exception: SecurityException) {
            Log.e(LOG_TAG, "Audio permission denied during playback.", exception)
        } finally {
            synchronized(engineLock) {
                isThreadRequested = false
                audioThread = null
            }
            safeReleaseTrack(track)
        }
    }

    private fun safeReleaseTrack(track: AudioTrack?) {
        if (track == null) return
        try {
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                track.pause()
            }
            track.flush()
            track.release()
        } catch (exception: IllegalStateException) {
            Log.w(LOG_TAG, "Ignored AudioTrack release warning.", exception)
        }
    }
}
