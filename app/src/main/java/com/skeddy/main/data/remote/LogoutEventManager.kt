package com.skeddy.main.data.remote

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

// Emits logout events when token refresh fails, so the UI layer can navigate to Login screen
@Singleton
class LogoutEventManager @Inject constructor() {

    private val _logoutEvent = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val logoutEvent: SharedFlow<Unit> = _logoutEvent.asSharedFlow()

    fun requestLogout() {
        _logoutEvent.tryEmit(Unit)
    }
}
