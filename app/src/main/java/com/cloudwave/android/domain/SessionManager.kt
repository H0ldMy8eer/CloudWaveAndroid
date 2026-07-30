package com.cloudwave.android.domain

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Single source of truth for "the session is gone".
 *
 * Fed from three places, because a rejected token can surface in any of them:
 * the OkHttp interceptor, ExoPlayer's `onPlayerError`, and an explicit sign-out.
 */
class SessionManager {

    private val _events = MutableSharedFlow<SessionEvent>(extraBufferCapacity = 1)
    val events: SharedFlow<SessionEvent> = _events.asSharedFlow()

    /** Safe to call from any thread — never suspends, never blocks. */
    fun onUnauthorized() {
        _events.tryEmit(SessionEvent.Expired)
    }

    fun onSignedOut() {
        _events.tryEmit(SessionEvent.SignedOut)
    }
}

sealed interface SessionEvent {
    /** The server rejected our token. Show "session expired" and return to login. */
    data object Expired : SessionEvent

    /** The user asked to leave. No message needed. */
    data object SignedOut : SessionEvent
}
