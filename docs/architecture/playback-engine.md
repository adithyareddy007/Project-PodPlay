# Playback Engine Architecture

[`PodPlayMediaService`](../../app/src/main/java/com/podplay/app/player/PodPlayMediaService.kt) owns the ExoPlayer playlist and resolves each stream URL when the data source opens it. The service counts a play after 30 seconds of listening or half the track duration, whichever comes first. Pausing and buffering suspend the timer. Room keeps the 100 most recently counted tracks. CastPlayback gives the same session a CastPlayer during remote playback and restores the local timeline on disconnect.

[`PlaybackController`](../../app/src/main/java/com/podplay/app/player/PlaybackController.kt) publishes the session playlist, active index, shuffle, and repeat state to the click-wheel UI. Selecting a queue row seeks within the playlist. The wheel and system transport both use Media3's shuffle and repeat behavior.

The queue and play position remain available through activity recreation and while the playback service is alive. A new playback process starts with an empty queue. If a stream is unavailable, the queue stays intact and the listener shows a retry message. Use Next to skip the item.
