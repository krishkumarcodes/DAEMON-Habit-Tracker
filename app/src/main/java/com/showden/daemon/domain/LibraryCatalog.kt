package com.showden.daemon.domain

import com.showden.daemon.data.db.CategoryEntity
import com.showden.daemon.data.db.HabitEntity
import com.showden.daemon.data.db.HabitSessionStyle
import com.showden.daemon.data.db.HabitType
import com.showden.daemon.data.db.ScheduleType
import com.showden.daemon.data.db.SessionConfig
import com.showden.daemon.data.db.TimeOfDaySlot

data class LibraryTemplate(
    val id: String,
    val name: String,
    val tip: String,
    val iconKey: String,
    val colorHex: Long,
    val category: String,
    val type: HabitType,
    val targetValue: Double,
    val unit: String,
    val scheduleType: ScheduleType,
    val scheduleValue: Int,
    val timeOfDay: TimeOfDaySlot,
    val isPopular: Boolean = false,
    val sessionStyle: HabitSessionStyle = HabitSessionStyle.NONE
) {
    fun inferredSessionStyle(): HabitSessionStyle {
        if (sessionStyle != HabitSessionStyle.NONE) return sessionStyle
        val n = name.lowercase()
        val c = category.lowercase()
        return when {
            id == "m_breathe" || "breath" in n -> HabitSessionStyle.BREATHE
            id in setOf("f_stretch", "h_posture", "mo_stretch") || "stretch" in n || "mobility" in n -> HabitSessionStyle.STRETCH
            id in setOf("m_meditate", "m_bodyscan", "m_silence", "sl_nsdr") || "meditat" in n -> HabitSessionStyle.MEDITATE
            id in setOf("h_water", "mo_boot") || "water" in n -> HabitSessionStyle.HYDRATE
            id in setOf("s_read", "sl_read") || "read" in n && !("docs" in n) -> HabitSessionStyle.READ
            id in setOf("f_strength", "f_core", "f_run", "f_cycle", "f_walk") || c == "fitness" -> HabitSessionStyle.WORKOUT
            id in setOf("ho_reset5", "fw_desk", "ho_sweep") || "tidy" in n -> HabitSessionStyle.TIDY
            c == "coding" -> HabitSessionStyle.CODE
            id in setOf("ev_journal", "sl_brain_dump", "m_gratitude", "fw_review", "cr_write", "s_notes") || "journal" in n || "write" in n -> HabitSessionStyle.JOURNAL
            c == "sleep" || "bedtime" in n || "lights-out" in n || "wind-down" in n -> HabitSessionStyle.SLEEP
            c == "study" -> HabitSessionStyle.STUDY
            type == HabitType.TIMER -> HabitSessionStyle.FOCUS
            else -> HabitSessionStyle.NONE
        }
    }

    fun toHabitEntity(startEpochDay: Long, sortOrder: Int = 0): HabitEntity {
        val style = inferredSessionStyle()
        val defaultCfg = when (style) {
            HabitSessionStyle.STUDY -> SessionConfig(studySubject = name)
            HabitSessionStyle.READ -> SessionConfig(bookTitle = name, bookTotalPages = 240)
            HabitSessionStyle.TIDY -> SessionConfig(tidyTargetItems = 10)
            HabitSessionStyle.JOURNAL -> SessionConfig(journalPrompt = tip.ifBlank { "what moved forward today?" })
            else -> SessionConfig()
        }
        return HabitEntity(
            name = name,
            iconKey = iconKey,
            colorHex = 0xFFF5F5F5L,
            category = category,
            note = tip,
            type = type,
            targetValue = targetValue,
            unit = unit,
            scheduleType = scheduleType,
            scheduleValue = scheduleValue,
            timeOfDay = timeOfDay,
            startDateEpochDay = startEpochDay,
            quitResetEpochMillis = if (type == HabitType.QUIT) System.currentTimeMillis() else null,
            sortOrder = sortOrder,
            sessionStyle = style.key,
            sessionConfigJson = defaultCfg.toJson()
        )
    }
}

data class StarterRoutineTemplate(
    val id: String,
    val name: String,
    val description: String,
    val iconKey: String,
    val colorHex: Long,
    val timeOfDay: TimeOfDaySlot,
    val templateIds: List<String>
)

