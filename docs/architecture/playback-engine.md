# Playback Engine Architecture

[`PodPlayMediaService`](../../app/src/main/java/com/podplay/app/player/PodPlayMediaService.kt) owns the ExoPlayer playlist and resolves each stream URL when the data source opens it. The service counts a play after 30 seconds of listening or half the track duration, whichever comes first. Pausing and buffering suspend the timer. Room keeps the 100 most recently counted tracks. CastPlayback gives the same session a CastPlayer during remote playback and restores the local timeline on disconnect.

[`PlaybackController`](../../app/src/main/java/com/podplay/app/player/PlaybackController.kt) publishes the session playlist, active index, shuffle, and repeat state to the click-wheel UI. Selecting a queue row seeks within the playlist. The wheel and system transport both use Media3's shuffle and repeat behavior.

The queue and play position remain available through activity recreation and while the playback service is alive. A new playback process starts with an empty queue. If a stream is unavailable, the queue stays intact and the listener shows a retry message. Use Next to skip the item.

## Session lifetime and Cast delivery

Removing the task ends the Cast session, closes the Wi-Fi proxy, stops playback and removes the foreground notification. Returning to Home within PodPlay keeps playback active.

During a Cast session, CastStreamProxy binds a random port on the active Wi-Fi IPv4 address. Only tracks registered for that session can be requested with its access key. Keep the phone and receiver on the same trusted Wi-Fi. The receiver uses HTTP range requests and the phone fetches the upstream audio via HTTPS. Android 17 requires local network permission for the proxy.

PipelineMonitor reads the active ExoPlayer format and decoder and audio track events. Remote decoder details are unavailable while casting.
