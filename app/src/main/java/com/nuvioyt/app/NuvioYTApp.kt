package com.nuvioyt.app

import android.app.Application
import com.nuvioyt.app.data.AppSettingsStore
import com.nuvioyt.app.data.AppUpdater
import com.nuvioyt.app.data.DownloadStore
import com.nuvioyt.app.data.NetworkMonitor
import com.nuvioyt.app.data.TasteStore
import com.nuvioyt.app.data.YouTubeCookieStore
import com.nuvioyt.app.data.YouTubeEngine
import io.sentry.SentryOptions
import io.sentry.android.core.SentryAndroid

class NuvioYTApp : Application() {
    override fun onCreate() {
        super.onCreate()
        initSentry()
        YouTubeEngine.init()
        YouTubeCookieStore.init(this)
        TasteStore.init(this)
        AppSettingsStore.init(this)
        AppUpdater.init(this)
        DownloadStore.init(this)
        NetworkMonitor.init(this)
    }

    private fun initSentry() {
        runCatching {
            SentryAndroid.init(this) { options ->
                options.dsn = "https://7cb4bce7da08ac5e9c31eb351843d98f@o4512177203183616.ingest.de.sentry.io/4512644521656400"
                options.release = "com.nuvioyt.app@${BuildConfig.VERSION_NAME}+${BuildConfig.VERSION_CODE}"
                options.environment = if (BuildConfig.DEBUG) "debug" else "production"
                options.isSendDefaultPii = false
                options.tracesSampleRate = 0.2
                options.isEnableUserInteractionTracing = false
                options.isAttachStacktrace = true
                options.beforeBreadcrumb = SentryOptions.BeforeBreadcrumbCallback { breadcrumb, _ ->
                    // Strip signed query parameters from any googlevideo.com URLs in breadcrumbs
                    val url = breadcrumb.getData("url") as? String
                    if (url != null && url.contains("googlevideo.com")) {
                        breadcrumb.setData("url", url.substringBefore("?"))
                    }
                    breadcrumb
                }
                options.setTag("app_name", "VISION")
            }
        }
    }
}
