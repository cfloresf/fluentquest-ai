package com.fluentquest.ai

import android.app.Application
import com.fluentquest.ai.audio.VoiceEngine
import com.fluentquest.ai.data.curriculum.CurriculumRepository
import com.fluentquest.ai.data.local.AppDatabase
import com.fluentquest.ai.data.local.SessionManager
import com.fluentquest.ai.data.remote.GeminiApiClient

class AppContainer(app: Application) {
    val database: AppDatabase by lazy { AppDatabase.getInstance(app) }
    val sessionManager: SessionManager by lazy { SessionManager(app) }
    val curriculumRepository: CurriculumRepository by lazy { CurriculumRepository(app) }
    val geminiClient: GeminiApiClient by lazy { GeminiApiClient() }
    val voiceEngine: VoiceEngine by lazy { VoiceEngine(app) }
}

class FluentQuestApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }

    override fun onTerminate() {
        super.onTerminate()
        container.voiceEngine.release()
    }
}
