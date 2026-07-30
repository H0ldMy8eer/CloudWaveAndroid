package com.cloudwave.android.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

private val Context.dataStore by preferencesDataStore(name = "cloudwave_session")

/**
 * Persists the JWT and mirrors it into a `@Volatile` field.
 *
 * The mirror is not an optimisation — [AuthInterceptor][com.cloudwave.android.data.remote.AuthInterceptor]
 * runs on OkHttp dispatcher threads *and* on ExoPlayer's loader thread, where a
 * `runBlocking { dataStore.data.first() }` would be a deadlock waiting to happen.
 */
class TokenStore(
    private val context: Context,
    scope: CoroutineScope,
) {
    private val key = stringPreferencesKey("jwt")

    @Volatile
    var current: String? = null
        private set

    val tokenFlow: Flow<String?> =
        context.dataStore.data.map { it[key] }.onEach { current = it }

    /** Emits once the persisted token has been read, so the UI knows where to start. */
    private val _loaded = MutableStateFlow(false)
    val loaded: Flow<Boolean> = _loaded

    init {
        scope.launch {
            current = context.dataStore.data.first()[key]
            _loaded.value = true
            // Keep the mirror fresh for writes made from anywhere.
            tokenFlow.collect { }
        }
    }

    suspend fun save(token: String) {
        current = token
        context.dataStore.edit { it[key] = token }
    }

    suspend fun clear() {
        current = null
        context.dataStore.edit { it.remove(key) }
    }
}
