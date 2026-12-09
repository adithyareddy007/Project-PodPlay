package com.podplay.app

import android.app.Application
import com.podplay.app.data.auth.YtAuthManager
import com.podplay.app.data.local.LocalLibraryStore
import com.podplay.app.data.ytmusic.InnerTubeClient
import com.podplay.app.data.ytmusic.YtMusicRepository
import com.podplay.app.player.PlaybackController

class PodPlayApp : Application() {

    lateinit var authManager: YtAuthManager
        private set
    lateinit var localStore: LocalLibraryStore
        private set
    lateinit var innerTubeClient: InnerTubeClient
        private set
    lateinit var repository: YtMusicRepository
        private set
    lateinit var playbackController: PlaybackController
        private set

    override fun onCreate() {
        super.onCreate()
        authManager = YtAuthManager(this)
        localStore = LocalLibraryStore(this)
        innerTubeClient = InnerTubeClient(authManager)
        repository = YtMusicRepository(innerTubeClient, localStore)
        playbackController = PlaybackController(this, repository, localStore)
        playbackController.connect()
    }
}
