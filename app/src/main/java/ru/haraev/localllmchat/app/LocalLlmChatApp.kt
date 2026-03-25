package ru.haraev.localllmchat.app

import android.app.Application
import ru.haraev.localllmchat.di.AppComponent
import ru.haraev.localllmchat.di.DaggerAppComponent

class LocalLlmChatApp : Application() {

    lateinit var appComponent: AppComponent
        private set

    override fun onCreate() {
        super.onCreate()
        appComponent = DaggerAppComponent.factory().create(applicationContext)
    }
}
