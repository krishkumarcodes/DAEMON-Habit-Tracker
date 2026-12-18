package com.example.domain

import com.example.data.db.HabitType
import com.example.data.db.ScheduleType
import com.example.ui.theme.DaemonThemeId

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

    fun parse(rawInput: String): ParsedCommand {
        val input = rawInput.trim()
        if (input.isEmpty()) return ParsedCommand.Help

        val tokens = tokenize(input)
        val cmd = tokens.firstOrNull()?.lowercase() ?: return ParsedCommand.Help

        return when (cmd) {
            "help", "?" -> ParsedCommand.Help
            "export" -> ParsedCommand.ExportBackup
            "done", "check", "complete" -> {
                val q = tokens.drop(1).joinToString(" ").trim()
                if (q.isEmpty()) ParsedCommand.Unknown(input, "done <daemon name>")
                else ParsedCommand.DoneHabit(q)
            }
            "skip" -> {
                val q = tokens.drop(1).joinToString(" ").trim()
                if (q.isEmpty()) ParsedCommand.Unknown(input, "skip <daemon name>")
                else ParsedCommand.SkipHabit(q)
            }
            "focus", "timer" -> {
                val rest = tokens.drop(1)
                if (rest.isEmpty()) return ParsedCommand.Unknown(input, "focus <daemon name> [minutes]")
                val maybeMins = rest.lastOrNull()?.toIntOrNull()
                val query = if (maybeMins != null && rest.size > 1) {
                    rest.dropLast(1).joinToString(" ")
                } else {
                    rest.joinToString(" ")
                }
                ParsedCommand.FocusHabit(query, maybeMins)
            }
            "stats" -> {
                val arg = tokens.getOrNull(1)?.lowercase() ?: "week"
                val range = when (arg) {
                    "week", "7d" -> StatsRange.D7
                    "month", "30d" -> StatsRange.D30
                    "90d", "quarter" -> StatsRange.D90
                    "year", "1y" -> StatsRange.Y1
                    "all" -> StatsRange.ALL
                    else -> StatsRange.D7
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
            "add" -> parseAdd(tokens.drop(1), input)
            else -> {
                val closest = knownCommands.minByOrNull { levenshtein(cmd, it) } ?: "help"
                val example = quickChips.firstOrNull { it.startsWith(closest) } ?: closest
                ParsedCommand.Unknown(input, example)
            }
        }
    }

    private fun parseAdd(args: List<String>, rawInput: String): ParsedCommand {
        if (args.isEmpty()) {
            return ParsedCommand.Unknown(rawInput, "add \"read\" 20 pages daily")
        }
        val name = args.first().trim('"').trim().replaceFirstChar { it.uppercase() }
        if (name.isEmpty()) return ParsedCommand.Unknown(rawInput, "add \"read\" 20 pages daily")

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
