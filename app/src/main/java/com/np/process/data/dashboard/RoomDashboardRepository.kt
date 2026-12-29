package com.np.process.data.dashboard

import android.database.sqlite.SQLiteException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.np.process.data.settings.DataStoreSettingsRepository
import com.np.process.domain.TimeProvider
import com.np.process.domain.dashboard.DashboardLoadState
import com.np.process.domain.dashboard.DashboardRepository
import com.np.process.domain.dashboard.DashboardSummary
import com.np.process.domain.settings.ProfilePolicies
import com.np.process.domain.xp.XpPolicies
import com.np.process.domain.xp.XpRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import java.io.IOException
import java.time.Clock

// State: state/dashboard.md#3-capabilities
@OptIn(ExperimentalCoroutinesApi::class)
class RoomDashboardRepository(
    private val xpRepository: XpRepository,
    private val dataStore: DataStore<Preferences>,
    clock: Clock,
) : DashboardRepository {
    private val timeProvider = TimeProvider(clock)
    private val retryTrigger = MutableStateFlow(0)

    override val dashboardState: Flow<DashboardLoadState> =
        combine(retryTrigger, timeProvider.observeCurrentDate()) { _, today ->
            today
        }.flatMapLatest { today ->
            val profileFlow = dataStore.data.map(DataStoreSettingsRepository::readProfileBaseline)

            combine(
                xpRepository.totalXpFlow,
                profileFlow,
            ) { totalXp, baseline ->
                val lifeProgress =
                    ProfilePolicies.computeLifeProgress(
                        dateOfBirth = baseline.dateOfBirth,
                        lifeExpectancyYears = baseline.lifeExpectancyYears,
                        today = today,
                    )
                DashboardLoadState.Loaded(
                    DashboardSummary(
                        levelProgress = XpPolicies.computeLevelProgress(totalXp),
                        lifeProgress = lifeProgress,
                    ),
                ) as DashboardLoadState
            }.flowOn(Dispatchers.Default)
                .onStart {
                    emit(DashboardLoadState.Loading)
                }.catch { throwable ->
                    if (throwable is SQLiteException || throwable is IOException) {
                        emit(DashboardLoadState.Error("Unable to load Dashboard summary."))
                    } else {
                        throw throwable
                    }
                }
        }

    override fun retryLoad() {
        retryTrigger.value += 1
    }
}
