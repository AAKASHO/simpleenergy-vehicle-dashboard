package com.simpleenergy.vehicledashboard.domain.model

/** Outcome of a data request. Named DataResult so it is not confused with kotlin.Result. */
sealed interface DataResult<out T> {
    data class Success<T>(val data: T) : DataResult<T>
    data class Error(val error: DataError) : DataResult<Nothing>
}

/** The failures the UI knows how to explain. */
enum class DataError { NO_NETWORK, TIMEOUT, NOT_FOUND, UNKNOWN }
