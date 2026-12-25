package com.example.ai

import com.example.data.ChoreCategory
import com.example.data.ChorePack
import com.example.data.EnergyLevel
import com.example.data.MicroStep
import java.util.Locale

object CuratedChoreLibrary {

    val allPacks: List<ChorePack> = listOf(
        ChorePack(
            id = "clean_apartment",
            title = "Clean the Apartment",
            category = ChoreCategory.HOME,
            tagline = "Zero perfectionism — just visible breathing room.",
            keywords = listOf("clean", "apartment", "house", "home", "flat", "tidy", "mess", "living room"),
            lowSpoonAnchor = "Stand up, grab one trash bag, and pick up just 3 pieces of trash.",
            steps = listOf(
                "Grab a bag and toss only obvious trash within arm's reach.",
                "Carry stray mugs, plates, and bottles to the kitchen counter (don't wash yet).",
                "Toss floor clothes into one laundry basket or one neat corner pile.",
                "Clear just ONE flat surface like the coffee table or desk.",
                "Do a 2-minute floor rescue — put anything loose into a single 'sort later' bin.",
                "Fluff couch pillows or straighten one throw blanket for an instant visual win."
            ),
            gentleEncouragement = "You don't need a spotless home — just a kinder space to breathe in."
        ),
        ChorePack(
            id = "wash_dishes",
            title = "Rescue the Kitchen Sink",
            category = ChoreCategory.HOME,
            tagline = "Shrink the dish mountain one splash at a time.",
            keywords = listOf("dish", "dishes", "sink", "kitchen", "plates", "mugs", "cups", "dishwasher", "pots"),
            lowSpoonAnchor = "Walk into the kitchen, run warm water, and rinse just ONE cup.",
            steps = listOf(
                "Clear the counter beside the sink so you have a landing zone.",
                "Stack plates together and soak the crustiest pan in warm soapy water.",
                "Wash or load just the cups and silverware first — fast momentum.",
                "Wash or load 4 plates or bowls; pause if you feel done.",
                "Quickly wipe the sink rim and faucet with a damp cloth."
            ),
            gentleEncouragement = "Even half a sink cleared is a huge gift to future-you."
        ),
        ChorePack(
            id = "laundry_mountain",
            title = "Tackle Laundry Mountain",
            category = ChoreCategory.HOME,
            tagline = "Clean clothes don't have to be folded like a store.",
            keywords = listOf("laundry", "clothes", "wash", "fold", "washing", "dryer", "hamper", "wardrobe"),
            lowSpoonAnchor = "Drop 5 pieces of clothes from the floor into the hamper — stop if needed.",
            steps = listOf(
                "Gather stray clothes from the bedroom floor into one basket.",
                "Dump one load into the washer without over-sorting — add detergent and press start.",
                "If clothes are clean & dry, pull out just socks and underwear first.",
                "Lay shirts flat in one quick stack (no origami folding required).",
                "Put the clean stack away or into your designated 'clean basket'."
            ),
            gentleEncouragement = "Clean clothes in a basket still count as clean clothes."
        ),
        ChorePack(
            id = "reset_bedroom",
            title = "5-Step Bedroom Reset",
            category = ChoreCategory.HOME,
            tagline = "Make your bed a cozy landing pad for tonight.",
            keywords = listOf("bedroom", "bed", "room", "nightstand", "sheets", "closet"),
            lowSpoonAnchor = "Pull the duvet up loosely over the bed — messy counts!",
            steps = listOf(
                "Pull your blanket up and toss pillows toward the headboard.",
                "Move mugs, wrappers, and clutter off your nightstand.",
                "Sweep floor clothes into the hamper or one designated chair.",
                "Plug in your phone charger and set a glass of water nearby.",
                "Open the blinds or switch on a soft lamp to reset the mood."
            ),
            gentleEncouragement = "A calm bed makes tonight so much gentler."
        ),
        ChorePack(
            id = "clean_bathroom",
            title = "Quick Bathroom Refresh",
            category = ChoreCategory.HOME,
            tagline = "Fast wipe-down, zero deep-scrubbing guilt.",
            keywords = listOf("bathroom", "toilet", "shower", "mirror", "bath", "vanity"),
            lowSpoonAnchor = "Toss empty bottles from the counter or shower ledge into the bin.",
            steps = listOf(
                "Clear the sink counter into a small tray or shelf.",
                "Spray and wipe the sink bowl and mirror with one cloth.",
                "Squirt bowl cleaner in the toilet and give it a 30-second swish.",
                "Hang up damp towels and drop dirty ones in the hallway.",
                "Empty the tiny bathroom trash bin."
            ),
            gentleEncouragement = "Ten minutes of 'good enough' beats zero minutes of perfection."
        ),
        ChorePack(
            id = "apply_jobs",
            title = "Job Application Sprint",
            category = ChoreCategory.CAREER,
            tagline = "Break application dread into painless micro-moves.",
            keywords = listOf("job", "jobs", "apply", "application", "resume", "cv", "linkedin", "career", "interview"),
            lowSpoonAnchor = "Open your laptop and open just ONE job tab — don't write anything yet.",
            steps = listOf(
                "Open your resume file and keep it ready on one side of the screen.",
                "Pick ONE job listing that looks decent — ignore the rest for now.",
                "Skim the title and 3 bullet points to confirm it's worth 5 minutes.",
                "Copy-paste your basic contact info and upload your resume.",
                "Write just 2 plain, honest sentences for any short-answer question.",
                "Hit submit without over-polishing, then immediately celebrate!"
            ),
            gentleEncouragement = "Sending one imperfect application beats perfecting zero."
        ),
        ChorePack(
            id = "scary_email",
            title = "Reply to a Scary Email",
            category = ChoreCategory.CAREER,
            tagline = "Defuse the 'wall of awful' around overdue messages.",
            keywords = listOf("email", "reply", "message", "boss", "client", "text", "inbox", "dm", "call"),
            lowSpoonAnchor = "Open the inbox and find the message — you don't have to read it all yet.",
            steps = listOf(
                "Open the message and skim just the main question being asked.",
                "Open a blank draft and type a zero-pressure ugly first line.",
                "Start with 'Thanks for your patience!' instead of a long apology.",
                "Answer the single main point in 1 to 2 clear sentences.",
                "Read it once, take a breath, and press Send — close the tab right after."
            ),
            gentleEncouragement = "The relief after hitting send is bigger than the dread before it."
        ),
        ChorePack(
            id = "taxes_bills",
            title = "Taxes & Bills Catch-Up",
            category = ChoreCategory.CAREER,
            tagline = "One tiny admin pebble at a time, zero panic.",
            keywords = listOf("tax", "taxes", "bill", "bills", "finance", "bank", "budget", "paperwork", "invoice", "insurance"),
            lowSpoonAnchor = "Place all envelopes or open just ONE banking tab — nothing else yet.",
            steps = listOf(
                "Gather any paper bills or statements into one single neat stack.",
                "Pick just ONE bill or form to look at first.",
                "Write down the due date or single next action on a sticky note.",
                "Log in and pay or file just that ONE item.",
                "Save the confirmation screenshot and stop — you beat the admin monster!"
            ),
            gentleEncouragement = "Adulting is hard with ADHD. One single bill handled is huge."
        ),
        ChorePack(
            id = "digital_declutter",
            title = "Tame Tabs & Inbox Chaos",
            category = ChoreCategory.CAREER,
            tagline = "Quiet the 74 open tabs without losing anything.",
            keywords = listOf("tabs", "desktop", "files", "downloads", "digital", "computer", "phone", "organize", "photos"),
            lowSpoonAnchor = "Close 3 browser tabs you already know you don't need.",
            steps = listOf(
                "Bookmark all remaining open tabs into a single folder named 'Later'.",
                "Close every tab except the ONE thing you want to focus on today.",
                "Select everything on your messy desktop and move it into one 'Archive' folder.",
                "Delete 5 blurry screenshots or downloads to feel instant lightness."
            ),
            gentleEncouragement = "One folder named 'Archive' is a completely valid organizing system."
        ),
        ChorePack(
            id = "depression_shower",
            title = "Low-Energy Shower",
            category = ChoreCategory.SELF_CARE,
            tagline = "Gentle transition from frozen to warm water.",
            keywords = listOf("shower", "bath", "wash hair", "hygiene", "self care", "clean myself", "tired"),
            lowSpoonAnchor = "Just grab a clean towel and set it near the bathroom door.",
            steps = listOf(
                "Pick out comfy clothes first so getting out feels cozy.",
                "Turn on warm water and put on one favorite song or podcast.",
                "Step in and just let warm water hit your shoulders for 30 seconds.",
                "Wash only the essentials (face, pits, quick rinse — hair is optional!).",
                "Step out into your towel and put on the comfy clothes right away."
            ),
            gentleEncouragement = "Half-doing a shower is 100% better than fighting yourself over it."
        ),
        ChorePack(
            id = "brush_teeth",
            title = "Freshen Up (No-Pressure)",
            category = ChoreCategory.SELF_CARE,
            tagline = "Quick reset for your body when energy is tiny.",
            keywords = listOf("brush", "teeth", "face", "skincare", "water", "meds", "morning", "routine"),
            lowSpoonAnchor = "Walk to the sink and put toothpaste on the brush.",
            steps = listOf(
                "Brush for just 30 seconds — even a short brush protects your teeth.",
                "Splash cool or warm water on your face and pat dry.",
                "Drink half a glass of water (and take meds if you take them).",
                "Put on lip balm or moisturizer for a comforting sensory reset."
            ),
            gentleEncouragement = "Anything worth doing is worth doing for 30 seconds."
        ),
        ChorePack(
            id = "make_food",
            title = "Feed Yourself Something Easy",
            category = ChoreCategory.SELF_CARE,
            tagline = "Fed is best — zero chef standards allowed.",
            keywords = listOf("eat", "food", "cook", "dinner", "lunch", "breakfast", "meal", "hungry", "snack"),
            lowSpoonAnchor = "Walk to the kitchen and drink 3 sips of water first.",
            steps = listOf(
                "Open the fridge and spot the easiest grab-and-eat protein or carb.",
                "No-cook rule: toast, cheese, fruit, yogurt, or microwave meals all count.",
                "Put food on a plate or napkin — skip fancy plating.",
                "Sit down for 2 calm minutes and take the first few bites."
            ),
            gentleEncouragement = "A snack plate is a completely real meal."
        ),
        ChorePack(
            id = "sleep_wind_down",
            title = "Gentle Sleep Landing",
            category = ChoreCategory.SELF_CARE,
            tagline = "Break revenge bedtime scrolling without harsh rules.",
            keywords = listOf("sleep", "bedtime", "night", "insomnia", "scroll", "wind down", "rest"),
            lowSpoonAnchor = "Lower your phone screen brightness all the way down right now.",
            steps = listOf(
                "Plug your phone in just out of arm's reach (or flip it face down).",
                "Dim the room lights and take 3 slow exhales.",
                "Sip a tiny bit of water and kick off tight clothes.",
                "Get under the blanket and let your eyes rest — no pressure to fall asleep instantly."
            ),
            gentleEncouragement = "Resting in the dark still recharges your brain."
        ),
        ChorePack(
            id = "study_exam",
            title = "Start Studying Without Dread",
            category = ChoreCategory.STUDY,
            tagline = "Bypass blank-page paralysis in 2-minute sprints.",
            keywords = listOf("study", "exam", "test", "homework", "assignment", "lecture", "class", "notes", "read", "course"),
            lowSpoonAnchor = "Open your textbook or notes to just the table of contents.",
            steps = listOf(
                "Clear your immediate desk edge and put phone on silent.",
                "Pick ONE single concept or page — hide the rest of the syllabus.",
                "Skim headings and bold terms for 2 minutes to warm up your brain.",
                "Write 3 messy bullet points in your own words without looking back.",
                "Do ONE practice question, then take a guilt-free stretch."
            ),
            gentleEncouragement = "Starting is 90% of the battle. Momentum takes over after minute two."
        ),
        ChorePack(
            id = "write_document",
            title = "Write a Tough Document",
            category = ChoreCategory.STUDY,
            tagline = "Give yourself permission to write an ugly first draft.",
            keywords = listOf("write", "essay", "report", "paper", "document", "blog", "proposal", "presentation", "slides"),
            lowSpoonAnchor = "Create a blank document and type ONLY the working title.",
            steps = listOf(
                "Type 'UGLY DRAFT — NOBODY SEES THIS' at the top to quiet perfectionism.",
                "List 3 rough bullet points of what you want to say — broken grammar welcome.",
                "Turn just Bullet #1 into 2 messy sentences.",
                "Turn Bullet #2 into 2 messy sentences without editing yet.",
                "Save your file and step back — you now have real clay to shape!"
            ),
            gentleEncouragement = "You can edit a messy page, but you can't edit a blank one."
        ),
        ChorePack(
            id = "creative_project",
            title = "Unfreeze a Side Project",
            category = ChoreCategory.STUDY,
            tagline = "Touch the work for 2 minutes so curiosity wakes up.",
            keywords = listOf("code", "project", "build", "design", "draw", "music", "art", "app", "create", "workout", "exercise"),
            lowSpoonAnchor = "Open the project tool or lay out your gear — zero commitment beyond opening.",
            steps = listOf(
                "Write down ONE microscopic goal for the next 2 minutes.",
                "Do the tiniest mechanical setup step (rename a file, sketch one shape, stretch).",
                "Work for just 2 minutes without checking notifications.",
                "Leave a one-line breadcrumb note for tomorrow-you if you decide to stop."
            ),
            gentleEncouragement = "Tiny playful touchpoints build giant projects over time."
        ),
        ChorePack(
            id = "grocery_run",
            title = "Low-Stress Grocery Run",
            category = ChoreCategory.ERRANDS,
            tagline = "Get essentials fast without aisle overwhelm.",
            keywords = listOf("grocery", "groceries", "store", "shop", "shopping", "market", "errand", "errands", "supermarket"),
            lowSpoonAnchor = "Write just 5 staple items in your notes app — don't plan the whole week.",
            steps = listOf(
                "Peek in the fridge for 30 seconds to check milk, eggs, or your go-to snacks.",
                "Put reusable bags and keys right by the front door.",
                "Put on shoes and headphones (music cuts store sensory noise!).",
                "Grab only the 5 essentials first — everything else is a bonus.",
                "Put away cold items first when you get home; dry goods can wait."
            ),
            gentleEncouragement = "Five easy staples are a complete grocery victory."
        ),
        ChorePack(
            id = "pack_trip",
            title = "Pack for a Trip",
            category = ChoreCategory.ERRANDS,
            tagline = "Calm checklist so nothing essential gets forgotten.",
            keywords = listOf("pack", "packing", "trip", "travel", "suitcase", "flight", "vacation", "bag"),
            lowSpoonAnchor = "Set your open suitcase or backpack on the floor or bed.",
            steps = listOf(
                "Drop the Big 4 in first: ID/passport, wallet, meds, and phone charger.",
                "Count out underwear and socks (+1 extra) and toss them in.",
                "Pick outfits by number of days — don't overthink backups.",
                "Zip toothbrush, deodorant, and essentials into one small pouch.",
                "Zip the bag and set your shoes right beside it."
            ),
            gentleEncouragement = "If you have ID, wallet, meds, and charger, anything else can be bought."
        )
    )

