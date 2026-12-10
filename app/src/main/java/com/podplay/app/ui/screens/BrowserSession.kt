package com.podplay.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.podplay.app.AppContainer
import com.podplay.app.data.model.SearchFilter
import com.podplay.app.data.model.Track
import com.podplay.app.ui.components.WheelController
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

internal data class Results(
    val input: String = "",
    val tracks: List<Track> = emptyList(),
    val index: Int = 0,
    val loading: Boolean = false,
    val failed: Boolean = false,
    val submitted: Boolean = false
)

class BrowserSession : ViewModel() {
    val wheel = WheelController()
    val selection = MutableStateFlow(0)
    private val results = MutableStateFlow(Results())
    internal val search = results.asStateFlow()
    private var request: Job? = null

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

    fun submit(app: AppContainer, audius: Boolean) {
        val query = results.value.input.trim()
        edit(query)
        if (query.isEmpty()) return
        results.value = Results(query, loading = true, submitted = true)
        request = viewModelScope.launch {
            val local = (app.localStore.likedTracks.value + app.localStore.recentTracks.value)
                .filter { it.title.contains(query, true) || it.artist.contains(query, true) || it.album.contains(query, true) }
            var failed = false
            val remote = try {
                if (audius) app.repository.audius.songs(query)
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
