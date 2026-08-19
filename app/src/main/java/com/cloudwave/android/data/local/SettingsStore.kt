package com.cloudwave.android.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.cloudwave.android.ui.theme.Accent
import com.cloudwave.android.ui.theme.AppearanceMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

private val Context.settingsDataStore by preferencesDataStore(name = "cloudwave_settings")

/** Search history is one string; queries are trimmed, so a newline can't appear in one. */
private const val SEPARATOR = "\n"
private const val MAX_RECENT_SEARCHES = 10

data class Settings(
    val appearance: AppearanceMode = AppearanceMode.Default,
    val accent: Accent = Accent.Default,
    val recentSearches: List<String> = emptyList(),
    /**
     * A guest signs in with a real, shared account, so account editing has to be
     * hidden — otherwise one user renames the account for everybody.
     */
    val isGuest: Boolean = false,
)

/** Everything the user chose that isn't on the server. */
class SettingsStore(private val context: Context, scope: CoroutineScope) {

    private val appearanceKey = stringPreferencesKey("appearance")
    private val accentKey = stringPreferencesKey("accent")
    private val recentSearchesKey = stringPreferencesKey("recent_searches")
    private val guestKey = booleanPreferencesKey("is_guest")

    val settings: StateFlow<Settings> = context.settingsDataStore.data
        .map { prefs ->
            Settings(
                appearance = AppearanceMode.fromName(prefs[appearanceKey]),
                accent = Accent.fromName(prefs[accentKey]),
                recentSearches = prefs[recentSearchesKey]
                    ?.split(SEPARATOR)
                    ?.filter { it.isNotBlank() }
                    .orEmpty(),
                isGuest = prefs[guestKey] == true,
            )
        }
        .stateIn(scope, SharingStarted.Eagerly, Settings())

    suspend fun setAppearance(mode: AppearanceMode) {
        context.settingsDataStore.edit { it[appearanceKey] = mode.name }
    }

    suspend fun setAccent(accent: Accent) {
        context.settingsDataStore.edit { it[accentKey] = accent.name }
    }

    suspend fun setGuest(isGuest: Boolean) {
        context.settingsDataStore.edit { it[guestKey] = isGuest }
    }

    /** Most recent first, case-insensitively de-duplicated. */
    suspend fun addRecentSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        context.settingsDataStore.edit { prefs ->
            val existing = prefs[recentSearchesKey]
                ?.split(SEPARATOR)
                ?.filter { it.isNotBlank() }
                .orEmpty()
            val updated = (listOf(trimmed) + existing.filterNot { it.equals(trimmed, true) })
                .take(MAX_RECENT_SEARCHES)
            prefs[recentSearchesKey] = updated.joinToString(SEPARATOR)
        }
    }

    suspend fun clearRecentSearches() {
        context.settingsDataStore.edit { it.remove(recentSearchesKey) }
    }
}