object LibraryCatalog {

    val builtInCategories: List<CategoryEntity> = listOf(
        CategoryEntity("Health", "heart_pulse", isBuiltIn = true, sortOrder = 1),
        CategoryEntity("Fitness", "dumbbell", isBuiltIn = true, sortOrder = 2),
        CategoryEntity("Mindfulness", "flower_2", isBuiltIn = true, sortOrder = 3),
        CategoryEntity("Focus and work", "briefcase_business", isBuiltIn = true, sortOrder = 4),
        CategoryEntity("Study", "book_open", isBuiltIn = true, sortOrder = 5),
        CategoryEntity("Coding", "terminal", isBuiltIn = true, sortOrder = 6),
        CategoryEntity("Sleep", "moon_star", isBuiltIn = true, sortOrder = 7),
        CategoryEntity("Morning", "sunrise", isBuiltIn = true, sortOrder = 8),
        CategoryEntity("Evening", "sunset", isBuiltIn = true, sortOrder = 9),
        CategoryEntity("Home", "house", isBuiltIn = true, sortOrder = 10),
        CategoryEntity("Money", "wallet", isBuiltIn = true, sortOrder = 11),
        CategoryEntity("Social", "users", isBuiltIn = true, sortOrder = 12),
        CategoryEntity("Creativity", "palette", isBuiltIn = true, sortOrder = 13),
        CategoryEntity("Digital detox", "screen_share_off", isBuiltIn = true, sortOrder = 14),
        CategoryEntity("Self-care", "sparkles", isBuiltIn = true, sortOrder = 15),
        CategoryEntity("Quit", "ban", isBuiltIn = true, sortOrder = 16)
    )

    private fun tpl(
        id: String,
        name: String,
        tip: String,
        icon: String,
        cat: String,
        type: HabitType = HabitType.CHECK,
        target: Double = 1.0,
        unit: String = "",
        sched: ScheduleType = ScheduleType.DAILY,
        schedVal: Int = 127,
        tod: TimeOfDaySlot = TimeOfDaySlot.ANYTIME,
        popular: Boolean = false
    ) = LibraryTemplate(id, name, tip, icon, 0xFFF5F5F5L, cat, type, target, unit, sched, schedVal, tod, popular)

