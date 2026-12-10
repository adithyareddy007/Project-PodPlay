@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
package com.podplay.app.player

import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.audio.AudioSink
import kotlinx.coroutines.flow.MutableStateFlow

internal data class Pipeline(
    val source: String = "Unknown", val format: String = "Unknown",
    val decoder: String = "Unknown", val pcm: String = "Unknown",
    val rate: String = "Unknown", val channels: String = "Unknown"
)

internal val pipeline = MutableStateFlow(Pipeline())

internal class PipelineMonitor(private val player: ExoPlayer) : AnalyticsListener {
    private var decoder = "Unknown"
    private var output: AudioSink.AudioTrackConfig? = null

    override fun onAudioDecoderInitialized(eventTime: AnalyticsListener.EventTime, decoderName: String,
        initializedTimestampMs: Long, initializationDurationMs: Long) { decoder = decoderName }

    override fun onAudioTrackInitialized(eventTime: AnalyticsListener.EventTime, audioTrackConfig: AudioSink.AudioTrackConfig) {
        output = audioTrackConfig
    }

    override fun onEvents(player: Player, events: AnalyticsListener.Events) {
        val audio = this.player.audioFormat
        val type = audio?.sampleMimeType
        val codec = when (type) {
            "audio/mp4a-latm" -> "AAC"
            "audio/opus" -> "Opus"
            "audio/mpeg" -> "MP3"
            else -> type?.substringAfter('/') ?: "Unknown"
        }
        val bitrate = audio?.bitrate?.takeIf { it > 0 }?.let { "${it / 1000} kbps" } ?: "Unknown"
        val config = output
        val pcm = when (config?.encoding) {
            C.ENCODING_PCM_16BIT -> "PCM 16-bit"
            C.ENCODING_PCM_24BIT -> "PCM 24-bit"
            C.ENCODING_PCM_32BIT -> "PCM 32-bit"
            C.ENCODING_PCM_FLOAT -> "PCM float"
            C.ENCODING_PCM_8BIT -> "PCM 8-bit"
            else -> "Unknown"
        }
        val id = player.currentMediaItem?.mediaId
        val service = when {
            id == null -> "Unknown"
            id.startsWith("audius:") -> "Audius"
            id.startsWith("content:") -> "Local"
            else -> "YouTube Music"
        }
        pipeline.value = if (audio == null) Pipeline(source = service) else Pipeline(service,
            "$codec $bitrate", decoder, pcm, config?.let { "${it.sampleRate} Hz" } ?: "Unknown",
            config?.let { "${Integer.bitCount(it.channelConfig)} ch" } ?: "Unknown")
    }
}
