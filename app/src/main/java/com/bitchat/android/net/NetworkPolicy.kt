package com.bitchat.android.net

import com.bitchat.android.BuildConfig
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

/**
 * Internet policy for this build.
 *
 * The Burkina offline build (`./gradlew assembleDebug -Pburkina=true`) sets
 * [BuildConfig.OFFLINE_ONLY]. In that build every request made through [OkHttpProvider]
 * (Nostr relays, relay directory updates, APK downloads, geocoding) fails closed before a
 * socket is opened, and Tor is never started. Bluetooth mesh, Wi-Fi Aware and local hotspot
 * APK sharing do not go through OkHttp and keep working.
 */
object NetworkPolicy {
    @Volatile
    var offlineOnly: Boolean = BuildConfig.OFFLINE_ONLY
}

class OfflineModeException(host: String) :
    IOException("Internet access is disabled in this offline build (blocked: $host)")

internal object OfflineModeInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        throw OfflineModeException(chain.request().url.host)
    }
}
