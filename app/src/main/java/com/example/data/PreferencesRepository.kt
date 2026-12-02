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
    val sharedAppLink: String = AppDownloadManager.DEFAULT_SHARED_APP_URL,
    val realProfile: Mt5CredentialProfile = Mt5CredentialProfile.defaultReal(),
    val demoProfile: Mt5CredentialProfile = Mt5CredentialProfile.defaultDemo()
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
        val THEME_ID = stringPreferencesKey("theme_id")
        val SHARED_APP_LINK = stringPreferencesKey("shared_app_link")

        val REAL_BROKER = stringPreferencesKey("real_broker")
        val REAL_SERVER = stringPreferencesKey("real_server")
        val REAL_LOGIN = stringPreferencesKey("real_login")
        val REAL_PASSWORD = stringPreferencesKey("real_password")
        val REAL_BRIDGE = stringPreferencesKey("real_bridge")
        val REAL_BRIDGE_ID = stringPreferencesKey("real_bridge_id")
        val REAL_BRIDGE_TOKEN = stringPreferencesKey("real_bridge_token")

        val DEMO_BROKER = stringPreferencesKey("demo_broker")
        val DEMO_SERVER = stringPreferencesKey("demo_server")
        val DEMO_LOGIN = stringPreferencesKey("demo_login")
        val DEMO_PASSWORD = stringPreferencesKey("demo_password")
        val DEMO_BRIDGE = stringPreferencesKey("demo_bridge")
        val DEMO_BRIDGE_ID = stringPreferencesKey("demo_bridge_id")
        val DEMO_BRIDGE_TOKEN = stringPreferencesKey("demo_bridge_token")
    }

    val settingsFlow: Flow<StoredAppSettings> = context.scalperDataStore.data.map { prefs ->
        val defaultReal = Mt5CredentialProfile.defaultReal()
        val defaultDemo = Mt5CredentialProfile.defaultDemo()
        StoredAppSettings(
            isDarkMode = prefs[Keys.IS_DARK_MODE] ?: true,
            themeId = LuminousThemeId.fromKey(prefs[Keys.THEME_ID]),
            sharedAppLink = prefs[Keys.SHARED_APP_LINK]
                ?.takeIf { it.isNotBlank() }
                ?: AppDownloadManager.DEFAULT_SHARED_APP_URL,
            realProfile = Mt5CredentialProfile(
                broker = prefs[Keys.REAL_BROKER] ?: defaultReal.broker,
                server = prefs[Keys.REAL_SERVER] ?: defaultReal.server,
                loginId = prefs[Keys.REAL_LOGIN] ?: defaultReal.loginId,
                password = prefs[Keys.REAL_PASSWORD] ?: defaultReal.password,
                bridgeArchitecture = BridgeArchitecture.fromKey(prefs[Keys.REAL_BRIDGE]),
                bridgeAccountOrUrl = prefs[Keys.REAL_BRIDGE_ID] ?: "",
                bridgeToken = prefs[Keys.REAL_BRIDGE_TOKEN] ?: ""
            ),
            demoProfile = Mt5CredentialProfile(
                broker = prefs[Keys.DEMO_BROKER] ?: defaultDemo.broker,
                server = prefs[Keys.DEMO_SERVER] ?: defaultDemo.server,
                loginId = prefs[Keys.DEMO_LOGIN] ?: defaultDemo.loginId,
                password = prefs[Keys.DEMO_PASSWORD] ?: defaultDemo.password,
                bridgeArchitecture = BridgeArchitecture.fromKey(
                    prefs[Keys.DEMO_BRIDGE] ?: BridgeArchitecture.SANDBOX.key
                ),
                bridgeAccountOrUrl = prefs[Keys.DEMO_BRIDGE_ID] ?: "",
                bridgeToken = prefs[Keys.DEMO_BRIDGE_TOKEN] ?: ""
            )
        )
    }

    suspend fun setDarkMode(isDark: Boolean) {
        context.scalperDataStore.edit { it[Keys.IS_DARK_MODE] = isDark }
    }

    suspend fun setTheme(themeId: LuminousThemeId) {
        context.scalperDataStore.edit { it[Keys.THEME_ID] = themeId.key }
    }

    suspend fun setSharedAppLink(url: String) {
        context.scalperDataStore.edit { it[Keys.SHARED_APP_LINK] = url.trim() }
    }

    suspend fun saveProfile(type: AccountProfileType, profile: Mt5CredentialProfile) {
        context.scalperDataStore.edit { prefs ->
            when (type) {
                AccountProfileType.REAL -> {
                    prefs[Keys.REAL_BROKER] = profile.broker
                    prefs[Keys.REAL_SERVER] = profile.server
                    prefs[Keys.REAL_LOGIN] = profile.loginId
                    prefs[Keys.REAL_PASSWORD] = profile.password
                    prefs[Keys.REAL_BRIDGE] = profile.bridgeArchitecture.key
                    prefs[Keys.REAL_BRIDGE_ID] = profile.bridgeAccountOrUrl
                    prefs[Keys.REAL_BRIDGE_TOKEN] = profile.bridgeToken
                }
                AccountProfileType.DEMO -> {
                    prefs[Keys.DEMO_BROKER] = profile.broker
                    prefs[Keys.DEMO_SERVER] = profile.server
                    prefs[Keys.DEMO_LOGIN] = profile.loginId
                    prefs[Keys.DEMO_PASSWORD] = profile.password
                    prefs[Keys.DEMO_BRIDGE] = profile.bridgeArchitecture.key
                    prefs[Keys.DEMO_BRIDGE_ID] = profile.bridgeAccountOrUrl
                    prefs[Keys.DEMO_BRIDGE_TOKEN] = profile.bridgeToken
                }
            }
        }
    }
}
