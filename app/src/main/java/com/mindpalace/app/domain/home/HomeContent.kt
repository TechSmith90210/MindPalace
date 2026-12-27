package com.mindpalace.app.domain.home

import com.mindpalace.app.core.parseStoredTime
import com.mindpalace.app.domain.editor.contentPreview
import com.mindpalace.app.domain.model.MindFragmentSummary
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId

/** A fragment as lists show it: when it was written, its name and its first words. */
data class Entry(
    val id: String,
    val title: String,
    val words: String,
    val writtenAt: LocalDateTime?
) {
    val day: LocalDate? get() = writtenAt?.toLocalDate()
}

/** Entries written on one day. [more] is how many others that day has. */
data class DayEntries(val entries: List<Entry>, val more: Int)

data class HomeContent(
    val days: List<DayEntries>,
    val writtenThisMonth: Int
)

private const val ENTRIES_PER_DAY = 3
private const val ENOUGH_ENTRIES = 6

/** [fragments] must be ordered from newest to oldest. */
fun homeContent(
    fragments: List<MindFragmentSummary>,
    today: LocalDate,
    zone: ZoneId = ZoneId.systemDefault()
): HomeContent {
    val entries = fragments.map { it.toEntry(zone) }
    return HomeContent(
        days = latestDays(entries),
        writtenThisMonth = entries.count {
            it.day?.let(YearMonth::from) == YearMonth.from(today)
        }
    )
}

/** Whole days, newest first, until there are enough entries. A busy day is cut short. */
private fun latestDays(entries: List<Entry>): List<DayEntries> = buildList {
    var rest = entries
    while (rest.isNotEmpty() && sumOf { it.entries.size } < ENOUGH_ENTRIES) {
        val day = rest.takeWhile { it.day == rest.first().day }
        val shown = day.take(ENTRIES_PER_DAY)
        add(DayEntries(shown, more = day.size - shown.size))
        rest = rest.drop(day.size)
    }
}

/** An entry without a title is named by its first words. */
fun MindFragmentSummary.toEntry(zone: ZoneId = ZoneId.systemDefault()): Entry {
    val words = contentPreview(content)
    return Entry(
        id = id,
        title = title.ifBlank { words }.ifBlank { "Untitled" },
        words = if (title.isBlank()) "" else words,
        writtenAt = parseStoredTime(createdAt, zone)?.toLocalDateTime()
    )
}