    // Each library item gets its own distinct, fitting Lucide icon.
    val templates: List<LibraryTemplate> = listOf(
        // Health (8)
        tpl("h_water", "Drink water", "Keep a glass nearby to stay hydrated steadily.", "glass_water", "Health", HabitType.COUNT, 8.0, "glasses", tod = TimeOfDaySlot.ANYTIME, popular = true),
        tpl("h_vitamins", "Take vitamins", "Pair with breakfast so it becomes automatic.", "pill", "Health", tod = TimeOfDaySlot.MORNING),
        tpl("h_greens", "Eat greens", "Add one colorful vegetable serving to a meal.", "salad", "Health", tod = TimeOfDaySlot.ANYTIME),
        tpl("h_eye_rest", "20-20-20 eye rest", "Look 20 feet away for 20 seconds between screens.", "scan_eye", "Health", HabitType.COUNT, 4.0, "breaks", tod = TimeOfDaySlot.AFTERNOON),
        tpl("h_floss", "Floss teeth", "Gentle evening care in under two minutes.", "sparkles", "Health", tod = TimeOfDaySlot.EVENING, popular = true),
        tpl("h_posture", "Posture reset", "Unclench jaw, drop shoulders, lengthen spine.", "stretch_horizontal", "Health", HabitType.COUNT, 3.0, "resets"),
        tpl("h_tea", "Herbal tea", "Swap one late drink for calming warm tea.", "cup_soda", "Health", tod = TimeOfDaySlot.EVENING),
        tpl("h_sunlight", "Outdoor daylight", "Step into natural light for 10 calm minutes.", "sun", "Health", HabitType.TIMER, 10.0, "min", tod = TimeOfDaySlot.MORNING),

        // Fitness (8)
        tpl("f_walk", "Daily walk", "Steady movement clears the mind and lifts energy.", "footprints", "Fitness", HabitType.AMOUNT, 3.0, "km", tod = TimeOfDaySlot.ANYTIME, popular = true),
        tpl("f_stretch", "Mobility stretch", "Gentle joint circles and hamstring release.", "focus", "Fitness", HabitType.TIMER, 10.0, "min", tod = TimeOfDaySlot.MORNING),
        tpl("f_strength", "Strength session", "Focus on clean form and progressive patience.", "dumbbell", "Fitness", HabitType.CHECK, 1.0, "", ScheduleType.TIMES_PER_WEEK, 3, TimeOfDaySlot.AFTERNOON, popular = true),
        tpl("f_run", "Easy run", "Conversational pace to build aerobic base.", "activity", "Fitness", HabitType.AMOUNT, 5.0, "km", ScheduleType.TIMES_PER_WEEK, 3),
        tpl("f_cycle", "Bike ride", "Low-impact cardio outdoors or stationary.", "gauge", "Fitness", HabitType.TIMER, 30.0, "min", ScheduleType.TIMES_PER_WEEK, 2),
        tpl("f_core", "Core stability", "Planks and bird-dogs to support your back.", "target", "Fitness", HabitType.TIMER, 8.0, "min", ScheduleType.WEEKDAYS, 0b0010101),
        tpl("f_steps", "Movement breaks", "Stand up and move around each hour.", "move_up", "Fitness", HabitType.COUNT, 6.0, "breaks"),
        tpl("f_hike", "Weekend trail", "Explore a local park or hillside path.", "mountain", "Fitness", HabitType.CHECK, 1.0, "", ScheduleType.WEEKDAYS, 0b1100000),

        // Mindfulness (8)
        tpl("m_breathe", "Box breathing", "Inhale 4s, hold 4s, exhale 4s, hold 4s.", "wind", "Mindfulness", HabitType.TIMER, 5.0, "min", tod = TimeOfDaySlot.ANYTIME, popular = true),
        tpl("m_meditate", "Quiet sitting", "Notice the breath without judging thoughts.", "flower_2", "Mindfulness", HabitType.TIMER, 10.0, "min", tod = TimeOfDaySlot.MORNING, popular = true),
        tpl("m_gratitude", "Three good things", "Note three small moments worth appreciating.", "heart_handshake", "Mindfulness", tod = TimeOfDaySlot.EVENING),
        tpl("m_checkin", "Mood check-in", "Name how you feel without rushing to fix it.", "cloud_sun", "Mindfulness", tod = TimeOfDaySlot.AFTERNOON),
        tpl("m_bodyscan", "Body scan", "Release tension from brow to toes.", "feather", "Mindfulness", HabitType.TIMER, 8.0, "min", tod = TimeOfDaySlot.EVENING),
        tpl("m_single_task", "Mindful meal", "Eat one meal slowly without scrolling.", "apple", "Mindfulness", tod = TimeOfDaySlot.AFTERNOON),
        tpl("m_ground", "5-4-3-2-1 ground", "Anchor in five sights and four sounds around you.", "anchor", "Mindfulness", tod = TimeOfDaySlot.ANYTIME),
        tpl("m_silence", "Quiet 15 minutes", "Sit with zero audio or feeds.", "infinity", "Mindfulness", HabitType.TIMER, 15.0, "min"),

        // Focus and work (8)
        tpl("fw_deep", "Deep focus block", "Pick one clear task and silence notifications.", "timer", "Focus and work", HabitType.TIMER, 25.0, "min", tod = TimeOfDaySlot.MORNING, popular = true),
        tpl("fw_top3", "Set top 3 tasks", "Define what makes today a win before opening chat.", "flag", "Focus and work", tod = TimeOfDaySlot.MORNING),
        tpl("fw_inbox", "Inbox zero pass", "Archive, reply, or defer in one clean sweep.", "inbox", "Focus and work", tod = TimeOfDaySlot.AFTERNOON),
        tpl("fw_desk", "Clear workspace", "Reset your desk so tomorrow starts friction-free.", "lamp_desk", "Focus and work", tod = TimeOfDaySlot.EVENING),
        tpl("fw_no_mt", "Single-tab sprint", "Keep only the active window open for 20 minutes.", "kanban", "Focus and work", HabitType.TIMER, 20.0, "min"),
        tpl("fw_review", "Daily wrap log", "Write two lines on what moved forward today.", "list_checks", "Focus and work", tod = TimeOfDaySlot.EVENING),
        tpl("fw_standup", "Morning plan", "Check calendar and protect focus blocks.", "calendar_check", "Focus and work", tod = TimeOfDaySlot.MORNING),
        tpl("fw_async", "Batch messages", "Check messages at set windows instead of continuously.", "bell_off", "Focus and work", HabitType.COUNT, 3.0, "windows"),

        // Study (8)
        tpl("s_read", "Read non-fiction", "Steady daily pages compound faster than marathons.", "book_open", "Study", HabitType.COUNT, 20.0, "pages", tod = TimeOfDaySlot.EVENING, popular = true),
        tpl("s_flashcards", "Spaced repetition", "Review due flashcards while fresh.", "notebook", "Study", HabitType.COUNT, 25.0, "cards", tod = TimeOfDaySlot.MORNING),
        tpl("s_language", "Language practice", "Read, listen, or speak 10 minutes in target language.", "globe", "Study", HabitType.TIMER, 15.0, "min"),
        tpl("s_notes", "Synthesize notes", "Turn raw highlights into your own words.", "pencil", "Study", tod = TimeOfDaySlot.EVENING),
        tpl("s_lecture", "Course module", "Complete one lesson and jot a summary.", "graduation_cap", "Study", HabitType.TIMER, 30.0, "min", ScheduleType.TIMES_PER_WEEK, 4),
        tpl("s_recall", "Active recall", "Write everything you remember on a blank sheet.", "brain", "Study", sched = ScheduleType.TIMES_PER_WEEK, schedVal = 3),
        tpl("s_vocab", "Learn 5 words", "Add five new terms with example sentences.", "languages", "Study", HabitType.COUNT, 5.0, "words"),
        tpl("s_problem", "Practice problems", "Solve two focused exercises without peeking.", "sigma", "Study", HabitType.COUNT, 2.0, "sets"),

        // Coding (8)
        tpl("c_commit", "Ship one commit", "Small, clean commits keep momentum alive.", "git_branch", "Coding", tod = TimeOfDaySlot.ANYTIME, popular = true),
        tpl("c_kata", "Algorithm kata", "Solve one crisp problem to keep sharp.", "code", "Coding", sched = ScheduleType.TIMES_PER_WEEK, schedVal = 4),
        tpl("c_docs", "Read technical docs", "Explore one API or RFC section deeply.", "terminal", "Coding", HabitType.TIMER, 15.0, "min"),
        tpl("c_refactor", "Tidy legacy code", "Leave one file cleaner than you found it.", "file_code", "Coding", sched = ScheduleType.TIMES_PER_WEEK, schedVal = 3),
        tpl("c_tests", "Write unit tests", "Guard edge cases before moving on.", "bug", "Coding", sched = ScheduleType.TIMES_PER_WEEK, schedVal = 4),
        tpl("c_sideproj", "Side project sprint", "Twenty-five focused minutes on personal craft.", "cpu", "Coding", HabitType.TIMER, 25.0, "min"),
        tpl("c_review", "Code review pass", "Read a teammate or open-source PR thoughtfully.", "glasses", "Coding", sched = ScheduleType.WEEKDAYS, schedVal = 0b0011111),
        tpl("c_backup", "Push & backup", "Ensure local work is safely committed and pushed.", "server", "Coding", tod = TimeOfDaySlot.EVENING),

        // Sleep (8)
        tpl("sl_bedtime", "Consistent lights-out", "Wind down at the same target hour.", "bed_double", "Sleep", tod = TimeOfDaySlot.EVENING, popular = true),
        tpl("sl_screens", "Screens off 45m prior", "Trade bright feeds for paper or audio.", "moon", "Sleep", tod = TimeOfDaySlot.EVENING),
        tpl("sl_caffeine", "Caffeine cutoff", "Keep afternoon coffee before 2 PM.", "coffee", "Sleep", tod = TimeOfDaySlot.AFTERNOON),
        tpl("sl_cool_room", "Cool dark room", "Dim lamps and crack a window for sleep.", "snowflake", "Sleep", tod = TimeOfDaySlot.EVENING),
        tpl("sl_brain_dump", "Worry dump", "Park tomorrow's tasks on paper before bed.", "notebook_pen", "Sleep", tod = TimeOfDaySlot.EVENING),
        tpl("sl_wake", "Consistent wake time", "Anchor circadian rhythm even on weekends.", "sunrise", "Sleep", tod = TimeOfDaySlot.MORNING),
        tpl("sl_read", "Fiction before sleep", "10 quiet pages to ease mental chatter.", "bookmark", "Sleep", HabitType.COUNT, 10.0, "pages", tod = TimeOfDaySlot.EVENING),
        tpl("sl_nsdr", "Afternoon rest", "15-minute non-sleep deep rest recharge.", "moon_star", "Sleep", HabitType.TIMER, 15.0, "min", tod = TimeOfDaySlot.AFTERNOON),

        // Morning (8)
        tpl("mo_boot", "Morning water", "Start hydrated before caffeine.", "droplet", "Morning", tod = TimeOfDaySlot.MORNING),
        tpl("mo_bed", "Make the bed", "One crisp reset to start the day.", "bed_single", "Morning", tod = TimeOfDaySlot.MORNING, popular = true),
        tpl("mo_nophone", "No phone first 20m", "Let your own thoughts boot first.", "phone_off", "Morning", tod = TimeOfDaySlot.MORNING),
        tpl("mo_light", "Morning sky", "Two minutes of outside light on eyes.", "cloud_sun", "Morning", tod = TimeOfDaySlot.MORNING),
        tpl("mo_stretch", "Wake-up stretch", "Loosen neck, shoulders, and spine.", "battery_charging", "Morning", HabitType.TIMER, 5.0, "min", tod = TimeOfDaySlot.MORNING),
        tpl("mo_intent", "Daily intention", "Pick one thing that matters most today.", "compass", "Morning", tod = TimeOfDaySlot.MORNING),
        tpl("mo_breakfast", "Calm breakfast", "Sit down for a nourishing start.", "egg", "Morning", tod = TimeOfDaySlot.MORNING),
        tpl("mo_cold", "Cool face rinse", "Quick alertness boost without shock.", "droplets", "Morning", tod = TimeOfDaySlot.MORNING),

        // Evening (8)
        tpl("ev_shutdown", "Workday shutdown", "Close work tabs and mark done for the day.", "power", "Evening", tod = TimeOfDaySlot.EVENING),
        tpl("ev_prep", "Prep tomorrow", "Set out clothes, bag, or water bottle.", "clipboard_check", "Evening", tod = TimeOfDaySlot.EVENING),
        tpl("ev_dishes", "Clear kitchen sink", "Wake up to a calm counter.", "utensils", "Evening", tod = TimeOfDaySlot.EVENING),
        tpl("ev_journal", "Evening reflection", "Log one lesson or small win.", "scroll_text", "Evening", tod = TimeOfDaySlot.EVENING, popular = true),
        tpl("ev_dim", "Dim lights", "Switch to warm lamps after sunset.", "sunset", "Evening", tod = TimeOfDaySlot.EVENING),
        tpl("ev_charge", "Dock phone outside", "Charge away from bedside reach.", "lock", "Evening", tod = TimeOfDaySlot.EVENING),
        tpl("ev_skincare", "Evening wash", "Simple cleanse and moisturizer.", "circle_check", "Evening", tod = TimeOfDaySlot.EVENING),
        tpl("ev_tea", "Wind-down cup", "Signal the nervous system to slow down.", "bath", "Evening", tod = TimeOfDaySlot.EVENING),

        // Home (8)
        tpl("ho_reset5", "5-minute tidy", "Put 10 items back where they belong.", "armchair", "Home", HabitType.TIMER, 5.0, "min", tod = TimeOfDaySlot.EVENING, popular = true),
        tpl("ho_plants", "Check plants", "Touch soil and water thirsty greens.", "sprout", "Home", sched = ScheduleType.INTERVAL_DAYS, schedVal = 3),
        tpl("ho_laundry", "Laundry cycle", "Wash, fold, and put away one load.", "washing_machine", "Home", sched = ScheduleType.TIMES_PER_WEEK, schedVal = 2),
        tpl("ho_trash", "Trash & recycling", "Take out bins before they overflow.", "trash", "Home", sched = ScheduleType.TIMES_PER_WEEK, schedVal = 2),
        tpl("ho_sweep", "Sweep floor", "Quick pass in high-traffic corners.", "brush_cleaning", "Home", sched = ScheduleType.TIMES_PER_WEEK, schedVal = 2),
        tpl("ho_cook", "Cook at home", "Make a simple meal from real ingredients.", "chef_hat", "Home", sched = ScheduleType.TIMES_PER_WEEK, schedVal = 5),
        tpl("ho_pet", "Pet care & play", "Fresh water and dedicated playtime.", "dog", "Home"),
        tpl("ho_declutter", "Donate 1 item", "Pass along something unused.", "package", "Home", sched = ScheduleType.TIMES_PER_WEEK, schedVal = 1),

        // Money (8)
        tpl("mn_track", "Log expenses", "Review today's spending in 60 seconds.", "receipt", "Money", tod = TimeOfDaySlot.EVENING),
        tpl("mn_nospend", "No impulse buy", "Wait 24h before non-essential purchases.", "credit_card", "Money", popular = true),
        tpl("mn_save", "Micro-transfer", "Move a small amount to savings.", "piggy_bank", "Money", sched = ScheduleType.TIMES_PER_WEEK, schedVal = 1),
        tpl("mn_budget", "Weekly budget check", "Compare categories against your plan.", "calculator", "Money", sched = ScheduleType.WEEKDAYS, schedVal = 0b1000000),
        tpl("mn_pack_lunch", "Bring lunch", "Skip takeout by packing ahead.", "carrot", "Money", sched = ScheduleType.WEEKDAYS, schedVal = 0b0011111),
        tpl("mn_subs", "Audit subscriptions", "Cancel one unused recurring charge.", "sliders_horizontal", "Money", sched = ScheduleType.TIMES_PER_MONTH, schedVal = 1),
        tpl("mn_invest", "Auto-invest check", "Confirm long-term savings ran smoothly.", "trending_up", "Money", sched = ScheduleType.TIMES_PER_MONTH, schedVal = 1),
        tpl("mn_wishlist", "24h wishlist rule", "Park wants on a list instead of instant checkout.", "tag", "Money"),

        // Social (8)
        tpl("so_ping", "Text a friend", "Send a quick note to someone on your mind.", "message_circle", "Social", sched = ScheduleType.TIMES_PER_WEEK, schedVal = 3, tod = TimeOfDaySlot.ANYTIME, popular = true),
        tpl("so_call", "Call family", "Have an unhurried voice catch-up.", "phone_call", "Social", sched = ScheduleType.TIMES_PER_WEEK, schedVal = 1),
        tpl("so_thanks", "Thank someone", "Express genuine appreciation today.", "heart", "Social"),
        tpl("so_listen", "Deep listening", "Ask follow-up questions without interrupting.", "ear", "Social"),
        tpl("so_meetup", "Plan a hangout", "Put real face-to-face time on the calendar.", "calendar", "Social", sched = ScheduleType.TIMES_PER_WEEK, schedVal = 1),
        tpl("so_compliment", "Kind remark", "Share one honest compliment.", "star", "Social"),
        tpl("so_present", "Phone-down hangout", "Keep phone tucked away with company.", "users", "Social"),
        tpl("so_community", "Contribute locally", "Help a neighbor, club, or community group.", "landmark", "Social", sched = ScheduleType.TIMES_PER_MONTH, schedVal = 2),

        // Creativity (8)
        tpl("cr_sketch", "Daily sketch", "Ten loose minutes without erasing.", "brush", "Creativity", HabitType.TIMER, 10.0, "min"),
        tpl("cr_write", "Write 200 words", "Capture ideas before editing them.", "type", "Creativity", HabitType.COUNT, 200.0, "words", popular = true),
        tpl("cr_music", "Practice instrument", "Slow repetition builds effortless tone.", "guitar", "Creativity", HabitType.TIMER, 15.0, "min"),
        tpl("cr_photo", "Shoot one photo", "Notice light, geometry, and texture.", "camera", "Creativity"),
        tpl("cr_design", "Pixel or UI study", "Recreate or experiment with one tiny piece.", "grid_3x3", "Creativity", HabitType.TIMER, 15.0, "min"),
        tpl("cr_idea", "Capture 3 ideas", "Keep an idea inbox alive every day.", "lightbulb", "Creativity", HabitType.COUNT, 3.0, "ideas"),
        tpl("cr_craft", "Hands-on craft", "Make something tactile away from pixels.", "origami", "Creativity", sched = ScheduleType.TIMES_PER_WEEK, schedVal = 2),
        tpl("cr_listen", "Active album listen", "Listen to music with full attention.", "headphones", "Creativity", sched = ScheduleType.TIMES_PER_WEEK, schedVal = 3),

        // Digital detox (8)
        tpl("dd_dnd", "App timer limit", "Stay under your intentional screen budget.", "smartphone", "Digital detox", popular = true),
        tpl("dd_greyscale", "Evening grayscale", "Make feeds less sticky after 8 PM.", "monitor", "Digital detox", tod = TimeOfDaySlot.EVENING),
        tpl("dd_no_scroll", "No doomscrolling", "Leave phone out of bed and bathroom.", "wifi_off", "Digital detox"),
        tpl("dd_notif", "Mute non-humans", "Turn off marketing and badge noise.", "screen_share_off", "Digital detox", sched = ScheduleType.TIMES_PER_WEEK, schedVal = 1),
        tpl("dd_analog", "Analog hour", "One hour daily with zero screens.", "hourglass", "Digital detox", HabitType.TIMER, 60.0, "min"),
        tpl("dd_news", "Single news check", "Read headlines once, then close.", "newspaper", "Digital detox"),
        tpl("dd_unfollow", "Prune 3 feeds", "Unfollow accounts that drain calm.", "circle_x", "Digital detox", sched = ScheduleType.TIMES_PER_WEEK, schedVal = 1),
        tpl("dd_leave_phone", "Phone-free walk", "Walk outside with pockets empty.", "tree_pine", "Digital detox", sched = ScheduleType.TIMES_PER_WEEK, schedVal = 3),

        // Self-care (8)
        tpl("sc_sunscreen", "Morning SPF", "Quick protection before stepping out.", "shield", "Self-care", tod = TimeOfDaySlot.MORNING),
        tpl("sc_wash", "Gentle skincare", "Cleanse and hydrate morning or night.", "flower", "Self-care", tod = TimeOfDaySlot.EVENING),
        tpl("sc_boundary", "Say no kindly", "Protect energy from non-essential drains.", "door_closed", "Self-care"),
        tpl("sc_hobby", "Guilt-free hobby", "30 minutes purely for joy, zero productivity.", "wand_sparkles", "Self-care", HabitType.TIMER, 30.0, "min", popular = true),
        tpl("sc_music_bath", "Unwind shower", "Slow warm shower to mark rest.", "disc_3", "Self-care", tod = TimeOfDaySlot.EVENING),
        tpl("sc_outdoors", "Fresh air break", "Step outdoors for 5 minutes mid-afternoon.", "leaf", "Self-care", tod = TimeOfDaySlot.AFTERNOON),
        tpl("sc_self_kind", "Kind self-talk", "Speak to yourself as you would to a friend.", "heart_pulse", "Self-care"),
        tpl("sc_check_body", "Hydrate & stretch", "Check thirst and neck tension.", "headset", "Self-care"),

        // Quit (8) — each gets its own distinct Lucide icon
        tpl("q_smoke", "Smoke-free", "Track clean days; one day at a time.", "cigarette_off", "Quit", HabitType.QUIT, 0.0, "", popular = true),
        tpl("q_alcohol", "Alcohol-free", "Clear mornings and steady sleep.", "wine_off", "Quit", HabitType.QUIT, 0.0, ""),
        tpl("q_sugar", "No sugary drinks", "Choose water, sparkling water, or tea.", "candy_off", "Quit", HabitType.QUIT, 0.0, ""),
        tpl("q_nail", "No nail biting", "Notice triggers and redirect hands.", "heart_crack", "Quit", HabitType.QUIT, 0.0, ""),
        tpl("q_snooze", "No snooze button", "Feet on floor on the first alarm.", "alarm_clock_off", "Quit", HabitType.QUIT, 0.0, ""),
        tpl("q_social", "No mindless feeds", "Reclaim focus hours cleanly.", "tv", "Quit", HabitType.QUIT, 0.0, ""),
        tpl("q_late_snack", "No late snacks", "Let digestion rest before sleep.", "utensils_crossed", "Quit", HabitType.QUIT, 0.0, ""),
        tpl("q_impulse", "No impulse shopping", "Keep goals ahead of quick clicks.", "shopping_bag", "Quit", HabitType.QUIT, 0.0, "")
    )

