package com.example

import android.app.Application
import com.example.data.KeyboardPreferences
import com.example.data.LipiDatabase
import com.example.data.LipiRepository
import com.example.engine.SuggestionEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class LipiBoardApp : Application() {

    lateinit var preferences: KeyboardPreferences
        private set

    lateinit var repository: LipiRepository
        private set

    lateinit var suggestionEngine: SuggestionEngine
        private set

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        preferences = KeyboardPreferences(this)
        val database = LipiDatabase.getInstance(this)
        repository = LipiRepository(database)
        suggestionEngine = SuggestionEngine(repository)

        appScope.launch {
            repository.ensureSeedData()
            suggestionEngine.warmCache()
        }
    }
}
