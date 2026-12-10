# Networking & Repositories

- **YouTube Music (`InnerTubeClient.kt`)**: Handles browsing, search, playlists, radio recommendations, and direct stream lookup.
- **Extractor (`YouTubeAudioExtractor.kt`)**: Backed by NewPipe Extractor v0.26.3 for audio stream extraction.
- **Audius (`AudiusCatalog.kt`)**: Alternate public streamable catalog.

Provider requests cancel the underlying HTTP call when the coroutine ends. Catalog network and payload failures are surfaced separately from successful empty responses. Audius skips malformed records and requires a positive streamability flag. YouTube Music's home feed falls back to the local library when the provider is unavailable.

The optional Google account WebView restricts navigation to HTTPS Google and YouTube Music sign-in origins. It keeps third-party cookies disabled and destroys the view when closed. The app encrypts the captured YouTube Music cookie header at rest for InnerTube requests. Sign-out clears that encrypted value and the app's WebView cookies. Google may reject embedded sign-in. The app still supports guest browsing and playback. A future supported account flow needs to provide the specific catalog and library capabilities the app uses. [Google embedded-browser policy](https://developers.google.com/identity/protocols/oauth2/policies#secure-browser)

Liked tracks and history use app-private preferences. They survive an in-place upgrade. The app starts with an empty library if the preference payload is corrupt or app data is cleared. Device backup is disabled in the manifest.
