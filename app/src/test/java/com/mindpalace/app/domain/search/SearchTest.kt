package com.mindpalace.app.domain.search

import com.mindpalace.app.domain.model.MindBlogWithUser
import com.mindpalace.app.domain.model.MindFragmentSummary
import com.mindpalace.app.domain.model.UserInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchTest {
    private val notes = listOf(MindFragmentSummary("n", "Music rocks", "", ""))
    private val blogs = listOf(
        MindBlogWithUser("b", "a", "All about MUSIC", "Title", "", "", "", UserInfo("writer", ""))
    )

    private fun ids(query: String) = searchDocuments(query, notes, blogs).map { it.id }

    @Test
    fun matchesTitlesAndBlogDescriptionsIgnoringCase() {
        assertEquals(listOf("n", "b"), ids(" music "))
        assertEquals(listOf("b"), ids("title"))
    }

    @Test
    fun blankOrUnknownQueriesReturnNothing() {
        assertEquals(emptyList<String>(), ids("  "))
        assertEquals(emptyList<String>(), ids("zebra"))
    }
}
