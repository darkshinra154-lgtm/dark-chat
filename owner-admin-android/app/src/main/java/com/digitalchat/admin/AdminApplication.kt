package com.digitalchat.admin

import android.app.Application
import android.util.Log

class AdminApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e("DigitalChatAdmin", "Uncaught error on ${thread.name}", throwable)
            prev?.uncaughtException(thread, throwable)
        }
    }
}
