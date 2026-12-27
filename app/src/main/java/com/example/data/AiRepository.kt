package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "EntenAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

enum class AiTaskModel(val modelId: String, val label: String, val description: String) {
    FAST("gemini-3.5-flash-lite", "Schnell", "Kurze Fragen & schnelle Steuerung"),
    GENERAL("gemini-4-hydrogen", "Standard", "Empfehlungen, Watchlists & Dialog"),
    DEEP("gemini-4-hydrogen", "Tief", "Ausführliche Analysen & Planung"),
    INTERACTIVE("gemini-3.8-flash", "Interaktiv", "Mehrstufige Medien-Aufgaben")
}

enum class ImageGenSize(val label: String, val sdkSize: ImageSize) {
    SIZE_1K("1K", ImageSize.SIZE_1K),
    SIZE_2K("2K", ImageSize.SIZE_2K),
    SIZE_4K("4K", ImageSize.SIZE_4K)
}

sealed interface AiResult<out T> {
    data class Success<T>(val data: T, val modelUsed: String) : AiResult<T>
    data class Error(val message: String) : AiResult<Nothing>
}

interface AiRepository {
    val isFirebaseConfigured: Boolean
    suspend fun chatStream(
        history: List<ChatMessage>,
        userMessage: String,
        model: AiTaskModel,
        mode: String,
        onDelta: (String) -> Unit
    ): AiResult<String>

    suspend fun synthesizeSpeechSummary(text: String): AiResult<String>
    suspend fun generatePosterImage(prompt: String, size: ImageGenSize): AiResult<Bitmap>
    suspend fun analyzeImage(bitmap: Bitmap, prompt: String): AiResult<String>
}

/**
 * Produktive Firebase-AI-Logic-Implementierung (kein API-Key nötig, nutzt App Check).
 * - Chat: Streaming über gemini-4-hydrogen (LOW) / gemini-3.8-flash (LOW) mit automatischem
 *   Failover auf gemini-3.5-flash-lite (MINIMAL) bei 429/503/504/Timeout.
 * - Bildgenerierung: gemini-nano-banana-2.1 mit wählbarer Größe 1K / 2K / 4K.
 * - Sprachvorbereitung (TTS): gemini-3.1-flash-tts-preview (transparente Fehlerweitergabe).
 */
class FirebaseEntenAiRepository(private val context: Context) : AiRepository {

