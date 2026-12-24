package com.kids.havantnikra

import android.app.Application
import com.kids.havantnikra.data.local.AppDatabase
import com.kids.havantnikra.data.preferences.UserPreferencesDataStore
import com.kids.havantnikra.data.remote.GeminiApiService
import com.kids.havantnikra.data.repository.ReadingRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val database: AppDatabase = AppDatabase.getInstance(application)
    val preferences: UserPreferencesDataStore = UserPreferencesDataStore(application)
    val geminiApiService: GeminiApiService = GeminiApiService()
    val repository: ReadingRepository = ReadingRepository(
        appContext = application,
        dao = database.appDao(),
        preferences = preferences,
        geminiApi = geminiApiService
    )
}

class HavantNikraApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            container.repository.ensureSeededFromAssets()
        }
    }
}
