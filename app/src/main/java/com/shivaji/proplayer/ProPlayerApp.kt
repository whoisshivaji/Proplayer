package com.shivaji.proplayer

import android.app.Application
import com.shivaji.proplayer.data.local.ProPlayerDatabase
import com.shivaji.proplayer.data.local.SettingsDataStore
import com.shivaji.proplayer.data.repository.MediaRepository

class ProPlayerApp : Application() {
    val database: ProPlayerDatabase by lazy { ProPlayerDatabase.getDatabase(this) }
    val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(this) }
    val mediaRepository: MediaRepository by lazy {
        MediaRepository(this, database.proPlayerDao())
    }
}
