package com.drafteye.mlbb.core.model

/**
 * Sealed domain result. Repositories MUST return this rather than throw, so
 * signing failures, non-zero server codes, and IO faults all flow through one
 * channel. `code` holds the server's `code` field when the failure originated
 * from a parsed response; it's null for transport-level faults.
 */
sealed class Result<out T> {
    data class Success<T>(val value: T) : Result<T>()
    data class Failure(val throwable: Throwable, val code: Int? = null) : Result<Nothing>()

    inline fun <R> map(transform: (T) -> R): Result<R> = when (this) {
        is Success -> Success(transform(value))
        is Failure -> this
    }

    fun getOrNull(): T? = (this as? Success)?.value
}
