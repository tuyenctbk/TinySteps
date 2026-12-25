package com.example.ai

import com.example.data.EnergyLevel
import com.example.data.MicroStep
import java.util.Locale

object HeuristicTaskSplitter {

    private enum class Domain {
        CLEANING,
        WRITING_CREATING,
        ADMIN_COMMUNICATION,
        STUDY_LEARNING,
        SELF_CARE,
        ERRAND_PHYSICAL,
        GENERAL
    }

    fun split(rawInput: String, energyLevel: EnergyLevel): Triple<String, String, List<MicroStep>> {
        val cleaned = rawInput.trim().replace(Regex("\\s+"), " ")
        val title = cleaned.replaceFirstChar { it.titlecase(Locale.US) }.take(48)

        // Split compound tasks ("clean desk and reply to Alex, then pack bag")
        val compoundParts = cleaned
            .split(Regex("\\s+(?:and then|then|and)\\s+|\\s*,\\s*|\\s*;\\s*", RegexOption.IGNORE_CASE))
            .map { it.trim() }
            .filter { it.length >= 3 }

        val steps = mutableListOf<MicroStep>()

        if (energyLevel == EnergyLevel.LOW_SPOON) {
            steps.add(
                MicroStep(
                    instruction = "Take one slow breath and put your body in the right spot for \"${extractFocusPhrase(cleaned)}\".",
                    estimatedSeconds = 30,
                    gentleTip = "Just showing up to the starting line counts."
                )
            )
        }

        if (compoundParts.size >= 2) {
            compoundParts.take(4).forEachIndexed { index, part ->
                val phrase = extractFocusPhrase(part)
                steps.add(
                    MicroStep(
                        instruction = "Set up just what you need for \"$phrase\" (don't finish it yet).",
                        estimatedSeconds = 60,
                        gentleTip = if (index == 0) "One tiny piece at a time." else null
                    )
                )
                steps.add(
                    MicroStep(
                        instruction = "Spend 2 gentle minutes doing the easiest first bit of \"$phrase\".",
                        estimatedSeconds = energyLevel.stepDurationSeconds,
                        gentleTip = "Stop at the chime or keep rolling — your choice."
                    )
                )
            }
        } else {
            val domain = classifyDomain(cleaned)
            val focus = extractFocusPhrase(cleaned)
            val duration = energyLevel.stepDurationSeconds

            val domainTemplates = when (domain) {
                Domain.CLEANING -> listOf(
                    "Grab a bag or bin and clear just 3 obvious items from $focus." to "No sorting yet — just make space.",
                    "Move anything that doesn't belong in $focus into one single 'sort later' pile." to null,
                    "Do a fast 2-minute wipe or tidy on the easiest visible section of $focus." to "Good enough beats spotless.",
                    "Toss trash or put away just 3 items from your pile." to null,
                    "Step back, admire the visible difference in $focus, and decide if you're done!" to "Partial progress is still a win."
                )

                Domain.WRITING_CREATING -> listOf(
                    "Open your workspace or doc for $focus and type ONLY a rough title." to "Permission to make an ugly draft.",
                    "Brain-dump 3 messy bullet points for $focus without editing a single word." to null,
                    "Expand just the easiest bullet point into 2 quick sentences or a tiny sketch." to "Momentum beats perfection.",
                    "Do one more 2-minute pass on the next small piece of $focus." to null,
                    "Save your progress and jot a 5-word note for where to resume next time." to "Future-you will thank you."
                )

                Domain.ADMIN_COMMUNICATION -> listOf(
                    "Open the app, tab, or envelope for $focus — just look, no action yet." to "Looking breaks half the dread.",
                    "Gather the single piece of info, link, or file needed for $focus." to null,
                    "Write or fill in just the first two lines/fields for $focus." to "Short and plain is totally fine.",
                    "Finish the core action for $focus without over-polishing." to null,
                    "Hit send, save, or submit — then close the tab immediately!" to "Breathe out — you beat the wall of awful."
                )

                Domain.STUDY_LEARNING -> listOf(
                    "Open your materials for $focus and hide everything except page or section 1." to "Tunnel vision protects your brain.",
                    "Skim headings and key words for $focus for 2 relaxed minutes." to null,
                    "Write 2 messy takeaways from $focus in your own words." to "Teaching yourself locks it in.",
                    "Try just ONE small problem, example, or flashcard for $focus." to null,
                    "Bookmark your spot and bank this study win!" to "Tiny sprints beat marathon cramming."
                )

                Domain.SELF_CARE -> listOf(
                    "Pick out the one tiny item you need for $focus and place it within reach." to "Gentle transitions only.",
                    "Start $focus for just 60 seconds — give yourself full permission to stop early." to null,
                    "Do the easiest essential part of $focus at a slow, kind pace." to "Half-doing it still helps you.",
                    "Wrap up gently and take one cozy breath to celebrate caring for yourself." to null
                )

                Domain.ERRAND_PHYSICAL -> listOf(
                    "Write down the top 2 essentials for $focus so your brain doesn't have to hold them." to null,
                    "Put keys, wallet, or gear for $focus right in front of you." to "Remove exit friction.",
                    "Put on shoes or take the first physical step to begin $focus." to null,
                    "Complete just the primary part of $focus and skip any non-essential extras." to null,
                    "Drop your things down, drink some water, and bank your win." to null
                )

                Domain.GENERAL -> listOf(
                    "Gather just the 1–2 things (or open the 1 tab) you need for $focus." to "Setup without pressure.",
                    "Pick the absolute easiest, smallest corner of $focus to touch first." to null,
                    "Work on just that one tiny piece of $focus for 2 gentle minutes." to "No need to finish the whole thing.",
                    "Do one more 2-minute micro-chunk of $focus if you still have flow." to null,
                    "Pause at the chime — bank this win or leave a tiny breadcrumb for later." to "Showing up was the hardest part."
                )
            }

            domainTemplates.forEach { (instruction, tip) ->
                steps.add(
                    MicroStep(
                        instruction = instruction,
                        estimatedSeconds = duration,
                        gentleTip = tip
                    )
                )
            }
        }

        val encouragement = when (energyLevel) {
            EnergyLevel.LOW_SPOON -> "Low-spoon days deserve extra kindness. Just step one is a victory."
            EnergyLevel.STEADY -> "One tiny 2-minute step at a time — ignore the rest for now."
            EnergyLevel.READY -> "Let's turn that big task into effortless 2-minute wins."
        }

        return Triple(title, encouragement, steps)
    }

