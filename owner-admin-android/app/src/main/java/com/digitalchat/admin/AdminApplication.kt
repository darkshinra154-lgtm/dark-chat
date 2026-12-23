package com.digitalchat.admin

import android.app.Application
import android.content.Context

class AdminApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AdminCrashGuard.install(this)
    }
}

object AdminCrashGuard {
    private const val PREFS = "admin_crash_guard"
    private const val KEY_TRACE = "last_crash_trace"

    @Volatile
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        installed = true
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val trace = buildString {
                    appendLine("${throwable.javaClass.simpleName}: ${throwable.message.orEmpty()}")
                    throwable.stackTrace.take(18).forEach { frame ->
                        appendLine("  at $frame")
                    }
                }
                appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_TRACE, trace)
                    .commit()
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun consumeLastCrash(context: Context): String? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val trace = prefs.getString(KEY_TRACE, null)
        if (!trace.isNullOrBlank()) {
            prefs.edit().remove(KEY_TRACE).apply()
            return trace
        }
        return null
    }
}
