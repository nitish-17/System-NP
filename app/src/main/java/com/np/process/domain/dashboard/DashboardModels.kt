package com.np.process.domain.dashboard

import com.np.process.domain.me.LifeProgress
import com.np.process.domain.navigation.ScreenId
import com.np.process.domain.navigation.SectionId
import com.np.process.domain.xp.LevelProgress
import java.time.LocalTime

// State: state/dashboard.md#3-capabilities
data class DashboardActivityItem(
    val key: String,
    val targetScreenId: ScreenId,
    val targetSectionId: SectionId? = null,
    val domainTag: String,
    val summary: String,
    val displayTime: LocalTime?,
    val sortEpochMillis: Long,
    val xpEarned: Int,
)

data class DashboardCue(
    val id: String,
    val title: String,
    val subtitle: String,
    val targetScreenId: ScreenId,
    val targetSectionId: SectionId? = null,
)

data class DashboardSummary(
    val levelProgress: LevelProgress,
    val todayFeed: List<DashboardActivityItem>,
    val upNextCues: List<DashboardCue>,
    val lifeProgress: LifeProgress? = null,
)
