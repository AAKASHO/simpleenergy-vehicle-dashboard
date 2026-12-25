package com.simpleenergy.vehicledashboard.ui.common

import androidx.annotation.StringRes
import com.simpleenergy.vehicledashboard.R
import com.simpleenergy.vehicledashboard.domain.model.ConnectivityStatus
import com.simpleenergy.vehicledashboard.domain.model.DataError

@StringRes
fun DataError.messageRes(): Int = when (this) {
    DataError.NO_NETWORK -> R.string.error_no_network
    DataError.TIMEOUT -> R.string.error_timeout
    DataError.NOT_FOUND -> R.string.error_not_found
    DataError.UNKNOWN -> R.string.error_unknown
}

@StringRes
fun ConnectivityStatus.labelRes(): Int = when (this) {
    ConnectivityStatus.ONLINE -> R.string.status_online
    ConnectivityStatus.OFFLINE -> R.string.status_offline
    ConnectivityStatus.UNKNOWN -> R.string.status_unknown
}
