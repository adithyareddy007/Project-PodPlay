package com.podplay.app

import android.app.Application
import com.podplay.app.data.auth.YtAuthManager
import com.podplay.app.data.local.LocalLibraryStore
import com.podplay.app.data.ytmusic.InnerTubeClient
import com.podplay.app.data.ytmusic.YtMusicRepository
import com.podplay.app.player.PlaybackController

/**
 * Dependency container providing core application services and repositories.
 */
interface AppContainer {
    val authManager: YtAuthManager
    val localStore: LocalLibraryStore
    val innerTubeClient: InnerTubeClient
    val repository: YtMusicRepository
    val playbackController: PlaybackController
}

class DefaultAppContainer(private val application: Application) : AppContainer {
    override val authManager: YtAuthManager by lazy { YtAuthManager(application) }
    override val localStore: LocalLibraryStore by lazy { LocalLibraryStore(application) }
    override val innerTubeClient: InnerTubeClient by lazy { InnerTubeClient(authManager) }
    override val repository: YtMusicRepository by lazy { YtMusicRepository(innerTubeClient, localStore) }
    override val playbackController: PlaybackController by lazy {
        PlaybackController(application, repository, localStore)
    }
}

class PodPlayApp : Application(), AppContainer {

    lateinit var container: AppContainer
        private set

    override val authManager: YtAuthManager
        get() = container.authManager
    override val localStore: LocalLibraryStore
        get() = container.localStore
    override val innerTubeClient: InnerTubeClient
        get() = container.innerTubeClient
    override val repository: YtMusicRepository
        get() = container.repository
    override val playbackController: PlaybackController
        get() = container.playbackController

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
        playbackController.connect()
    }
}
