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

data class AiServerStatus(
    val configured: Boolean = false,
    val textModel: String = "gemini-2.5-flash",
    val imageModel: String = "gemini-2.0-flash-exp-image-generation"
)

/**
 * Firebase-free Gemini AI repository.
 * All requests are proxied securely through the user's Node.js server (/api/ai/ routes),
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
                    textModel = res.optString("textModel", "gemini-2.5-flash"),
                    imageModel = res.optString("imageModel", "gemini-2.0-flash-exp-image-generation")
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun generateText(
        prompt: String,
        image: Bitmap? = null,
        contextSnippet: String = ""
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().apply {
                put("prompt", prompt)
                if (contextSnippet.isNotBlank()) put("contextSnippet", contextSnippet)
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
                Result.success(text)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: ServerApiException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun streamText(
        prompt: String,
        image: Bitmap? = null
    ): Flow<String> = flow {
        val result = generateText(prompt = prompt, image = image)
        result.fold(
            onSuccess = { text -> emit(text) },
            onFailure = { err -> throw err }
        )
    }

    suspend fun generateVoiceReply(spokenText: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val payload = JSONObject().put("spokenText", spokenText)
            val res = api.postJson("/api/ai/voice-reply", payload, requireAuth = true)
            val text = res.optString("text").replace("*", "").replace("#", "").trim()
            if (text.isBlank()) {
                Result.failure(IllegalStateException("لم يتوفر رد صوتي."))
            } else {
                Result.success(text)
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