    fun findBestMatch(rawInput: String, energyLevel: EnergyLevel): Pair<ChorePack, List<MicroStep>>? {
        val normalized = rawInput.lowercase(Locale.US).replace(Regex("[^a-z0-9\\s]"), " ").replace(Regex("\\s+"), " ").trim()
        if (normalized.isBlank()) return null

        val inputTokens = normalized.split(" ").filter { it.length >= 2 }.toSet()
        if (inputTokens.isEmpty()) return null
        val paddedInput = " $normalized "

        var bestPack: ChorePack? = null
        var bestScore = 0.0
        var bestMatchCount = 0

        for (pack in allPacks) {
            var score = 0.0
            var matchCount = 0
            val titleLower = pack.title.lowercase(Locale.US).replace(Regex("[^a-z0-9\\s]"), " ").replace(Regex("\\s+"), " ").trim()
            if (normalized == titleLower || (titleLower.contains(normalized) && normalized.length >= 5 && inputTokens.size >= 2)) {
                score += 4.0
                matchCount += 2
            }
            for (keyword in pack.keywords) {
                val isPhrase = keyword.contains(" ")
                when {
                    isPhrase && paddedInput.contains(" $keyword ") -> {
                        score += 2.5
                        matchCount += 1
                    }
                    !isPhrase && keyword in inputTokens -> {
                        score += 1.8
                        matchCount += 1
                    }
                    !isPhrase && keyword.length >= 4 && inputTokens.any { token ->
                        token.length >= 4 && (token.startsWith(keyword) || keyword.startsWith(token))
                    } -> {
                        score += 1.2
                        matchCount += 1
                    }
                }
            }
            if (score > bestScore) {
                bestScore = score
                bestPack = pack
                bestMatchCount = matchCount
            }
        }

        // Short direct chores ("dishes", "clean apartment") match immediately;
        // longer custom prompts ("Prepare Kyoto visa paperwork for autumn") require 2+ keyword hits so Gemini AI handles them.
        val minScoreRequired = if (inputTokens.size >= 5 && bestMatchCount < 2) 3.0 else 1.8
        val matched = bestPack?.takeIf { bestScore >= minScoreRequired } ?: return null
        return matched to buildStepsForPack(matched, energyLevel)
    }

    fun buildStepsForPack(pack: ChorePack, energyLevel: EnergyLevel): List<MicroStep> {
        val steps = mutableListOf<MicroStep>()
        if (energyLevel == EnergyLevel.LOW_SPOON) {
            steps.add(
                MicroStep(
                    instruction = pack.lowSpoonAnchor,
                    estimatedSeconds = 45,
                    gentleTip = "Zero pressure — this tiny anchor breaks the freeze."
                )
            )
        }
        val baseDuration = energyLevel.stepDurationSeconds
        val packSteps = if (energyLevel == EnergyLevel.LOW_SPOON) {
            pack.steps.take(5)
        } else {
            pack.steps
        }
        packSteps.forEachIndexed { index, text ->
            steps.add(
                MicroStep(
                    instruction = text,
                    estimatedSeconds = baseDuration,
                    gentleTip = when (index) {
                        0 -> "Start messy — speed beats perfection."
                        packSteps.lastIndex -> "You're almost done! Even stopping here is a real win."
                        else -> null
                    }
                )
            )
        }
        return steps
    }
}
