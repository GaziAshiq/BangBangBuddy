package com.drafteye.mlbb.core.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.drafteye.mlbb.core.model.RankLevel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "drafteye_prefs")

@Singleton
class AppPrefs @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val DATA_PERIOD_DAYS = intPreferencesKey("data_period_days")
        val RANK_LEVEL = stringPreferencesKey("rank_level")
        val LAYOUT_PROFILE_JSON = stringPreferencesKey("layout_profile_json")
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val HASH_INDEX_BUILT_AT = longPreferencesKey("hash_index_built_at")
    }

    val dataPeriodDays: Flow<Int> = context.dataStore.data.map { it[Keys.DATA_PERIOD_DAYS] ?: 7 }

    val rankLevel: Flow<RankLevel> = context.dataStore.data.map {
        RankLevel.fromStorage(it[Keys.RANK_LEVEL])
    }

    val layoutProfileJson: Flow<String> = context.dataStore.data.map { it[Keys.LAYOUT_PROFILE_JSON] ?: "" }

    val onboardingComplete: Flow<Boolean> = context.dataStore.data.map { it[Keys.ONBOARDING_COMPLETE] ?: false }

    val hashIndexBuiltAt: Flow<Long> = context.dataStore.data.map { it[Keys.HASH_INDEX_BUILT_AT] ?: 0L }

    suspend fun getHashIndexBuiltAt(): Long = hashIndexBuiltAt.first()

    suspend fun setDataPeriodDays(value: Int) {
        context.dataStore.edit { it[Keys.DATA_PERIOD_DAYS] = value }
    }

    suspend fun setRankLevel(value: RankLevel) {
        context.dataStore.edit { it[Keys.RANK_LEVEL] = value.name }
    }

    suspend fun setLayoutProfileJson(value: String) {
        context.dataStore.edit { it[Keys.LAYOUT_PROFILE_JSON] = value }
    }

    suspend fun setOnboardingComplete(value: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETE] = value }
    }

    suspend fun setHashIndexBuiltAt(value: Long) {
        context.dataStore.edit { it[Keys.HASH_INDEX_BUILT_AT] = value }
    }
}
