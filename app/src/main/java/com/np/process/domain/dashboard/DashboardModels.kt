package com.np.process.domain.dashboard

import com.np.process.domain.settings.LifeProgress
import com.np.process.domain.xp.LevelProgress

// State: state/dashboard.md#3-capabilities
data class DashboardSummary(
    val levelProgress: LevelProgress,
    val lifeProgress: LifeProgress? = null,
)
