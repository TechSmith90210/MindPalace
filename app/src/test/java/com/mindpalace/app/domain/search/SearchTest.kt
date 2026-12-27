package com.mindpalace.app.domain.search

import com.mindpalace.app.domain.editor.textSnapshot
import com.mindpalace.app.domain.model.MindBlogWithUser
import com.mindpalace.app.domain.model.MindFragmentSummary
import com.mindpalace.app.domain.model.UserInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchTest {
    private fun fragment(id: String, title: String, words: String = "") =
        MindFragmentSummary(id, title, "", "", textSnapshot(words).content)

    private val index = searchIndex(
        listOf(
            fragment("n", "Music rocks"),
            fragment("w", "The blue door", "Two knocks, then the kettle in the old kitchen of my gran."),
            fragment("u", "", "Bread & butter")
        ),
        listOf(
            MindBlogWithUser("b", "a", "All about MUSIC", "Title", "", "", "", UserInfo("writer", ""))
        )
    )

    private fun ids(query: String) =
        index.find(query).run { fragments.map { it.id } + blogs.map { it.id } }

    @Test
    fun matchesTitlesAndBlogDescriptionsIgnoringCase() {
        assertEquals(listOf("n", "b"), ids(" music "))
        assertEquals(listOf("b"), ids("title"))
    }

    @Test
    fun matchesTheWordsOfAFragmentAndShowsThem() {
        val found = index.find("KITCHEN").fragments.single()
        assertEquals("w", found.id)
        assertEquals("…in the old kitchen of my gran.", found.words)
    }

    @Test
    fun matchesTextAsItIsReadNotAsItIsStored() {
        assertEquals(listOf("u"), ids("bread & b"))
        assertEquals(emptyList<String>(), ids("amp;"))
    }

    @Test
    fun aLongWordBeforeTheMatchDoesNotHideIt() {
        val link = "x".repeat(60)
        val found = searchIndex(listOf(fragment("l", "Link", link + "kitchen")), emptyList())
            .find("kitchen").fragments.single()
        assertTrue(found.words, found.words.startsWith("…kitchen"))
    }

    @Test
    fun blankOrUnknownQueriesReturnNothing() {
        assertEquals(emptyList<String>(), ids("  "))
        assertEquals(emptyList<String>(), ids("zebra"))
    }
}
