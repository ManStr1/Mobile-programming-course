package com.example.gametracker

import android.app.Application
import androidx.room.Room
import com.example.gametracker.data.local.AppDatabase
import com.example.gametracker.data.local.MIGRATION_1_2
import com.example.gametracker.data.remote.ApiClient
import com.example.gametracker.data.remote.GameApi
import com.example.gametracker.data.repository.AuthRepository
import com.example.gametracker.data.repository.CatalogRepository
import com.example.gametracker.data.repository.ReviewRepository
import com.example.gametracker.data.repository.TrackerRepository
import com.example.gametracker.data.session.SessionStore
import com.example.gametracker.notifications.Notifications
import com.example.gametracker.worker.SyncScheduler

class GameTrackerApp : Application() {
    lateinit var session: SessionStore
        private set
    lateinit var api: GameApi
        private set
    lateinit var db: AppDatabase
        private set
    lateinit var authRepository: AuthRepository
        private set
    lateinit var catalogRepository: CatalogRepository
        private set
    lateinit var trackerRepository: TrackerRepository
        private set
    lateinit var reviewRepository: ReviewRepository
        private set

    override fun onCreate() {
        super.onCreate()
        session = SessionStore(this)
        api = ApiClient.create(session)
        db = Room.databaseBuilder(this, AppDatabase::class.java, "gametracker.db")
            .addMigrations(MIGRATION_1_2)
            .build()
        authRepository = AuthRepository(api, session)
        catalogRepository = CatalogRepository(api, db)
        trackerRepository = TrackerRepository(api, db)
        reviewRepository = ReviewRepository(api, db)
        Notifications.createChannels(this)
        SyncScheduler.schedule(this)
    }
}