    /**
     * Graceful offline / quota-exceeded fallback for Photo Overwhelm Unfreezer.
     * Uses the classic ADHD 5-category visual declutter method when Gemini Vision is unavailable.
     */
    fun splitPhotoFallback(optionalNote: String, energyLevel: EnergyLevel): Triple<String, String, List<MicroStep>> {
        val cleaned = optionalNote.trim()
        val title = if (cleaned.isNotBlank()) {
            cleaned.replaceFirstChar { it.titlecase(Locale.US) }.take(44)
        } else {
            "Unfreeze This Space"
        }
        val duration = energyLevel.stepDurationSeconds
        val steps = mutableListOf<MicroStep>()

        if (energyLevel == EnergyLevel.LOW_SPOON) {
            steps.add(
                MicroStep(
                    instruction = "Take one calm breath and pick just ONE small corner of the photo to focus on.",
                    estimatedSeconds = 30,
                    gentleTip = "Ignore the rest of the frame — tunnel vision works wonders."
                )
            )
        }

        val visualTemplates = listOf(
            "Grab a trash bag and toss just 3 obvious pieces of trash you can see right now." to "No sorting — trash is the fastest visual win.",
            "Collect any cups, plates, or bottles from this spot and carry them to the sink." to null,
            "Gather loose clothes, papers, or items that belong elsewhere into one single 'move later' pile." to "One pile beats ten scattered decisions.",
            "Clear and straighten just one hand-sized clear patch on the main surface." to "Creating one calm patch lowers visual noise.",
            "Put away just 3 items from your pile, then pause and look at the difference!" to "Done enough beats perfect every time."
        )

        visualTemplates.forEach { (instruction, tip) ->
            steps.add(
                MicroStep(
                    instruction = instruction,
                    estimatedSeconds = duration,
                    gentleTip = tip
                )
            )
        }

        val encouragement = "Visual clutter is loud, not permanent. Just clear one tiny layer at a time."
        return Triple(title, encouragement, steps)
    }

