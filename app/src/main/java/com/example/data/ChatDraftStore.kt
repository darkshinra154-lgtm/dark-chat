package com.example.data

import android.content.Context

object ChatDraftStore {
    private const val PREFS_NAME = "digital_chat_drafts"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getDraft(context: Context, conversationId: String): String {
        if (conversationId.isBlank()) return ""
        return prefs(context).getString(conversationId, "").orEmpty()
    }

    fun saveDraft(context: Context, conversationId: String, text: String) {
        if (conversationId.isBlank()) return
        val editor = prefs(context).edit()
        val trimmed = text.trim()
        if (trimmed.isEmpty()) editor.remove(conversationId)
        else editor.putString(conversationId, text.take(2000))
        editor.apply()
    }

    fun getAllDrafts(context: Context): Map<String, String> {
        return prefs(context).all.mapNotNull { (k, v) ->
            val str = v as? String
            if (!str.isNullOrBlank()) k to str else null
        }.toMap()
    }
}
