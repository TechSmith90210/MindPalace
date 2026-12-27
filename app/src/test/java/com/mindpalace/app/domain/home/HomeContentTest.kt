package com.mindpalace.app.domain.home

import BlockJson
import com.mindpalace.app.domain.editor.contentPreview
import com.mindpalace.app.domain.editor.encodeContent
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
        assertEquals("late", home.today?.id)
        assertEquals("Words of late", home.today?.words)
        assertEquals(listOf("late", "before", "november"), home.entries.map { it.id })
        assertEquals(LocalDateTime.of(2026, 12, 26, 23, 30), home.entries[1].writtenAt)
        assertEquals(2, home.writtenThisMonth)
    }

    @Test
    fun `nothing written today leaves the question`() {
        val home = homeContent(List(9) { fragment("f$it", "2026-12-20T08:00:00") }, today, india)
        assertNull(home.today)
        assertEquals(6, home.entries.size)
        assertEquals(9, home.writtenThisMonth)
    }

    @Test
    fun `a missing title is named and an unreadable time is left out`() {
        val entry = homeContent(listOf(fragment("a", "soon", title = " ")), today, india).entries.single()
        assertEquals("Untitled", entry.title)
        assertNull(entry.day)
    }
}
