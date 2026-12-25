package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.CoachTone
import com.example.data.EnergyLevel
import com.example.data.MicroStep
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
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "CloudTaskSplitter"
private const val PRIMARY_TIMEOUT_MS = AiModelConfig.PRIMARY_TIMEOUT_MS
private const val FALLBACK_TIMEOUT_MS = AiModelConfig.ECONOMY_TIMEOUT_MS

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
    "deadline exceeded",
)

sealed interface CloudSplitOutcome {
    data class Success(
        val taskTitle: String,
        val encouragement: String,
        val steps: List<MicroStep>,
        val cascadedToLite: Boolean = false
    ) : CloudSplitOutcome

    data class TransientQuotaOrBusy(val reason: String) : CloudSplitOutcome
    data class NonTransientError(val reason: String) : CloudSplitOutcome
}

sealed interface CloudBrainDumpSortOutcome {
    data class Success(
        val mainTask: String,
        val parkedItems: List<String>,
        val reassurance: String,
        val cascadedToLite: Boolean = false
    ) : CloudBrainDumpSortOutcome

    data class FallbackNeeded(val reason: String) : CloudBrainDumpSortOutcome
}

class CloudTaskSplitter {

    private val breakdownSchema = Schema.obj(
        properties = mapOf(
            "taskTitle" to Schema.string(description = "Short, warm, non-intimidating 3 to 6 word title"),
            "encouragement" to Schema.string(description = "One short empathetic sentence under 14 words with zero guilt"),
            "steps" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "instruction" to Schema.string(
                            description = "A concrete, physical 2-minute micro-step starting with a gentle verb"
                        ),
                        "estimatedSeconds" to Schema.integer(
                            description = "Duration in seconds between 30 and 150"
                        ),
                        "gentleTip" to Schema.string(
                            description = "Optional reassuring micro-hint under 12 words",
                            nullable = true
                        )
                    ),
                    optionalProperties = listOf("gentleTip")
                ),
                description = "5 to 7 sequential, non-overwhelming micro-steps"
            )
        )
    )

    private val systemPrompt = content {
        text(
            "You are an empathetic ADHD executive-function coach. " +
                "Break overwhelming tasks into tiny, concrete, physical 2-minute micro-steps. " +
                "Never judge, lecture, or use productivity jargon. " +
                "Keep each instruction under 16 words, focused on a single tiny physical action. " +
                "If the user's energy is LOW_SPOON (exhausted), Step 1 MUST be a 30-second physical anchor " +
                "(e.g., stand up, take one slow breath, open the app or walk to the room). " +
                "Return valid JSON strictly matching the schema."
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = breakdownSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val brainDumpSortSchema = Schema.obj(
        properties = mapOf(
            "mainTask" to Schema.string(description = "One single easiest or highest-relief task to start first, under 10 words"),
            "parkedItems" to Schema.array(
                items = Schema.string(description = "Short standalone task pulled from the brain dump, under 10 words"),
                description = "All other separate tasks or reminders to park safely for later (1 to 8 items)"
            ),
            "reassurance" to Schema.string(description = "One warm calming sentence under 14 words with zero guilt")
        )
    )

    private val sortSystemPrompt = content {
        text(
            "You are a gentle ADHD brain-dump organizer. " +
                "Given a messy spoken or typed list of tasks and worries, pick ONE easiest concrete starting task as mainTask, " +
                "and place every other distinct task or reminder into parkedItems so the user can let go of them right now. " +
                "Never lecture or judge. Return valid JSON strictly matching the schema."
        )
    }

    private fun buildSortConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = brainDumpSortSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = AiModelConfig.PRIMARY_REASONING_MODEL,
            generationConfig = buildConfig(AiModelConfig.PRIMARY_THINKING_LEVEL),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = AiModelConfig.ECONOMY_LITE_MODEL,
            generationConfig = buildConfig(AiModelConfig.ECONOMY_THINKING_LEVEL),
            systemInstruction = systemPrompt
        )
    }

    private val primarySortModel by lazy {
        Firebase.ai.generativeModel(
            modelName = AiModelConfig.PRIMARY_REASONING_MODEL,
            generationConfig = buildSortConfig(AiModelConfig.PRIMARY_THINKING_LEVEL),
            systemInstruction = sortSystemPrompt
        )
    }

    private val fallbackSortModel by lazy {
        Firebase.ai.generativeModel(
            modelName = AiModelConfig.ECONOMY_LITE_MODEL,
            generationConfig = buildSortConfig(AiModelConfig.ECONOMY_THINKING_LEVEL),
            systemInstruction = sortSystemPrompt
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
        val msg = e.message.orEmpty().lowercase()
        return "unable to resolve host" in msg ||
            "failed to connect" in msg ||
            "timeout" in msg ||
            "quota" in msg ||
            "429" in msg
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryModel,
        fallback: GenerativeModel = fallbackModel,
        preferEcoLite: Boolean = false,
        block: suspend (GenerativeModel) -> T
    ): Pair<T, Boolean> {
        if (preferEcoLite) {
            return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) } to false
        }
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) } to false
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; failing over to economy lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) } to true
    }

    suspend fun splitTask(
        rawTask: String,
        energyLevel: EnergyLevel,
        coachTone: CoachTone = CoachTone.WARM_FRIEND,
        preferEcoLite: Boolean = false
    ): CloudSplitOutcome {
        val energyGuidance = when (energyLevel) {
            EnergyLevel.LOW_SPOON -> "User feels EXHAUSTED (low spoons). Start with a 30-second physical anchor and keep every step ultra-gentle (60-90 seconds)."
            EnergyLevel.STEADY -> "User feels OKAY (steady spoons). Make 5 to 6 friendly 2-minute steps."
            EnergyLevel.READY -> "User feels READY (good energy). Make 5 to 7 crisp, momentum-building 2-minute steps."
        }
        val prompt = "Task: \"${rawTask.trim()}\"\nEnergy state: $energyGuidance\nCoaching tone: ${coachTone.aiPromptStyle}"

        return try {
            val (jsonText, cascaded) = runWithFallback(preferEcoLite = preferEcoLite) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }

            if (jsonText.isBlank()) {
                Log.e(TAG, "Gemini returned an empty response")
                return CloudSplitOutcome.TransientQuotaOrBusy("Cloud AI returned an empty response.")
            }

            parseStructuredResponse(jsonText, rawTask, cascadedToLite = cascaded)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Cloud task breakdown timed out after fallback", e)
            CloudSplitOutcome.TransientQuotaOrBusy("Cloud AI took too long to respond.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Cloud task breakdown failed", e)
            val reason = e.localizedMessage ?: "Cloud AI request failed."
            if (isTransientAiFailure(e)) {
                CloudSplitOutcome.TransientQuotaOrBusy(reason)
            } else {
                CloudSplitOutcome.NonTransientError(reason)
            }
        }
    }

    suspend fun splitFromPhoto(
        bitmap: Bitmap,
        optionalNote: String,
        energyLevel: EnergyLevel,
        coachTone: CoachTone = CoachTone.WARM_FRIEND,
        preferEcoLite: Boolean = false
    ): CloudSplitOutcome {
        val energyGuidance = when (energyLevel) {
            EnergyLevel.LOW_SPOON -> "User feels EXHAUSTED (low spoons). Start with a 30-second physical anchor and keep every step ultra-gentle (60-90 seconds)."
            EnergyLevel.STEADY -> "User feels OKAY (steady spoons). Make 5 to 6 friendly 2-minute steps."
            EnergyLevel.READY -> "User feels READY (good energy). Make 5 to 7 crisp, momentum-building 2-minute steps."
        }
        val userContext = optionalNote.trim()
        val noteClause = if (userContext.isNotBlank()) {
            "\nUser note: \"$userContext\""
        } else {
            ""
        }

        val prompt = content {
            image(bitmap)
            text(
                "Look kindly at this photo of a task, messy room, desk, pile, or project that feels overwhelming to an ADHD brain. " +
                    "Identify concrete objects and areas actually visible in the photo and turn them into 5 to 7 tiny, non-judgmental 2-minute micro-steps, " +
                    "starting with the easiest visual win (like obvious trash or cups or one small corner)." +
                    noteClause +
                    "\nEnergy state: $energyGuidance" +
                    "\nCoaching tone: ${coachTone.aiPromptStyle}"
            )
        }

        return try {
            val (jsonText, cascaded) = runWithFallback(preferEcoLite = preferEcoLite) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }

            if (jsonText.isBlank()) {
                Log.e(TAG, "Gemini Vision returned an empty response")
                return CloudSplitOutcome.TransientQuotaOrBusy("Cloud AI returned an empty response.")
            }

            parseStructuredResponse(
                jsonText = jsonText,
                fallbackTitle = userContext.ifBlank { "Unfreeze This Space" },
                cascadedToLite = cascaded
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Cloud photo breakdown timed out after fallback", e)
            CloudSplitOutcome.TransientQuotaOrBusy("Cloud AI took too long to analyze the photo.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Cloud photo breakdown failed", e)
            val reason = e.localizedMessage ?: "Cloud Vision AI request failed."
            if (isTransientAiFailure(e)) {
                CloudSplitOutcome.TransientQuotaOrBusy(reason)
            } else {
                CloudSplitOutcome.NonTransientError(reason)
            }
        }
    }

    suspend fun sortBrainDump(
        rawDump: String,
        coachTone: CoachTone = CoachTone.WARM_FRIEND,
        preferEcoLite: Boolean = false
    ): CloudBrainDumpSortOutcome {
        val prompt = "Brain dump: \"${rawDump.trim()}\"\nCoaching tone: ${coachTone.aiPromptStyle}"
        return try {
            val (jsonText, cascaded) = runWithFallback(
                primary = primarySortModel,
                fallback = fallbackSortModel,
                preferEcoLite = preferEcoLite
            ) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }
            if (jsonText.isBlank()) {
                return CloudBrainDumpSortOutcome.FallbackNeeded("Empty sort response.")
            }
            val root = JSONObject(stripJsonFences(jsonText))
            val mainTask = root.optString("mainTask").trim()
            val reassurance = root.optString("reassurance").trim()
                .ifBlank { "Everything else is tucked safely away — just start with this one." }
            val parkedJson = root.optJSONArray("parkedItems")
            val parked = buildList {
                if (parkedJson != null) {
                    for (i in 0 until parkedJson.length()) {
                        val item = parkedJson.optString(i).trim()
                        if (item.isNotBlank() && !item.equals(mainTask, ignoreCase = true)) {
                            add(item)
                        }
                    }
                }
            }
            if (mainTask.isBlank() || parked.isEmpty()) {
                CloudBrainDumpSortOutcome.FallbackNeeded("Not enough distinct items.")
            } else {
                CloudBrainDumpSortOutcome.Success(
                    mainTask = mainTask,
                    parkedItems = parked.distinctBy { it.lowercase() }.take(8),
                    reassurance = reassurance,
                    cascadedToLite = cascaded
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Cloud brain-dump sort timed out", e)
            CloudBrainDumpSortOutcome.FallbackNeeded("Timed out.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Cloud brain-dump sort failed", e)
            CloudBrainDumpSortOutcome.FallbackNeeded(e.localizedMessage ?: "Failed.")
        }
    }

    private fun parseStructuredResponse(
        jsonText: String,
        fallbackTitle: String,
        cascadedToLite: Boolean = false
    ): CloudSplitOutcome {
        val root = runCatching { JSONObject(stripJsonFences(jsonText)) }.getOrElse {
            return CloudSplitOutcome.TransientQuotaOrBusy("Cloud AI returned malformed JSON.")
        }
        val title = root.optString("taskTitle").takeIf { it.isNotBlank() } ?: fallbackTitle.trim()
        val encouragement = root.optString("encouragement").takeIf { it.isNotBlank() }
            ?: "Just step one is enough to break the ice."
        val stepsJson = root.optJSONArray("steps")
            ?: return CloudSplitOutcome.TransientQuotaOrBusy("Cloud AI returned no steps array.")
        val steps = buildList {
            for (i in 0 until stepsJson.length()) {
                val obj = stepsJson.optJSONObject(i) ?: continue
                val instruction = obj.optString("instruction").trim()
                if (instruction.isNotBlank()) {
                    val secs = obj.optInt("estimatedSeconds", 120).coerceIn(30, 180)
                    val tip = if (obj.isNull("gentleTip")) null else obj.optString("gentleTip").takeIf { it.isNotBlank() }
                    add(
                        MicroStep(
                            instruction = instruction,
                            estimatedSeconds = secs,
                            gentleTip = tip
                        )
                    )
                }
            }
        }
        if (steps.isEmpty()) {
            return CloudSplitOutcome.TransientQuotaOrBusy("Cloud AI returned no actionable steps.")
        }
        return CloudSplitOutcome.Success(
            taskTitle = title,
            encouragement = encouragement,
            steps = steps,
            cascadedToLite = cascadedToLite
        )
    }

    private fun stripJsonFences(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("```")) return trimmed
        return trimmed
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
    }
}
