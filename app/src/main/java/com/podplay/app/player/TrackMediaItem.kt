package com.podplay.app.player

import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.podplay.app.data.model.Track
import kotlinx.serialization.json.Json

private const val TRACK_METADATA = "com.podplay.app.TRACK"
internal const val TRACK_URI_SCHEME = "podplay"
internal const val TRACK_URI_AUTHORITY = "track"

internal fun Track.toMediaItem(): MediaItem =
    MediaItem.Builder()
        .setMediaId(id)
        .setUri(Uri.Builder().scheme(TRACK_URI_SCHEME).authority(TRACK_URI_AUTHORITY).appendPath(id).build())
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setArtworkUri(artworkUrl?.let(Uri::parse))
                .setExtras(Bundle().apply { putString(TRACK_METADATA, Json.encodeToString(this@toMediaItem)) })
                .build()
        )
        .build()

internal fun MediaItem.toTrack(): Track {
    val metadata = mediaMetadata
    return metadata.extras?.getString(TRACK_METADATA)?.let { Json.decodeFromString<Track>(it) }
        ?: Track(
            id = mediaId,
            title = metadata.title?.toString().orEmpty(),
            artist = metadata.artist?.toString().orEmpty(),
            album = metadata.albumTitle?.toString().orEmpty(),
            artworkUrl = metadata.artworkUri?.toString()
        )
}
