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

    private val timer = android.os.Handler(android.os.Looper.getMainLooper())
    private var casting: CastPlayback? = null
    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val notifications = androidx.media3.session.DefaultMediaNotificationProvider.Builder(this).build()
        notifications.setSmallIcon(com.podplay.app.R.drawable.ic_notification)
        setMediaNotificationProvider(notifications)
        val app = application as PodPlayApp
        val userAgent = STREAM_AGENT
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

        var player: Player = ExoPlayer.Builder(this)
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
        (player as ExoPlayer).addAnalyticsListener(PipelineMonitor(player))
        var history = PlaybackHistory()
        var previous: com.podplay.app.data.model.Track? = null
        var duration = 0L
        fun sample(changed: Boolean = false) {
            val now = android.os.SystemClock.elapsedRealtime()
            if (history.sample(now, player.isPlaying, duration)) previous?.let(app.localStore::recordPlay)
            if (changed) {
                history = PlaybackHistory()
                previous = player.currentMediaItem?.toTrack()
                history.sample(now, player.isPlaying, player.duration)
            }
            duration = player.duration.takeIf { it > 0 } ?: previous?.durationMs ?: 0
        }
        val tick = object : Runnable {
            override fun run() {
                sample()
                if (player.isPlaying) timer.postDelayed(this, 250)
            }
        }
        var ended = false
        val listener = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                sample(events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION) ||
                    (ended && player.playbackState != Player.STATE_ENDED))
                ended = player.playbackState == Player.STATE_ENDED
                timer.removeCallbacks(tick)
                if (player.isPlaying) timer.postDelayed(tick, 250)
            }
        }
        player.addListener(listener)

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
        val session = requireNotNull(mediaSession)
        android.util.Log.i("PodCast", "Play Services=" + com.google.android.gms.common.GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(this))
        casting = runCatching {
            CastPlayback(app, session) { target ->
                player.removeListener(listener)
                player = target
                session.setPlayer(target)
                player.addListener(listener)
                sample(previous?.id != target.currentMediaItem?.mediaId)
                timer.removeCallbacks(tick)
                if (player.isPlaying) timer.postDelayed(tick, 250)
            }.also { it.start() }
        }.onSuccess { android.util.Log.i("PodCast", "CastContext initialized") }
            .onFailure { android.util.Log.e("PodCast", "CastContext failed", it) }.getOrNull()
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
        android.util.Log.i("PodCast", "Task removed, stopping media session")
        mediaSession?.player?.pause()
        casting?.endForRemoval()
        pauseAllPlayersAndStopSelf()
        mediaSession?.player?.stop()
        mediaSession?.player?.clearMediaItems()
        stopForeground(STOP_FOREGROUND_REMOVE)
        getSystemService(android.app.NotificationManager::class.java)?.cancel(
            androidx.media3.session.DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID
        )
        (application as PodPlayApp).playbackController.disconnect()
    }

    override fun onDestroy() {
        timer.removeCallbacksAndMessages(null)
        mediaSession?.run {
            val current = player
            release()
            casting?.release() ?: current.release()
        }
        mediaSession = null
        super.onDestroy()
    }
}
