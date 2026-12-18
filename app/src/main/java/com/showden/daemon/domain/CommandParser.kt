package com.showden.daemon.domain

import com.showden.daemon.data.db.HabitType
import com.showden.daemon.data.db.ScheduleType
import com.showden.daemon.ui.HabitRowUi
import com.showden.daemon.ui.theme.DaemonThemeId
import java.util.Locale

sealed interface ParsedCommand {
    data class AddHabit(
        val name: String,
        val target: Double,
        val unit: String,
        val type: HabitType,
        val scheduleType: ScheduleType
    ) : ParsedCommand

    data class DoneHabit(val query: String) : ParsedCommand
    data class SkipHabit(val query: String) : ParsedCommand
    data class FocusHabit(val query: String, val minutes: Int?) : ParsedCommand
    data class OpenStats(val range: StatsRange) : ParsedCommand
    data class SetTheme(val themeId: DaemonThemeId) : ParsedCommand
    data object ExportBackup : ParsedCommand
    data object Help : ParsedCommand
    data class Unknown(val raw: String, val suggestion: String) : ParsedCommand
}

data class PlainCommandPreview(
    val title: String,
    val detail: String,
    val isRunnable: Boolean,
    val parsed: ParsedCommand
)

object CommandParser {

    val quickChips: List<String> = listOf(
        "add \"read\" 20 pages daily",
        "done water",
        "skip gym",
        "focus read 25",
        "stats week",
        "theme light",
        "export",
        "help"
    )

    private val knownCommands = listOf("add", "done", "skip", "focus", "stats", "theme", "export", "help")

    fun autocomplete(input: String): List<String> {
        val trimmed = input.trim().lowercase()
        if (trimmed.isEmpty()) return quickChips
        return quickChips.filter { it.startsWith(trimmed) || it.contains(trimmed) }.ifEmpty {
            knownCommands.filter { it.startsWith(trimmed) }.map { "$it " }
        }
    }

