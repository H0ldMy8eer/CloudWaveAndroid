package com.cloudwave.android

import android.content.Context
import coil3.ImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import com.cloudwave.android.data.local.SettingsStore
import com.cloudwave.android.data.local.TokenStore
import com.cloudwave.android.data.remote.AuthInterceptor
import com.cloudwave.android.data.remote.CloudWaveApi
import com.cloudwave.android.data.repository.AccountRepository
import com.cloudwave.android.data.repository.AuthRepository
import com.cloudwave.android.data.repository.CatalogRepository
import com.cloudwave.android.data.repository.LikesRepository
import com.cloudwave.android.data.repository.PlaylistRepository
import com.cloudwave.android.data.repository.TrackRepository
import com.cloudwave.android.domain.SessionManager
import com.cloudwave.android.playback.PlaybackStateStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/**
 * The manual dependency graph. Everything is lazy so a cold start builds only what
 * the first screen actually needs.
 */
class AppContainer(private val context: Context) {

    /** Outlives any screen — for work that must not die with a ViewModel. */
    val applicationScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val baseUrl: String = BuildConfig.BASE_URL

    /**
     * Null when `secrets.properties` has no guest credentials, in which case the
     * "sign in as guest" button is never composed.
     */
    val guestCredentials: GuestCredentials? =
        if (BuildConfig.GUEST_EMAIL.isNotBlank() && BuildConfig.GUEST_PASSWORD.isNotBlank()) {
            GuestCredentials(BuildConfig.GUEST_EMAIL, BuildConfig.GUEST_PASSWORD)
        } else {
            null
        }

    val sessionManager = SessionManager()

    val tokenStore by lazy { TokenStore(context, applicationScope) }

    val settingsStore by lazy { SettingsStore(context, applicationScope) }

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    /**
     * One client for REST, images and audio streaming. Sharing it is what lets
     * ExoPlayer pick up a re-issued token automatically — see [AuthInterceptor].
     */
    val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenStore, sessionManager))
            .apply {
                if (BuildConfig.DEBUG) {
                    addInterceptor(
                        HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC),
                    )
                }
            }
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    val api: CloudWaveApi by lazy {
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(CloudWaveApi::class.java)
    }

    val imageLoader: ImageLoader by lazy {
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { okHttpClient })) }
            .build()
    }

    val authRepository by lazy {
        AuthRepository(api, tokenStore, settingsStore, sessionManager, baseUrl, guestCredentials)
    }

    val accountRepository by lazy { AccountRepository(api, tokenStore, baseUrl) }

    val trackRepository by lazy { TrackRepository(api, baseUrl) }

    val catalogRepository by lazy { CatalogRepository(trackRepository, applicationScope) }

    val likesRepository by lazy { LikesRepository(trackRepository, applicationScope) }

    val playlistRepository by lazy {
        PlaylistRepository(api, catalogRepository, baseUrl, applicationScope)
    }

    /** Shared so the service writes the queue and playback resumption reads it back. */
    val playbackStateStore by lazy { PlaybackStateStore(context) }

    /** Wipe every user-scoped cache on sign-out so the next login starts clean. */
    fun clearUserData() {
        catalogRepository.clear()
        likesRepository.clear()
        playlistRepository.clear()
        accountRepository.clear()
    }
}

data class GuestCredentials(val email: String, val password: String)
