package com.showden.daemon.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.showden.daemon.ui.theme.DaemonThemeId
import com.showden.daemon.ui.theme.FontSizeStep
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

private val Context.daemonDataStore: DataStore<Preferences> by preferencesDataStore(name = "daemon_prefs")

enum class RowDensity(val label: String, val verticalPaddingDp: Int) {
    COMPACT("compact", 8),
    STANDARD("standard", 12),
    COMFORTABLE("comfortable", 16);

    companion object {
        fun fromName(name: String): RowDensity =
            entries.firstOrNull { it.name == name } ?: STANDARD
    }
}

enum class WeekStartDay(val label: String, val isoDayValue: Int) {
    MONDAY("monday", 1),
    SUNDAY("sunday", 7);

    companion object {
        fun fromName(name: String): WeekStartDay =
            entries.firstOrNull { it.name == name } ?: MONDAY
    }
}

enum class UnitSystem(val label: String) {
    METRIC("metric"),
    IMPERIAL("imperial");

    companion object {
        fun fromName(name: String): UnitSystem =
            entries.firstOrNull { it.name == name } ?: METRIC
    }
}

@Serializable
data class DaemonPreferences(
    val username: String = "user",
    val themeId: String = DaemonThemeId.DARK.id,
    val customAccentHex: Long? = null,
    val bgImageUri: String? = null,
    val bgBlur: Float = 16f,
    val bgDim: Float = 0.72f,
    val fontSizeStep: Int = FontSizeStep.STANDARD.step,
    val rowDensity: String = RowDensity.STANDARD.name,
    val soundsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    val weekStart: String = WeekStartDay.MONDAY.name,
    val use24Hour: Boolean = true,
    val unitSystem: String = UnitSystem.METRIC.name,
    val dayResetHour: Int = 0,
    val vacationMode: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val selectedCoreSkin: String = "default",
    val selectedSoundPack: String = "synth",
    val selectedAppBadge: String = "core",
    val selectedCardFrame: String = "terminal",
    val onboardingCompleted: Boolean = false,
    val v3GuideSeen: Boolean = false,
    val coreHoldHintSeen: Boolean = false,
    val flexHideName: Boolean = false,
    val flexHideStats: Boolean = false
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val USERNAME = stringPreferencesKey("username")
        val THEME_ID = stringPreferencesKey("theme_id")
        val CUSTOM_ACCENT_HEX = longPreferencesKey("custom_accent_hex")
        val BG_IMAGE_URI = stringPreferencesKey("bg_image_uri")
        val BG_BLUR = floatPreferencesKey("bg_blur")
        val BG_DIM = floatPreferencesKey("bg_dim")
        val FONT_SIZE_STEP = intPreferencesKey("font_size_step")
        val ROW_DENSITY = stringPreferencesKey("row_density")
        val SOUNDS_ENABLED = booleanPreferencesKey("sounds_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val WEEK_START = stringPreferencesKey("week_start")
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
        val UNIT_SYSTEM = stringPreferencesKey("unit_system")
        val DAY_RESET_HOUR = intPreferencesKey("day_reset_hour")
        val VACATION_MODE = booleanPreferencesKey("vacation_mode")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val SELECTED_CORE_SKIN = stringPreferencesKey("selected_core_skin")
        val SELECTED_SOUND_PACK = stringPreferencesKey("selected_sound_pack")
        val SELECTED_APP_BADGE = stringPreferencesKey("selected_app_badge")
        val SELECTED_CARD_FRAME = stringPreferencesKey("selected_card_frame")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val V3_GUIDE_SEEN = booleanPreferencesKey("v3_guide_seen")
        val CORE_HOLD_HINT_SEEN = booleanPreferencesKey("core_hold_hint_seen")
        val FLEX_HIDE_NAME = booleanPreferencesKey("flex_hide_name")
        val FLEX_HIDE_STATS = booleanPreferencesKey("flex_hide_stats")
    }

    val preferencesFlow: Flow<DaemonPreferences> = context.daemonDataStore.data.map { prefs ->
        val rawTheme = prefs[Keys.THEME_ID] ?: DaemonThemeId.DARK.id
        DaemonPreferences(
            username = prefs[Keys.USERNAME] ?: "user",
            themeId = DaemonThemeId.fromId(rawTheme).id,
            customAccentHex = null,
            bgImageUri = null,
            bgBlur = prefs[Keys.BG_BLUR] ?: 16f,
            bgDim = prefs[Keys.BG_DIM] ?: 0.72f,
            fontSizeStep = prefs[Keys.FONT_SIZE_STEP] ?: FontSizeStep.STANDARD.step,
            rowDensity = prefs[Keys.ROW_DENSITY] ?: RowDensity.STANDARD.name,
            soundsEnabled = prefs[Keys.SOUNDS_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            weekStart = prefs[Keys.WEEK_START] ?: WeekStartDay.MONDAY.name,
            use24Hour = prefs[Keys.USE_24_HOUR] ?: true,
            unitSystem = prefs[Keys.UNIT_SYSTEM] ?: UnitSystem.METRIC.name,
            dayResetHour = prefs[Keys.DAY_RESET_HOUR] ?: 0,
            vacationMode = prefs[Keys.VACATION_MODE] ?: false,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            selectedCoreSkin = prefs[Keys.SELECTED_CORE_SKIN] ?: "default",
            selectedSoundPack = prefs[Keys.SELECTED_SOUND_PACK] ?: "synth",
            selectedAppBadge = prefs[Keys.SELECTED_APP_BADGE] ?: "core",
            selectedCardFrame = prefs[Keys.SELECTED_CARD_FRAME] ?: "terminal",
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            v3GuideSeen = prefs[Keys.V3_GUIDE_SEEN] ?: false,
            coreHoldHintSeen = prefs[Keys.CORE_HOLD_HINT_SEEN] ?: false,
            flexHideName = prefs[Keys.FLEX_HIDE_NAME] ?: false,
            flexHideStats = prefs[Keys.FLEX_HIDE_STATS] ?: false
        )
    }

    suspend fun updateUsername(username: String) {
        val clean = username.trim().ifEmpty { "user" }.take(24)
        context.daemonDataStore.edit { it[Keys.USERNAME] = clean }
    }

    suspend fun updateTheme(themeId: DaemonThemeId) {
        context.daemonDataStore.edit { it[Keys.THEME_ID] = themeId.id }
    }

    suspend fun updateCustomAccent(hex: Long?) {
        context.daemonDataStore.edit { it.remove(Keys.CUSTOM_ACCENT_HEX) }
    }

    suspend fun updateBgImage(uri: String?) {
        context.daemonDataStore.edit { it.remove(Keys.BG_IMAGE_URI) }
    }

    suspend fun updateBgBlur(blur: Float) {
        context.daemonDataStore.edit { it[Keys.BG_BLUR] = blur.coerceIn(0f, 32f) }
    }

    suspend fun updateBgDim(dim: Float) {
        context.daemonDataStore.edit { it[Keys.BG_DIM] = dim.coerceIn(0.2f, 0.95f) }
    }

    suspend fun updateFontSizeStep(step: Int) {
        context.daemonDataStore.edit { it[Keys.FONT_SIZE_STEP] = step.coerceIn(0, 2) }
    }

    suspend fun updateRowDensity(density: RowDensity) {
        context.daemonDataStore.edit { it[Keys.ROW_DENSITY] = density.name }
    }

    suspend fun updateSoundsEnabled(enabled: Boolean) {
        context.daemonDataStore.edit { it[Keys.SOUNDS_ENABLED] = enabled }
    }

    suspend fun updateHapticsEnabled(enabled: Boolean) {
        context.daemonDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun updateReducedMotion(enabled: Boolean) {
        context.daemonDataStore.edit { it[Keys.REDUCED_MOTION] = enabled }
    }

    suspend fun updateWeekStart(day: WeekStartDay) {
        context.daemonDataStore.edit { it[Keys.WEEK_START] = day.name }
    }

    suspend fun updateUse24Hour(use24: Boolean) {
        context.daemonDataStore.edit { it[Keys.USE_24_HOUR] = use24 }
    }

    suspend fun updateUnitSystem(system: UnitSystem) {
        context.daemonDataStore.edit { it[Keys.UNIT_SYSTEM] = system.name }
    }

    suspend fun updateDayResetHour(hour: Int) {
        context.daemonDataStore.edit { it[Keys.DAY_RESET_HOUR] = hour.coerceIn(0, 5) }
    }

    suspend fun updateVacationMode(enabled: Boolean) {
        context.daemonDataStore.edit { it[Keys.VACATION_MODE] = enabled }
    }

    suspend fun updateNotificationsEnabled(enabled: Boolean) {
        context.daemonDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun updateSelectedCoreSkin(skin: String) {
        context.daemonDataStore.edit { it[Keys.SELECTED_CORE_SKIN] = skin }
    }

    suspend fun updateSelectedSoundPack(pack: String) {
        context.daemonDataStore.edit { it[Keys.SELECTED_SOUND_PACK] = pack }
    }

    suspend fun updateSelectedAppBadge(badge: String) {
        context.daemonDataStore.edit { it[Keys.SELECTED_APP_BADGE] = badge }
    }

    suspend fun updateSelectedCardFrame(frame: String) {
        context.daemonDataStore.edit { it[Keys.SELECTED_CARD_FRAME] = frame }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.daemonDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setV3GuideSeen(seen: Boolean) {
        context.daemonDataStore.edit { it[Keys.V3_GUIDE_SEEN] = seen }
    }

    suspend fun setCoreHoldHintSeen(seen: Boolean) {
        context.daemonDataStore.edit { it[Keys.CORE_HOLD_HINT_SEEN] = seen }
    }

    suspend fun updateFlexHideName(hide: Boolean) {
        context.daemonDataStore.edit { it[Keys.FLEX_HIDE_NAME] = hide }
    }

    suspend fun updateFlexHideStats(hide: Boolean) {
        context.daemonDataStore.edit { it[Keys.FLEX_HIDE_STATS] = hide }
    }

    suspend fun restoreAll(prefs: DaemonPreferences) {
        context.daemonDataStore.edit { edit ->
            edit[Keys.USERNAME] = prefs.username
            edit[Keys.THEME_ID] = DaemonThemeId.fromId(prefs.themeId).id
            edit.remove(Keys.CUSTOM_ACCENT_HEX)
            edit.remove(Keys.BG_IMAGE_URI)
            edit[Keys.FONT_SIZE_STEP] = prefs.fontSizeStep
            edit[Keys.ROW_DENSITY] = prefs.rowDensity
            edit[Keys.SOUNDS_ENABLED] = prefs.soundsEnabled
            edit[Keys.HAPTICS_ENABLED] = prefs.hapticsEnabled
            edit[Keys.REDUCED_MOTION] = prefs.reducedMotion
            edit[Keys.WEEK_START] = prefs.weekStart
            edit[Keys.USE_24_HOUR] = prefs.use24Hour
            edit[Keys.UNIT_SYSTEM] = prefs.unitSystem
            edit[Keys.DAY_RESET_HOUR] = prefs.dayResetHour
            edit[Keys.VACATION_MODE] = prefs.vacationMode
            edit[Keys.NOTIFICATIONS_ENABLED] = prefs.notificationsEnabled
            edit[Keys.SELECTED_CORE_SKIN] = prefs.selectedCoreSkin
            edit[Keys.SELECTED_SOUND_PACK] = prefs.selectedSoundPack
            edit[Keys.SELECTED_APP_BADGE] = prefs.selectedAppBadge
            edit[Keys.SELECTED_CARD_FRAME] = prefs.selectedCardFrame
            edit[Keys.V3_GUIDE_SEEN] = prefs.v3GuideSeen
            edit[Keys.CORE_HOLD_HINT_SEEN] = prefs.coreHoldHintSeen
            edit[Keys.FLEX_HIDE_NAME] = prefs.flexHideName
            edit[Keys.FLEX_HIDE_STATS] = prefs.flexHideStats
        }
    }

    suspend fun resetAll() {
        context.daemonDataStore.edit { it.clear() }
    }
}
