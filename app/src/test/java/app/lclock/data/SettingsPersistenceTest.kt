package app.lclock.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import app.lclock.design.glass.GlassPresets
import app.lclock.design.glass.GlassTier
import app.lclock.design.motion.MotionLevel
import app.lclock.ui.theme.Palette
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsPersistenceTest {

    @Test
    fun settingsDataStoreRoundTripPreservesAllGlassAndMotionFields() = runBlocking {
        val dir = Files.createTempDirectory("settings-roundtrip").toFile()
        try {
            val file = dir.resolve("clock.preferences_pb")
            val custom = ClockSettings(
                alarms = AlarmSettings(
                    silenceAfterMinutes = 15,
                    snoozeMinutes = 5,
                    cards24Hour = true,
                    weekStart = WeekStart.MONDAY,
                ),
                world = WorldClockSettings(
                    defaultStyle = WorldClockStyle.DIGITAL,
                    deleteTutorialShown = true,
                    showSeconds = true,
                    hourFormat = HourFormat.H24,
                ),
                timers = TimerSettings(
                    soundUri = "content://media/internal/audio/media/42",
                    vibrate = false,
                    presets = listOf(30, 90, 180, 900),
                ),
                theme = ThemeSettings(
                    dynamicColor = false,
                    palette = Palette.FOREST,
                    darkMode = DarkMode.DARK,
                    amoledBlack = true,
                    glassPreset = GlassPresetChoice.PRISMATIC,
                    glassTierOverride = GlassTierChoice.REDUCED,
                    motionLevelOverride = MotionLevelChoice.MINIMAL,
                ),
                defaultStartupPage = DefaultStartupPage.STOPWATCH,
                hasCompletedInitialSetup = true,
            )

            var job = SupervisorJob()
            var data = PreferenceDataStoreFactory.create(scope = CoroutineScope(job + Dispatchers.IO)) { file }
            data.edit { it.writeSettings(custom) }
            job.cancelAndJoin()

            job = SupervisorJob()
            data = PreferenceDataStoreFactory.create(scope = CoroutineScope(job + Dispatchers.IO)) { file }
            val loaded = data.data.first().toSettings()
            job.cancelAndJoin()

            assertEquals(custom, loaded)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun unknownEnumNamesFallBackSafelyToDefaults() = runBlocking {
        val dir = Files.createTempDirectory("settings-fallback").toFile()
        val job = SupervisorJob()
        try {
            val file = dir.resolve("clock.preferences_pb")
            val data = PreferenceDataStoreFactory.create(scope = CoroutineScope(job + Dispatchers.IO)) { file }
            data.edit {
                it[stringPreferencesKey("glassPreset")] = "FUTURE_PRESET"
                it[stringPreferencesKey("glassTierOverride")] = "FUTURE_TIER"
                it[stringPreferencesKey("motionLevelOverride")] = "FUTURE_MOTION"
            }
            val loaded = data.data.first().toSettings()
            assertEquals(GlassPresetChoice.CLEAR, loaded.theme.glassPreset)
            assertEquals(GlassTierChoice.AUTO, loaded.theme.glassTierOverride)
            assertEquals(MotionLevelChoice.SYSTEM, loaded.theme.motionLevelOverride)
        } finally {
            job.cancelAndJoin()
            dir.deleteRecursively()
        }
    }

    @Test
    fun sectionResetHelpersResetIntendedSectionsOnly() {
        val custom = ClockSettings(
            alarms = AlarmSettings(silenceAfterMinutes = 20, snoozeMinutes = 7, cards24Hour = true, weekStart = WeekStart.SUNDAY),
            world = WorldClockSettings(defaultStyle = WorldClockStyle.DIGITAL, deleteTutorialShown = true, showSeconds = true, hourFormat = HourFormat.H12),
            timers = TimerSettings(soundUri = SILENT, vibrate = false, presets = listOf(10, 20, 30, 40)),
            theme = ThemeSettings(
                dynamicColor = false,
                palette = Palette.LAGOON,
                darkMode = DarkMode.DARK,
                amoledBlack = true,
                glassPreset = GlassPresetChoice.SMOKED,
                glassTierOverride = GlassTierChoice.MINIMAL,
                motionLevelOverride = MotionLevelChoice.REDUCED,
            ),
            defaultStartupPage = DefaultStartupPage.WORLD,
            hasCompletedInitialSetup = true,
        )

        val glassReset = custom.resetGlassDefaults()
        assertEquals(GlassPresetChoice.CLEAR, glassReset.theme.glassPreset)
        assertEquals(GlassTierChoice.AUTO, glassReset.theme.glassTierOverride)
        assertEquals(MotionLevelChoice.SYSTEM, glassReset.theme.motionLevelOverride)
        assertEquals(Palette.LAGOON, glassReset.theme.palette)
        assertEquals(DarkMode.DARK, glassReset.theme.darkMode)
        assertTrue(glassReset.theme.amoledBlack)

        val appearanceReset = custom.resetAppearanceDefaults()
        assertTrue(appearanceReset.theme.dynamicColor)
        assertEquals(Palette.CONCEPT, appearanceReset.theme.palette)
        assertEquals(DarkMode.SYSTEM, appearanceReset.theme.darkMode)
        assertEquals(false, appearanceReset.theme.amoledBlack)
        assertEquals(GlassPresetChoice.CLEAR, appearanceReset.theme.glassPreset)
        assertEquals(GlassTierChoice.AUTO, appearanceReset.theme.glassTierOverride)
        assertEquals(MotionLevelChoice.SYSTEM, appearanceReset.theme.motionLevelOverride)
        assertEquals(custom.alarms, appearanceReset.alarms)
        assertEquals(custom.timers, appearanceReset.timers)

        val clockReset = custom.resetClockDefaults()
        assertEquals(AlarmSettings(), clockReset.alarms)
        assertEquals(WorldClockSettings(), clockReset.world)
        assertEquals(TimerSettings(), clockReset.timers)
        assertEquals(DefaultStartupPage.ALARMS, clockReset.defaultStartupPage)
        assertEquals(custom.theme, clockReset.theme)
        assertTrue(clockReset.hasCompletedInitialSetup)

        val allReset = custom.resetAllDefaults()
        assertEquals(ClockSettings(hasCompletedInitialSetup = true), allReset)
    }

    @Test
    fun choiceEnumsMapToExpectedDesignTokens() {
        assertEquals(GlassPresets.ClearGlass, GlassPresetChoice.CLEAR.toGlassStyle())
        assertEquals(GlassPresets.SoftFrost, GlassPresetChoice.SOFT_FROST.toGlassStyle())
        assertEquals(GlassPresets.SmokedGlass, GlassPresetChoice.SMOKED.toGlassStyle())
        assertEquals(GlassPresets.Prismatic, GlassPresetChoice.PRISMATIC.toGlassStyle())

        assertNull(GlassTierChoice.AUTO.toGlassTierOrNull())
        assertEquals(GlassTier.FULL, GlassTierChoice.FULL.toGlassTierOrNull())
        assertEquals(GlassTier.REDUCED, GlassTierChoice.REDUCED.toGlassTierOrNull())
        assertEquals(GlassTier.MINIMAL, GlassTierChoice.MINIMAL.toGlassTierOrNull())

        assertNull(MotionLevelChoice.SYSTEM.toMotionLevelOrNull())
        assertEquals(MotionLevel.STANDARD, MotionLevelChoice.STANDARD.toMotionLevelOrNull())
        assertEquals(MotionLevel.REDUCED, MotionLevelChoice.REDUCED.toMotionLevelOrNull())
        assertEquals(MotionLevel.MINIMAL, MotionLevelChoice.MINIMAL.toMotionLevelOrNull())
    }

    @Test
    fun reduceTransparencyDefaultsToFalseAndRoundTrips() = runBlocking {
        val dir = Files.createTempDirectory("settings-reduce-transparency").toFile()
        try {
            val file = dir.resolve("clock.preferences_pb")
            var job = SupervisorJob()
            var data = PreferenceDataStoreFactory.create(scope = CoroutineScope(job + Dispatchers.IO)) { file }
            assertFalse(data.data.first().toSettings().theme.reduceTransparency)

            val custom = ClockSettings(theme = ThemeSettings(reduceTransparency = true))
            data.edit { it.writeSettings(custom) }
            job.cancelAndJoin()

            job = SupervisorJob()
            data = PreferenceDataStoreFactory.create(scope = CoroutineScope(job + Dispatchers.IO)) { file }
            assertTrue(data.data.first().toSettings().theme.reduceTransparency)
            job.cancelAndJoin()
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun appearanceAndGlassResetsClearReduceTransparency() {
        val custom = ClockSettings(
            theme = ThemeSettings(
                palette = Palette.FOREST,
                reduceTransparency = true,
            ),
        )

        val glassReset = custom.resetGlassDefaults()
        assertFalse(glassReset.theme.reduceTransparency)
        assertEquals(Palette.FOREST, glassReset.theme.palette)

        val appearanceReset = custom.resetAppearanceDefaults()
        assertFalse(appearanceReset.theme.reduceTransparency)
        assertEquals(Palette.CONCEPT, appearanceReset.theme.palette)
    }
}
