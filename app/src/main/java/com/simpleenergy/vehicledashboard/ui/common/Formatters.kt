package com.simpleenergy.vehicledashboard.ui.common

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private const val NO_VALUE = "—"

fun formatPercent(value: Int?): String = value?.let { "$it%" } ?: NO_VALUE

fun formatKilometres(value: Int?): String = value?.let { "$it km" } ?: NO_VALUE

fun formatSpeed(value: Int?): String = value?.let { "$it km/h" } ?: NO_VALUE

fun formatLastUpdated(
    instant: Instant?,
    zone: ZoneId = ZoneId.systemDefault(),
    locale: Locale = Locale.getDefault(),
): String {
    if (instant == null) return NO_VALUE
    return DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", locale).format(instant.atZone(zone))
}
