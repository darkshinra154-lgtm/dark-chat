package com.example.core

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.PrintWriter
import java.io.StringWriter

/**
 * Installs a lightweight uncaught-exception saver backed by SharedPreferences and renders a
 * pure-Android-View recovery screen on the next launch if a fatal crash occurred.
 *
 * Uses zero Compose/third-party dependencies so it can still display errors even when a
 * Compose, font, or library initialization failure crashes the app before the first frame.
 */
object CrashGuard {
    private const val PREFS_NAME = "dark_chat_crash_guard"
    private const val KEY_LAST_CRASH = "last_crash_trace"
    private var installed = false

    fun install(context: Context) {
        if (installed) return
        installed = true
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val sw = StringWriter()
                sw.append("Thread: ").append(thread.name).append("\n\n")
                throwable.printStackTrace(PrintWriter(sw))
                val trace = sw.toString().take(8000)
                appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_LAST_CRASH, trace)
                    .commit()
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun getLastCrash(context: Context): String? = runCatching {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LAST_CRASH, null)
            ?.takeIf { it.isNotBlank() }
    }.getOrNull()

    fun clearLastCrash(context: Context) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .remove(KEY_LAST_CRASH)
                .apply()
        }
    }

    fun showRecoveryView(activity: Activity, trace: String, onRetry: () -> Unit) {
        val pad = (20 * activity.resources.displayMetrics.density).toInt()
        val gap = (12 * activity.resources.displayMetrics.density).toInt()

        val root = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0B141A"))
            setPadding(pad, pad * 2, pad, pad)
        }

        val title = TextView(activity).apply {
            text = "ديجيتال شات — تقرير خطأ التشغيل"
            setTextColor(Color.parseColor("#00A884"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.START
        }

        val subtitle = TextView(activity).apply {
            text = "حدث خطأ غير متوقع في التشغيل السابق. يمكنك نسخ التفاصيل لإصلاحه فورًا أو إعادة المحاولة:"
            setTextColor(Color.parseColor("#E9EDEF"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setPadding(0, gap, 0, gap)
        }

        val scroll = ScrollView(activity).apply {
            setBackgroundColor(Color.parseColor("#111B21"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        val traceView = TextView(activity).apply {
            text = trace
            setTextColor(Color.parseColor("#FFD6DA"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.MONOSPACE
            setPadding(gap, gap, gap, gap)
            setTextIsSelectable(true)
        }
        scroll.addView(traceView)

        val buttonsRow = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, gap, 0, 0)
        }

        val copyBtn = Button(activity).apply {
            text = "نسخ التقرير"
            setOnClickListener {
                val cb = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cb.setPrimaryClip(ClipData.newPlainText("Digital Chat Crash", trace))
                Toast.makeText(activity, "تم نسخ تقرير الخطأ", Toast.LENGTH_SHORT).show()
            }
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val retryBtn = Button(activity).apply {
            text = "إعادة تشغيل التطبيق"
            setOnClickListener {
                clearLastCrash(activity)
                onRetry()
            }
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        buttonsRow.addView(copyBtn)
        buttonsRow.addView(retryBtn)

        root.addView(title)
        root.addView(subtitle)
        root.addView(scroll)
        root.addView(buttonsRow)

        activity.setContentView(root)
    }
}
