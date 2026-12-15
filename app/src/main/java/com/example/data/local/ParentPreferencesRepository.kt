package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.AgeGroup
import com.example.data.MicPolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.minikDataStore: DataStore<Preferences> by preferencesDataStore(name = "minik_parent_prefs")

data class ParentSettings(
    val selectedAgeGroup: AgeGroup = AgeGroup.AGE_4_5,
    val hasCompletedOnboarding: Boolean = true,
    val totalStars: Int = 0,
    val dailyScreenLimitMinutes: Int = 30,
    val micPolicy: MicPolicy = MicPolicy.ALWAYS_ALLOWED,
    val micConsentGrantedByParent: Boolean = false,
    val maxUnlockedNumberStage: Int = 1 // 1..4 (10, 20, 50, 100)
)

class ParentPreferencesRepository(private val context: Context) {

    private object Keys {
        val AGE_GROUP = stringPreferencesKey("age_group")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val TOTAL_STARS = intPreferencesKey("total_stars")
        val SCREEN_LIMIT_MINUTES = intPreferencesKey("screen_limit_minutes")
        val MIC_POLICY = stringPreferencesKey("mic_policy")
        val MIC_PARENT_CONSENT = booleanPreferencesKey("mic_parent_consent")
        val MAX_NUMBER_STAGE = intPreferencesKey("max_number_stage")
    }

    val settingsFlow: Flow<ParentSettings> = context.minikDataStore.data.map { prefs ->
        ParentSettings(
            selectedAgeGroup = AgeGroup.fromId(prefs[Keys.AGE_GROUP]),
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_DONE] ?: true,
            totalStars = prefs[Keys.TOTAL_STARS] ?: 0,
            dailyScreenLimitMinutes = prefs[Keys.SCREEN_LIMIT_MINUTES] ?: 30,
            micPolicy = prefs[Keys.MIC_POLICY]?.let { MicPolicy.fromId(it) } ?: MicPolicy.ALWAYS_ALLOWED,
            micConsentGrantedByParent = prefs[Keys.MIC_PARENT_CONSENT] ?: false,
            maxUnlockedNumberStage = prefs[Keys.MAX_NUMBER_STAGE] ?: 1
        )
    }

    suspend fun setAgeGroup(ageGroup: AgeGroup) {
        context.minikDataStore.edit { prefs ->
            prefs[Keys.AGE_GROUP] = ageGroup.id
            prefs[Keys.ONBOARDING_DONE] = true
            val initialStage = when (ageGroup) {
                AgeGroup.AGE_2_3 -> 1
                AgeGroup.AGE_4_5 -> 2
                AgeGroup.AGE_6 -> 3
            }
            if ((prefs[Keys.MAX_NUMBER_STAGE] ?: 1) < initialStage) {
                prefs[Keys.MAX_NUMBER_STAGE] = initialStage
            }
        }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.minikDataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun incrementStars(amount: Int = 1): Int {
        var newTotal = 0
        context.minikDataStore.edit { prefs ->
            val current = prefs[Keys.TOTAL_STARS] ?: 0
            newTotal = current + amount.coerceAtLeast(0)
            prefs[Keys.TOTAL_STARS] = newTotal
        }
        return newTotal
    }

    suspend fun setDailyScreenLimitMinutes(minutes: Int) {
        context.minikDataStore.edit { prefs ->
            prefs[Keys.SCREEN_LIMIT_MINUTES] = minutes.coerceIn(10, 120)
        }
    }

    suspend fun setMicPolicy(policy: MicPolicy) {
        context.minikDataStore.edit { prefs ->
            prefs[Keys.MIC_POLICY] = policy.id
        }
    }

    suspend fun setMicConsentGrantedByParent(granted: Boolean) {
        context.minikDataStore.edit { prefs ->
            prefs[Keys.MIC_PARENT_CONSENT] = granted
        }
    }

    suspend fun unlockNumberStage(stage: Int) {
        context.minikDataStore.edit { prefs ->
            val current = prefs[Keys.MAX_NUMBER_STAGE] ?: 1
            if (stage > current) {
                prefs[Keys.MAX_NUMBER_STAGE] = stage.coerceIn(1, 4)
            }
        }
    }

    suspend fun resetProgress() {
        context.minikDataStore.edit { prefs ->
            prefs[Keys.TOTAL_STARS] = 0
            prefs[Keys.MAX_NUMBER_STAGE] = 1
        }
    }
}
