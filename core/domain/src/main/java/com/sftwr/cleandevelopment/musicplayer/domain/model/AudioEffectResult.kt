package com.sftwr.cleandevelopment.musicplayer.domain.model

/**
 * Functional result type for audio effect operations with explicit, typed error states.
 */
sealed interface AudioEffectResult<out T> {
    data class Success<out T>(val data: T) : AudioEffectResult<T>

    sealed interface Error : AudioEffectResult<Nothing> {
        /**
         * Indicates the requested audio effect feature is not supported on the device hardware/ROM.
         */
        data class Unsupported(val message: String) : Error

        /**
         * Indicates native AudioFX hardware allocation or configuration failed.
         */
        data class HardwareFailure(val cause: Throwable, val message: String) : Error

        /**
         * Indicates an invalid or closed audio session ID was supplied.
         */
        data class InvalidSession(val sessionId: Int) : Error

        /**
         * Indicates a DataStore or preference persistence error occurred.
         */
        data class PersistenceFailure(val cause: Throwable) : Error
    }
}

/**
 * Returns true if this result represents a [AudioEffectResult.Success].
 */
val <T> AudioEffectResult<T>.isSuccess: Boolean
    get() = this is AudioEffectResult.Success

/**
 * Returns the contained value if [AudioEffectResult.Success], or null otherwise.
 */
fun <T> AudioEffectResult<T>.getOrNull(): T? = when (this) {
    is AudioEffectResult.Success -> data
    is AudioEffectResult.Error -> null
}
