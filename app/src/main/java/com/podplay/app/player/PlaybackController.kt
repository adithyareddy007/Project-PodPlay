package com.podplay.app.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.podplay.app.data.local.LocalLibraryStore
import com.podplay.app.data.model.PlayerUiState
import com.podplay.app.data.model.RepeatMode
import com.podplay.app.data.model.Track
import com.podplay.app.data.ytmusic.YtMusicRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch

/**
 * Connects Compose UI to PodPlayMediaService, resolves InnerTube audio URLs,
 * and auto-populates Up Next radio recommendations.
 */
class PlaybackController(
    private val context: Context,
    private val repository: YtMusicRepository,
    private val localStore: LocalLibraryStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private var controller: MediaController? = null
    private var playJob: Job? = null
    private var progressJob: Job? = null

    fun connect() {
        if (controller != null) return
        scope.launch {
            val token = SessionToken(context, ComponentName(context, PodPlayMediaService::class.java))
            val mc = runCatching { MediaController.Builder(context, token).buildAsync().await() }.getOrNull()
                ?: return@launch
            controller = mc
            attachPlayerListener(mc)
            startProgressTicker()
        }
    }

    fun playTrack(track: Track, queueContext: List<Track> = emptyList()) {
        val queue = if (queueContext.isNotEmpty()) queueContext else listOf(track)
        val index = queue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        _state.update {
            it.copy(
                currentTrack = track,
                queue = queue,
                currentIndex = index,
                isBuffering = true,
                errorMessage = null,
                positionMs = 0L,
                durationMs = track.durationMs
            )
        }
        startPlaybackForIndex(index, fetchRadioIfSingle = queue.size <= 1)
    }

    fun stopPlayback() {
        playJob?.cancel()
        controller?.stop()
        controller?.clearMediaItems()
        _state.update { state ->
            PlayerUiState(repeatMode = state.repeatMode, isShuffleEnabled = state.isShuffleEnabled)
        }
    }

    fun playFromQueue(index: Int) {
        val queue = _state.value.queue
        if (index !in queue.indices) return
        startPlaybackForIndex(index, fetchRadioIfSingle = false)
    }

    fun togglePlayPause() {
        val mc = controller ?: return
        if (mc.isPlaying) {
            mc.pause()
        } else {
            if (mc.playbackState == Player.STATE_IDLE && _state.value.currentTrack != null) {
                startPlaybackForIndex(_state.value.currentIndex.coerceAtLeast(0), fetchRadioIfSingle = false)
            } else {
                mc.play()
            }
        }
    }

    fun seekToProgress(fraction: Float) {
        val mc = controller ?: return
        val duration = mc.duration.takeIf { it > 0 } ?: _state.value.durationMs
        if (duration <= 0L) return
        val target = (duration * fraction.coerceIn(0f, 1f)).toLong()
        mc.seekTo(target)
        _state.update { it.copy(positionMs = target) }
    }

    fun skipNext() {
        val current = _state.value
        val queue = current.queue
        if (queue.isEmpty()) return

        val nextIdx = if (current.isShuffleEnabled && queue.size > 1) {
            (queue.indices - current.currentIndex).random()
        } else if (current.currentIndex + 1 < queue.size) {
            current.currentIndex + 1
        } else if (current.repeatMode == RepeatMode.ALL) {
            0
        } else {
            return
        }
        startPlaybackForIndex(nextIdx, fetchRadioIfSingle = false)
    }

    fun skipPrevious() {
        val mc = controller
        if (mc != null && mc.currentPosition > 3500L) {
            mc.seekTo(0L)
            _state.update { it.copy(positionMs = 0L) }
            return
        }
        val current = _state.value
        if (current.queue.isEmpty()) return
        val prevIdx = (current.currentIndex - 1).coerceAtLeast(0)
        startPlaybackForIndex(prevIdx, fetchRadioIfSingle = false)
    }

    fun toggleShuffle() {
        _state.update { it.copy(isShuffleEnabled = !it.isShuffleEnabled) }
    }

    fun cycleRepeatMode() {
        _state.update {
            val next = when (it.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            it.copy(repeatMode = next)
        }
    }

    private fun startPlaybackForIndex(index: Int, fetchRadioIfSingle: Boolean) {
        val queue = _state.value.queue
        val track = queue.getOrNull(index) ?: return

        playJob?.cancel()
        playJob = scope.launch {
            _state.update {
                it.copy(
                    currentTrack = track,
                    currentIndex = index,
                    isBuffering = true,
                    errorMessage = null,
                    positionMs = 0L,
                    durationMs = track.durationMs
                )
            }
            localStore.recordPlay(track)

            if (fetchRadioIfSingle) {
                launch {
                    val radio = repository.fetchRadioRecommendations(track)
                    if (radio.isNotEmpty()) {
                        _state.update { stateNow ->
                            if (stateNow.currentTrack?.id == track.id && stateNow.queue.size <= 1) {
                                stateNow.copy(queue = listOf(track) + radio)
                            } else {
                                stateNow
                            }
                        }
                    }
                }
            }

            val resolved = repository.resolveStreamUrl(track.id)
            if (resolved == null) {
                _state.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        errorMessage = "The audio stream is unavailable. Try the video player."
                    )
                }
                return@launch
            }

            val mc = controller ?: run {
                connect()
                delay(400)
                controller
            } ?: return@launch

            val mediaItem = MediaItem.Builder()
                .setMediaId(track.id)
                .setUri(resolved.streamUrl)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(track.title)
                        .setArtist(track.artist)
                        .setAlbumTitle(track.album)
                        .setArtworkUri(track.artworkUrl?.let(Uri::parse))
                        .build()
                )
                .build()

            mc.setMediaItem(mediaItem)
            mc.prepare()
            mc.play()
            if (resolved.durationMs > 0L) {
                _state.update { it.copy(durationMs = resolved.durationMs) }
            }
        }
    }

    private fun attachPlayerListener(mc: MediaController) {
        mc.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update { it.copy(isPlaying = isPlaying) }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                _state.update {
                    it.copy(
                        isBuffering = playbackState == Player.STATE_BUFFERING,
                        durationMs = mc.duration.takeIf { d -> d > 0 } ?: it.durationMs
                    )
                }
                if (playbackState == Player.STATE_ENDED) {
                    if (_state.value.repeatMode == RepeatMode.ONE) {
                        mc.seekTo(0L)
                        mc.play()
                    } else {
                        skipNext()
                    }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                _state.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        errorMessage = error.localizedMessage ?: "Playback failed"
                    )
                }
            }
        })
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                val mc = controller
                if (mc != null && (mc.isPlaying || mc.playbackState == Player.STATE_READY)) {
                    val dur = mc.duration.takeIf { d -> d > 0 } ?: _state.value.durationMs
                    val pos = mc.currentPosition.coerceAtLeast(0L)
                    _state.update { it.copy(positionMs = pos, durationMs = dur) }
                }
                delay(250L)
            }
        }
    }
}
