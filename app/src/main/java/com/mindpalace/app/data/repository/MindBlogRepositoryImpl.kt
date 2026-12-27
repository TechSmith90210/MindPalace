package com.mindpalace.app.data.repository

import com.mindpalace.app.core.SupabaseClient
import com.mindpalace.app.data.model.WriteReceipt
import com.mindpalace.app.domain.editor.DocumentChangedException
import com.mindpalace.app.domain.editor.DocumentSnapshot
import com.mindpalace.app.domain.model.MindBlog
import com.mindpalace.app.domain.model.MindBlogWithUser
import com.mindpalace.app.domain.repository.MindBlogRepository
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import java.time.Instant

class MindBlogRepositoryImpl(
    supabaseClient: SupabaseClient
) : MindBlogRepository {

    private val blogs = supabaseClient.client.from("mind_blogs")

    // An upsert, so that repeating a create whose reply was lost does not fail.
    override suspend fun createBlog(blog: MindBlog): Result<String> {
        return try {
            val receipt = blogs.upsert(blog) {
                select(Columns.list("id", "last_updated"))
            }.decodeSingleOrNull<WriteReceipt>()
            val version = receipt?.lastUpdated
                ?: return Result.failure(Exception("The blog could not be created"))
            Result.success(version)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getAllBlogs(): Result<List<MindBlogWithUser>> {
        return try {
            val allBlogs = blogs.select(
                columns = Columns.raw(
                    """
        *,
        user:public_profiles(display_name,avatar_id)
        """.trimIndent()
                )
            ) {
                filter { eq("published", true) }
                order("publish_date", Order.DESCENDING)
            }.decodeList<MindBlogWithUser>().shuffled()
            Result.success(allBlogs)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getLatestBlogs(): Result<List<MindBlogWithUser>> {
        return try {
            val latestBlogs = blogs.select(
                columns = Columns.raw(
                    """
                           *,
                            user:public_profiles(display_name,avatar_id)
                    """.trimIndent()
                )
            ) {
                filter { eq("published", true) }
                order("publish_date", Order.DESCENDING)
                limit(5)
            }.decodeList<MindBlogWithUser>()
            Result.success(latestBlogs)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getUserBlogs(id: String): Result<List<MindBlog>> {
        return try {
            val userBlogs = blogs.select {
                filter { eq("author_id", id) }
            }.decodeList<MindBlog>()
            Result.success(userBlogs)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getBlogById(id: String): Result<MindBlogWithUser> {
        return try {
            val blog = blogs.select(
                columns = Columns.raw(
                    """
                        *,
                        user:public_profiles(display_name,avatar_id)
                    """.trimIndent()
                )
            ) {
                filter { eq("id", id) }
            }.decodeSingle<MindBlogWithUser>()
            Result.success(blog)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateBlog(blog: MindBlog): Result<String> {
        return try {
            val receipt = blogs.update({
                set("title", blog.title)
                set("description", blog.description)
                set("content", blog.content)
                set("last_updated", Instant.now().toString())
            }) {
                select(Columns.list("id", "last_updated"))
                filter {
                    eq("id", blog.id)
                    eq("author_id", blog.authorId)
                    eq("last_updated", blog.lastUpdated)
                }
            }.decodeSingleOrNull<WriteReceipt>()
            val version = receipt?.lastUpdated ?: return Result.failure(refusedUpdate(blog))
            Result.success(version)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Why no row was updated: another version is stored, or there is no row to change. */
    private suspend fun refusedUpdate(blog: MindBlog): Exception {
        val current = blogs.select {
            filter {
                eq("id", blog.id)
                eq("author_id", blog.authorId)
            }
        }.decodeSingleOrNull<MindBlog>()
        return if (current == null || current.lastUpdated == blog.lastUpdated) {
            Exception("The blog was not found or cannot be changed")
        } else {
            DocumentChangedException(
                DocumentSnapshot(current.title, current.description, current.content),
                current.lastUpdated
            )
        }
    }

    // Leaves last_updated alone, so an open editor can go on saving.
    override suspend fun publishBlog(id: String, authorId: String): Result<Unit> {
        return try {
            val published = blogs.update({
                set("published", true)
                set("publish_date", Instant.now().toString())
            }) {
                select(Columns.list("id"))
                filter {
                    eq("id", id)
                    eq("author_id", authorId)
                }
            }.decodeList<WriteReceipt>()
            if (published.isEmpty()) {
                Result.failure(Exception("The blog was not found or cannot be published"))
            } else {
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteBlog(id: String): Result<Unit> {
        return try {
            val deleted = blogs.delete {
                select(Columns.list("id"))
                filter { eq("id", id) }
            }.decodeList<WriteReceipt>()
            if (deleted.isEmpty()) {
                Result.failure(Exception("The blog was not found or cannot be deleted"))
            } else {
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

}