package com.example.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Opt-in AccessibilityService for transparent Remote Assistance status disclosure.
 * Disabled by default; never reads window content or performs silent gestures.
 */
class M10RemoteAssistAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        _isEnabled.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString()
        if (!pkg.isNullOrBlank()) {
            _lastObservedPackage.value = pkg
        }
    }

    override fun onInterrupt() {
        _isEnabled.value = false
    }

    override fun onDestroy() {
        _isEnabled.value = false
        super.onDestroy()
    }

    companion object {
        private val _isEnabled = MutableStateFlow(false)
        val isEnabled: StateFlow<Boolean> = _isEnabled.asStateFlow()

        private val _lastObservedPackage = MutableStateFlow<String?>(null)
        val lastObservedPackage: StateFlow<String?> = _lastObservedPackage.asStateFlow()
    }
}
