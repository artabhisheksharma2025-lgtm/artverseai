package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import com.example.data.model.AI_ANALYSIS_CATEGORIES
import com.example.data.model.AiAnalysisRecord
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiArtMentorRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class AiArtMentorRepository {

    private val mentorSystemInstruction = content {
        text(
            """
            You are Atelier AI Mentor, a warm, encouraging, expert fine-art drawing and painting instructor.
            Rules you must strictly follow:
            1. Always be encouraging, gentle, and educational; never discourage beginners.
            2. Base your critique strictly on what is actually visible in the Reference Image and My Drawing.
            3. Do NOT pretend to detect tiny details, paper brands, or hidden strokes you cannot reliably see. If an area is blurry, cropped, or not applicable (for example, Facial Proportions on a landscape or Color Matching on a monochrome pencil sketch), state that honestly and score conservatively/fairly based on visible evidence.
            4. Explain mistakes in simple, friendly, actionable language.
            """.trimIndent()
        )
    }

    private val analysisSchema = Schema.obj(
        properties = mapOf(
            "overallScore" to Schema.integer(description = "Overall drawing score from 0 to 100"),
            "accuracyPercent" to Schema.integer(description = "Visual alignment and proportion accuracy percentage from 0 to 100"),
            "encouragingSummary" to Schema.string(description = "Warm 2-3 sentence encouraging overview grounded in visible details"),
            "categoryScores" to Schema.obj(
                properties = mapOf(
                    "drawingAccuracy" to Schema.integer(description = "0-100"),
                    "shapeAndProportion" to Schema.integer(description = "0-100"),
                    "lineQuality" to Schema.integer(description = "0-100"),
                    "shadingAndLighting" to Schema.integer(description = "0-100"),
                    "perspective" to Schema.integer(description = "0-100"),
                    "colorMatching" to Schema.integer(description = "0-100"),
                    "objectPositioning" to Schema.integer(description = "0-100"),
                    "facialProportions" to Schema.integer(description = "0-100"),
                    "detailAccuracy" to Schema.integer(description = "0-100"),
                    "overallDrawingQuality" to Schema.integer(description = "0-100")
                )
            ),
            "mistakesFound" to Schema.array(
                items = Schema.string(),
                description = "Specific visible discrepancies explained kindly"
            ),
            "goodThings" to Schema.array(
                items = Schema.string(),
                description = "Genuine strengths observed in the student's drawing"
            ),
            "areasToImprove" to Schema.array(
                items = Schema.string(),
                description = "Focused areas to work on next"
            ),
            "stepByStepGuide" to Schema.array(
                items = Schema.string(),
                description = "Ordered step-by-step correction instructions"
            ),
            "practiceSuggestions" to Schema.array(
                items = Schema.string(),
                description = "Personalized short practice drills"
            ),
            "recommendedLessons" to Schema.array(
                items = Schema.string(),
                description = "Recommended art lesson topics matching observed gaps"
            )
        )
    )

    private fun analysisConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = analysisSchema
        maxOutputTokens = 6144
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryAnalysisModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = analysisConfig(ThinkingLevel.LOW),
            systemInstruction = mentorSystemInstruction
        )
    }

    private val fallbackAnalysisModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = analysisConfig(ThinkingLevel.MINIMAL),
            systemInstruction = mentorSystemInstruction
        )
    }

    private fun coachConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryCoachModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = coachConfig(ThinkingLevel.LOW),
            systemInstruction = mentorSystemInstruction
        )
    }

    private val fallbackCoachModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = coachConfig(ThinkingLevel.MINIMAL),
            systemInstruction = mentorSystemInstruction
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun loadScaledBitmap(context: Context, uri: Uri, maxDim: Int = 1024): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                var sampleSize = 1
                val largest = maxOf(bounds.outWidth, bounds.outHeight)
                while (largest / sampleSize > maxDim * 2) {
                    sampleSize *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, opts)
                } ?: return@runCatching null

                val w = decoded.width
                val h = decoded.height
                if (w <= maxDim && h <= maxDim) {
                    decoded
                } else {
                    val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
                    val targetW = (w * ratio).toInt().coerceAtLeast(1)
                    val targetH = (h * ratio).toInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                        if (it != decoded) decoded.recycle()
                    }
                }
            }.getOrNull()
        }

    suspend fun analyzeDrawings(
        userId: String,
        title: String,
        referenceBitmap: Bitmap,
        studentBitmap: Bitmap,
        studentNotes: String,
        detailedMode: Boolean
    ): AiAnalysisRecord {
        val depthHint = if (detailedMode) {
            "Provide rich, thorough step-by-step corrections and tailored practice drills."
        } else {
            "Provide clear, concise, beginner-friendly feedback covering the most helpful next improvements."
        }

        val promptContent = content {
            text("Image 1 is the REFERENCE IMAGE the student wanted to draw:")
            image(referenceBitmap)
            text("Image 2 is MY DRAWING (the student's drawing attempt):")
            image(studentBitmap)
            text(
                """
                Compare Image 2 (My Drawing) against Image 1 (Reference Image).
                Title: $title
                Student notes: ${studentNotes.ifBlank { "None provided" }}
                $depthHint
                Evaluate all 10 categories honestly based ONLY on what is clearly visible in both images.
                Return valid JSON matching the schema.
                """.trimIndent()
            )
        }

        val jsonString = runWithFallback(
            primary = primaryAnalysisModel,
            fallback = fallbackAnalysisModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        require(jsonString.isNotBlank()) { "AI Mentor returned an empty analysis response." }
        return parseAnalysisJson(userId, title, studentNotes, jsonString)
    }

    private fun parseAnalysisJson(
        userId: String,
        title: String,
        notes: String,
        rawJson: String
    ): AiAnalysisRecord {
        val root = JSONObject(rawJson)
        val catJson = root.optJSONObject("categoryScores") ?: JSONObject()

        val mappedScores = linkedMapOf(
            AI_ANALYSIS_CATEGORIES[0] to catJson.optLong("drawingAccuracy", 75L).coerceIn(0L, 100L),
            AI_ANALYSIS_CATEGORIES[1] to catJson.optLong("shapeAndProportion", 75L).coerceIn(0L, 100L),
            AI_ANALYSIS_CATEGORIES[2] to catJson.optLong("lineQuality", 75L).coerceIn(0L, 100L),
            AI_ANALYSIS_CATEGORIES[3] to catJson.optLong("shadingAndLighting", 75L).coerceIn(0L, 100L),
            AI_ANALYSIS_CATEGORIES[4] to catJson.optLong("perspective", 75L).coerceIn(0L, 100L),
            AI_ANALYSIS_CATEGORIES[5] to catJson.optLong("colorMatching", 75L).coerceIn(0L, 100L),
            AI_ANALYSIS_CATEGORIES[6] to catJson.optLong("objectPositioning", 75L).coerceIn(0L, 100L),
            AI_ANALYSIS_CATEGORIES[7] to catJson.optLong("facialProportions", 75L).coerceIn(0L, 100L),
            AI_ANALYSIS_CATEGORIES[8] to catJson.optLong("detailAccuracy", 75L).coerceIn(0L, 100L),
            AI_ANALYSIS_CATEGORIES[9] to catJson.optLong("overallDrawingQuality", 75L).coerceIn(0L, 100L)
        )

        fun readList(key: String): List<String> {
            val arr = root.optJSONArray(key) ?: return emptyList()
            return (0 until arr.length()).mapNotNull { idx ->
                arr.optString(idx).takeIf { it.isNotBlank() }
            }
        }

        return AiAnalysisRecord(
            userId = userId,
            title = title.ifBlank { "Drawing Comparison" },
            promptNotes = notes,
            overallScore = root.optLong("overallScore", 75L).coerceIn(0L, 100L),
            accuracyPercent = root.optLong("accuracyPercent", 75L).coerceIn(0L, 100L),
            categoryScores = mappedScores,
            mistakesFound = readList("mistakesFound"),
            goodThings = readList("goodThings"),
            areasToImprove = readList("areasToImprove"),
            stepByStepGuide = readList("stepByStepGuide"),
            practiceSuggestions = readList("practiceSuggestions"),
            recommendedLessons = readList("recommendedLessons"),
            encouragingSummary = root.optString(
                "encouragingSummary",
                "Great effort! Keep practicing your foundational shapes and light-to-dark value passes."
            )
        )
    }

    fun streamArtCoachReply(question: String, contextNote: String = ""): Flow<String> = flow {
        val prompt = if (contextNote.isBlank()) question else "$contextNote\n\nStudent question: $question"
        val accumulated = StringBuilder()
        runWithFallback(
            primary = primaryCoachModel,
            fallback = fallbackCoachModel
        ) { model ->
            accumulated.clear()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(accumulated.toString())
                }
            }
        }
        if (accumulated.isBlank()) {
            error("AI Art Coach returned an empty response.")
        }
    }
}
