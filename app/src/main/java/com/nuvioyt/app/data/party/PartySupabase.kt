package com.nuvioyt.app.data.party

import com.nuvioyt.app.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.supabaseJson
import io.ktor.serialization.kotlinx.KotlinxWebsocketSerializationConverter
import io.ktor.client.plugins.websocket.WebSockets
import kotlinx.coroutines.flow.first

object PartySupabase {
    val isConfigured: Boolean
        get() = BuildConfig.SUPABASE_URL.startsWith("https://") &&
            BuildConfig.SUPABASE_PUBLISHABLE_KEY.isNotBlank()

    @Volatile
    private var cachedClient: SupabaseClient? = null

    @OptIn(SupabaseInternal::class)
    fun client(): SupabaseClient {
        check(isConfigured) {
            "Supabase is not configured. Add supabase.url and supabase.publishableKey to local.properties."
        }
        return cachedClient ?: synchronized(this) {
            cachedClient ?: createSupabaseClient(
                supabaseUrl = BuildConfig.SUPABASE_URL,
                supabaseKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY,
            ) {
                install(Auth)
                install(Postgrest)
                install(Realtime)
                httpConfig {
                    install(WebSockets) {
                        contentConverter = KotlinxWebsocketSerializationConverter(supabaseJson)
                    }
                }
            }.also { cachedClient = it }
        }
    }

    suspend fun ensureAnonymousIdentity(): String {
        val auth = client().auth
        val status = auth.sessionStatus.first { it !is SessionStatus.Initializing }
        if (status !is SessionStatus.Authenticated) {
            auth.signInAnonymously()
        }
        val authenticated = auth.sessionStatus.first { it is SessionStatus.Authenticated }
                as SessionStatus.Authenticated
        return authenticated.session.user?.id
            ?: throw PartyException(
                code = "auth_failed",
                message = "Supabase did not return an authenticated guest identity.",
            )
    }
}
