package com.example.sarisource

import android.app.Application
import com.google.firebase.FirebaseApp

class SariSourceApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Ensure Firebase is initialized before repositories attempt to use it.
        FirebaseApp.initializeApp(this)
    }
}
