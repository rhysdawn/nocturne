package io.github.rhysdawn.nocturne.data.repo

import io.github.rhysdawn.nocturne.data.prefs.SettingsStore
import io.github.rhysdawn.nocturne.domain.model.Settings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class SettingsRepository(private val store: SettingsStore) {
    val settings: Flow<Settings> = store.settings

    suspend fun current(): Settings = store.settings.first()

    suspend fun update(transform: (Settings) -> Settings) = store.update(transform)
}
