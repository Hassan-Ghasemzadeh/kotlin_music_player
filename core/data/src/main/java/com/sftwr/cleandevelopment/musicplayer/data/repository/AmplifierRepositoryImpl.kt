package com.sftwr.cleandevelopment.musicplayer.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.sftwr.cleandevelopment.musicplayer.domain.model.AmplifierConfig
import com.sftwr.cleandevelopment.musicplayer.domain.model.AudioEffectResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.amplifierDataStore: DataStore<Preferences> by preferencesDataStore(name = "amplifier_preferences")

@Singleton
class AmplifierRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private object Keys {
        val AMPLIFIER_ENABLED = booleanPreferencesKey("amplifier_enabled")
        val AMPLIFIER_GAIN_PERCENT = floatPreferencesKey("amplifier_gain_percent")
    }

    fun getAmplifierConfig(): Flow<AmplifierConfig> {
        return context.amplifierDataStore.data.map { preferences ->
            val enabled = preferences[Keys.AMPLIFIER_ENABLED] ?: false
            val gainPercent = (preferences[Keys.AMPLIFIER_GAIN_PERCENT] ?: 0f).coerceIn(0f, 100f)
            AmplifierConfig(enabled = enabled, gainPercent = gainPercent)
        }
    }

    suspend fun setEnabled(enabled: Boolean): AudioEffectResult<Unit> {
        return runCatching {
            context.amplifierDataStore.edit { preferences ->
                preferences[Keys.AMPLIFIER_ENABLED] = enabled
            }
            AudioEffectResult.Success(Unit)
        }.getOrElse { e ->
            AudioEffectResult.Error.PersistenceFailure(e)
        }
    }

    suspend fun setGainPercent(gainPercent: Float): AudioEffectResult<Unit> {
        val clamped = gainPercent.coerceIn(0f, 100f)
        return runCatching {
            context.amplifierDataStore.edit { preferences ->
                preferences[Keys.AMPLIFIER_GAIN_PERCENT] = clamped
            }
            AudioEffectResult.Success(Unit)
        }.getOrElse { e ->
            AudioEffectResult.Error.PersistenceFailure(e)
        }
    }
}
