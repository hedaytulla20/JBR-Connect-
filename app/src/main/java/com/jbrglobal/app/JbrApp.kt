package com.jbrglobal.app

import android.app.Application
import com.google.firebase.FirebaseApp
import com.jbrglobal.app.core.Notifications

class JbrApp : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching { FirebaseApp.initializeApp(this) }
        Notifications.createChannel(this)
    }
}
