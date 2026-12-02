package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.scalperDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "axuusd_scalper_prefs"
)

data class StoredAppSettings(
    val isDarkMode: Boolean = true,
    val themeId: LuminousThemeId = LuminousThemeId.SUNSET,
    val engineMode: EngineMode = EngineMode.DERIV_DIRECT,
    val derivAppId: String = DerivWebSocketClient.DEFAULT_APP_ID,
    val derivDemoToken: String = "",
    val derivRealToken: String = "",
    val mt5DemoProfile: PcMt5CredentialProfile = PcMt5CredentialProfile(),
    val mt5RealProfile: PcMt5CredentialProfile = PcMt5CredentialProfile()
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
        val THEME_ID = stringPreferencesKey("theme_id")
        val ENGINE_MODE = stringPreferencesKey("engine_mode")

        val DERIV_APP_ID = stringPreferencesKey("deriv_app_id")
        val DERIV_DEMO_TOKEN = stringPreferencesKey("deriv_demo_api_token")
        val DERIV_REAL_TOKEN = stringPreferencesKey("deriv_real_api_token")

        val MT5_DEMO_URL = stringPreferencesKey("mt5_demo_bridge_url")
        val MT5_DEMO_SERVER = stringPreferencesKey("mt5_demo_server")
        val MT5_DEMO_LOGIN = stringPreferencesKey("mt5_demo_login")
        val MT5_DEMO_PASSWORD = stringPreferencesKey("mt5_demo_password")

        val MT5_REAL_URL = stringPreferencesKey("mt5_real_bridge_url")
        val MT5_REAL_SERVER = stringPreferencesKey("mt5_real_server")
        val MT5_REAL_LOGIN = stringPreferencesKey("mt5_real_login")
        val MT5_REAL_PASSWORD = stringPreferencesKey("mt5_real_password")
    }

    val settingsFlow: Flow<StoredAppSettings> = context.scalperDataStore.data.map { prefs ->
        StoredAppSettings(
            isDarkMode = prefs[Keys.IS_DARK_MODE] ?: true,
            themeId = LuminousThemeId.fromKey(prefs[Keys.THEME_ID]),
            engineMode = EngineMode.fromKey(prefs[Keys.ENGINE_MODE]),
            derivAppId = prefs[Keys.DERIV_APP_ID]?.takeIf { it.isNotBlank() }
                ?: DerivWebSocketClient.DEFAULT_APP_ID,
            derivDemoToken = prefs[Keys.DERIV_DEMO_TOKEN] ?: "",
            derivRealToken = prefs[Keys.DERIV_REAL_TOKEN] ?: "",
            mt5DemoProfile = PcMt5CredentialProfile(
                bridgeUrl = prefs[Keys.MT5_DEMO_URL] ?: "",
                server = prefs[Keys.MT5_DEMO_SERVER] ?: "",
                loginId = prefs[Keys.MT5_DEMO_LOGIN] ?: "",
                password = prefs[Keys.MT5_DEMO_PASSWORD] ?: ""
            ),
            mt5RealProfile = PcMt5CredentialProfile(
                bridgeUrl = prefs[Keys.MT5_REAL_URL] ?: "",
                server = prefs[Keys.MT5_REAL_SERVER] ?: "",
                loginId = prefs[Keys.MT5_REAL_LOGIN] ?: "",
                password = prefs[Keys.MT5_REAL_PASSWORD] ?: ""
            )
        )
    }

    suspend fun setDarkMode(isDark: Boolean) {
        context.scalperDataStore.edit { it[Keys.IS_DARK_MODE] = isDark }
    }

    suspend fun setTheme(themeId: LuminousThemeId) {
        context.scalperDataStore.edit { it[Keys.THEME_ID] = themeId.key }
    }

    suspend fun setEngineMode(mode: EngineMode) {
        context.scalperDataStore.edit { it[Keys.ENGINE_MODE] = mode.key }
    }

    suspend fun setDerivAppId(appId: String) {
        context.scalperDataStore.edit { it[Keys.DERIV_APP_ID] = appId.trim() }
    }

    suspend fun saveDerivToken(type: AccountProfileType, token: String) {
        context.scalperDataStore.edit { prefs ->
            when (type) {
                AccountProfileType.DEMO -> prefs[Keys.DERIV_DEMO_TOKEN] = token.trim()
                AccountProfileType.REAL -> prefs[Keys.DERIV_REAL_TOKEN] = token.trim()
            }
        }
    }

    suspend fun saveMt5Profile(type: AccountProfileType, profile: PcMt5CredentialProfile) {
        context.scalperDataStore.edit { prefs ->
            when (type) {
                AccountProfileType.DEMO -> {
                    prefs[Keys.MT5_DEMO_URL] = profile.bridgeUrl.trim()
                    prefs[Keys.MT5_DEMO_SERVER] = profile.server.trim()
                    prefs[Keys.MT5_DEMO_LOGIN] = profile.loginId.trim()
                    prefs[Keys.MT5_DEMO_PASSWORD] = profile.password
                }
                AccountProfileType.REAL -> {
                    prefs[Keys.MT5_REAL_URL] = profile.bridgeUrl.trim()
                    prefs[Keys.MT5_REAL_SERVER] = profile.server.trim()
                    prefs[Keys.MT5_REAL_LOGIN] = profile.loginId.trim()
                    prefs[Keys.MT5_REAL_PASSWORD] = profile.password
                }
            }
        }
    }
}
