package com.mindpalace.app.domain.search

import com.mindpalace.app.domain.model.MindBlogWithUser
import com.mindpalace.app.domain.model.MindFragmentSummary

enum class HitType { NOTE, BLOG }

data class SearchHit(val id: String, val type: HitType, val title: String, val detail: String)

/** Matches note titles, and blog titles and descriptions. A blank query matches nothing. */
fun searchDocuments(
    query: String,
    notes: List<MindFragmentSummary>,
    blogs: List<MindBlogWithUser>
): List<SearchHit> {
    val wanted = query.trim()
    if (wanted.isEmpty()) return emptyList()
    fun String.matches() = contains(wanted, ignoreCase = true)
    return notes.filter { it.title.matches() }
        .map { SearchHit(it.id, HitType.NOTE, it.title, "Note") } +
            blogs.filter { it.title.matches() || it.description.matches() }
                .map { SearchHit(it.id, HitType.BLOG, it.title, "Blog by ${it.user.displayName}") }
}
