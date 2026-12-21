package com.applock.samsungstyle

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

class AppLockAccessibilityService : AccessibilityService() {

    private lateinit var prefs: PrefsManager

    companion object {
        @Volatile
        var lastUnlockedPackage: String? = null
        @Volatile
        var lastUnlockTimestamp: Long = 0L

        fun markUnlocked(pkg: String) {
            lastUnlockedPackage = pkg
            lastUnlockTimestamp = System.currentTimeMillis()
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefs = PrefsManager(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        if (!::prefs.isInitialized) prefs = PrefsManager(this)
        if (!prefs.isMasterLockEnabled) return

        val pkg = event.packageName?.toString() ?: return

        // Ignore own app and common system overlays/keyboards
        if (pkg == packageName ||
            pkg == "com.android.systemui" ||
            pkg.contains("inputmethod") ||
            pkg.contains("keyboard")
        ) {
            return
        }

        // If user switched to a different app (e.g. Home screen), reset unlocked session
        if (lastUnlockedPackage != null && lastUnlockedPackage != pkg) {
            lastUnlockedPackage = null
        }

        if (prefs.isAppLocked(pkg)) {
            if (pkg == lastUnlockedPackage) return

            val lockIntent = Intent(this, LockScreenActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
                putExtra("TARGET_PACKAGE", pkg)
            }
            startActivity(lockIntent)
        }
    }

    override fun onInterrupt() {
        // Required override
    }
}