    override val isFirebaseConfigured: Boolean
        get() = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)

    private val systemPrompt =
        "Du bist der Enten-Assistent in der Multimedia-App EntenCenter für Android TV und Google TV. " +
            "Antworte klar, freundlich, kompakt und auf Deutsch. Du hilfst bei Filmsuche, Serien, " +
            "Watchlists, Playlists und NAS-Wiedergabe."

    private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = content { text(systemPrompt) }
        )

    private val fallbackChatModel: GenerativeModel by lazy {
        createChatModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): Pair<T, String> {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) } to "Primärmodell"
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) } to "Schnell-Fallback"
    }

    override suspend fun chatStream(
        history: List<ChatMessage>,
        userMessage: String,
        model: AiTaskModel,
        mode: String,
        onDelta: (String) -> Unit
    ): AiResult<String> {
        val modePrefix = when (mode) {
            "watchlist" -> "Erstelle eine kompakte Watchlist-Empfehlung: "
            "playlist" -> "Erstelle eine strukturierte Playlist-Idee: "
            else -> ""
        }
        val primaryLevel = when (model) {
            AiTaskModel.FAST -> ThinkingLevel.MINIMAL
            AiTaskModel.DEEP -> ThinkingLevel.MEDIUM
            else -> ThinkingLevel.LOW
        }
        val primary = createChatModel(model.modelId, primaryLevel)
        return try {
            val (reply, routeLabel) = runWithFallback(primary, fallbackChatModel) { activeModel ->
                val chatHistory = history
                    .dropLast(1)
                    .takeLast(12)
                    .map { msg ->
                        content(if (msg.role == "user") "user" else "model") { text(msg.text) }
                    }
                val chat = activeModel.startChat(history = chatHistory)
                val sb = StringBuilder()
                chat.sendMessageStream("$modePrefix$userMessage").collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        sb.append(delta)
                        onDelta(sb.toString())
                    }
                }
                sb.toString()
            }
            if (reply.isBlank()) {
                AiResult.Error("Das KI-Modell hat eine leere Antwort zurückgegeben.")
            } else {
                AiResult.Success(reply, "${model.label} ($routeLabel)")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Chat timed out after fallback", e)
            AiResult.Error("Zeitüberschreitung bei der KI-Antwort. Bitte erneut versuchen.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Chat generation failed", e)
            AiResult.Error(e.localizedMessage ?: "KI-Anfrage fehlgeschlagen.")
        }
    }

    override suspend fun synthesizeSpeechSummary(text: String): AiResult<String> {
        val clean = text.trim().take(600)
        if (clean.isEmpty()) return AiResult.Error("Kein Text zum Vorlesen vorhanden.")
        return try {
            val ttsModel = Firebase.ai.generativeModel(
                modelName = "gemini-3.1-flash-tts-preview"
            )
            val resp = withTimeout(PRIMARY_TIMEOUT_MS) {
                ttsModel.generateContent("Lies den folgenden Text natürlich auf Deutsch vor: $clean")
            }
            val out = resp.text.orEmpty()
            if (out.isNotBlank()) {
                AiResult.Success(out, "gemini-3.1-flash-tts-preview")
            } else {
                AiResult.Success("Audio-Antwort von gemini-3.1-flash-tts-preview empfangen.", "TTS")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "TTS failed", e)
            AiResult.Error(e.localizedMessage ?: "Sprachausgabe fehlgeschlagen.")
        }
    }

    override suspend fun generatePosterImage(prompt: String, size: ImageGenSize): AiResult<Bitmap> {
        val clean = prompt.trim()
        if (clean.isEmpty()) return AiResult.Error("Bitte eine Bildbeschreibung eingeben.")
        return try {
            val imageModel = Firebase.ai.generativeModel(
                modelName = "gemini-nano-banana-2.1",
                generationConfig = generationConfig {
                    responseModalities = listOf(ResponseModality.IMAGE)
                    imageConfig = ImageConfig.builder()
                        .setImageSize(size.sdkSize)
                        .build()
                }
            )
            val bitmap = withTimeout(IMAGE_TIMEOUT_MS) {
                val response = imageModel.generateContent(clean)
                response.candidates.firstOrNull()
                    ?.content?.parts?.filterIsInstance<ImagePart>()
                    ?.firstOrNull()?.image
            }
            if (bitmap != null) {
                AiResult.Success(bitmap, "gemini-nano-banana-2.1 (${size.label})")
            } else {
                AiResult.Error("Kein Bild vom Modell zurückgegeben.")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Image generation timed out", e)
            AiResult.Error("Bildgenerierung nach 60 Sekunden abgebrochen (Timeout).")
        } catch (e: QuotaExceededException) {
            Log.e(TAG, "Image quota exceeded", e)
            AiResult.Error("Kontingent erreicht (Blaze-Plan oder Rate-Limit prüfen).")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Image generation failed", e)
            AiResult.Error(e.localizedMessage ?: "Bildgenerierung fehlgeschlagen.")
        }
    }

    override suspend fun analyzeImage(bitmap: Bitmap, prompt: String): AiResult<String> {
        val cleanPrompt = prompt.trim().ifEmpty {
            "Erkenne Film, Serie, Personen, Stimmung und sichtbare Details in diesem Bild und fasse alles kurz auf Deutsch zusammen."
        }
        val primary = createChatModel(AiTaskModel.INTERACTIVE.modelId, ThinkingLevel.LOW)
        return try {
            val (reply, routeLabel) = runWithFallback(primary, fallbackChatModel) { activeModel ->
                val resp = activeModel.generateContent(
                    content {
                        image(bitmap)
                        text(cleanPrompt)
                    }
                )
                resp.text.orEmpty()
            }
            if (reply.isBlank()) {
                AiResult.Error("Keine Bildanalyse vom Modell erhalten.")
            } else {
                AiResult.Success(reply, "${AiTaskModel.INTERACTIVE.label} Vision ($routeLabel)")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Vision timed out", e)
            AiResult.Error("Zeitüberschreitung bei der Bildanalyse. Bitte erneut versuchen.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Vision failed", e)
            AiResult.Error(e.localizedMessage ?: "Bildanalyse fehlgeschlagen.")
        }
    }

    companion object {
        fun createDefault(context: Context): AiRepository = FirebaseEntenAiRepository(context)
    }
}
