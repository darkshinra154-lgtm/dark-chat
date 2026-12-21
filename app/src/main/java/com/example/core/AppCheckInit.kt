package com.example.core

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

private fun readStringRes(context: Context, name: String): String {
    return runCatching {
        val id = context.resources.getIdentifier(name, "string", context.packageName)
        if (id != 0) context.getString(id).trim() else ""
    }.getOrDefault("")
}

/**
 * Guarantees a default FirebaseApp exists in the current process.
 * Falls back to explicit FirebaseOptions built from generated google-services string resources
 * if automatic FirebaseInitProvider lookup fails or was skipped.
 */
@Synchronized
fun ensureFirebaseInitialized(context: Context): Boolean {
    val appCtx = context.applicationContext ?: context
    return try {
        if (FirebaseApp.getApps(appCtx).isNotEmpty()) {
            return true
        }
        val autoInit = runCatching { FirebaseApp.initializeApp(appCtx) }.getOrNull()
        if (autoInit != null || FirebaseApp.getApps(appCtx).isNotEmpty()) {
            Log.d(TAG, "FirebaseApp initialized automatically.")
            return true
        }

        val appId = readStringRes(appCtx, "google_app_id")
        val apiKey = readStringRes(appCtx, "google_api_key")
        val projectId = readStringRes(appCtx, "project_id")
        if (appId.isNotBlank() && apiKey.isNotBlank() && projectId.isNotBlank()) {
            val builder = FirebaseOptions.Builder()
                .setApplicationId(appId)
                .setApiKey(apiKey)
                .setProjectId(projectId)
            readStringRes(appCtx, "google_storage_bucket").takeIf { it.isNotBlank() }?.let {
                builder.setStorageBucket(it)
            }
            readStringRes(appCtx, "gcm_defaultSenderId").takeIf { it.isNotBlank() }?.let {
                builder.setGcmSenderId(it)
            }
            FirebaseApp.initializeApp(appCtx, builder.build())
            Log.d(TAG, "FirebaseApp initialized via explicit FirebaseOptions.")
            return FirebaseApp.getApps(appCtx).isNotEmpty()
        }

        Log.e(TAG, "Missing google-services string resources (appId/apiKey/projectId).")
        false
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize FirebaseApp", e)
        false
    }
}

@Volatile
private var appCheckInstalled = false

fun configureAppCheck(context: Context, intent: Intent?) {
    val appCtx = context.applicationContext ?: context
    try {
        if (!ensureFirebaseInitialized(appCtx)) {
            Log.e(TAG, "Skipping App Check setup because FirebaseApp is not initialized.")
            return
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = appCtx.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // Synchronous commit() avoids racing DebugAppCheckProviderFactory initialization.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            if (!appCheckInstalled) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                appCheckInstalled = true
                Log.d(TAG, "DebugAppCheckProviderFactory installed.")
            }
        } else if (!appCheckInstalled) {
            val siteKey = readStringRes(appCtx, RECAPTCHA_SITE_KEY_RES)
            if (siteKey.isNotBlank()) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                )
                appCheckInstalled = true
                Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
            } else {
                Log.e(TAG, "recaptcha_site_key resource string is blank or missing.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
