package com.mindpalace.app.core
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.temporal.ChronoField

private val storedTime = DateTimeFormatterBuilder()
    .appendPattern("yyyy-MM-dd['T'][' ']HH:mm:ss")
    .optionalStart()
    .appendFraction(ChronoField.NANO_OF_SECOND, 0, 9, true) // supports .SSS to .SSSSSSSSS
    .optionalEnd()
    .optionalStart()
    .appendOffsetId()
    .optionalEnd()
    .toFormatter()

/** The database stores UTC, mostly without a zone; people see the time where they are. */
fun parseStoredTime(input: String, zone: ZoneId = ZoneId.systemDefault()): ZonedDateTime? =
    runCatching {
        when (val parsed = storedTime.parseBest(input, OffsetDateTime::from, LocalDateTime::from)) {
            is OffsetDateTime -> parsed.atZoneSameInstant(zone)
            else -> (parsed as LocalDateTime).atOffset(ZoneOffset.UTC).atZoneSameInstant(zone)
        }
    }.getOrNull()

/** Such as "9:41 am". */
val timeOfDay: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a")

/** Such as "Monday 28 December", with the year when it is not the year of [today]. */
fun longDay(time: ZonedDateTime, today: LocalDate = LocalDate.now(time.zone)): String =
    time.format(
        DateTimeFormatter.ofPattern(
            if (time.year == today.year) "EEEE d MMMM" else "EEEE d MMMM yyyy"
        )
    )

/** Such as "Yesterday" or "23 Dec", with the year when it is not the year of [today]. */
fun shortDay(
    input: String, today: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()
): String? {
    val day = parseStoredTime(input, zone)?.toLocalDate() ?: return null
    return when (day) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> day.format(
            DateTimeFormatter.ofPattern(if (day.year == today.year) "d MMM" else "d MMM yyyy")
        )
    }
}

/** Such as "June 2025". [input] is a stored time or only a date. */
fun monthAndYear(input: String, zone: ZoneId = ZoneId.systemDefault()): String? {
    val day = parseStoredTime(input, zone)?.toLocalDate()
        ?: runCatching { LocalDate.parse(input) }.getOrNull()
    return day?.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
}

fun formatCustomDateTime(input: String, zone: ZoneId = ZoneId.systemDefault()): String {
    if (input.isBlank()) return "Unknown"
    return parseStoredTime(input, zone)
        ?.format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a"))
        ?: "Invalid date"
}
