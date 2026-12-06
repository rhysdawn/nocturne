package io.github.rhysdawn.nocturne.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.rhysdawn.nocturne.domain.model.Settings
import io.github.rhysdawn.nocturne.domain.model.ThemeMode
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "nocturne_settings")

class SettingsStore(private val context: Context) {

    private object Keys {
        val examDate = stringPreferencesKey("exam_date")
        val targetSchool = stringPreferencesKey("target_school")
        val threshold = intPreferencesKey("threshold_percent")
        val boundaryHour = intPreferencesKey("boundary_hour")
        val morning = stringPreferencesKey("morning_reminder")
        val evening = stringPreferencesKey("evening_reminder")
        val theme = stringPreferencesKey("theme")
        val onboarded = stringPreferencesKey("onboarded")
    }

    val settings: Flow<Settings> = context.dataStore.data.map { it.toSettings() }

    suspend fun update(transform: (Settings) -> Settings) {
        context.dataStore.edit { prefs -> prefs.writeAll(transform(prefs.toSettings())) }
    }

    private fun Preferences.toSettings(): Settings {
        val defaults = Settings()
        return Settings(
            examDate = this[Keys.examDate]?.let(LocalDate::parse) ?: defaults.examDate,
            targetSchool = this[Keys.targetSchool] ?: defaults.targetSchool,
            thresholdPercent = this[Keys.threshold] ?: defaults.thresholdPercent,
            dayBoundaryHour = this[Keys.boundaryHour] ?: defaults.dayBoundaryHour,
            morningReminder = this[Keys.morning]?.let(LocalTime::parse),
            eveningReminder = this[Keys.evening]?.let(LocalTime::parse),
            theme = this[Keys.theme]?.let(ThemeMode::valueOf) ?: defaults.theme,
            onboarded = this[Keys.onboarded] == "true",
        )
    }

    private fun androidx.datastore.preferences.core.MutablePreferences.writeAll(settings: Settings) {
        this[Keys.examDate] = settings.examDate.toString()
        this[Keys.targetSchool] = settings.targetSchool
        this[Keys.threshold] = settings.thresholdPercent
        this[Keys.boundaryHour] = settings.dayBoundaryHour
        settings.morningReminder?.let { this[Keys.morning] = it.toString() }
            ?: remove(Keys.morning)
        settings.eveningReminder?.let { this[Keys.evening] = it.toString() }
            ?: remove(Keys.evening)
        this[Keys.theme] = settings.theme.name
        this[Keys.onboarded] = settings.onboarded.toString()
    }
}
