package com.example.ai

import com.google.firebase.ai.type.ThinkingLevel

/**
 * Single source of truth for AI capability roles, timeouts, and free-tier guardrails.
 * Never hardcode model names inside ViewModels or Composables — swap models here in one place.
 */
object AiModelConfig {
    // Tier 1 — Primary reasoning/multimodal model (used when quota < 80% and Eco Lite is off)
    const val PRIMARY_REASONING_MODEL = "gemini-4-hydrogen"
    val PRIMARY_THINKING_LEVEL: ThinkingLevel = ThinkingLevel.LOW
    const val PRIMARY_TIMEOUT_MS = 25_000L

    // Tier 2 — Economy Lite model (auto-activated on transient 429/503/timeout, >= 80% usage, or Eco Lite Mode)
    const val ECONOMY_LITE_MODEL = "gemini-3.5-flash-lite"
    val ECONOMY_THINKING_LEVEL: ThinkingLevel = ThinkingLevel.MINIMAL
    const val ECONOMY_TIMEOUT_MS = 35_000L

    // Free-tier hygiene & user-friendly quota thresholds
    const val DEFAULT_DAILY_LIMIT = 5
    const val GRACE_CREDITS_AMOUNT = 3
    const val SOFT_NUDGE_THRESHOLD = 0.80f
    const val DEDUPE_CACHE_WINDOW_MS = 45_000L
    const val MAX_PHOTO_EDGE_PX = 1024
}