    fun previewPlainAction(rawInput: String, habits: List<HabitRowUi>): PlainCommandPreview? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null
        val parsed = parse(trimmed)
        return when (parsed) {
            is ParsedCommand.DoneHabit -> {
                val match = habits.firstOrNull { it.habit.name.contains(parsed.query, ignoreCase = true) }
                if (match != null) {
                    PlainCommandPreview(
                        title = "complete \"${match.habit.name.lowercase(Locale.ROOT)}\"",
                        detail = "marks today's cycle done (+10 xp)",
                        isRunnable = true,
                        parsed = parsed
                    )
                } else {
                    PlainCommandPreview(
                        title = "no habit matching \"${parsed.query.lowercase(Locale.ROOT)}\"",
                        detail = "try another name or pick from the list below",
                        isRunnable = false,
                        parsed = parsed
                    )
                }
            }
            is ParsedCommand.SkipHabit -> {
                val match = habits.firstOrNull { it.habit.name.contains(parsed.query, ignoreCase = true) }
                if (match != null) {
                    PlainCommandPreview(
                        title = "skip \"${match.habit.name.lowercase(Locale.ROOT)}\" today",
                        detail = "preserves uptime without awarding xp",
                        isRunnable = true,
                        parsed = parsed
                    )
                } else {
                    PlainCommandPreview(
                        title = "no habit matching \"${parsed.query.lowercase(Locale.ROOT)}\"",
                        detail = "try another name or pick from skip today",
                        isRunnable = false,
                        parsed = parsed
                    )
                }
            }
            is ParsedCommand.FocusHabit -> {
                val match = resolveFocusMatch(parsed.query, habits)
                val mins = parsed.minutes ?: match?.habit?.targetValue?.toInt()?.takeIf { it > 0 } ?: 25
                if (match != null) {
                    PlainCommandPreview(
                        title = "start ${mins}m session for \"${match.habit.name.lowercase(Locale.ROOT)}\"",
                        detail = "opens session screen with background timer",
                        isRunnable = true,
                        parsed = parsed
                    )
                } else {
                    PlainCommandPreview(
                        title = "no habit matching \"${parsed.query.lowercase(Locale.ROOT)}\"",
                        detail = "pick a habit via start a timer",
                        isRunnable = false,
                        parsed = parsed
                    )
                }
            }
            is ParsedCommand.AddHabit -> {
                val qty = if (parsed.target > 1.0 || parsed.unit.isNotBlank()) {
                    val tStr = if (parsed.target % 1.0 == 0.0) parsed.target.toInt().toString() else parsed.target.toString()
                    " · $tStr ${parsed.unit}".trimEnd()
                } else ""
                PlainCommandPreview(
                    title = "create habit \"${parsed.name.lowercase(Locale.ROOT)}\"",
                    detail = "${parsed.type.label.lowercase(Locale.ROOT)} · ${parsed.scheduleType.label.lowercase(Locale.ROOT)}$qty",
                    isRunnable = true,
                    parsed = parsed
                )
            }
            is ParsedCommand.OpenStats -> PlainCommandPreview(
                title = "open stats (${parsed.range.label.lowercase(Locale.ROOT)})",
                detail = "switches to stats tab",
                isRunnable = true,
                parsed = parsed
            )
            is ParsedCommand.SetTheme -> PlainCommandPreview(
                title = "switch theme to ${parsed.themeId.label.lowercase(Locale.ROOT)}",
                detail = "updates display palette immediately",
                isRunnable = true,
                parsed = parsed
            )
            ParsedCommand.ExportBackup -> PlainCommandPreview(
                title = "back up data (json)",
                detail = "opens file save sheet with all habits, logs & unlocks",
                isRunnable = true,
                parsed = parsed
            )
            ParsedCommand.Help -> PlainCommandPreview(
                title = "show command help",
                detail = "lists available quick actions and syntax",
                isRunnable = true,
                parsed = parsed
            )
            is ParsedCommand.Unknown -> PlainCommandPreview(
                title = "couldn't understand \"${trimmed.lowercase(Locale.ROOT)}\"",
                detail = "try e.g. \"${parsed.suggestion}\"",
                isRunnable = false,
                parsed = parsed
            )
        }
    }

    fun resolveFocusMatch(query: String, habits: List<HabitRowUi>): HabitRowUi? {
        val clean = query.trim().lowercase(Locale.ROOT)
        if (clean.isBlank() || clean in setOf("timer", "focus", "session", "pomodoro")) {
            return habits.firstOrNull { it.habit.type == HabitType.TIMER } ?: habits.firstOrNull()
        }
        return habits.firstOrNull { it.habit.name.contains(clean, ignoreCase = true) }
    }

    fun parse(rawInput: String): ParsedCommand {
        val input = rawInput.trim()
        if (input.isEmpty()) return ParsedCommand.Help
        val lower = input.lowercase(Locale.ROOT)

        // Natural plain-language phrases first
        when {
            lower in setOf("backup", "back up", "save backup", "export backup") -> return ParsedCommand.ExportBackup
            lower in setOf("stats", "see stats", "my stats", "see my stats", "show stats") -> return ParsedCommand.OpenStats(StatsRange.D30)
            lower in setOf("light", "light mode", "light theme", "day theme") -> return ParsedCommand.SetTheme(DaemonThemeId.LIGHT)
            lower in setOf("dark", "dark mode", "dark theme", "night theme") -> return ParsedCommand.SetTheme(DaemonThemeId.DARK)
            lower in setOf("system theme", "auto theme") -> return ParsedCommand.SetTheme(DaemonThemeId.SYSTEM)
        }

        val tokens = tokenize(input)
        val cmd = tokens.firstOrNull()?.lowercase() ?: return ParsedCommand.Help

        return when (cmd) {
            "help", "?" -> ParsedCommand.Help
            "export", "backup" -> ParsedCommand.ExportBackup
            "done", "check", "complete", "completed", "finish", "finished", "did", "mark" -> {
                val q = tokens.drop(1)
                    .filterNot { it.lowercase() in setOf("a", "the", "habit", "daemon", "as", "done", "complete") }
                    .joinToString(" ")
                    .trim()
                if (q.isEmpty()) ParsedCommand.Unknown(input, "done water")
                else ParsedCommand.DoneHabit(q)
            }
            "skip", "pass" -> {
                val q = tokens.drop(1)
                    .filterNot { it.lowercase() in setOf("today", "habit", "the") }
                    .joinToString(" ")
                    .trim()
                if (q.isEmpty()) ParsedCommand.Unknown(input, "skip gym")
                else ParsedCommand.SkipHabit(q)
            }
            "focus", "timer", "breathe", "meditate", "study" -> {
                val rest = tokens.drop(1)
                    .filterNot { it.lowercase() in setOf("for", "min", "mins", "minute", "minutes", "m") }
                if (rest.isEmpty()) {
                    return ParsedCommand.FocusHabit(if (cmd == "focus" || cmd == "timer") "" else cmd, null)
                }
                val firstNum = rest.firstOrNull()?.toIntOrNull()
                val lastNum = rest.lastOrNull()?.toIntOrNull()
                when {
                    rest.size == 1 && firstNum != null -> {
                        val q = if (cmd == "focus" || cmd == "timer") "" else cmd
                        ParsedCommand.FocusHabit(q, firstNum.coerceIn(1, 180))
                    }
                    lastNum != null && rest.size > 1 -> {
                        ParsedCommand.FocusHabit(rest.dropLast(1).joinToString(" "), lastNum.coerceIn(1, 180))
                    }
                    else -> {
                        ParsedCommand.FocusHabit(rest.joinToString(" "), null)
                    }
                }
            }
            "stats", "statistics" -> {
                val arg = tokens.getOrNull(1)?.lowercase() ?: "month"
                val range = when (arg) {
                    "week", "7d" -> StatsRange.D7
                    "month", "30d" -> StatsRange.D30
                    "90d", "quarter" -> StatsRange.D90
                    "year", "1y" -> StatsRange.Y1
                    "all" -> StatsRange.ALL
                    else -> StatsRange.D30
                }
                ParsedCommand.OpenStats(range)
            }
            "theme" -> {
                val arg = tokens.getOrNull(1)?.lowercase() ?: ""
                val matched = when (arg) {
                    "dark" -> DaemonThemeId.DARK
                    "light", "paper" -> DaemonThemeId.LIGHT
                    "system", "follow", "auto" -> DaemonThemeId.SYSTEM
                    else -> null
                }
                if (matched != null) {
                    ParsedCommand.SetTheme(matched)
                } else {
                    ParsedCommand.Unknown(input, "theme dark | light | system")
                }
            }
            "add", "new", "create" -> {
                val cleaned = tokens.drop(1).let { list ->
                    if (list.firstOrNull()?.lowercase() in setOf("habit", "a", "new")) list.drop(1) else list
                }
                parseAdd(cleaned, input)
            }
            else -> {
                val closest = knownCommands.minByOrNull { levenshtein(cmd, it) } ?: "help"
                val example = quickChips.firstOrNull { it.startsWith(closest) } ?: closest
                ParsedCommand.Unknown(input, example)
            }
        }
    }

    private fun parseAdd(args: List<String>, rawInput: String): ParsedCommand {
        if (args.isEmpty()) {
            return ParsedCommand.Unknown(rawInput, "add read")
        }
        val name = args.first().trim('"').trim().replaceFirstChar { it.uppercase() }
        if (name.isEmpty()) return ParsedCommand.Unknown(rawInput, "add read")

        var target = 1.0
        var unit = ""
        var type = HabitType.CHECK
        var scheduleType = ScheduleType.DAILY

        val tail = args.drop(1).toMutableList()
        if (tail.lastOrNull()?.lowercase() in listOf("daily", "everyday")) {
            scheduleType = ScheduleType.DAILY
            tail.removeAt(tail.lastIndex)
        } else if (tail.lastOrNull()?.lowercase() in listOf("weekly", "weekdays")) {
            scheduleType = ScheduleType.TIMES_PER_WEEK
            tail.removeAt(tail.lastIndex)
        }

        val num = tail.firstOrNull()?.toDoubleOrNull()
        if (num != null && num > 0) {
            target = num
            unit = tail.drop(1).joinToString(" ").trim()
            type = when {
                unit.lowercase() in listOf("m", "min", "mins", "minute", "minutes") -> HabitType.TIMER
                num % 1.0 != 0.0 || unit.lowercase() in listOf("l", "km", "mi", "ml", "oz", "hr", "hrs") -> HabitType.AMOUNT
                else -> HabitType.COUNT
            }
        }

        return ParsedCommand.AddHabit(
            name = name,
            target = target,
            unit = unit,
            type = type,
            scheduleType = scheduleType
        )
    }

    private fun tokenize(input: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        for (c in input) {
            when {
                c == '"' -> inQuotes = !inQuotes
                c.isWhitespace() && !inQuotes -> {
                    if (current.isNotEmpty()) {
                        result.add(current.toString())
                        current.clear()
                    }
                }
                else -> current.append(c)
            }
        }
        if (current.isNotEmpty()) result.add(current.toString())
        return result
    }

    private fun levenshtein(a: String, b: String): Int {
        val dp = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) dp[i][0] = i
        for (j in 0..b.length) dp[0][j] = j
        for (i in 1..a.length) {
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                dp[i][j] = minOf(
                    dp[i - 1][j] + 1,
                    dp[i][j - 1] + 1,
                    dp[i - 1][j - 1] + cost
                )
            }
        }
        return dp[a.length][b.length]
    }
}
