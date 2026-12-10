package com.np.process.domain.xp

import kotlinx.coroutines.flow.Flow

// State: state/dashboard.md#3-capabilities
interface XpRepository {
    val totalXpFlow: Flow<Long>

    val rewardEvents: Flow<XpRewardEvent>

    suspend fun ensureInitialized()

    suspend fun setLevel(level: Int): Result<Unit>
}
