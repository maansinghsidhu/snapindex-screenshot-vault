package io.appfactory.snapindex.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.snapindex.domain.ExportFormat
import io.appfactory.snapindex.domain.PurgeRule
import io.appfactory.snapindex.domain.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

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

    override val purgeRule: Flow<PurgeRule> = context.snapSettings.data.map { PurgeRule.fromName(it[purgeKey]) }
    override val demoDeckEnabled: Flow<Boolean> = context.snapSettings.data.map { it[demoKey] ?: true }
    override val themeMode: Flow<ThemeMode> = context.snapSettings.data.map { ThemeMode.fromName(it[themeKey]) }
    override val paperTint: Flow<Boolean> = context.snapSettings.data.map { it[paperTintKey] ?: false }
    override val hapticsEnabled: Flow<Boolean> = context.snapSettings.data.map { it[hapticsKey] ?: true }
    override val defaultExportFormat: Flow<ExportFormat> =
        context.snapSettings.data.map { ExportFormat.fromName(it[exportFormatKey]) }

    override suspend fun setPurgeRule(rule: PurgeRule) {
        context.snapSettings.edit { it[purgeKey] = rule.name }
    }

    override suspend fun setDemoDeckEnabled(enabled: Boolean) {
        context.snapSettings.edit { it[demoKey] = enabled }
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.snapSettings.edit { it[themeKey] = mode.name }
    }

    override suspend fun setPaperTint(enabled: Boolean) {
        context.snapSettings.edit { it[paperTintKey] = enabled }
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        context.snapSettings.edit { it[hapticsKey] = enabled }
    }

    override suspend fun setDefaultExportFormat(format: ExportFormat) {
        context.snapSettings.edit { it[exportFormatKey] = format.name }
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
