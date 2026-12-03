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
import org.json.JSONArray
import org.json.JSONObject

private val Context.scalperDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "axuusd_scalper_prefs"
)

data class StoredAppSettings(
    val isDarkMode: Boolean = true,
    val themeId: LuminousThemeId = LuminousThemeId.SUNSET,
    val derivDemoToken: String = "",
    val derivRealToken: String = "",
    val oauthAccounts: List<DerivOAuthAccount> = emptyList(),
    val savedMt5Profiles: List<SavedDerivMt5Profile> = emptyList(),
    val selectedMt5ProfileId: String? = null
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val IS_DARK_MODE = booleanPreferencesKey("is_dark_mode")
        val THEME_ID = stringPreferencesKey("theme_id")
        val DERIV_DEMO_TOKEN = stringPreferencesKey("deriv_demo_api_token")
        val DERIV_REAL_TOKEN = stringPreferencesKey("deriv_real_api_token")
        val DERIV_OAUTH_ACCOUNTS_JSON = stringPreferencesKey("deriv_oauth_accounts_json")
        val DERIV_MT5_PROFILES_JSON = stringPreferencesKey("deriv_mt5_profiles_json")
        val SELECTED_MT5_PROFILE_ID = stringPreferencesKey("selected_mt5_profile_id")
    }

    val settingsFlow: Flow<StoredAppSettings> = context.scalperDataStore.data.map { prefs ->
        StoredAppSettings(
            isDarkMode = prefs[Keys.IS_DARK_MODE] ?: true,
            themeId = LuminousThemeId.fromKey(prefs[Keys.THEME_ID]),
            derivDemoToken = prefs[Keys.DERIV_DEMO_TOKEN] ?: "",
            derivRealToken = prefs[Keys.DERIV_REAL_TOKEN] ?: "",
            oauthAccounts = parseOAuthAccounts(prefs[Keys.DERIV_OAUTH_ACCOUNTS_JSON]),
            savedMt5Profiles = parseMt5Profiles(prefs[Keys.DERIV_MT5_PROFILES_JSON]),
            selectedMt5ProfileId = prefs[Keys.SELECTED_MT5_PROFILE_ID]?.takeIf { it.isNotBlank() }
        )
    }

    suspend fun setDarkMode(isDark: Boolean) {
        context.scalperDataStore.edit { it[Keys.IS_DARK_MODE] = isDark }
    }

    suspend fun setTheme(themeId: LuminousThemeId) {
        context.scalperDataStore.edit { it[Keys.THEME_ID] = themeId.key }
    }

    suspend fun saveDerivToken(type: AccountProfileType, token: String) {
        context.scalperDataStore.edit { prefs ->
            when (type) {
                AccountProfileType.DEMO -> prefs[Keys.DERIV_DEMO_TOKEN] = token.trim()
                AccountProfileType.REAL -> prefs[Keys.DERIV_REAL_TOKEN] = token.trim()
            }
        }
    }

    suspend fun saveOAuthAccounts(accounts: List<DerivOAuthAccount>) {
        val array = JSONArray()
        accounts.forEach { acc ->
            array.put(
                JSONObject()
                    .put("acct", acc.acct)
                    .put("token", acc.token)
                    .put("currency", acc.currency)
                    .put("isDemo", acc.isDemo)
            )
        }
        context.scalperDataStore.edit { prefs ->
            prefs[Keys.DERIV_OAUTH_ACCOUNTS_JSON] = array.toString()
            accounts.firstOrNull { it.isDemo }?.let { prefs[Keys.DERIV_DEMO_TOKEN] = it.token }
            accounts.firstOrNull { !it.isDemo }?.let { prefs[Keys.DERIV_REAL_TOKEN] = it.token }
        }
    }

    suspend fun saveMt5Profiles(profiles: List<SavedDerivMt5Profile>, selectedId: String?) {
        val array = JSONArray()
        profiles.forEach { p ->
            array.put(
                JSONObject()
                    .put("id", p.id)
                    .put("loginId", p.loginId)
                    .put("password", p.password)
                    .put("server", p.server)
                    .put("isDemo", p.isDemo)
            )
        }
        context.scalperDataStore.edit { prefs ->
            prefs[Keys.DERIV_MT5_PROFILES_JSON] = array.toString()
            prefs[Keys.SELECTED_MT5_PROFILE_ID] = selectedId.orEmpty()
        }
    }

    suspend fun setSelectedMt5ProfileId(profileId: String?) {
        context.scalperDataStore.edit { prefs ->
            prefs[Keys.SELECTED_MT5_PROFILE_ID] = profileId.orEmpty()
        }
    }

    private fun parseOAuthAccounts(raw: String?): List<DerivOAuthAccount> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val acct = obj.optString("acct", "")
                    val token = obj.optString("token", "")
                    if (acct.isNotBlank() && token.isNotBlank()) {
                        add(
                            DerivOAuthAccount(
                                acct = acct,
                                token = token,
                                currency = obj.optString("currency", "USD").ifBlank { "USD" },
                                isDemo = obj.optBoolean("isDemo", acct.startsWith("VRT", ignoreCase = true))
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseMt5Profiles(raw: String?): List<SavedDerivMt5Profile> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id", "")
                    val loginId = obj.optString("loginId", "")
                    if (id.isNotBlank() && loginId.isNotBlank()) {
                        add(
                            SavedDerivMt5Profile(
                                id = id,
                                loginId = loginId,
                                password = obj.optString("password", ""),
                                server = obj.optString("server", "Deriv-Demo"),
                                isDemo = obj.optBoolean("isDemo", true)
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
