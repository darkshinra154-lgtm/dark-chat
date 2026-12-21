package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.example.core.configureAppCheck
import com.example.core.ensureFirebaseInitialized
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayOutputStream

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val bitmap: Bitmap? = null,
    val isError: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

class GeminiAiRepository(
    private val appContext: Context? = null
) {

    private fun ensureReady() {
        val ctx = appContext ?: return
        val ok = ensureFirebaseInitialized(ctx)
        if (!ok) {
            Log.e("GeminiAiRepo", "FirebaseApp could not be initialized before Gemini AI call.")
            throw IllegalStateException(
                "تعذر تهيئة Firebase AI على هذا الجهاز. تأكد من وجود google-services.json وأن التطبيق مبني بأحدث نسخة."
            )
        }
        configureAppCheck(ctx, null)
    }

    private val primaryModel by lazy {
        ensureReady()
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                temperature = 0.7f
                maxOutputTokens = 1600
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = content {
                text(
                    "You are Gemini AI inside Dark Chat, a helpful, concise, friendly assistant " +
                        "integrated into a modern messaging app. Reply in the user's language " +
                        "(Arabic when asked in Arabic, English when asked in English). Keep replies " +
                        "clear, accurate, and easy to read on mobile."
                )
            }
        )
    }

    private val fallbackModel by lazy {
        ensureReady()
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                temperature = 0.7f
                maxOutputTokens = 1400
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = content {
                text(
                    "You are Gemini AI inside Dark Chat. Reply clearly and concisely in the " +
                        "user's language (Arabic or English)."
                )
            }
        )
    }

    private val voiceFastModel by lazy {
        ensureReady()
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                temperature = 0.65f
                maxOutputTokens = 280
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = content {
                text(
                    "You are on a live voice call inside Dark Chat. Keep answers conversational, " +
                        "brief (1-3 short sentences), natural to speak aloud, with no markdown symbols. " +
                        "Match the user's language (Arabic or English)."
                )
            }
        )
    }

    private val imageModel by lazy {
        ensureReady()
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    suspend fun generateText(
        prompt: String,
        image: Bitmap? = null,
        contextSnippet: String = ""
    ): Result<String> {
        val fullPrompt = if (contextSnippet.isNotBlank()) {
            "$contextSnippet\n\nUser request:\n$prompt"
        } else {
            prompt
        }
        val reqContent = buildContent(fullPrompt, image)
        return try {
            val text = try {
                withTimeout(25_000L) {
                    primaryModel.generateContent(reqContent).text
                }
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    withTimeout(35_000L) {
                        fallbackModel.generateContent(reqContent).text
                    }
                } else {
                    throw e
                }
            } catch (_: Exception) {
                withTimeout(35_000L) {
                    fallbackModel.generateContent(reqContent).text
                }
            }
            if (text.isNullOrBlank()) {
                Result.failure(IllegalStateException("لم يرجع Gemini أي نص لهذه الرسالة."))
            } else {
                Result.success(text.trim())
            }
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) {
                Result.failure(e)
            } else {
                throw e
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun streamText(
        prompt: String,
        image: Bitmap? = null
    ): Flow<String> = flow {
        val reqContent = buildContent(prompt, image)
        var emitted = false
        try {
            primaryModel.generateContentStream(reqContent).collect { chunk ->
                val piece = chunk.text
                if (!piece.isNullOrEmpty()) {
                    emitted = true
                    emit(piece)
                }
            }
            if (!emitted) {
                val fallback = withTimeout(35_000L) { fallbackModel.generateContent(reqContent).text }
                if (!fallback.isNullOrBlank()) emit(fallback)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!emitted) {
                val fallback = withTimeout(35_000L) { fallbackModel.generateContent(reqContent).text }
                if (!fallback.isNullOrBlank()) emit(fallback) else throw e
            } else {
                throw e
            }
        }
    }

    suspend fun generateVoiceReply(spokenText: String): Result<String> {
        return try {
            val text = withTimeout(18_000L) {
                voiceFastModel.generateContent(spokenText).text
            }
            if (text.isNullOrBlank()) {
                Result.failure(IllegalStateException("لم يتوفر رد صوتي."))
            } else {
                Result.success(text.replace("*", "").replace("#", "").trim())
            }
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) Result.failure(e) else throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun generateOrEditImage(
        prompt: String,
        sourceImage: Bitmap? = null
    ): Result<Bitmap> {
        val reqContent = buildContent(prompt, sourceImage)
        return try {
            val bitmap = withTimeout(60_000L) {
                val response = imageModel.generateContent(reqContent)
                response.candidates
                    .firstOrNull()
                    ?.content
                    ?.parts
                    ?.firstNotNullOfOrNull { part ->
                        (part as? com.google.firebase.ai.type.ImagePart)?.image
                    }
            }
            if (bitmap != null) {
                Result.success(bitmap)
            } else {
                Result.failure(IllegalStateException("لم يتم إنشاء صورة. جرّب وصفاً أوضح أو مختلفاً."))
            }
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) Result.failure(e) else throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun generateVideoStoryboard(
        topic: String,
        durationSeconds: Int,
        style: String,
        isArabic: Boolean
    ): Result<String> {
        val prompt = if (isArabic) {
            """
            اكتب سيناريو وقصة مصوّرة (Storyboard) احترافية لفيديو قصير مدته $durationSeconds ثانية.
            الفكرة: $topic
            الأسلوب البصري: $style
            نظّم الناتج في مشاهد مرقّمة (المشهد 1، المشهد 2...) تشمل لكل مشهد:
            - التوقيت (من-إلى ثانية)
            - وصف اللقطة وحركة الكاميرا (Video Prompt جاهز للنسخ لأداة Veo)
            - التعليق الصوتي (Voice-over)
            - النص الظاهر على الشاشة والمؤثرات الصوتية.
            """.trimIndent()
        } else {
            """
            Write a production-ready short video storyboard ($durationSeconds seconds).
            Concept: $topic
            Visual style: $style
            Break into numbered scenes with:
            - Timestamp (start–end seconds)
            - Camera movement & visual Veo-ready prompt
            - Voice-over narration
            - On-screen text & SFX cue.
            """.trimIndent()
        }
        return generateText(prompt)
    }

    suspend fun summarizeConversation(messages: List<ChatMessage>, isArabic: Boolean): Result<String> {
        val recent = messages
            .filter { !it.deletedForAll && it.kind != "system" && it.body.isNotBlank() }
            .takeLast(25)
            .joinToString("\n") { "${it.senderName}: ${it.body.take(180)}" }
        if (recent.isBlank()) {
            return Result.failure(IllegalStateException(if (isArabic) "لا توجد رسائل لتلخيصها." else "No messages to summarize."))
        }
        val prompt = if (isArabic) {
            "لخّص أهم النقاط والقرارات في هذه المحادثة في نقاط قصيرة وواضحة بالعربية."
        } else {
            "Summarize the key points and decisions from this chat in brief bullet points."
        }
        return generateText(prompt = prompt, contextSnippet = recent)
    }

    fun bitmapToJpegBytes(bitmap: Bitmap, quality: Int = 88): ByteArray {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        return out.toByteArray()
    }

    private fun buildContent(prompt: String, image: Bitmap?): Content = content {
        if (image != null) image(image)
        text(prompt)
    }
}
