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

data class HomeContent(
    /** The latest entry of today. While it is null, Home asks its question instead. */
    val today: Entry?,
    val entries: List<Entry>,
    val writtenThisMonth: Int
)

private const val HOME_ENTRIES = 6

/** [fragments] must be ordered from newest to oldest. */
fun homeContent(
    fragments: List<MindFragmentSummary>,
    today: LocalDate,
    zone: ZoneId = ZoneId.systemDefault()
): HomeContent {
    val entries = fragments.map { it.toEntry(zone) }
    return HomeContent(
        today = entries.firstOrNull { it.day == today },
        entries = entries.take(HOME_ENTRIES),
        writtenThisMonth = entries.count {
            it.day?.let(YearMonth::from) == YearMonth.from(today)
        }
    )
}

fun MindFragmentSummary.toEntry(zone: ZoneId = ZoneId.systemDefault()) = Entry(
    id = id,
    title = title.ifBlank { "Untitled" },
    words = contentPreview(content),
    writtenAt = parseStoredTime(createdAt, zone)?.toLocalDateTime()
)
