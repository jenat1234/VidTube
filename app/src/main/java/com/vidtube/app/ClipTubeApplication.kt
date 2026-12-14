package com.vidtube.app

import android.app.Application
import com.vidtube.app.data.local.VidTubeDatabase
import com.vidtube.app.data.preferences.UserPreferences
import com.vidtube.app.data.repository.VideoRepository
import com.vidtube.app.player.VideoPlayerController

class VidTubeApplication : Application() {

    lateinit var database: VidTubeDatabase
        private set
    lateinit var userPreferences: UserPreferences
        private set
    lateinit var repository: VideoRepository
        private set
    lateinit var playerController: VideoPlayerController
        private set

    override fun onCreate() {
        super.onCreate()
        database = VidTubeDatabase.getInstance(this)
        userPreferences = UserPreferences(this)
        repository = VideoRepository(this, database)
        playerController = VideoPlayerController(this, repository, userPreferences)
    }
}
