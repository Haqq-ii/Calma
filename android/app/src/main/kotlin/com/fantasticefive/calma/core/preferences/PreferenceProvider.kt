package com.fantasticefive.calma.core.preferences

import android.content.Context
import com.fantasticefive.calma.BuildConfig
import com.fantasticefive.calma.feature.auth.data.DemoStore
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

// One pair of stores per app process. A build cannot switch projects at runtime.
internal object PreferenceProvider {
    private var instance: PreferencesRepository? = null

    @Synchronized
    fun get(context: Context): PreferencesRepository {
        val app = context.applicationContext
        val directory = if (BuildConfig.CALMA_MODE == "demo" && app is DemoStore) {
            "instrumentation-preferences"
        } else "preferences"
        return instance ?: openPreferences(
            File(app.noBackupFilesDir, directory), BuildConfig.CALMA_MODE,
            CoroutineScope(SupervisorJob() + Dispatchers.IO),
        ).also { instance = it }
    }
}
