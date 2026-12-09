# Playback Engine Architecture

The playback engine is split into two primary components:
1. [`PlaybackController`](file:///C:/Repos/Project-PodPlay/app/src/main/java/com/podplay/app/player/PlaybackController.kt): Owns the queue, publishes `PlayerUiState` via StateFlow, and resolves stream URLs lazily per track.
2. [`PodPlayMediaService`](file:///C:/Repos/Project-PodPlay/app/src/main/java/com/podplay/app/player/PodPlayMediaService.kt): Wraps ExoPlayer in a Media3 `MediaSessionService` for seamless background audio and system media controls.
