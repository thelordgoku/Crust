package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.crustDataStore by preferencesDataStore(name = "crust_preferences")

data class CrustSettingsData(
    val onboardingCompleted: Boolean = false,
    val requireConfirmationForSensitive: Boolean = true,
    val voiceReplyEnabled: Boolean = true,
    val partialIntentPrelaunchEnabled: Boolean = true,
    val lowPowerModeEnabled: Boolean = true,
    val cursorFeedbackEnabled: Boolean = true,
    val autoRunOnDesktopEnabled: Boolean = true, // Live real-time desktop operation mode
    val preferredSpeechLanguage: String = "en-US",
    val activePersona: String = "CRUST Core"
)

class CrustPreferences(private val context: Context) {
    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val REQUIRE_CONFIRMATION = booleanPreferencesKey("require_confirmation")
        val VOICE_REPLY = booleanPreferencesKey("voice_reply")
        val PARTIAL_INTENT_PRELAUNCH = booleanPreferencesKey("partial_intent_prelaunch")
        val LOW_POWER_MODE = booleanPreferencesKey("low_power_mode")
        val CURSOR_FEEDBACK = booleanPreferencesKey("cursor_feedback")
        val AUTO_RUN_ON_DESKTOP = booleanPreferencesKey("auto_run_on_desktop")
        val SPEECH_LANGUAGE = stringPreferencesKey("speech_language")
        val ACTIVE_PERSONA = stringPreferencesKey("active_persona")
    }

    val settingsFlow: Flow<CrustSettingsData> = context.crustDataStore.data.map { prefs ->
        CrustSettingsData(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            requireConfirmationForSensitive = prefs[Keys.REQUIRE_CONFIRMATION] ?: true,
            voiceReplyEnabled = prefs[Keys.VOICE_REPLY] ?: true,
            partialIntentPrelaunchEnabled = prefs[Keys.PARTIAL_INTENT_PRELAUNCH] ?: true,
            lowPowerModeEnabled = prefs[Keys.LOW_POWER_MODE] ?: true,
            cursorFeedbackEnabled = prefs[Keys.CURSOR_FEEDBACK] ?: true,
            autoRunOnDesktopEnabled = prefs[Keys.AUTO_RUN_ON_DESKTOP] ?: true,
            preferredSpeechLanguage = prefs[Keys.SPEECH_LANGUAGE] ?: "en-US",
            activePersona = prefs[Keys.ACTIVE_PERSONA] ?: "CRUST Core"
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.crustDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setRequireConfirmation(enabled: Boolean) {
        context.crustDataStore.edit { it[Keys.REQUIRE_CONFIRMATION] = enabled }
    }

    suspend fun setVoiceReplyEnabled(enabled: Boolean) {
        context.crustDataStore.edit { it[Keys.VOICE_REPLY] = enabled }
    }

    suspend fun setPartialIntentPrelaunch(enabled: Boolean) {
        context.crustDataStore.edit { it[Keys.PARTIAL_INTENT_PRELAUNCH] = enabled }
    }

    suspend fun setLowPowerMode(enabled: Boolean) {
        context.crustDataStore.edit { it[Keys.LOW_POWER_MODE] = enabled }
    }

    suspend fun setCursorFeedback(enabled: Boolean) {
        context.crustDataStore.edit { it[Keys.CURSOR_FEEDBACK] = enabled }
    }

    suspend fun setAutoRunOnDesktop(enabled: Boolean) {
        context.crustDataStore.edit { it[Keys.AUTO_RUN_ON_DESKTOP] = enabled }
    }

    suspend fun setActivePersona(persona: String) {
        context.crustDataStore.edit { it[Keys.ACTIVE_PERSONA] = persona }
    }
}
