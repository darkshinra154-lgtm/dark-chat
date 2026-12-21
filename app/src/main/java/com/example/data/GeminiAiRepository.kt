package com.example.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.example.core.ServerApiClient
import com.example.core.ServerApiException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val bitmap: Bitmap? = null,
    val isError: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class AiChatResult(
    val text: String,
    val interactionId: String = "",
    val model: String = "gemini-3.5-flash-lite",
    val apiMode: String = "interactions-v1beta"
)

data class AiServerStatus(
    val configured: Boolean = false,
    val textModel: String = "gemini-3.5-flash-lite",
    val imageModel: String = "gemini-nano-banana-2.1",
    val apiMode: String = "interactions-v1beta"
)

data class AiStatusCaption(
    val text: String,
    val colorHex: String
)

/**
 * Firebase-free Gemini AI repository.
 * All requests are proxied securely through the user's Node.js server (/api/ai/ routes)
 * using the Gemini v1beta Interactions API and gemini-3.5-flash-lite by default,
 * keeping GEMINI_API_KEY strictly inside server/.env (never inside the Android APK).
 */
class GeminiAiRepository(
    private val api: ServerApiClient
) {
    suspend fun checkStatus(): Result<AiServerStatus> = withContext(Dispatchers.IO) {
        try {
            val res = api.getJson("/api/ai/status", requireAuth = true)
            Result.success(
                AiServerStatus(
                    configured = res.optBoolean("configured", false),
                    textModel = res.optString("textModel", "gemini-3.5-flash-lite"),
                    imageModel = res.optString("imageModel", "gemini-nano-banana-2.1"),
                    apiMode = res.optString("apiMode", "interactions-v1beta")
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun generateChat(
        prompt: String,
        image: Bitmap? = null,
        contextSnippet: String = "",
        previousInteractionId: String = "",
        thinkingLevel: String = "minimal"
    ): Result<AiChatResult> = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().apply {
                put("prompt", prompt)
                put("thinkingLevel", thinkingLevel)
                if (contextSnippet.isNotBlank()) put("contextSnippet", contextSnippet)
                if (previousInteractionId.isNotBlank()) put("previousInteractionId", previousInteractionId)
                if (image != null) {
                    put("imageBase64", bitmapToBase64(image))
                    put("imageMime", "image/jpeg")
                }
            }
            val res = api.postJson("/api/ai/chat", payload, requireAuth = true)
            val text = res.optString("text").trim()
            if (text.isBlank()) {
                Result.failure(IllegalStateException("لم يرجع Gemini أي نص لهذه الرسالة."))
            } else {
                Result.success(
                    AiChatResult(
                        text = text,
                        interactionId = res.optString("interactionId", ""),
                        model = res.optString("model", "gemini-3.5-flash-lite"),
                        apiMode = res.optString("apiMode", "interactions-v1beta")
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: ServerApiException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun generateText(
        prompt: String,
        image: Bitmap? = null,
        contextSnippet: String = "",
        thinkingLevel: String = "minimal"
    ): Result<String> = generateChat(
        prompt = prompt,
        image = image,
        contextSnippet = contextSnippet,
        thinkingLevel = thinkingLevel
    ).map { it.text }

    fun streamText(
        prompt: String,
        image: Bitmap? = null,
        previousInteractionId: String = "",
        thinkingLevel: String = "minimal"
    ): Flow<String> = flow {
        val result = generateChat(
            prompt = prompt,
            image = image,
            previousInteractionId = previousInteractionId,
            thinkingLevel = thinkingLevel
        )
        result.fold(
            onSuccess = { emit(it.text) },
            onFailure = { err -> throw err }
        )
    }

    suspend fun generateVoiceReply(
        spokenText: String,
        previousInteractionId: String = ""
    ): Result<AiChatResult> = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().apply {
                put("spokenText", spokenText)
                if (previousInteractionId.isNotBlank()) put("previousInteractionId", previousInteractionId)
            }
            val res = api.postJson("/api/ai/voice-reply", payload, requireAuth = true)
            val text = res.optString("text").replace("*", "").replace("#", "").trim()
            if (text.isBlank()) {
                Result.failure(IllegalStateException("لم يتوفر رد صوتي."))
            } else {
                Result.success(
                    AiChatResult(
                        text = text,
                        interactionId = res.optString("interactionId", ""),
                        model = res.optString("model", "gemini-3.5-flash-lite")
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun rewriteText(
        text: String,
        tone: String,
        isArabic: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().apply {
                put("text", text)
                put("tone", tone)
                put("language", if (isArabic) "ar" else "en")
            }
            val res = api.postJson("/api/ai/rewrite", payload, requireAuth = true)
            val out = res.optString("text").trim()
            if (out.isBlank()) {
                Result.failure(IllegalStateException("لم يتم إرجاع نص معدل."))
            } else {
                Result.success(out)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun generateStatusCaption(
        mood: String,
        isArabic: Boolean
    ): Result<AiStatusCaption> = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().apply {
                put("mood", mood)
                put("language", if (isArabic) "ar" else "en")
            }
            val res = api.postJson("/api/ai/status-caption", payload, requireAuth = true)
            val out = res.optString("text").trim()
            if (out.isBlank()) {
                Result.failure(IllegalStateException("تعذر اقتراح نص للحالة."))
            } else {
                Result.success(
                    AiStatusCaption(
                        text = out,
                        colorHex = res.optString("colorHex", "#0B3F36")
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun generateOrEditImage(
        prompt: String,
        sourceImage: Bitmap? = null
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().apply {
                put("prompt", prompt)
                if (sourceImage != null) {
                    put("imageBase64", bitmapToBase64(sourceImage))
                    put("imageMime", "image/jpeg")
                }
            }
            val res = api.postJson("/api/ai/image", payload, requireAuth = true)
            val b64 = res.optString("imageBase64")
            if (b64.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException(res.optString("error").ifBlank { "لم يتم إنشاء صورة." })
                )
            }
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            if (bmp != null) {
                Result.success(bmp)
            } else {
                Result.failure(IllegalStateException("تعذر فك ترميز الصورة المولدة."))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun generateVideoStoryboard(
        topic: String,
        durationSeconds: Int,
        style: String,
        isArabic: Boolean
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().apply {
                put("topic", topic)
                put("durationSeconds", durationSeconds)
                put("style", style)
                put("language", if (isArabic) "ar" else "en")
            }
            val res = api.postJson("/api/ai/video-storyboard", payload, requireAuth = true)
            val text = res.optString("text").trim()
            if (text.isBlank()) {
                Result.failure(IllegalStateException("لم يتم إنشاء سيناريو الفيديو."))
            } else {
                Result.success(text)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun summarizeConversation(messages: List<ChatMessage>, isArabic: Boolean): Result<String> =
        withContext(Dispatchers.IO) {
            val recent = messages
                .filter { !it.deletedForAll && it.kind != "system" && it.body.isNotBlank() }
                .takeLast(25)
                .joinToString("\n") { "${it.senderName}: ${it.body.take(180)}" }
            if (recent.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException(if (isArabic) "لا توجد رسائل لتلخيصها." else "No messages to summarize.")
                )
            }
            try {
                val payload = JSONObject().apply {
                    put("contextSnippet", recent)
                    put("language", if (isArabic) "ar" else "en")
                }
                val res = api.postJson("/api/ai/summarize", payload, requireAuth = true)
                val text = res.optString("text").trim()
                if (text.isBlank()) {
                    Result.failure(IllegalStateException("تعذر تلخيص المحادثة."))
                } else {
                    Result.success(text)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun bitmapToJpegBytes(bitmap: Bitmap, quality: Int = 88): ByteArray {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        return out.toByteArray()
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val bytes = bitmapToJpegBytes(bitmap, quality = 82)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }
}
