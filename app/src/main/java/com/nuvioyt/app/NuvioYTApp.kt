package com.nuvioyt.app

import android.app.Application
import com.nuvioyt.app.data.AppSettingsStore
import com.nuvioyt.app.data.AppUpdater
import com.nuvioyt.app.data.DownloadStore
import com.nuvioyt.app.data.NetworkMonitor
import com.nuvioyt.app.data.TasteStore
import com.nuvioyt.app.data.YouTubeCookieStore
import com.nuvioyt.app.data.YouTubeEngine

class NuvioYTApp : Application() {
    override fun onCreate() {
        super.onCreate()
        YouTubeEngine.init()
        YouTubeCookieStore.init(this)
        TasteStore.init(this)
        AppSettingsStore.init(this)
        AppUpdater.init(this)
        DownloadStore.init(this)
        NetworkMonitor.init(this)
    }
}
