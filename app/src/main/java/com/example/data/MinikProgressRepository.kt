package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.local.DailyActivityEntity
import com.example.data.local.LearnedItemEntity
import com.example.data.local.MinikDatabase
import com.example.data.local.ParentPreferencesRepository
import com.example.data.local.ParentSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ChildProgressSummary(
    val settings: ParentSettings = ParentSettings(),
    val learnedItems: List<LearnedItemEntity> = emptyList(),
    val todayActivity: DailyActivityEntity = DailyActivityEntity(dateKey = todayDateKey()),
    val earnedBadges: List<BadgeItem> = emptyList(),
    val starsTowardNextBadge: Int = 0,
    val isScreenTimeExceeded: Boolean = false
) {
    val learnedNumbers: List<LearnedItemEntity>
        get() = learnedItems.filter { it.category == "number" }

    val learnedWords: List<LearnedItemEntity>
        get() = learnedItems.filter { it.category == "word" }

    val learnedColorsAndShapes: List<LearnedItemEntity>
        get() = learnedItems.filter { it.category == "color" || it.category == "shape" }

    val learnedAnimals: List<LearnedItemEntity>
        get() = learnedItems.filter { it.category == "animal" }

    val completedGamesCount: Int
        get() = todayActivity.gamesCompleted + learnedItems.filter { it.category == "game" }.sumOf { it.masteryCount }

    val minutesUsedToday: Int
        get() = todayActivity.secondsUsed / 60
}

fun todayDateKey(): String {
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}

class MinikProgressRepository(private val context: Context) {
    private val dao = MinikDatabase.getInstance(context).minikDao()
    private val prefs = ParentPreferencesRepository(context)

    val progressFlow: Flow<ChildProgressSummary> = combine(
        prefs.settingsFlow,
        dao.observeLearnedItems(),
        dao.observeDailyActivity(todayDateKey())
    ) { settings, items, daily ->
        val today = daily ?: DailyActivityEntity(dateKey = todayDateKey())
        val badges = CurriculumCatalog.badges.filter { settings.totalStars >= it.requiredStars }
        val remainder = settings.totalStars % 5
        val limitSeconds = settings.dailyScreenLimitMinutes * 60
        ChildProgressSummary(
            settings = settings,
            learnedItems = items,
            todayActivity = today,
            earnedBadges = badges,
            starsTowardNextBadge = remainder,
            isScreenTimeExceeded = today.secondsUsed >= limitSeconds
        )
    }

    fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    suspend fun selectAgeGroup(ageGroup: AgeGroup) {
        prefs.setAgeGroup(ageGroup)
    }

    suspend fun setOnboardingDone(done: Boolean) {
        prefs.setOnboardingDone(done)
    }

    suspend fun recordLearnedItem(
        id: String,
        category: String,
        label: String,
        awardStar: Boolean = true
    ): BadgeItem? {
        val existing = dao.getLearnedItem(id)
        dao.upsertLearnedItem(
            LearnedItemEntity(
                id = id,
                category = category,
                label = label,
                masteryCount = (existing?.masteryCount ?: 0) + 1,
                lastPracticedAt = System.currentTimeMillis()
            )
        )

        if (category == "number") {
            val numberVal = label.toIntOrNull()
            if (numberVal != null) {
                when {
                    numberVal >= 50 -> prefs.unlockNumberStage(4)
                    numberVal >= 20 -> prefs.unlockNumberStage(3)
                    numberVal >= 10 -> prefs.unlockNumberStage(2)
                }
            }
        }

        if (!awardStar) return null
        return addStarsAndCheckBadge(stars = 1, completedGame = category == "game")
    }

    suspend fun addStarsAndCheckBadge(stars: Int = 1, completedGame: Boolean = false): BadgeItem? {
        val newTotal = prefs.incrementStars(stars)
        val oldTotal = (newTotal - stars).coerceAtLeast(0)
        val key = todayDateKey()
        val existing = dao.getDailyActivity(key) ?: DailyActivityEntity(dateKey = key)
        dao.upsertDailyActivity(
            existing.copy(
                starsEarned = existing.starsEarned + stars,
                gamesCompleted = existing.gamesCompleted + if (completedGame) 1 else 0
            )
        )
        return CurriculumCatalog.badges.firstOrNull { it.requiredStars in (oldTotal + 1)..newTotal }
    }

    suspend fun addUsageSeconds(deltaSeconds: Int) {
        if (deltaSeconds <= 0) return
        val key = todayDateKey()
        val existing = dao.getDailyActivity(key) ?: DailyActivityEntity(dateKey = key)
        dao.upsertDailyActivity(
            existing.copy(secondsUsed = existing.secondsUsed + deltaSeconds)
        )
    }

    suspend fun updateScreenLimit(minutes: Int) = prefs.setDailyScreenLimitMinutes(minutes)

    suspend fun updateMicPolicy(policy: MicPolicy) = prefs.setMicPolicy(policy)

    suspend fun grantParentMicConsent(granted: Boolean) = prefs.setMicConsentGrantedByParent(granted)

    suspend fun resetAllProgress() {
        prefs.resetProgress()
        dao.clearLearnedItems()
        dao.clearDailyActivity()
    }
}
