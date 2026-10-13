package com.barkosku.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

fun millisToIsoDate(millis: Long): String {
    return Instant.ofEpochMilli(millis).atZone(ZoneId.of("UTC")).toLocalDate().toString()
}

fun isoDateToMillis(isoDate: String): Long {
    return LocalDate.parse(isoDate).atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
}

private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale("id", "ID"))
private val fullDateFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale("id", "ID"))

fun isoTimestampToMonthYear(isoTimestamp: String): String {
    return OffsetDateTime.parse(isoTimestamp).format(monthYearFormatter)
}

fun isoTimestampToFullDate(isoTimestamp: String): String {
    return OffsetDateTime.parse(isoTimestamp).format(fullDateFormatter)
}

fun isoTimestampToRelativeDay(isoTimestamp: String): String {
    val date = OffsetDateTime.parse(isoTimestamp).atZoneSameInstant(ZoneId.systemDefault()).toLocalDate()
    val today = LocalDate.now()
    return when (date) {
        today -> "Hari Ini"
        today.minusDays(1) -> "Kemarin"
        else -> date.format(fullDateFormatter)
    }
}

private val updatedAtFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy, HH.mm", Locale("id", "ID"))

fun nowAsUpdatedAtLabel(): String {
    val jakartaNow = OffsetDateTime.now(ZoneId.of("Asia/Jakarta"))
    return "${jakartaNow.format(updatedAtFormatter)} WIB"
}

fun todayFullDateLabel(): String {
    return LocalDate.now(ZoneId.of("Asia/Jakarta")).format(fullDateFormatter)
}

private val chartDayFormatter = DateTimeFormatter.ofPattern("d/M", Locale("id", "ID"))

fun LocalDate.toChartDayLabel(): String = format(chartDayFormatter)

private val indonesianMonthAbbreviations = listOf(
    "Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Ags", "Sep", "Okt", "Nov", "Des"
)

fun LocalDate.toChartMonthLabel(): String {
    val shortYear = (year % 100).toString().padStart(2, '0')
    return "${indonesianMonthAbbreviations[monthValue - 1]} $shortYear"
}

fun Int.toChartHourBucketLabel(): String = "%02d.00".format(this * 4)
