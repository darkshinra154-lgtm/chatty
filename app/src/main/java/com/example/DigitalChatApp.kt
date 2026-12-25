package com.example

import android.app.Application
import com.example.data.local.DigitalChatDatabase
import com.example.data.local.SessionPreferences
import com.example.data.repository.DigitalChatRepository

class DigitalChatApp : Application() {
    lateinit var repository: DigitalChatRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val db = DigitalChatDatabase.getInstance(this)
        val prefs = SessionPreferences(this)
        repository = DigitalChatRepository(db.dao(), prefs)
    }
}
