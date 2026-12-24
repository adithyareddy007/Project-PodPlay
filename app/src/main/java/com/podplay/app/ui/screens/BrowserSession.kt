package com.podplay.app.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.podplay.app.AppContainer
import com.podplay.app.data.model.SearchFilter
import com.podplay.app.data.model.Track
import com.podplay.app.ui.components.WheelController
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

internal enum class SearchCatalog(val label: String) {
    YOUTUBE_MUSIC("YouTube Music"),
    AUDIUS("Audius");

    fun matches(track: Track, query: String): Boolean {
        if (track.id.startsWith("audius:") != (this == AUDIUS)) return false
        return track.title.contains(query, true) || track.artist.contains(query, true) ||
            track.album.contains(query, true)
    }
}

internal data class Results(
    val input: String = "",
    val tracks: List<Track> = emptyList(),
    val index: Int = 0,
    val loading: Boolean = false,
    val failed: Boolean = false,
    val submitted: Boolean = false
)

class BrowserSession internal constructor(
    initialCatalog: SearchCatalog,
    private val saveCatalog: (SearchCatalog) -> Unit
) : ViewModel() {
    val wheel = WheelController()
    internal var catalog by mutableStateOf(initialCatalog)
        private set

    private val results = MutableStateFlow(Results())
    internal val search = results.asStateFlow()
    private var request: Job? = null

    internal fun chooseCatalog(choice: SearchCatalog) {
        if (choice == catalog) return
        edit(results.value.input)
        catalog = choice
        saveCatalog(choice)
    }

    fun edit(input: String) {
        request?.cancel()
        results.value = Results(input)
    }

    fun move(steps: Int) {
        results.update {
            if (it.tracks.isEmpty()) it else it.copy(index = (it.index + steps).coerceIn(it.tracks.indices))
        }
    }

    fun select(index: Int) {
        results.update { it.copy(index = index) }
    }

    fun submit(app: AppContainer) {
        val source = catalog
        val query = results.value.input.trim()
        edit(query)
        if (query.isEmpty()) return
        results.value = Results(query, loading = true, submitted = true)
        request = viewModelScope.launch {
            val local = (app.localStore.likedTracks.value + app.localStore.recentTracks.value)
                .filter { source.matches(it, query) }
            var failed = false
            val remote = try {
                if (source == SearchCatalog.AUDIUS) app.repository.audius.songs(query)
                else app.repository.searchTracks(query, SearchFilter.SONGS).getOrThrow()
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                failed = true
                emptyList()
            }
            ensureActive()
            results.value = Results(query, (local + remote).distinctBy { it.id }, failed = failed, submitted = true)
        }
    }
}