    /**
     * Zero-AI "Too big? Shrink it" panic button!
     * Deterministically cuts cognitive friction down to a 20–30 second physical micro-action.
     */
    fun shrinkStep(step: MicroStep): MicroStep {
        val nextLevel = (step.shrinkLevel + 1).coerceAtMost(3)
        val original = step.originalInstruction
        val lower = original.lowercase(Locale.US)

        val shrunkInstruction = when (nextLevel) {
            1 -> when {
                lower.contains("clean") || lower.contains("tidy") || lower.contains("wipe") ->
                    "Just pick up or wipe ONE single item — nothing else."
                lower.contains("wash") || lower.contains("dishes") || lower.contains("load") ->
                    "Just walk to the sink and rinse ONE cup or spoon."
                lower.contains("write") || lower.contains("draft") || lower.contains("type") || lower.contains("reply") ->
                    "Type just 5 messy words — even 'Quick note about...' counts."
                lower.contains("read") || lower.contains("study") || lower.contains("skim") ->
                    "Read just the first heading and 2 lines — stop right there if needed."
                lower.contains("apply") || lower.contains("submit") || lower.contains("form") ->
                    "Just open the link and fill in only your name — nothing else yet."
                lower.contains("laundry") || lower.contains("clothes") || lower.contains("fold") ->
                    "Toss just 2 pieces of clothing into the basket."
                lower.contains("pack") || lower.contains("gather") || lower.contains("collect") ->
                    "Grab just ONE item and set it in the right spot."
                lower.contains("shower") || lower.contains("brush") ->
                    "Just walk into the bathroom and turn the faucet on for 5 seconds."
                else ->
                    "Do just the first 20 seconds of this: touch or open the very first thing needed."
            }

            2 -> "Shrink mode: just stand up (or shift posture) and look at where this task lives."

            else -> "Micro-anchor: take one slow deep breath, wiggle your fingers, and tap Done when ready."
        }

        val shrunkSeconds = when (nextLevel) {
            1 -> 45
            2 -> 30
            else -> 20
        }

        val tip = when (nextLevel) {
            1 -> "Way smaller — 45 seconds max."
            2 -> "Tiny physical anchor to gently unfreeze."
            else -> "Smallest possible step. Zero shame, pure kindness."
        }

        return step.copy(
            instruction = shrunkInstruction,
            estimatedSeconds = shrunkSeconds,
            gentleTip = tip,
            shrinkLevel = nextLevel
        )
    }

    /**
     * Breaks one heavy or stuck Focus Shield step into two sequential, half-sized micro-steps
     * so users never hit a wall mid-session.
     */
    fun splitStepIntoTwo(step: MicroStep): Pair<MicroStep, MicroStep> {
        val sourceText = step.instruction.trim().trimEnd('.')
        val halfSeconds = (step.estimatedSeconds / 2).coerceIn(30, 90)
        val seamMatch = Regex("(?i)\\s+(?:and then|then|and|before|plus)\\s+|\\s*[—;,]\\s+").find(sourceText)
        if (seamMatch != null) {
            val left = sourceText.substring(0, seamMatch.range.first).trim()
            val right = sourceText.substring(seamMatch.range.last + 1).trim()
            if (left.length >= 10 && right.length >= 10) {
                val firstText = left.replaceFirstChar { it.titlecase(Locale.US) } + "."
                val secondText = right.replaceFirstChar { it.titlecase(Locale.US) } + "."
                return Pair(
                    MicroStep(
                        instruction = firstText,
                        estimatedSeconds = halfSeconds,
                        gentleTip = "Just this first half — ignore part two for now."
                    ),
                    MicroStep(
                        instruction = secondText,
                        estimatedSeconds = halfSeconds,
                        gentleTip = step.gentleTip ?: "One calm breath, then finish the second half."
                    )
                )
            }
        }

        val lower = sourceText.lowercase(Locale.US)
        val (first, second) = when {
            lower.contains("clean") || lower.contains("tidy") || lower.contains("wipe") ->
                "Just gather the cloth or bag you need — stop once it's in your hand." to
                    "Clear or wipe just one small corner for ${halfSeconds}s."
            lower.contains("wash") || lower.contains("dishes") || lower.contains("sink") ->
                "Walk to the sink and stack just 2 items neatly." to
                    "Rinse just those 2 items — leave the rest for later."
            lower.contains("write") || lower.contains("draft") || lower.contains("reply") || lower.contains("email") ->
                "Open the blank reply or page and type just the greeting or title." to
                    "Add 1 short messy sentence without editing it."
            lower.contains("read") || lower.contains("study") || lower.contains("skim") ->
                "Open to the right page and scan only the headings." to
                    "Read just the first short paragraph or note one keyword."
            lower.contains("laundry") || lower.contains("clothes") || lower.contains("fold") ->
                "Pick out just 2 easy items of clothing." to
                    "Put away or fold just those 2 items."
            lower.contains("pack") || lower.contains("gather") || lower.contains("collect") ->
                "Set the bag or spot open right in front of you." to
                    "Drop just 1–2 obvious items into it."
            lower.contains("shower") || lower.contains("brush") ->
                "Walk to the bathroom and grab your towel or toothbrush." to
                    "Start gently for just 30 seconds — stopping early is allowed."
            else ->
                "Set up the very first thing you need for: \"$sourceText\"." to
                    "Do just the easiest first bit of it for ${halfSeconds}s."
        }

        return Pair(
            MicroStep(
                instruction = first,
                estimatedSeconds = halfSeconds,
                gentleTip = "First tiny half — zero pressure to rush."
            ),
            MicroStep(
                instruction = second,
                estimatedSeconds = halfSeconds,
                gentleTip = step.gentleTip ?: "Second tiny half — you're already halfway there."
            )
        )
    }

