package com.showden.daemon

import android.content.Context
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.core.content.res.ResourcesCompat
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.work.WorkManager
import com.showden.daemon.data.db.DaemonDatabase
import com.showden.daemon.data.db.HabitEntity
import com.showden.daemon.data.db.HabitLogEntity
import com.showden.daemon.data.db.HabitSessionStyle
import com.showden.daemon.data.db.HabitType
import com.showden.daemon.data.db.SessionConfig
import com.showden.daemon.domain.BackupManager
import com.showden.daemon.domain.DateCalculator
import com.showden.daemon.ui.icons.DaemonIconCatalog
import com.showden.daemon.ui.icons.resolveLucideDrawable
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class DaemonAppTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertTrue("Expected DAEMON app_name", appName == "DAEMON")
    }

    @Test
    fun `all fonts drawables and remote views inflate cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertNotNull(ResourcesCompat.getFont(context, R.font.jetbrains_mono))
        assertNotNull(ResourcesCompat.getFont(context, R.font.jetbrains_mono_medium))
        assertNotNull(ResourcesCompat.getFont(context, R.font.jetbrains_mono_bold))
        assertNotNull(ResourcesCompat.getDrawable(context.resources, R.drawable.ic_stat_daemon, context.theme))
        assertNotNull(ResourcesCompat.getDrawable(context.resources, R.drawable.ic_launcher_foreground, context.theme))
        assertNotNull(ResourcesCompat.getDrawable(context.resources, R.drawable.ic_launcher_background, context.theme))
        assertNotNull(ResourcesCompat.getDrawable(context.resources, R.mipmap.ic_launcher, context.theme))

        val parent = FrameLayout(context)
        val timerViews = RemoteViews(context.packageName, R.layout.notif_timer_compact)
        assertNotNull(timerViews.apply(context, parent))
        val remViews = RemoteViews(context.packageName, R.layout.notif_reminder_compact)
        assertNotNull(remViews.apply(context, parent))

        for (spec in DaemonIconCatalog.allIcons) {
            val resId = resolveLucideDrawable(spec.key)
            val drawable = ResourcesCompat.getDrawable(context.resources, resId, context.theme)
            assertNotNull("Failed to inflate drawable for ${spec.key}", drawable)
        }
    }

    @Test
    fun `every icon catalog key resolves to a real drawable resource`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(250, DaemonIconCatalog.allIcons.size)
        for (spec in DaemonIconCatalog.allIcons) {
            val resId = resolveLucideDrawable(spec.key)
            assertTrue("Missing drawable for ${spec.key}", resId != 0)
            val name = context.resources.getResourceEntryName(resId)
            assertTrue(
                "Icon key ${spec.key} fell back unexpectedly ($name)",
                name.startsWith("ic_lucide_")
            )
        }
    }

    @Test
    fun `work manager initializes cleanly with DaemonApplication`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val wm = WorkManager.getInstance(context)
        assertNotNull(wm)
    }

    @Test
    fun `main activity launches onboarding completes into main shell and exercises all tabs and sheets`() {
        val app = ApplicationProvider.getApplicationContext<DaemonApplication>()
        runBlocking {
            app.settingsDataStore.resetAll()
        }
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("daemon").fetchSemanticsNodes().isNotEmpty()
        }

        // Step 1 of Onboarding: Handle
        composeRule.onNodeWithText("daemon").assertIsDisplayed()
        composeRule.onNodeWithText("next").performClick()
        composeRule.waitForIdle()

        // Step 2: Starter habits
        composeRule.onNodeWithText("starter daemons").assertIsDisplayed()
        composeRule.onNodeWithText("next (3 selected)").performClick()
        composeRule.waitForIdle()

        // Step 3: Notifications -> Not now -> Boot into Today
        composeRule.onNodeWithText("reminder pings").assertIsDisplayed()
        composeRule.onNodeWithText("[ not now ]").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("0%").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("today_core_matrix").assertIsDisplayed()

        // Open Command Bar and close it
        composeRule.onNodeWithTag("open_command_bar").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("command_bar_input").assertIsDisplayed()
        composeRule.onNodeWithText("[x]").performClick()
        composeRule.waitForIdle()

        // Open + create menu -> New Habit -> Save habit
        composeRule.onNodeWithTag("add_fab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("create_new_habit").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("habit_name_input").assertIsDisplayed()
        composeRule.onNodeWithTag("save_habit_button").assertIsDisplayed()
        composeRule.onNodeWithText("[x]").performClick()
        composeRule.waitForIdle()

        // Navigate across all bottom tabs
        composeRule.onNodeWithTag("nav_stats").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_library").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_profile").performClick()
        composeRule.waitForIdle()

        // Open Flex Card directly from Profile core trigger
        composeRule.onNodeWithTag("me_core_flex_trigger").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("flex_card_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("flex_toggle_name").performClick()
        composeRule.onNodeWithTag("flex_toggle_stats").performClick()
        composeRule.onNodeWithTag("flex_card_close").performClick()
        composeRule.waitForIdle()

        // Open Core & Skins section and verify preview stage
        composeRule.onNodeWithText("core").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("preview stage").assertIsDisplayed()
        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        // Open Trophies & remaining Profile sub-sections
        listOf("trophies", "appearance", "display", "notifications", "calendar", "data", "about").forEach { item ->
            composeRule.onNodeWithText(item).performClick()
            composeRule.waitForIdle()
            composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
            composeRule.waitForIdle()
        }

        // Open Help -> Demo Sessions and launch all 12 non-NONE session styles
        composeRule.onNodeWithText("help").performClick()
        composeRule.waitForIdle()
        HabitSessionStyle.entries
            .filter { it != HabitSessionStyle.NONE }
            .forEach { style ->
                composeRule.onNodeWithTag("help_try_session").performClick()
                composeRule.waitForIdle()
                composeRule.onNodeWithText(style.label).performScrollTo().performClick()
                composeRule.waitForIdle()
                composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
                composeRule.waitForIdle()
            }

        composeRule.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()

        // Back to Today tab and create a new habit end-to-end
        composeRule.onNodeWithTag("nav_today").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("add_fab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("create_new_habit").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("habit_name_input").performTextInput("evening walk")
        composeRule.onNodeWithTag("save_habit_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithText("evening walk").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("evening walk").assertIsDisplayed()
    }

    @Test
    fun `existing v1 user opening v1_3 with spotlight guide and all 12 session habits does not crash`() {
        val app = ApplicationProvider.getApplicationContext<DaemonApplication>()
        runBlocking {
            app.settingsDataStore.setOnboardingCompleted(true)
            app.settingsDataStore.setV3GuideSeen(false)
            val today = DateCalculator.effectiveEpochDay(System.currentTimeMillis())
            HabitSessionStyle.entries.forEachIndexed { idx, style ->
                app.repository.saveHabit(
                    HabitEntity(
                        name = "habit_${style.name}",
                        type = if (style == HabitSessionStyle.NONE) HabitType.CHECK else HabitType.TIMER,
                        targetValue = 5.0,
                        startDateEpochDay = today,
                        sessionStyle = style.key,
                        sessionConfigJson = SessionConfig().toJson(),
                        sortOrder = idx
                    )
                )
            }
        }
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        controller.resume()
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(1500L)
        composeRule.waitForIdle()
        assertNotNull(controller.get())
    }

    @Test
    fun `room migration 1 to 2 preserves existing v1 habits and adds session defaults`() {
        runBlocking {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val dbName = "test_migration_v1_v2.db"
            context.deleteDatabase(dbName)

            // Create a v1 schema database matching pre-v3 tables and insert a habit row
            val v1Helper = FrameworkSQLiteOpenHelperFactory().create(
                SupportSQLiteOpenHelper.Configuration.builder(context)
                    .name(dbName)
                    .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            db.execSQL(
                                """
                                CREATE TABLE IF NOT EXISTS `habits` (
                                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                    `name` TEXT NOT NULL,
                                    `iconKey` TEXT NOT NULL,
                                    `colorHex` INTEGER NOT NULL,
                                    `category` TEXT NOT NULL,
                                    `note` TEXT NOT NULL,
                                    `type` TEXT NOT NULL,
                                    `targetValue` REAL NOT NULL,
                                    `unit` TEXT NOT NULL,
                                    `scheduleType` TEXT NOT NULL,
                                    `scheduleValue` INTEGER NOT NULL,
                                    `timeOfDay` TEXT NOT NULL,
                                    `reminderTimesCsv` TEXT NOT NULL,
                                    `startDateEpochDay` INTEGER NOT NULL,
                                    `endDateEpochDay` INTEGER,
                                    `quitResetEpochMillis` INTEGER,
                                    `isPaused` INTEGER NOT NULL,
                                    `isArchived` INTEGER NOT NULL,
                                    `sortOrder` INTEGER NOT NULL,
                                    `createdAtMillis` INTEGER NOT NULL
                                )
                                """.trimIndent()
                            )
                            db.execSQL("CREATE INDEX IF NOT EXISTS `index_habits_isArchived_sortOrder` ON `habits` (`isArchived`, `sortOrder`)")
                            db.execSQL("CREATE INDEX IF NOT EXISTS `index_habits_category` ON `habits` (`category`)")
                            db.execSQL(
                                """
                                CREATE TABLE IF NOT EXISTS `habit_logs` (
                                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                    `habitId` INTEGER NOT NULL,
                                    `epochDay` INTEGER NOT NULL,
                                    `value` REAL NOT NULL,
                                    `isCompleted` INTEGER NOT NULL,
                                    `isSkipped` INTEGER NOT NULL,
                                    `note` TEXT NOT NULL,
                                    `completedAtMillis` INTEGER,
                                    `xpAwarded` INTEGER NOT NULL
                                )
                                """.trimIndent()
                            )
                            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_habit_logs_habitId_epochDay` ON `habit_logs` (`habitId`, `epochDay`)")
                            db.execSQL("CREATE INDEX IF NOT EXISTS `index_habit_logs_epochDay` ON `habit_logs` (`epochDay`)")
                            db.execSQL(
                                """
                                CREATE TABLE IF NOT EXISTS `routines` (
                                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                    `name` TEXT NOT NULL,
                                    `iconKey` TEXT NOT NULL,
                                    `colorHex` INTEGER NOT NULL,
                                    `timeOfDay` TEXT NOT NULL,
                                    `habitIdsCsv` TEXT NOT NULL,
                                    `sortOrder` INTEGER NOT NULL,
                                    `createdAtMillis` INTEGER NOT NULL
                                )
                                """.trimIndent()
                            )
                            db.execSQL("CREATE TABLE IF NOT EXISTS `categories` (`name` TEXT NOT NULL PRIMARY KEY, `iconKey` TEXT NOT NULL, `isBuiltIn` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL)")
                            db.execSQL(
                                """
                                CREATE TABLE IF NOT EXISTS `user_stats` (
                                    `id` INTEGER NOT NULL PRIMARY KEY,
                                    `totalXp` INTEGER NOT NULL,
                                    `shields` INTEGER NOT NULL,
                                    `shieldProtectedDaysCsv` TEXT NOT NULL,
                                    `dailyQuestHabitId` INTEGER,
                                    `dailyQuestEpochDay` INTEGER,
                                    `dailyQuestClaimed` INTEGER NOT NULL,
                                    `lastRolloverEpochDay` INTEGER,
                                    `perfectDaysCount` INTEGER NOT NULL,
                                    `perfectDayXpDaysCsv` TEXT NOT NULL,
                                    `routinesCompletedCount` INTEGER NOT NULL
                                )
                                """.trimIndent()
                            )
                            db.execSQL(
                                """
                                CREATE TABLE IF NOT EXISTS `achievements` (
                                    `id` TEXT NOT NULL PRIMARY KEY,
                                    `progress` INTEGER NOT NULL,
                                    `target` INTEGER NOT NULL,
                                    `unlockedAtMillis` INTEGER
                                )
                                """.trimIndent()
                            )
                            db.execSQL(
                                """
                                INSERT INTO habits (
                                    id, name, iconKey, colorHex, category, note, type, targetValue, unit,
                                    scheduleType, scheduleValue, timeOfDay, reminderTimesCsv, startDateEpochDay,
                                    endDateEpochDay, quitResetEpochMillis, isPaused, isArchived, sortOrder, createdAtMillis
                                ) VALUES (
                                    7, 'Morning Water', 'droplet', 0, 'Health', '', 'CHECK', 1.0, '',
                                    'DAILY', 127, 'MORNING', '', 20000, NULL, NULL, 0, 0, 0, 1000
                                )
                                """.trimIndent()
                            )
                        }

                        override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                    })
                    .build()
            )
            v1Helper.writableDatabase.close()
            v1Helper.close()

            val migratedDb = Room.databaseBuilder(context, DaemonDatabase::class.java, dbName)
                .addMigrations(DaemonDatabase.MIGRATION_1_2)
                .allowMainThreadQueries()
                .build()

            val habits = migratedDb.habitDao().getAllHabitsOnce()
            assertEquals(1, habits.size)
            assertEquals(7L, habits.first().id)
            assertEquals("Morning Water", habits.first().name)
            assertEquals("", habits.first().sessionStyle)
            assertEquals("{}", habits.first().sessionConfigJson)
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `csv export escapes notes and outputs header`() {
        val habits = listOf(HabitEntity(id = 1L, name = "Read", startDateEpochDay = 20000L))
        val logs = listOf(
            HabitLogEntity(
                habitId = 1L,
                epochDay = 20000L,
                value = 1.0,
                isCompleted = true,
                note = "chapter 1, great"
            )
        )
        val csv = BackupManager.exportCsv(habits, logs)
        assertTrue(csv.startsWith("date,epoch_day,daemon_id"))
        assertTrue(csv.contains("\"chapter 1, great\""))
    }
}
