package com.sftwr.cleandevelopment.musicplayer.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sftwr.cleandevelopment.musicplayer.domain.model.AudioEffectResult
import com.sftwr.cleandevelopment.musicplayer.domain.model.SoundBalanceConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.soundBalanceDataStore: DataStore<Preferences> by preferencesDataStore(name = "sound_balance_preferences")

@Singleton
class SoundBalanceRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private object Keys {
        val SOUND_BALANCE_ENABLED = booleanPreferencesKey("sound_balance_enabled")
        val SOUND_BALANCE_VALUE = floatPreferencesKey("sound_balance_value")
    }

    fun getSoundBalanceConfig(): Flow<SoundBalanceConfig> {
        return context.soundBalanceDataStore.data.map { preferences ->
            val enabled = preferences[Keys.SOUND_BALANCE_ENABLED] ?: false
            val balance = (preferences[Keys.SOUND_BALANCE_VALUE] ?: 0f).coerceIn(-1f, 1f)
            SoundBalanceConfig(enabled = enabled, balance = balance)
        }
    }

    suspend fun setEnabled(enabled: Boolean): AudioEffectResult<Unit> {
        return runCatching {
            context.soundBalanceDataStore.edit { preferences ->
                preferences[Keys.SOUND_BALANCE_ENABLED] = enabled
            }
            AudioEffectResult.Success(Unit)
        }.getOrElse { e ->
            AudioEffectResult.Error.PersistenceFailure(e)
        }
    }

    suspend fun setBalance(balance: Float): AudioEffectResult<Unit> {
        val clamped = balance.coerceIn(-1f, 1f)
        return runCatching {
            context.soundBalanceDataStore.edit { preferences ->
                preferences[Keys.SOUND_BALANCE_VALUE] = clamped
            }
            AudioEffectResult.Success(Unit)
        }.getOrElse { e ->
            AudioEffectResult.Error.PersistenceFailure(e)
        }
    }

    suspend fun resetBalance(): AudioEffectResult<Unit> {
        return setBalance(0f)
    }
}
