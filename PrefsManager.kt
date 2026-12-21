package com.applock.samsungstyle

import android.content.Context
import android.content.SharedPreferences

class PrefsManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("samsung_applock_prefs", Context.MODE_PRIVATE)

    var pin: String
        get() = prefs.getString("pin", "1234") ?: "1234"
        set(value) = prefs.edit().putString("pin", value).apply()

    // 3x3 grid indices (0..8). Default L-shape: 0-3-6-7-8
    var pattern: String
        get() = prefs.getString("pattern", "03678") ?: "03678"
        set(value) = prefs.edit().putString("pattern", value).apply()

    // "PIN" or "PATTERN"
    var defaultLockMode: String
        get() = prefs.getString("lock_mode", "PIN") ?: "PIN"
        set(value) = prefs.edit().putString("lock_mode", value).apply()

    var fingerprintEnabled: Boolean
        get() = prefs.getBoolean("fingerprint_enabled", true)
        set(value) = prefs.edit().putBoolean("fingerprint_enabled", value).apply()

    var recoveryQuestion: String
        get() = prefs.getString("recovery_q", "Aapka favorite phone brand kaunsa hai?")
            ?: "Aapka favorite phone brand kaunsa hai?"
        set(value) = prefs.edit().putString("recovery_q", value).apply()

    var recoveryAnswer: String
        get() = prefs.getString("recovery_a", "samsung") ?: "samsung"
        set(value) = prefs.edit().putString("recovery_a", value.trim().lowercase()).apply()

    var isMasterLockEnabled: Boolean
        get() = prefs.getBoolean("master_enabled", true)
        set(value) = prefs.edit().putBoolean("master_enabled", value).apply()

    fun getLockedPackages(): MutableSet<String> {
        return prefs.getStringSet("locked_packages", emptySet())?.toMutableSet() ?: mutableSetOf()
    }

    fun setAppLocked(packageName: String, locked: Boolean) {
        val current = getLockedPackages()
        if (locked) current.add(packageName) else current.remove(packageName)
        prefs.edit().putStringSet("locked_packages", current).apply()
    }

    fun isAppLocked(packageName: String): Boolean {
        return getLockedPackages().contains(packageName)
    }
}
