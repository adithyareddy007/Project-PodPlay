package com.podplay.app.player

import android.content.ComponentName
import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.podplay.app.data.model.PlayerUiState
import com.podplay.app.data.model.RepeatMode
import com.podplay.app.data.model.Track
import com.podplay.app.data.providerResult
import com.podplay.app.data.ytmusic.YtMusicRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.launch

/** Maps the session's playlist and playback state to the click-wheel UI. */
@OptIn(UnstableApi::class)
class PlaybackController(
    private val context: Context,
    private val repository: YtMusicRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(PlayerUiState())
    val state = _state.asStateFlow()

    private var controller: MediaController? = null
    private var connection: Deferred<MediaController>? = null
    private var playJob: Job? = null
    private var progressJob: Job? = null

    fun connect() {
        if (controller != null || connection?.isActive == true) return
        connection = scope.async {
            val token = SessionToken(context, ComponentName(context, PodPlayMediaService::class.java))
            MediaController.Builder(context, token)
                .setListener(object : MediaController.Listener {
                    override fun onDisconnected(disconnected: MediaController) {
                        if (controller !== disconnected) return
                        controller = null
                        playJob?.cancel()
                        progressJob?.cancel()
                        _state.update {
                            PlayerUiState(
                                currentTrack = it.currentTrack,
                                errorMessage = "Player disconnected. Select to retry."
                            )
                        }
                    }
                })
                .buildAsync().await().also { connected ->
                    controller = connected
                    attachPlayerListener(connected)
                }
        }
    }

    fun playTrack(track: Track, queueContext: List<Track> = emptyList()) {
        val selected = queueContext.indexOf(track).takeIf { it >= 0 }
            ?: queueContext.indexOfFirst { it.id == track.id }
        val queue = if (selected >= 0) queueContext else listOf(track)
        playJob?.cancel()
        playJob = scope.launch {
            connect()
            val player = providerResult { controller ?: connection?.await() }.getOrNull()
            if (player == null) {
                _state.value = PlayerUiState(
                    currentTrack = track,
                    errorMessage = "Player connection failed. Select to retry."
                )
                return@launch
            }
            player.setMediaItems(queue.map(Track::toMediaItem), selected.coerceAtLeast(0), C.TIME_UNSET)
            player.prepare()
            player.play()

            if (queue.size == 1 && !track.id.startsWith("audius:")) {
                val radio = repository.fetchRadioRecommendations(track).getOrNull().orEmpty()
                if (radio.isNotEmpty() && player.mediaItemCount == 1 &&
                    player.currentMediaItem?.mediaId == track.id
                ) {
                    player.addMediaItems(radio.map(Track::toMediaItem))
                    // Preparation has to restart if the seed ended while radio was loading.
                    if (player.playbackState == Player.STATE_ENDED && player.playWhenReady) {
                        player.seekToNextMediaItem()
                    }
                }
            }
        }
    }

    fun stopPlayback() {
        playJob?.cancel()
        controller?.apply {
            stop()
            clearMediaItems()
        }
    }

    fun playFromQueue(index: Int) {
        val player = controller ?: return
        if (index !in 0 until player.mediaItemCount) return
        player.seekToDefaultPosition(index)
        if (player.playbackState == Player.STATE_IDLE) player.prepare()
        player.play()
    }

    fun togglePlayPause() {
        val player = controller
        if (player == null || player.mediaItemCount == 0) {
            _state.value.currentTrack?.let { playTrack(it) }
            return
        }
        if (player.playWhenReady && player.playbackState != Player.STATE_ENDED &&
            player.playbackState != Player.STATE_IDLE
        ) {
            player.pause()
            return
        }
        if (player.playbackState == Player.STATE_ENDED) player.seekTo(0L)
        if (player.playbackState == Player.STATE_IDLE) player.prepare()
        player.play()
    }

    fun seekToProgress(fraction: Float) {
        val player = controller ?: return
        val duration = player.duration.takeIf { it > 0 } ?: return
        player.seekTo((duration * fraction.coerceIn(0f, 1f)).toLong())
        updatePosition(player)
    }

    fun skipNext() {
        val player = controller ?: return
        if (!player.hasNextMediaItem()) return
        player.seekToNextMediaItem()
        if (player.playbackState == Player.STATE_IDLE) player.prepare()
    }

    fun skipPrevious() {
        val player = controller ?: return
        player.seekToPrevious()
        if (player.mediaItemCount > 0 && player.playbackState == Player.STATE_IDLE) player.prepare()
    }

    fun toggleShuffle() {
        controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled }
    }

    fun cycleRepeatMode() {
        val player = controller ?: return
        player.repeatMode = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    private fun attachPlayerListener(player: MediaController) {
        player.addListener(object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                syncState(player, updateQueue = events.contains(Player.EVENT_TIMELINE_CHANGED))
            }
        })
        syncState(player, updateQueue = true)
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                if (player.isPlaying) updatePosition(player)
                delay(250)
            }
        }
    }

    private fun syncState(player: Player, updateQueue: Boolean) {
        _state.update { previous ->
            val queue = if (updateQueue) {
                List(player.mediaItemCount) { player.getMediaItemAt(it).toTrack() }
            } else previous.queue
            val index = player.currentMediaItemIndex.takeIf { it in queue.indices } ?: -1
            val track = queue.getOrNull(index)
            previous.copy(
                currentTrack = track,
                queue = queue,
                currentIndex = index,
                isPlaying = player.isPlaying,
                isBuffering = player.playbackState == Player.STATE_BUFFERING,
                positionMs = if (track == null) 0L else player.currentPosition.coerceAtLeast(0L),
                durationMs = player.duration.takeIf { it > 0 } ?: track?.durationMs ?: 0L,
                repeatMode = when (player.repeatMode) {
                    Player.REPEAT_MODE_ALL -> RepeatMode.ALL
                    Player.REPEAT_MODE_ONE -> RepeatMode.ONE
                    else -> RepeatMode.OFF
                },
                isShuffleEnabled = player.shuffleModeEnabled,
                errorMessage = player.playerError?.let { "Playback failed. Select to retry or skip." },
                audioMimeType = player.currentTracks.groups.asSequence()
                    .filter { it.type == C.TRACK_TYPE_AUDIO }
                    .flatMap { group ->
                        (0 until group.length).asSequence().filter(group::isTrackSelected)
                            .map { group.getTrackFormat(it).sampleMimeType }
                    }.firstOrNull()
            )
        }
    }

    private fun updatePosition(player: Player) {
        _state.update {
            it.copy(
                positionMs = player.currentPosition.coerceAtLeast(0L),
                durationMs = player.duration.takeIf { duration -> duration > 0 } ?: it.durationMs
            )
        }
    }
}
