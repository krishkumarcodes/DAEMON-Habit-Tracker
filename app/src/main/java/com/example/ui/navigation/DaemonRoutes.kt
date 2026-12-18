package com.example.ui.navigation

import kotlinx.serialization.Serializable

sealed interface DaemonRoute {
    @Serializable
    data object Today : DaemonRoute

    @Serializable
    data object Stats : DaemonRoute

    @Serializable
    data object Library : DaemonRoute

    @Serializable
    data object Profile : DaemonRoute

    @Serializable
    data class HabitDetail(val habitId: Long) : DaemonRoute

    @Serializable
    data class TimerFocus(val habitId: Long, val overrideMinutes: Int = -1) : DaemonRoute

    @Serializable
    data class RoutineRunner(val routineId: Long) : DaemonRoute
}
