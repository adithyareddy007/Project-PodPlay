@file:Suppress("DEPRECATION")
@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
package com.podplay.app.player

import android.content.Context
import android.widget.Toast
import androidx.media3.cast.CastPlayer
import androidx.media3.cast.SessionAvailabilityListener
import androidx.media3.common.*
import androidx.media3.session.MediaSession
import com.google.android.gms.cast.CastMediaControlIntent
import com.google.android.gms.cast.framework.*
import com.podplay.app.PodPlayApp
import com.podplay.app.data.ytmusic.YtMusicRepository
import kotlinx.coroutines.*

class CastOptionsProvider : OptionsProvider {
    override fun getCastOptions(context: Context): CastOptions = CastOptions.Builder()
        .setReceiverApplicationId(CastMediaControlIntent.DEFAULT_MEDIA_RECEIVER_APPLICATION_ID)
        .setCastMediaOptions(com.google.android.gms.cast.framework.media.CastMediaOptions.Builder()
            .setMediaSessionEnabled(false).build())
        .build()
    override fun getAdditionalSessionProviders(context: Context): List<SessionProvider> = emptyList()
}

internal suspend fun YtMusicRepository.remoteItem(item: MediaItem): MediaItem {
    val stream = requireNotNull(resolveStreamUrl(item.mediaId))
    require(stream.streamUrl.startsWith("https://"))
    return item.buildUpon().setUri(stream.streamUrl).setMimeType(stream.mimeType.substringBefore(';')).build()
}

/** Keep the local playlist available until the receiver confirms a remote timeline. */
internal class CastPlayback(
    private val app: PodPlayApp,
    private val session: MediaSession,
    private val switch: (Player) -> Unit
) : SessionAvailabilityListener, Player.Listener {
    private val local = session.player
    private val context = CastContext.getSharedInstance(app)
    private val remote = CastPlayer(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var transfer: Job? = null
    private var items = emptyList<MediaItem>()
    private var index = 0
    private var position = 0L
    private var resume = false
    private var active = false
    private var loaded = false
    private var lastTimeline = Timeline.EMPTY

    fun start() {
        remote.addListener(this)
        remote.setSessionAvailabilityListener(this)
        if (remote.isCastSessionAvailable) onCastSessionAvailable()
    }

    override fun onCastSessionAvailable() {
        if (active || transfer?.isActive == true) return
        transfer = scope.launch {
            try {
                val original = List(local.mediaItemCount, local::getMediaItemAt)
                val resolved = withTimeout(45000L) {
                    original.chunked(4).flatMap { batch ->
                        batch.map { async { app.repository.remoteItem(it) } }.awaitAll()
                    }
                }
                if (original != List(local.mediaItemCount, local::getMediaItemAt)) {
                    transfer = null
                    onCastSessionAvailable()
                    return@launch
                }
                items = original
                index = local.currentMediaItemIndex.coerceAtLeast(0)
                position = local.currentPosition
                resume = local.playWhenReady
                local.pause()
                active = true
                loaded = false
                lastTimeline = Timeline.EMPTY
                if (resolved.isNotEmpty()) {
                    remote.setMediaItems(resolved, index, position)
                    remote.prepare()
                    remote.playWhenReady = resume
                }
                switch(remote)
                var waiting = 0
                while (active) {
                    delay(500)
                    if (remote.playbackState == Player.STATE_READY) loaded = true
                    if (loaded && remote.mediaItemCount > 0) rememberRemote()
                    if (remote.playbackState == Player.STATE_BUFFERING || (!loaded && items.isNotEmpty())) {
                        if (++waiting >= 40) fail()
                    } else waiting = 0
                }
            } catch (timeout: TimeoutCancellationException) {
                fail()
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) { fail() }
        }
    }

    private fun rememberRemote() {
        if (lastTimeline != remote.currentTimeline) {
            lastTimeline = remote.currentTimeline
            items = List(remote.mediaItemCount) { remote.getMediaItemAt(it).toTrack().toMediaItem() }
        }
        index = remote.currentMediaItemIndex.coerceAtLeast(0)
        position = remote.currentPosition
        resume = remote.playWhenReady
    }

    override fun onEvents(player: Player, events: Player.Events) {
        if (!active || !remote.isCastSessionAvailable) return
        if (player.playbackState == Player.STATE_READY) loaded = true
        if (loaded && player.mediaItemCount > 0 && player.playerError == null) rememberRemote()
        if (active && loaded && player.playbackState == Player.STATE_IDLE && player.mediaItemCount > 0 && resume) {
            scope.launch { delay(1500); if (active && remote.playbackState == Player.STATE_IDLE && remote.mediaItemCount > 0) fail() }
        }
        if (events.contains(Player.EVENT_TIMELINE_CHANGED) && player.mediaItemCount == 0 &&
            loaded && player.playbackState == Player.STATE_IDLE && player.playerError == null) {
            items = emptyList()
        }
    }

    override fun onPlayerError(error: PlaybackException) {
        if (active) scope.launch { yield(); fail() }
    }

    private fun fail() {
        Toast.makeText(app, "CAST FAILED", Toast.LENGTH_SHORT).show()
        onCastSessionUnavailable()
        context.sessionManager.endCurrentSession(true)
    }

    override fun onCastSessionUnavailable() {
        transfer?.cancel()
        if (!active) return
        active = false
        if (items.isEmpty()) local.clearMediaItems()
        else {
            local.setMediaItems(items, index.coerceIn(items.indices), position)
            local.prepare()
            local.playWhenReady = resume
        }
        switch(local)
    }

    fun release() {
        scope.cancel()
        remote.setSessionAvailabilityListener(null)
        remote.removeListener(this)
        remote.release()
        local.release()
    }
}
