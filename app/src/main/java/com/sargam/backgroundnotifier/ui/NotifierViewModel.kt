package com.sargam.backgroundnotifier.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.sargam.backgroundnotifier.data.NotifierPreferences
import com.sargam.backgroundnotifier.notification.Notifications
import com.sargam.backgroundnotifier.service.NotifierController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class NotifierError { PermissionDenied, Blocked, StartFailed }

data class NotifierUiState(
    val isOn: Boolean = false,
    val error: NotifierError? = null,
)

class NotifierViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = NotifierPreferences(application)
    private val notifications = Notifications(application)

    private val _uiState = MutableStateFlow(NotifierUiState(isOn = preferences.isEnabled))
    val uiState: StateFlow<NotifierUiState> = _uiState.asStateFlow()

    fun hasPermission(): Boolean = notifications.hasPermission()

    fun start() {
        if (!notifications.canShowReminders()) {
            _uiState.value = NotifierUiState(preferences.isEnabled, NotifierError.Blocked)
            return
        }
        preferences.enable()
        startService()
    }

    fun stop() {
        preferences.disable()
        NotifierController.stop(getApplication())
        _uiState.value = NotifierUiState(isOn = false)
    }

    fun onPermissionDenied() {
        _uiState.value = NotifierUiState(preferences.isEnabled, NotifierError.PermissionDenied)
    }

    /**
     * Called whenever the screen comes to the front. If reminders should be on but
     * the service was killed (Force stop, battery manager), this restarts it.
     */
    fun refresh() {
        val allowed = notifications.canShowReminders()
        if (preferences.isEnabled) {
            startService()
            if (!allowed) _uiState.value = NotifierUiState(true, NotifierError.Blocked)
        } else {
            // Keep an existing error until the user has actually fixed it.
            val error = _uiState.value.error.takeUnless { allowed }
            _uiState.value = NotifierUiState(isOn = false, error = error)
        }
    }

    private fun startService() {
        if (NotifierController.start(getApplication())) {
            _uiState.value = NotifierUiState(isOn = true)
        } else {
            preferences.disable()
            _uiState.value = NotifierUiState(isOn = false, error = NotifierError.StartFailed)
        }
    }
}
