package com.mindpalace.app.domain.blog

import com.mindpalace.app.domain.model.MindBlog
import com.mindpalace.app.domain.model.MindBlogWithUser
import com.mindpalace.app.domain.model.UserInfo

/** A blog as the Blogs page shows it. [writer] is null for the user's own. */
data class Book(
    val id: String,
    val title: String,
    val writer: UserInfo?,
    val publishDate: String,
    val isDraft: Boolean = false
)

/** One blog to begin with, and the others. */
data class BlogShelf(val first: Book?, val others: List<Book>)

/** The newest blog comes first. */
fun everyonesShelf(blogs: List<MindBlogWithUser>, userId: String): BlogShelf =
    blogs.sortedByDescending { it.publishDate }
        .map {
            Book(it.id, named(it.title), it.user.takeIf { _ -> it.authorId != userId }, it.publishDate)
        }
        .toShelf()

/** The draft written in last comes first, to carry on with. Published blogs follow the drafts. */
fun ownShelf(blogs: List<MindBlog>): BlogShelf {
    val (published, drafts) = blogs.partition { it.published }
    return (drafts.sortedByDescending { it.lastUpdated } +
            published.sortedByDescending { it.publishDate })
        .map { Book(it.id, named(it.title), null, it.publishDate, isDraft = !it.published) }
        .toShelf()
}

private fun List<Book>.toShelf() = BlogShelf(firstOrNull(), drop(1))

private fun named(title: String) = title.ifBlank { "No title yet" }
