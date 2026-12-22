package com.bilipulse.app

import android.app.Application
import com.bilipulse.app.data.network.BiliApiClient
import com.bilipulse.app.data.network.BiliCookieStore
import com.bilipulse.app.data.repository.AppPreferences
import com.bilipulse.app.data.repository.BiliRepository

class BiliPulseApp : Application() {
    lateinit var cookieStore: BiliCookieStore
        private set
    lateinit var apiClient: BiliApiClient
        private set
    lateinit var preferences: AppPreferences
        private set
    lateinit var repository: BiliRepository
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        cookieStore = BiliCookieStore(this)
        apiClient = BiliApiClient(cookieStore)
        preferences = AppPreferences(this)
        repository = BiliRepository(apiClient, preferences)
    }

    companion object {
        lateinit var instance: BiliPulseApp
            private set
    }
}
