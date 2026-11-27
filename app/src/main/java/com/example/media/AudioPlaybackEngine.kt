package com.example.media

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.domain.model.AudioConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

class AudioPlaybackEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var mainPlayer: ExoPlayer? = null
    private var bgMusicPlayer: ExoPlayer? = null
    private var previewPlayer: ExoPlayer? = null

    private var currentMainUri: String? = null
    private var currentBgUri: String? = null
    private var currentAudioConfig: AudioConfig = AudioConfig()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _previewPlayingId = MutableStateFlow<String?>(null)
    val previewPlayingId: StateFlow<String?> = _previewPlayingId.asStateFlow()

    private val _playbackError = MutableStateFlow<String?>(null)
    val playbackError: StateFlow<String?> = _playbackError.asStateFlow()

    private var tickerJob: Job? = null

    fun clearPlaybackError() {
        _playbackError.value = null
    }

    private fun resolveEffectiveMainUri(config: AudioConfig): Uri? {
        val localPath = config.localCachePath
        if (!localPath.isNullOrBlank()) {
            val file = File(localPath)
            if (file.exists() && file.length() > 1024L) {
                return Uri.fromFile(file)
            }
        }
        val remote = config.audioUri
        return if (!remote.isNullOrBlank()) Uri.parse(remote) else null
    }

    private fun ensureMainPlayer(): ExoPlayer {
        return mainPlayer ?: ExoPlayer.Builder(context).build().apply {
            addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        stopStudioPlayback()
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    _isPlaying.value = false
                    tickerJob?.cancel()
                    _playbackError.value = "تعذر تشغيل التلاوة — تحقق من الاتصال بالإنترنت أو قم بتنزيل المقطع"
                }
            })
            mainPlayer = this
        }
    }

    private fun ensureBgPlayer(): ExoPlayer {
        return bgMusicPlayer ?: ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ALL
            bgMusicPlayer = this
        }
    }

    fun syncAudioConfig(config: AudioConfig) {
        currentAudioConfig = config
        val effectiveUri = resolveEffectiveMainUri(config)
        val effectiveUriStr = effectiveUri?.toString()
        if (effectiveUriStr != currentMainUri) {
            currentMainUri = effectiveUriStr
            val player = ensureMainPlayer()
            if (effectiveUri != null) {
                player.setMediaItem(MediaItem.fromUri(effectiveUri))
                player.prepare()
                player.seekTo(config.trimStartMs.coerceAtLeast(0L))
            } else {
                player.clearMediaItems()
            }
        }
        if (config.bgMusicUri != currentBgUri) {
            currentBgUri = config.bgMusicUri
            val bg = ensureBgPlayer()
            if (!config.bgMusicUri.isNullOrBlank()) {
                bg.setMediaItem(MediaItem.fromUri(Uri.parse(config.bgMusicUri)))
                bg.prepare()
            } else {
                bg.clearMediaItems()
            }
        }
        applyEnvelopeVolumes(_positionMs.value)
    }

    fun playStudio(config: AudioConfig, startFromMs: Long? = null) {
        stopReciterPreview()
        syncAudioConfig(config)
        val startPos = (startFromMs ?: _positionMs.value)
            .coerceIn(config.trimStartMs, config.trimEndMs.coerceAtLeast(config.trimStartMs + 500L))
        _positionMs.value = startPos

        val effectiveUri = resolveEffectiveMainUri(config)
        if (effectiveUri != null) {
            val mp = ensureMainPlayer()
            mp.seekTo(startPos)
            mp.playWhenReady = true
        }
        if (!config.bgMusicUri.isNullOrBlank()) {
            val bg = ensureBgPlayer()
            bg.seekTo((startPos - config.trimStartMs).coerceAtLeast(0L))
            bg.playWhenReady = true
        }

        _isPlaying.value = true
        startTicker()
    }

    fun pauseStudio() {
        mainPlayer?.pause()
        bgMusicPlayer?.pause()
        _isPlaying.value = false
        tickerJob?.cancel()
    }

    fun stopStudioPlayback() {
        mainPlayer?.pause()
        bgMusicPlayer?.pause()
        val resetPos = currentAudioConfig.trimStartMs
        mainPlayer?.seekTo(resetPos)
        bgMusicPlayer?.seekTo(0L)
        _positionMs.value = resetPos
        _isPlaying.value = false
        tickerJob?.cancel()
    }

    fun seekTo(positionMs: Long) {
        val clamped = positionMs.coerceIn(
            currentAudioConfig.trimStartMs,
            currentAudioConfig.trimEndMs.coerceAtLeast(currentAudioConfig.trimStartMs + 500L)
        )
        _positionMs.value = clamped
        if (resolveEffectiveMainUri(currentAudioConfig) != null) {
            mainPlayer?.seekTo(clamped)
        }
        if (!currentAudioConfig.bgMusicUri.isNullOrBlank()) {
            bgMusicPlayer?.seekTo((clamped - currentAudioConfig.trimStartMs).coerceAtLeast(0L))
        }
        applyEnvelopeVolumes(clamped)
    }

    fun previewReciterAudio(previewKey: String, uriString: String) {
        if (_previewPlayingId.value == previewKey) {
            stopReciterPreview()
            return
        }
        pauseStudio()
        stopReciterPreview()
        val player = previewPlayer ?: ExoPlayer.Builder(context).build().apply {
            addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        _previewPlayingId.value = null
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    _previewPlayingId.value = null
                    _playbackError.value = "تعذر تشغيل المعاينة — تحقق من الاتصال بالإنترنت أو قم بتنزيل التلاوة"
                }
            })
            previewPlayer = this
        }
        val mediaUri = if (uriString.startsWith("/")) {
            Uri.fromFile(File(uriString))
        } else {
            Uri.parse(uriString)
        }
        player.setMediaItem(MediaItem.fromUri(mediaUri))
        player.prepare()
        player.playWhenReady = true
        _previewPlayingId.value = previewKey
    }

    fun stopReciterPreview() {
        previewPlayer?.pause()
        previewPlayer?.clearMediaItems()
        _previewPlayingId.value = null
    }

    fun onAppBackgrounded() {
        if (_isPlaying.value) pauseStudio()
        if (_previewPlayingId.value != null) stopReciterPreview()
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            var lastTick = System.currentTimeMillis()
            while (isActive && _isPlaying.value) {
                val cfg = currentAudioConfig
                val endMs = cfg.trimEndMs.coerceAtLeast(cfg.trimStartMs + 1_000L)
                val hasMain = resolveEffectiveMainUri(cfg) != null
                val pos = if (hasMain && mainPlayer != null) {
                    mainPlayer!!.currentPosition
                } else {
                    val now = System.currentTimeMillis()
                    val delta = (now - lastTick).coerceIn(0L, 100L)
                    lastTick = now
                    _positionMs.value + delta
                }

                if (pos >= endMs) {
                    stopStudioPlayback()
                    break
                } else {
                    _positionMs.value = pos
                    applyEnvelopeVolumes(pos)
                }
                delay(33L)
            }
        }
    }

    private fun applyEnvelopeVolumes(posMs: Long) {
        val cfg = currentAudioConfig
        val start = cfg.trimStartMs
        val end = cfg.trimEndMs.coerceAtLeast(start + 1_000L)
        val elapsed = (posMs - start).coerceAtLeast(0L)
        val remaining = (end - posMs).coerceAtLeast(0L)

        val fadeInFactor = if (cfg.fadeInMs > 0L && elapsed < cfg.fadeInMs) {
            (elapsed.toFloat() / cfg.fadeInMs).coerceIn(0f, 1f)
        } else 1f

        val fadeOutFactor = if (cfg.fadeOutMs > 0L && remaining < cfg.fadeOutMs) {
            (remaining.toFloat() / cfg.fadeOutMs).coerceIn(0f, 1f)
        } else 1f

        val env = (fadeInFactor * fadeOutFactor).coerceIn(0f, 1f)
        mainPlayer?.volume = (cfg.mainVolume * env).coerceIn(0f, 1f)
        bgMusicPlayer?.volume = (cfg.bgMusicVolume * env).coerceIn(0f, 1f)
    }

    fun release() {
        tickerJob?.cancel()
        mainPlayer?.release()
        bgMusicPlayer?.release()
        previewPlayer?.release()
        mainPlayer = null
        bgMusicPlayer = null
        previewPlayer = null
    }
}
