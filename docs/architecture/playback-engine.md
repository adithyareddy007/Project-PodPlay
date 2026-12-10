# Playback Engine Architecture

[`PodPlayMediaService`](../../app/src/main/java/com/podplay/app/player/PodPlayMediaService.kt) owns the ExoPlayer playlist and resolves each stream URL when the data source opens it. The service records a playlist item in Recently Played once media starts, even when playback starts via a system control.

[`PlaybackController`](../../app/src/main/java/com/podplay/app/player/PlaybackController.kt) publishes the session playlist, active index, shuffle, and repeat state to the click-wheel UI. Selecting a queue row seeks within the playlist. The wheel and system transport both use Media3's shuffle and repeat behavior.

The queue and play position remain available through activity recreation and while the playback service is alive. A new playback process starts with an empty queue. If a stream is unavailable, the queue stays intact and the listener shows a retry message. Use Next to skip the item.
