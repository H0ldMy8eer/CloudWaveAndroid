package com.cloudwave.android.playback

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.media3.common.Player
import kotlinx.coroutines.flow.first

private val Context.playbackDataStore by preferencesDataStore(name = "cloudwave_playback")

/** Track ids can't contain a unit separator, so joining on one needs no escaping. */
private const val SEPARATOR = ""

data class PlaybackSnapshot(
    val trackIds: List<String>,
    val index: Int,
    val positionMs: Long,
    val shuffleEnabled: Boolean,
    val repeatMode: Int,
)

/**
 * The queue as it survives process death.
 *
 * Android Auto and the system media-resumption card both ask a *stopped* service to
 * hand back what was playing, so the timeline has to outlive the player. Only track
 * ids are stored — the catalog resolves them back into playable items.
 */
class PlaybackStateStore(private val context: Context) {

    private val idsKey = stringPreferencesKey("queue_ids")
    private val indexKey = intPreferencesKey("index")
    private val positionKey = longPreferencesKey("position_ms")
    private val shuffleKey = booleanPreferencesKey("shuffle")
    private val repeatKey = intPreferencesKey("repeat_mode")

    suspend fun save(snapshot: PlaybackSnapshot) {
        context.playbackDataStore.edit { prefs ->
            prefs[idsKey] = snapshot.trackIds.joinToString(SEPARATOR)
            prefs[indexKey] = snapshot.index
            prefs[positionKey] = snapshot.positionMs
            prefs[shuffleKey] = snapshot.shuffleEnabled
            prefs[repeatKey] = snapshot.repeatMode
        }
    }

    /** Persists just the modes, so toggling shuffle mid-track doesn't rewrite the queue. */
    suspend fun saveModes(shuffleEnabled: Boolean, repeatMode: Int) {
        context.playbackDataStore.edit { prefs ->
            prefs[shuffleKey] = shuffleEnabled
            prefs[repeatKey] = repeatMode
        }
    }

    suspend fun load(): PlaybackSnapshot {
        val prefs = context.playbackDataStore.data.first()
        val ids = prefs[idsKey]
            ?.split(SEPARATOR)
            ?.filter { it.isNotBlank() }
            .orEmpty()
        return PlaybackSnapshot(
            trackIds = ids,
            index = prefs[indexKey]?.coerceIn(0, maxOf(0, ids.lastIndex)) ?: 0,
            positionMs = prefs[positionKey] ?: 0L,
            shuffleEnabled = prefs[shuffleKey] == true,
            // The web player wraps forever, so that stays the default until the user
            // picks otherwise.
            repeatMode = prefs[repeatKey] ?: Player.REPEAT_MODE_ALL,
        )
    }

    suspend fun clear() {
        context.playbackDataStore.edit { it.clear() }
    }
}
