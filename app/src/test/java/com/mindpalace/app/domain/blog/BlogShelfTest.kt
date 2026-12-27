package com.mindpalace.app.domain.blog

import com.mindpalace.app.domain.model.MindBlog
import com.mindpalace.app.domain.model.MindBlogWithUser
import com.mindpalace.app.domain.model.UserInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BlogShelfTest {
    private fun own(id: String, published: Boolean, date: String, updated: String = date) = MindBlog(
        id = id, authorId = "me", description = "", title = id, content = "",
        publishDate = date, lastUpdated = updated, published = published
    )

    private fun anyones(id: String, author: String, date: String) = MindBlogWithUser(
        id = id, authorId = author, description = "", title = "", content = "",
        publishDate = date, lastUpdated = date, user = UserInfo(author, "")
    )

    @Test
    fun `the newest blog of everyone comes first`() {
        val shelf = everyonesShelf(
            listOf(anyones("old", "ines", "2026-12-01"), anyones("new", "me", "2026-12-20")), "me"
        )
        assertEquals("new", shelf.first?.id)
        assertNull(shelf.first?.writer)
        assertEquals("ines", shelf.others.single().writer?.displayName)
        assertEquals("No title yet", shelf.others.single().title)
    }

    @Test
    fun `the draft written in last comes before all that is published`() {
        val shelf = ownShelf(
            listOf(
                own("published", true, "2026-12-25"),
                own("older draft", false, "2026-12-20", updated = "2026-12-21"),
                own("draft", false, "2026-12-02", updated = "2026-12-24")
            )
        )
        assertEquals("draft", shelf.first?.id)
        assertEquals(listOf("older draft", "published"), shelf.others.map { it.id })
        assertEquals(listOf(true, false), shelf.others.map { it.isDraft })
    }

    @Test
    fun `without blogs there is nothing to begin with`() {
        assertEquals(BlogShelf(null, emptyList()), ownShelf(emptyList()))
    }
}
