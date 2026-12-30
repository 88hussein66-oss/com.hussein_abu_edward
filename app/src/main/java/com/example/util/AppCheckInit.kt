package com.example.util

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

private const val PENDING_SITE_KEY_PLACEHOLDER = "recaptcha-site-key-pending-publish"

object AppCheckDiagnostics {
    @Volatile
    var activeProvider: String = "غير مهيّأ"
        internal set

    @Volatile
    var lastError: String? = null
        internal set

    @Volatile
    var lastTokenPreview: String? = null
        internal set

    fun readStoredDebugSecret(context: Context): String? {
        return try {
            val app = FirebaseApp.getApps(context).firstOrNull() ?: return null
            val prefs = context.getSharedPreferences(
                "$DEBUG_STORE_PREFIX${app.persistenceKey}",
                Context.MODE_PRIVATE
            )
            prefs.getString(DEBUG_SECRET_KEY, null)?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }
}

private fun installRecaptchaIfConfigured(context: Context, firebaseApp: FirebaseApp): Boolean {
    val resId = context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
    if (resId == 0) {
        Log.e(TAG, "recaptcha_site_key string resource not found in package.")
        AppCheckDiagnostics.lastError = "مفتاح recaptcha_site_key غير موجود داخل التطبيق"
        return false
    }
    val siteKey = context.getString(resId).trim()
    if (siteKey.isBlank() || siteKey == PENDING_SITE_KEY_PLACEHOLDER) {
        Log.e(TAG, "recaptcha_site_key resource string is blank or pending publish.")
        AppCheckDiagnostics.lastError = "مفتاح recaptcha_site_key فارغ أو بانتظار النشر"
        return false
    }
    val appCheck = FirebaseAppCheck.getInstance(firebaseApp)
    appCheck.installAppCheckProviderFactory(
        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
    )
    appCheck.setTokenAutoRefreshEnabled(false)
    AppCheckDiagnostics.activeProvider = "reCAPTCHA Enterprise"
    AppCheckDiagnostics.lastError = null
    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed (on-demand tokens).")
    return true
}

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        val firebaseApp = if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        } else {
            FirebaseApp.getApps(context).firstOrNull()
        }

        if (firebaseApp == null) {
            Log.w(TAG, "Default FirebaseApp is not configured in this build; skipping App Check initialization.")
            AppCheckDiagnostics.activeProvider = "FirebaseApp غير مهيّأ"
            return
        }

        val debugToken = if (BuildConfig.DEBUG) intent?.getStringExtra(DEBUG_TOKEN_EXTRA) else null
        if (!debugToken.isNullOrEmpty()) {
            val persistenceKey = firebaseApp.persistenceKey
            val prefs = context.getSharedPreferences(
                "$DEBUG_STORE_PREFIX$persistenceKey",
                Context.MODE_PRIVATE
            )
            // Synchronous commit() is required before DebugAppCheckProviderFactory reads it.
            prefs.edit()
                .putString(DEBUG_SECRET_KEY, debugToken)
                .commit()
            Log.d(TAG, "App Check debug secret configured successfully.")

            val appCheck = FirebaseAppCheck.getInstance(firebaseApp)
            appCheck.installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            appCheck.setTokenAutoRefreshEnabled(true)
            AppCheckDiagnostics.activeProvider = "Debug (Intent Token)"
            AppCheckDiagnostics.lastError = null
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            // Real phones running GitHub Actions assembleDebug APKs launch without the AI Studio
            // debug token intent extra; use reCAPTCHA Enterprise whenever configured so App Check passes.
            val installedRecaptcha = installRecaptchaIfConfigured(context, firebaseApp)
            if (!installedRecaptcha && BuildConfig.DEBUG) {
                Log.w(TAG, "No debug token or reCAPTCHA key available; falling back to DebugAppCheckProviderFactory.")
                val appCheck = FirebaseAppCheck.getInstance(firebaseApp)
                appCheck.installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                appCheck.setTokenAutoRefreshEnabled(true)
                AppCheckDiagnostics.activeProvider = "Debug (بدون رمز مسجّل)"
            }
        }
    } catch (e: Exception) {
        AppCheckDiagnostics.lastError = e.localizedMessage ?: e.javaClass.simpleName
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
