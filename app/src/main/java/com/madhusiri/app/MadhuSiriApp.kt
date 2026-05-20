package com.madhusiri.app

import android.app.Application
import com.google.firebase.FirebaseApp

class MadhuSiriApp : Application() {
    override fun onCreate() {
        super.onCreate()
        try {
            FirebaseApp.initializeApp(this)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
