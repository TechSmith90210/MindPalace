package com.mindpalace.app.domain.home

import BlockJson
import com.mindpalace.app.domain.editor.contentPreview
import com.mindpalace.app.domain.editor.encodeContent
import com.mindpalace.app.domain.editor.isBlank
import com.mindpalace.app.domain.editor.textSnapshot
import com.mindpalace.app.domain.model.MindFragmentSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class HomeContentTest {
    private val india = ZoneId.of("Asia/Kolkata")
    private val today = LocalDate.of(2026, 12, 27)

    private fun content(vararg blocks: String) =
        encodeContent("", blocks.mapIndexed { index, text -> BlockJson("$index", text) })

    private fun fragment(id: String, createdAt: String, title: String = id) =
        MindFragmentSummary(id, title, createdAt, createdAt, content("Words of $id"))

    @Test
    fun `a preview is plain text from every block`() {
        assertEquals(
            "One & two three <four>",
            contentPreview(content("<p><b>One</b> &amp; two</p><p>three</p>", "&lt;four&gt;&nbsp;"))
        )
        assertEquals("Stop. It’s: here", contentPreview(content("<p>Stop&period; It&rsquo;s&colon; here</p>")))
        assertEquals("", contentPreview(content("<p></p>")))
        assertEquals("", contentPreview("not a document"))
        assertEquals("abc", contentPreview(content("abcdef"), maxLength = 3))
    }

    @Test
    fun `spoken text is kept as it was said`() {
        val spoken = textSnapshot("milk & eggs < 5\nthen home")
        assertEquals("milk & eggs < 5 then home", contentPreview(spoken.content))
        assertEquals(true, textSnapshot(" ").isBlank())
    }

    @Test
    fun `entries use the reader's own day`() {
        // 19:00 UTC on the 26th is already the 27th in India.
        val home = homeContent(
            listOf(
                fragment("late", "2026-12-26T19:00:00.5"),
                fragment("before", "2026-12-26T18:00:00+00:00"),
                fragment("november", "2026-11-02T08:00:00Z")
            ),
            today, india
        )
        assertEquals("Words of late", home.days.first().entries.single().words)
        assertEquals(listOf("late", "before", "november"), home.days.flatMap { it.entries }.map { it.id })
        assertEquals(LocalDateTime.of(2026, 12, 26, 23, 30), home.days[1].entries.single().writtenAt)
        assertEquals(2, home.writtenThisMonth)
    }

    @Test
    fun `the month is counted beyond the entries shown`() {
        val home = homeContent(List(9) { fragment("f$it", "2026-12-20T08:00:00") }, today, india)
        assertEquals(3, home.days.single().entries.size)
        assertEquals(9, home.writtenThisMonth)
    }

    @Test
    fun `a busy day shows three entries and says how many more`() {
        fun day(date: String, count: Int) = List(count) { fragment("$date-$it", "${date}T08:00:00") }
        val home = homeContent(
            day("2026-12-27", 5) + day("2026-12-26", 2) + day("2026-12-25", 3) + day("2026-12-24", 1),
            today, india
        )
        // The 24th is left out: there are enough entries without it.
        assertEquals(listOf(3, 2, 3), home.days.map { it.entries.size })
        assertEquals(listOf(2, 0, 0), home.days.map { it.more })
    }

    @Test
    fun `a missing title is the first words and an unreadable time is left out`() {
        val entry = fragment("a", "soon", title = " ").toEntry(india)
        assertEquals("Words of a", entry.title)
        assertEquals("", entry.words)
        assertEquals("Untitled", MindFragmentSummary("b", "", "", "", "").toEntry(india).title)
        assertNull(entry.day)
    }
}
