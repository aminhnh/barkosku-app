package com.barkosku.app.data

import android.util.Log
import com.barkosku.app.BuildConfig
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.logging.LogLevel
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage
import io.ktor.client.plugins.logging.LogLevel as KtorLogLevel
import io.ktor.client.plugins.logging.Logger as KtorLogger
import io.ktor.client.plugins.logging.Logging

val supabase = createSupabaseClient(
    supabaseUrl = "https://tlgayrgspscnlcxwxcyn.supabase.co",
    supabaseKey = "sb_publishable_HhnZW5GNo8-49_zIY1NdiQ_8Bw9pZ3h"
) {
    if (BuildConfig.DEBUG) {
        defaultLogLevel = LogLevel.DEBUG
    }

    install(Auth)
    install(Postgrest)
    install(Realtime)
    install(Storage) {
        requireValidSession = true
    }

    if (BuildConfig.DEBUG) {
        @OptIn(SupabaseInternal::class)
        httpConfig {
            install(Logging) {
                level = KtorLogLevel.ALL
                logger = object : KtorLogger {
                    override fun log(message: String) {
                        Log.d("SupabaseHttp", message)
                    }
                }
            }
        }
    }
}
