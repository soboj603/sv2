package com.example.di

import android.content.Context
import com.example.core.security.SecureCredentialStore
import com.example.data.MayaRepository
import com.example.data.ai.MayaAiService
import com.example.data.ai.VoiceController
import com.example.data.local.MayaDatabase
import com.example.data.local.PreferencesRepository
import com.example.data.weather.WeatherRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val database: MayaDatabase by lazy { MayaDatabase.getInstance(appContext) }
    val preferencesRepository: PreferencesRepository by lazy { PreferencesRepository(appContext) }
    val mayaRepository: MayaRepository by lazy { MayaRepository(database) }
    val credentialStore: SecureCredentialStore by lazy { SecureCredentialStore(appContext) }
    val aiService: MayaAiService by lazy { MayaAiService() }
    val voiceController: VoiceController by lazy { VoiceController(appContext) }
    val weatherRepository: WeatherRepository by lazy { WeatherRepository(appContext, credentialStore) }
}
