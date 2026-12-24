package com.example.data

import com.example.ai.CuratedChoreLibrary
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class TimeOfDaySuggestion(
    val periodLabel: String,
    val promptLine: String,
    val pack: ChorePack
)

object TimeOfDaySuggester {
    fun suggestForHour(hourOfDay: Int): TimeOfDaySuggestion {
        val (periodLabel, promptLine, packId) = when (hourOfDay) {
            in 5..11 -> Triple(
                "Morning Routine",
                "Ease into today with zero pressure.",
                "brush_teeth"
            )
            in 12..16 -> Triple(
                "Afternoon Reset",
                "Clear mental static in 2 gentle minutes.",
                "digital_declutter"
            )
            in 17..20 -> Triple(
                "Evening Reset",
                "Give tomorrow-you a kinder kitchen landing.",
                "wash_dishes"
            )
            else -> Triple(
                "Night Wind-Down",
                "Break scrolling gently and let your brain rest.",
                "sleep_wind_down"
            )
        }
        val pack = CuratedChoreLibrary.allPacks.firstOrNull { it.id == packId }
            ?: CuratedChoreLibrary.allPacks.first()
        return TimeOfDaySuggestion(
            periodLabel = periodLabel,
            promptLine = promptLine,
            pack = pack
        )
    }

    fun suggestNow(): TimeOfDaySuggestion {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return suggestForHour(hour)
    }
}

data class PersistedSessionSnapshot(
    val session: ActiveSession,
    val timerRemainingSeconds: Int
)

object SessionSnapshotSerializer {
    fun toJson(session: ActiveSession, timerRemainingSeconds: Int): String {
        val stepsArray = JSONArray()
        session.steps.forEach { step ->
            stepsArray.put(
                JSONObject().apply {
                    put("id", step.id)
                    put("instruction", step.instruction)
                    put("estimatedSeconds", step.estimatedSeconds)
                    put("gentleTip", step.gentleTip ?: "")
                    put("isCompleted", step.isCompleted)
                    put("shrinkLevel", step.shrinkLevel)
                    put("originalInstruction", step.originalInstruction)
                }
            )
        }
        val sourceKey = when (session.source) {
            BreakdownSource.CustomSavedPack -> "custom_pack"
            BreakdownSource.CuratedLibrary -> "curated"
            BreakdownSource.LocalCache -> "cache"
            BreakdownSource.CloudAi -> "cloud_ai"
            BreakdownSource.PhotoVisionAi -> "vision_ai"
            BreakdownSource.OfflineHeuristic -> "offline"
            BreakdownSource.ManualChop -> "manual"
        }
        return JSONObject().apply {
            put("id", session.id)
            put("taskTitle", session.taskTitle)
            put("encouragement", session.encouragement)
            put("energyLevel", session.energyLevel.name)
            put("currentStepIndex", session.currentStepIndex)
            put("sourceKey", sourceKey)
            put("focusedSecondsTotal", session.focusedSecondsTotal)
            put("isSavedAsPack", session.isSavedAsPack)
            put("createdAtMillis", session.createdAtMillis)
            put("timerRemainingSeconds", timerRemainingSeconds)
            put("steps", stepsArray)
        }.toString()
    }

    fun fromJson(json: String): PersistedSessionSnapshot? {
        return runCatching {
            val obj = JSONObject(json)
            val arr = obj.optJSONArray("steps") ?: return null
            val steps = buildList {
                for (i in 0 until arr.length()) {
                    val s = arr.optJSONObject(i) ?: continue
                    val instruction = s.optString("instruction").trim()
                    if (instruction.isBlank()) continue
                    add(
                        MicroStep(
                            id = s.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                            instruction = instruction,
                            estimatedSeconds = s.optInt("estimatedSeconds", 120).coerceIn(20, 600),
                            gentleTip = s.optString("gentleTip").takeIf { it.isNotBlank() },
                            isCompleted = s.optBoolean("isCompleted", false),
                            shrinkLevel = s.optInt("shrinkLevel", 0),
                            originalInstruction = s.optString("originalInstruction", instruction)
                        )
                    )
                }
            }
            if (steps.isEmpty()) return null
            val energy = runCatching {
                EnergyLevel.valueOf(obj.optString("energyLevel", EnergyLevel.STEADY.name))
            }.getOrDefault(EnergyLevel.STEADY)
            val source = when (obj.optString("sourceKey")) {
                "custom_pack" -> BreakdownSource.CustomSavedPack
                "curated" -> BreakdownSource.CuratedLibrary
                "cache" -> BreakdownSource.LocalCache
                "cloud_ai" -> BreakdownSource.CloudAi
                "vision_ai" -> BreakdownSource.PhotoVisionAi
                "manual" -> BreakdownSource.ManualChop
                else -> BreakdownSource.OfflineHeuristic
            }
            val safeIdx = obj.optInt("currentStepIndex", 0).coerceIn(0, steps.lastIndex)
            val session = ActiveSession(
                id = obj.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
                taskTitle = obj.optString("taskTitle", "Saved Focus Session"),
                encouragement = obj.optString("encouragement", "Pick up gently right where you paused."),
                energyLevel = energy,
                steps = steps,
                currentStepIndex = safeIdx,
                source = source,
                focusedSecondsTotal = obj.optInt("focusedSecondsTotal", 0).coerceAtLeast(0),
                isSavedAsPack = obj.optBoolean("isSavedAsPack", false),
                createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
            )
            val remaining = obj.optInt(
                "timerRemainingSeconds",
                steps[safeIdx].estimatedSeconds
            ).coerceIn(10, 600)
            PersistedSessionSnapshot(session = session, timerRemainingSeconds = remaining)
        }.getOrNull()
    }
}
