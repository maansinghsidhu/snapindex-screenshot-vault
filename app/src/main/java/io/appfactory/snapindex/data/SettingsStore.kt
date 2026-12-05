package io.appfactory.snapindex.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.snapindex.domain.ExportFormat
import io.appfactory.snapindex.domain.PurgeRule
import io.appfactory.snapindex.domain.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

interface SettingsStore {
    val purgeRule: Flow<PurgeRule>
    val demoDeckEnabled: Flow<Boolean>
    val themeMode: Flow<ThemeMode>
    val paperTint: Flow<Boolean>
    val hapticsEnabled: Flow<Boolean>
    val defaultExportFormat: Flow<ExportFormat>

    suspend fun setPurgeRule(rule: PurgeRule)

    suspend fun setDemoDeckEnabled(enabled: Boolean)

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setPaperTint(enabled: Boolean)

    suspend fun setHapticsEnabled(enabled: Boolean)

    suspend fun setDefaultExportFormat(format: ExportFormat)
}

private val Context.snapSettings by preferencesDataStore(name = "snapindex_settings")

class DataStoreSettingsStore(private val context: Context) : SettingsStore {
    private val purgeKey = stringPreferencesKey("purge_rule")
    private val demoKey = booleanPreferencesKey("demo_deck")
    private val themeKey = stringPreferencesKey("theme_mode")
    private val paperTintKey = booleanPreferencesKey("paper_tint")
    private val hapticsKey = booleanPreferencesKey("haptics_enabled")
    private val exportFormatKey = stringPreferencesKey("default_export_format")

    private val safePrefs: Flow<Preferences> =
        context.snapSettings.data.catch { err ->
            if (err is IOException) emit(emptyPreferences()) else throw err
        }

    override val purgeRule: Flow<PurgeRule> = safePrefs.map { PurgeRule.fromName(it[purgeKey]) }
    override val demoDeckEnabled: Flow<Boolean> = safePrefs.map { it[demoKey] ?: true }
    override val themeMode: Flow<ThemeMode> = safePrefs.map { ThemeMode.fromName(it[themeKey]) }
    override val paperTint: Flow<Boolean> = safePrefs.map { it[paperTintKey] ?: false }
    override val hapticsEnabled: Flow<Boolean> = safePrefs.map { it[hapticsKey] ?: true }
    override val defaultExportFormat: Flow<ExportFormat> =
        safePrefs.map { ExportFormat.fromName(it[exportFormatKey]) }

    override suspend fun setPurgeRule(rule: PurgeRule) {
        safeEdit { it[purgeKey] = rule.name }
    }

    override suspend fun setDemoDeckEnabled(enabled: Boolean) {
        safeEdit { it[demoKey] = enabled }
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        safeEdit { it[themeKey] = mode.name }
    }

    override suspend fun setPaperTint(enabled: Boolean) {
        safeEdit { it[paperTintKey] = enabled }
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        safeEdit { it[hapticsKey] = enabled }
    }

    override suspend fun setDefaultExportFormat(format: ExportFormat) {
        safeEdit { it[exportFormatKey] = format.name }
    }

    private suspend fun safeEdit(transform: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        try {
            context.snapSettings.edit(transform)
        } catch (_: IOException) {
            // Keep UI alive if storage is temporarily unavailable
        }
    }
}

/** In-memory store for tests and previews. */
class InMemorySettingsStore : SettingsStore {
    private val rule = MutableStateFlow(PurgeRule.OFF)
    private val demo = MutableStateFlow(true)
    private val theme = MutableStateFlow(ThemeMode.SYSTEM)
    private val tint = MutableStateFlow(false)
    private val haptics = MutableStateFlow(true)
    private val exportFormat = MutableStateFlow(ExportFormat.CSV)

    override val purgeRule: Flow<PurgeRule> = rule
    override val demoDeckEnabled: Flow<Boolean> = demo
    override val themeMode: Flow<ThemeMode> = theme
    override val paperTint: Flow<Boolean> = tint
    override val hapticsEnabled: Flow<Boolean> = haptics
    override val defaultExportFormat: Flow<ExportFormat> = exportFormat

    override suspend fun setPurgeRule(rule: PurgeRule) {
        this.rule.value = rule
    }

    override suspend fun setDemoDeckEnabled(enabled: Boolean) {
        demo.value = enabled
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        theme.value = mode
    }

    override suspend fun setPaperTint(enabled: Boolean) {
        tint.value = enabled
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        haptics.value = enabled
    }

    override suspend fun setDefaultExportFormat(format: ExportFormat) {
        exportFormat.value = format
    }
}
