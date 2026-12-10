package com.np.process.data.finances

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.np.process.data.ProcessPreferenceKeys
import com.np.process.domain.finances.CurrencyOption
import com.np.process.domain.finances.FinancesBaselineSettings
import com.np.process.domain.finances.MoneyAmount
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

internal object FinancesPreferences {
    fun observeSettings(dataStore: DataStore<Preferences>): Flow<FinancesBaselineSettings> =
        dataStore.data
            .map { prefs ->
                val currency = CurrencyOption.fromCode(prefs[ProcessPreferenceKeys.FINANCES_CURRENCY_CODE])
                val essentials = (prefs[ProcessPreferenceKeys.FINANCES_MONTHLY_ESSENTIALS] ?: 0.0).coerceAtLeast(0.0)
                val fiTarget = prefs[ProcessPreferenceKeys.FINANCES_FI_TARGET]?.takeIf { it > 0.0 }?.let(::MoneyAmount)
                FinancesBaselineSettings(
                    currency = currency,
                    monthlyEssentials = MoneyAmount(essentials),
                    fiTarget = fiTarget,
                )
            }.catch { throwable ->
                if (throwable is IOException) {
                    emit(FinancesBaselineSettings())
                } else {
                    throw throwable
                }
            }.distinctUntilChanged()

    suspend fun updateSettings(
        dataStore: DataStore<Preferences>,
        currency: CurrencyOption,
        monthlyEssentials: MoneyAmount,
        fiTarget: MoneyAmount?,
    ) {
        dataStore.edit { prefs ->
            prefs[ProcessPreferenceKeys.FINANCES_CURRENCY_CODE] = currency.code
            prefs[ProcessPreferenceKeys.FINANCES_MONTHLY_ESSENTIALS] = monthlyEssentials.value
            if (fiTarget == null) {
                prefs.remove(ProcessPreferenceKeys.FINANCES_FI_TARGET)
            } else {
                prefs[ProcessPreferenceKeys.FINANCES_FI_TARGET] = fiTarget.value
            }
        }
    }
}
