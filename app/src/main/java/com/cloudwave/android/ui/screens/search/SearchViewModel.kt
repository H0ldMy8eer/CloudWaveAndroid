package com.cloudwave.android.ui.screens.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cloudwave.android.core.ApiResult
import com.cloudwave.android.data.local.SettingsStore
import com.cloudwave.android.data.repository.TrackRepository
import com.cloudwave.android.domain.model.Track
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Server-side search with a 300ms debounce and in-flight cancellation via
 * flatMapLatest — one request per typing pause, results include the whole
 * library, not just the loaded page.
 */
@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class SearchViewModel(
    private val trackRepository: TrackRepository,
    private val settingsStore: SettingsStore,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    val recentSearches: StateFlow<List<String>> = settingsStore.settings
        .map { it.recentSearches }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _searching = MutableStateFlow(false)
    val searching: StateFlow<Boolean> = _searching.asStateFlow()

    val results: StateFlow<List<Track>> = _query
        .debounce(300)
        .flatMapLatest { q ->
            flow {
                if (q.isBlank()) {
                    emit(emptyList())
                    return@flow
                }
                _searching.value = true
                val page = trackRepository.loadPage(0, search = q)
                _searching.value = false
                emit((page as? ApiResult.Success)?.data?.tracks ?: emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onQueryChange(value: String) {
        _query.value = value
    }

    /**
     * Committed on submit or when a result is opened, not on every keystroke —
     * otherwise the history fills with every prefix the user typed on the way.
     */
    fun commitQuery(value: String = _query.value) {
        viewModelScope.launch { settingsStore.addRecentSearch(value) }
    }

    fun clearRecentSearches() {
        viewModelScope.launch { settingsStore.clearRecentSearches() }
    }
}
