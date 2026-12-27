package com.mindpalace.app.domain.search

import com.mindpalace.app.domain.editor.contentPreview
import com.mindpalace.app.domain.home.Entry
import com.mindpalace.app.domain.home.toEntry
import com.mindpalace.app.domain.model.MindBlogWithUser
import com.mindpalace.app.domain.model.MindFragmentSummary
import java.time.ZoneId

/** What the user wrote and can read, with the words of each fragment ready to be searched. */
class SearchIndex internal constructor(
    private val fragments: List<SearchableFragment>, private val blogs: List<MindBlogWithUser>
) {
    /** The last few fragments, newest first. */
    val latest: List<Entry> get() = fragments.take(LATEST).map { it.entry }

    /**
     * Matches the titles and words of fragments, and the titles and descriptions of blogs. A blank
     * query matches nothing.
     */
    fun find(query: String): SearchResults {
        val wanted = query.trim()
        if (wanted.isEmpty()) return SearchResults(emptyList(), emptyList())
        return SearchResults(
            fragments.mapNotNull { it.find(wanted) },
            blogs.filter {
                it.title.contains(wanted, ignoreCase = true) ||
                        it.description.contains(wanted, ignoreCase = true)
            }
        )
    }
}

data class SearchResults(val fragments: List<Entry>, val blogs: List<MindBlogWithUser>) {
    val isEmpty: Boolean get() = fragments.isEmpty() && blogs.isEmpty()
}

/** Reads every fragment, so do not call it on the main thread. [fragments] are newest first. */
fun searchIndex(
    fragments: List<MindFragmentSummary>,
    blogs: List<MindBlogWithUser>,
    zone: ZoneId = ZoneId.systemDefault()
) = SearchIndex(
    fragments.map {
        SearchableFragment(it.toEntry(zone), contentPreview(it.content, maxLength = Int.MAX_VALUE))
    },
    blogs
)

internal class SearchableFragment(val entry: Entry, private val text: String) {
    /** The entry with the words around the match, so that the row shows why it was found. */
    fun find(wanted: String): Entry? {
        if (entry.title.contains(wanted, ignoreCase = true)) return entry
        val at = text.indexOf(wanted, ignoreCase = true)
        return if (at < 0) null else entry.copy(words = wordsAround(at))
    }

    private fun wordsAround(at: Int): String {
        if (at <= WORDS_BEFORE) return text.take(EXCERPT)
        val start = text.indexOf(' ', at - WORDS_BEFORE).takeIf { it in 0 until at } ?: (at - 1)
        return "…" + text.substring(start + 1).take(EXCERPT)
    }
}

private const val LATEST = 5
/** Few enough that the match is on the one line a row has. */
private const val WORDS_BEFORE = 18
private const val EXCERPT = 200
