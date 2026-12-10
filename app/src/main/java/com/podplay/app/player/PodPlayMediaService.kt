package com.podplay.app.player

import android.app.PendingIntent
import android.content.Intent
import android.os.Process
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.Futures.immediateFuture
import com.podplay.app.MainActivity
import com.podplay.app.PodPlayApp
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.IOException
import java.io.InterruptedIOException

/**
 * Foreground media service powering background streaming, lock-screen controls,
 * and Bluetooth/headset media buttons.
 */
@UnstableApi
class PodPlayMediaService : MediaSessionService() {

    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val app = application as PodPlayApp
        val userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        val httpFactory = OkHttpDataSource.Factory(app.innerTubeClient.okHttpClient)
            .setDefaultRequestProperties(mapOf("User-Agent" to userAgent))
        val dataSourceFactory = ResolvingDataSource.Factory(httpFactory) { spec ->
            val uri = spec.uri
            val trackId = uri.pathSegments.singleOrNull()
            if (uri.scheme != TRACK_URI_SCHEME || uri.authority != TRACK_URI_AUTHORITY || trackId == null) {
                throw IOException("Invalid playback item")
            }
            val stream = try {
                runBlocking { app.repository.resolveStreamUrl(trackId) }
            } catch (interrupted: InterruptedException) {
                Thread.currentThread().interrupt()
                throw InterruptedIOException("Stream resolution interrupted").apply { initCause(interrupted) }
            }
            val url = stream?.streamUrl?.toHttpUrlOrNull()?.takeIf { it.isHttps }
                ?: throw IOException("This source did not provide audio for this track")
            spec.withUri(android.net.Uri.parse(url.toString()))
        }

        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .setMaxSeekToPreviousPositionMs(3500L)
            .build()
        val history = PlaybackHistory()
        player.addListener(object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                val item = player.currentMediaItem ?: return
                val newAttempt = events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION) ||
                    player.playbackState == Player.STATE_ENDED
                if (history.shouldRecord(newAttempt, player.isPlaying)) {
                    app.localStore.recordPlay(item.toTrack())
                }
            }
        })

        val launchIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        mediaSession = MediaSession.Builder(this, player)
            .setCallback(object : MediaSession.Callback {
                override fun onConnectAsync(session: MediaSession, controller: MediaSession.ControllerInfo) =
                    immediateFuture(connectionResult(session, controller))
            })
            .setSessionActivity(launchIntent)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    private fun connectionResult(
        session: MediaSession,
        controller: MediaSession.ControllerInfo
    ): MediaSession.ConnectionResult {
        val result = MediaSession.ConnectionResult.AcceptedResultBuilder(session, controller)
        if (controller.uid == Process.myUid()) {
            return result.setAvailablePlayerCommands(MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS).build()
        }
        if (!controller.isTrusted && !session.isMediaNotificationController(controller)) {
            return MediaSession.ConnectionResult.reject()
        }
        // System and trusted controllers can control transport without supplying arbitrary media URIs.
        val commands = MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS.buildUpon()
            .remove(Player.COMMAND_SET_MEDIA_ITEM)
            .remove(Player.COMMAND_CHANGE_MEDIA_ITEMS)
            .remove(Player.COMMAND_SET_PLAYLIST_METADATA)
            .build()
        return result.setAvailablePlayerCommands(commands).build()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }
}
