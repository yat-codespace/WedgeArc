package com.kookyphantom.wedgearc.billing

import android.content.Context
import android.content.pm.ApplicationInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Offline-first Pro entitlement store backed by SharedPreferences so verified
 * purchases remain active without network connectivity.
 */
class ProEntitlementManager private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _isPro = MutableStateFlow(readPersistedProState())
    val isPro: StateFlow<Boolean> = _isPro.asStateFlow()

    val isDebuggable: Boolean
        get() = (appContext.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    private fun readPersistedProState(): Boolean {
        val verifiedPurchase = prefs.getBoolean(KEY_VERIFIED_PRO, false)
        val debugOverride = isDebuggable && prefs.getBoolean(KEY_DEBUG_PRO, false)
        return verifiedPurchase || debugOverride
    }

    fun setVerifiedPro(active: Boolean) {
        prefs.edit().putBoolean(KEY_VERIFIED_PRO, active).apply()
        _isPro.value = readPersistedProState()
    }

    fun setDebugProOverride(enabled: Boolean) {
        if (!isDebuggable) return
        prefs.edit().putBoolean(KEY_DEBUG_PRO, enabled).apply()
        _isPro.value = readPersistedProState()
    }

    companion object {
        private const val PREFS_NAME = "wedgearc_pro_prefs"
        private const val KEY_VERIFIED_PRO = "verified_pro_entitlement"
        private const val KEY_DEBUG_PRO = "debug_pro_override"

        @Volatile
        private var instance: ProEntitlementManager? = null

        fun getInstance(context: Context): ProEntitlementManager {
            return instance ?: synchronized(this) {
                instance ?: ProEntitlementManager(context.applicationContext).also {
                    instance = it
                }
            }
        }
    }
}