    /**
     * Quick check to surface the calm "Sort 1 Main + Park Rest" helper only when a user
     * enters or speaks a rambling multi-item brain dump.
     */
    fun looksMultiItemBrainDump(rawInput: String): Boolean {
        val cleaned = rawInput.trim()
        if (cleaned.length < 28) return false
        val parts = extractBrainDumpClauses(cleaned)
        return parts.size >= 2
    }

    /**
     * Tier-3 zero-cost local sorter that extracts one calm main focus task and safely
     * parks the remaining thoughts so ADHD brains don't freeze staring at a wall of text.
     */
    fun sortBrainDump(rawInput: String): Pair<String, List<String>>? {
        val parts = extractBrainDumpClauses(rawInput)
        if (parts.size < 2) return null
        val mainTask = cleanClauseForTask(parts.first())
        val parked = parts
            .drop(1)
            .map { cleanClauseForTask(it) }
            .filter { it.isNotBlank() && !it.equals(mainTask, ignoreCase = true) }
            .distinctBy { it.lowercase(Locale.US) }
            .take(8)
        if (parked.isEmpty()) return null
        return mainTask to parked
    }

    private fun extractBrainDumpClauses(rawInput: String): List<String> {
        val normalized = rawInput.trim().replace(Regex("\\s+"), " ")
        return normalized
            .split(
                Regex(
                    "(?i)\\s*(?:,|;|\\n|\\.\\s+|\\b(?:and then|also need to|also|plus|oh and|then I need to|need to also|and)\\b)\\s*"
                )
            )
            .map { it.trim().trim('.', ',', ';') }
            .filter { it.length >= 4 }
    }

    private fun cleanClauseForTask(clause: String): String {
        val stripped = clause
            .replace(
                Regex("(?i)^(?:i need to|i have to|i should|i gotta|oh|um|uh|maybe|don't forget to|remember to|also|then|please)\\s+"),
                ""
            )
            .trim()
        return stripped.replaceFirstChar { it.titlecase(Locale.US) }.take(72)
    }

    private fun classifyDomain(input: String): Domain {
        val normalized = input.lowercase(Locale.US).replace(Regex("[^a-z0-9\\s]"), " ").replace(Regex("\\s+"), " ").trim()
        val tokens = normalized.split(" ").filter { it.isNotBlank() }.toSet()
        val padded = " $normalized "
        fun matchesAny(keywords: List<String>): Boolean = keywords.any { kw ->
            if (kw.contains(" ")) {
                padded.contains(" $kw ")
            } else {
                kw in tokens || (kw.length >= 4 && tokens.any { it.startsWith(kw) })
            }
        }
        return when {
            matchesAny(listOf("clean", "tidy", "wash", "sweep", "vacuum", "declutter", "trash", "kitchen", "room", "desk", "garage", "car", "floor", "mop", "laundry")) ->
                Domain.CLEANING
            matchesAny(listOf("write", "essay", "report", "slides", "deck", "code", "design", "draw", "blog", "draft", "proposal", "script", "plan", "create")) ->
                Domain.WRITING_CREATING
            matchesAny(listOf("email", "reply", "call", "text", "tax", "taxes", "bill", "bills", "invoice", "apply", "resume", "form", "visa", "bank", "doctor", "appointment", "dm", "message", "schedule")) ->
                Domain.ADMIN_COMMUNICATION
            matchesAny(listOf("study", "exam", "read", "book", "chapter", "homework", "course", "lecture", "research", "learn", "practice", "review")) ->
                Domain.STUDY_LEARNING
            matchesAny(listOf("shower", "brush", "eat", "cook", "sleep", "meds", "workout", "stretch", "walk", "gym", "water", "hygiene")) ->
                Domain.SELF_CARE
            matchesAny(listOf("buy", "shop", "grocery", "groceries", "pack", "errand", "errands", "mail", "return", "drop off", "pick up", "fix", "repair")) ->
                Domain.ERRAND_PHYSICAL
            else -> Domain.GENERAL
        }
    }

    private fun extractFocusPhrase(input: String): String {
        val stripped = input
            .replace(Regex("^(i need to|i have to|please|help me|need to|have to|gotta|must)\\s+", RegexOption.IGNORE_CASE), "")
            .trim()
        return if (stripped.length > 42) stripped.take(42).trimEnd() + "…" else stripped.ifBlank { "this task" }
    }
}
