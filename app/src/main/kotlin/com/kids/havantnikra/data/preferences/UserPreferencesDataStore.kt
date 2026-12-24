package com.kids.havantnikra.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kids.havantnikra.data.remote.GeminiApiService
import com.kids.havantnikra.domain.model.ReadingLevel
import com.kids.havantnikra.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "user_settings")

class UserPreferencesDataStore(private val context: Context) {

    private object Keys {
        val CHILD_NAME = stringPreferencesKey("child_name")
        val PREFERRED_LEVEL = stringPreferencesKey("preferred_level")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val STREAK_DAYS = intPreferencesKey("streak_days")
        val LAST_COMPLETED_DAY = longPreferencesKey("last_completed_epoch_day")
        val ENCRYPTED_GEMINI_KEY = stringPreferencesKey("encrypted_gemini_api_key")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val GEMINI_VERIFIED = booleanPreferencesKey("gemini_key_verified")
    }

    val userSettingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val encrypted = prefs[Keys.ENCRYPTED_GEMINI_KEY].orEmpty()
        val hasKey = encrypted.isNotBlank() && ApiKeyCrypto.decrypt(encrypted).isNotBlank()
        UserSettings(
            childName = prefs[Keys.CHILD_NAME].orEmpty(),
            preferredLevel = ReadingLevel.fromRaw(prefs[Keys.PREFERRED_LEVEL] ?: "medium"),
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            fontScale = (prefs[Keys.FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.55f),
            streakDays = prefs[Keys.STREAK_DAYS] ?: 0,
            lastCompletedEpochDay = prefs[Keys.LAST_COMPLETED_DAY] ?: -1L,
            geminiModel = GeminiApiService.normalizeModelId(prefs[Keys.GEMINI_MODEL].orEmpty()),
            hasGeminiKey = hasKey,
            geminiKeyVerified = (prefs[Keys.GEMINI_VERIFIED] ?: false) && hasKey
        )
    }

    suspend fun saveProfile(name: String, level: ReadingLevel) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CHILD_NAME] = name.trim()
            prefs[Keys.PREFERRED_LEVEL] = level.raw
            prefs[Keys.ONBOARDING_COMPLETED] = true
        }
    }

    suspend fun setFontScale(scale: Float) {
        context.dataStore.edit { prefs ->
            prefs[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.55f)
        }
    }

    suspend fun recordReadingDay(todayEpochDay: Long): Int {
        var updatedStreak = 1
        context.dataStore.edit { prefs ->
            val currentStreak = prefs[Keys.STREAK_DAYS] ?: 0
            val lastDay = prefs[Keys.LAST_COMPLETED_DAY] ?: -1L
            updatedStreak = computeNextStreak(currentStreak, lastDay, todayEpochDay)
            prefs[Keys.STREAK_DAYS] = updatedStreak
            prefs[Keys.LAST_COMPLETED_DAY] = todayEpochDay
        }
        return updatedStreak
    }

    suspend fun saveGeminiConfig(apiKey: String, model: String, verified: Boolean) {
        val trimmedKey = GeminiApiService.sanitizeApiKey(apiKey)
        val encrypted = if (trimmedKey.isBlank()) "" else ApiKeyCrypto.encrypt(trimmedKey)
        context.dataStore.edit { prefs ->
            prefs[Keys.ENCRYPTED_GEMINI_KEY] = encrypted
            prefs[Keys.GEMINI_MODEL] = GeminiApiService.normalizeModelId(model)
            prefs[Keys.GEMINI_VERIFIED] = verified && encrypted.isNotBlank()
        }
    }

    suspend fun clearGeminiKey() {
        context.dataStore.edit { prefs ->
            prefs[Keys.ENCRYPTED_GEMINI_KEY] = ""
            prefs[Keys.GEMINI_VERIFIED] = false
        }
    }

    suspend fun getDecryptedGeminiKeyAndModel(): Pair<String, String> {
        val prefs = context.dataStore.data.first()
        val encrypted = prefs[Keys.ENCRYPTED_GEMINI_KEY].orEmpty()
        val key = ApiKeyCrypto.decrypt(encrypted)
        val model = GeminiApiService.normalizeModelId(prefs[Keys.GEMINI_MODEL].orEmpty())
        return key to model
    }

    companion object {
        fun computeNextStreak(currentStreak: Int, lastDay: Long, todayEpochDay: Long): Int {
            return when {
                lastDay < 0L -> 1
                todayEpochDay == lastDay -> currentStreak.coerceAtLeast(1)
                todayEpochDay == lastDay + 1L -> currentStreak + 1
                else -> 1
            }
        }
    }
}