    val starterRoutines: List<StarterRoutineTemplate> = listOf(
        StarterRoutineTemplate(
            id = "rt_morning_boot",
            name = "Morning Boot",
            description = "Hydrate, move, and set one clear intention.",
            iconKey = "sunrise",
            colorHex = 0xFFF5F5F5L,
            timeOfDay = TimeOfDaySlot.MORNING,
            templateIds = listOf("mo_boot", "mo_bed", "mo_stretch", "mo_intent")
        ),
        StarterRoutineTemplate(
            id = "rt_deep_work",
            name = "Deep Work",
            description = "Set priorities and run an uninterrupted focus block.",
            iconKey = "terminal",
            colorHex = 0xFFF5F5F5L,
            timeOfDay = TimeOfDaySlot.MORNING,
            templateIds = listOf("fw_top3", "fw_no_mt", "fw_deep")
        ),
        StarterRoutineTemplate(
            id = "rt_shutdown",
            name = "Evening Shutdown",
            description = "Close open loops, tidy desk, and log wins.",
            iconKey = "power",
            colorHex = 0xFFF5F5F5L,
            timeOfDay = TimeOfDaySlot.EVENING,
            templateIds = listOf("ev_shutdown", "fw_desk", "ev_journal")
        ),
        StarterRoutineTemplate(
            id = "rt_study_sprint",
            name = "Study Sprint",
            description = "Warm up flashcards, study deep, synthesize notes.",
            iconKey = "graduation_cap",
            colorHex = 0xFFF5F5F5L,
            timeOfDay = TimeOfDaySlot.AFTERNOON,
            templateIds = listOf("s_flashcards", "s_lecture", "s_notes")
        ),
        StarterRoutineTemplate(
            id = "rt_digital_sunset",
            name = "Digital Sunset",
            description = "Disconnect screens, dim lights, read before sleep.",
            iconKey = "moon",
            colorHex = 0xFFF5F5F5L,
            timeOfDay = TimeOfDaySlot.EVENING,
            templateIds = listOf("sl_screens", "ev_dim", "sl_read")
        ),
        StarterRoutineTemplate(
            id = "rt_reset_tidy",
            name = "Reset & Tidy",
            description = "Fast 10-minute home reset to restore calm.",
            iconKey = "sparkles",
            colorHex = 0xFFF5F5F5L,
            timeOfDay = TimeOfDaySlot.EVENING,
            templateIds = listOf("ho_reset5", "ev_dishes", "ev_prep")
        ),
        StarterRoutineTemplate(
            id = "rt_code_flow",
            name = "Code Flow",
            description = "Read docs, ship clean code, guard with tests.",
            iconKey = "code",
            colorHex = 0xFFF5F5F5L,
            timeOfDay = TimeOfDaySlot.AFTERNOON,
            templateIds = listOf("c_docs", "c_sideproj", "c_commit")
        ),
        StarterRoutineTemplate(
            id = "rt_mindful_reset",
            name = "Mindful Reset",
            description = "Breathe, step into daylight, check in gently.",
            iconKey = "flower_2",
            colorHex = 0xFFF5F5F5L,
            timeOfDay = TimeOfDaySlot.ANYTIME,
            templateIds = listOf("m_breathe", "h_sunlight", "m_checkin")
        )
    )

    fun popularTemplates(): List<LibraryTemplate> = templates.filter { it.isPopular }

    fun allCategoryTabs(customCategories: List<CategoryEntity>): List<String> {
        val base = listOf("Popular") + builtInCategories.map { it.name }
        val custom = customCategories.filter { !it.isBuiltIn }.map { it.name }
        return base + custom
    }

    fun filterTemplates(query: String, selectedCategory: String): List<LibraryTemplate> {
        val q = query.trim().lowercase()
        return templates.filter { item ->
            val catMatch = when {
                q.isNotEmpty() -> true
                selectedCategory == "Popular" -> item.isPopular
                else -> item.category.equals(selectedCategory, ignoreCase = true)
            }
            val queryMatch = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.tip.lowercase().contains(q) ||
                item.category.lowercase().contains(q)
            catMatch && queryMatch
        }
    }
}
