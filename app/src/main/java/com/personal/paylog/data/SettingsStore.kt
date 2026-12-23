package com.personal.paylog.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.personal.paylog.domain.isSupportedCurrency
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

const val WALLET_PACKAGE = "com.google.android.apps.walletnfcrel"
const val PLAY_SERVICES_PACKAGE = "com.google.android.gms"

data class Settings(val defaultCurrency: String, val sourcePackages: Set<String>, val alertsEnabled: Boolean)

private val Context.settingsDataStore by preferencesDataStore(name = "settings")
private val DEFAULT_CURRENCY = stringPreferencesKey("default_currency")
private val SOURCE_PACKAGES = stringSetPreferencesKey("source_packages")
private val ALERTS_ENABLED = booleanPreferencesKey("alerts_enabled")
private val DEFAULT_SOURCE_PACKAGES = setOf(WALLET_PACKAGE, PLAY_SERVICES_PACKAGE)

class SettingsStore(context: Context) {
    private val dataStore = context.applicationContext.settingsDataStore

    val settings: Flow<Settings> = dataStore.data.map { preferences ->
        Settings(
            defaultCurrency = preferences[DEFAULT_CURRENCY] ?: "USD",
            sourcePackages = preferences[SOURCE_PACKAGES] ?: DEFAULT_SOURCE_PACKAGES,
            alertsEnabled = preferences[ALERTS_ENABLED] ?: true,
        )
    }

    suspend fun setAlertsEnabled(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[ALERTS_ENABLED] = enabled }
    }

    suspend fun setDefaultCurrency(currency: String) {
        require(isSupportedCurrency(currency)) { "Unsupported currency" }
        dataStore.edit { preferences ->
            preferences[DEFAULT_CURRENCY] = currency
        }
    }

    suspend fun setSourceEnabled(packageName: String, enabled: Boolean) {
        dataStore.edit { preferences ->
            val packages = preferences[SOURCE_PACKAGES] ?: DEFAULT_SOURCE_PACKAGES
            preferences[SOURCE_PACKAGES] = if (enabled) {
                packages + packageName
            } else {
                packages - packageName
            }
        }
    }
}
