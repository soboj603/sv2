package com.example

import android.app.Application
import com.example.di.AppContainer

class MayaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // AppContainer initializes local database, DataStore, and Keystore lazily;
        // Firebase App Check is intentionally configured in MainActivity.onCreate(intent).
        container = AppContainer(this)
    }
}
