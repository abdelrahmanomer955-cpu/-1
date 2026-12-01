package com.sada.app

import android.accessibilityservice.AccessibilityService
import android.media.AudioManager
import android.view.accessibility.AccessibilityEvent

class CallAccessibilityService : AccessibilityService() {

    private var wasInCall = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        Repo.init(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!Settings.autoRecordCalls) return
        val pkg = event?.packageName?.toString().orEmpty()
        val am = getSystemService(AudioManager::class.java)
        val modeInCall = am.mode == AudioManager.MODE_IN_CALL || am.mode == AudioManager.MODE_IN_COMMUNICATION
        val isDialerWindow = pkg.contains("dialer", ignoreCase = true) ||
            pkg.contains("incall", ignoreCase = true) ||
            pkg.contains("phone", ignoreCase = true)

        val activeCall = modeInCall || (isDialerWindow && event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED)

        if (activeCall && !wasInCall) {
            wasInCall = true
            RecorderService.start(this, forceCall = true)
        } else if (!modeInCall && wasInCall && !isDialerWindow) {
            wasInCall = false
            RecorderService.stop(this)
        }
    }

    override fun onInterrupt() {
        wasInCall = false
    }
}
