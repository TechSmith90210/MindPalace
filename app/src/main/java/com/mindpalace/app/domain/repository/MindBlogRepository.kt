package com.mindpalace.app.domain.repository

import com.mindpalace.app.domain.model.MindBlog
import com.mindpalace.app.domain.model.MindBlogWithUser

interface MindBlogRepository {
    //Create. Returns the server version.
    suspend fun createBlog(blog: MindBlog): Result<String>

    //Read. The lists for everyone leave out drafts; the author's own list includes them.
    suspend fun getAllBlogs(): Result<List<MindBlogWithUser>>
    suspend fun getLatestBlogs(): Result<List<MindBlogWithUser>>

    suspend fun getUserBlogs(id: String): Result<List<MindBlog>>
    suspend fun getBlogById(id: String): Result<MindBlogWithUser>

    //Update. Applies only while the server still has the given last-updated version, and
    //otherwise fails with DocumentChangedException.
    suspend fun updateBlog(blog: MindBlog): Result<String>

    //Makes a draft readable by everyone
    suspend fun publishBlog(id: String, authorId: String): Result<Unit>

    //Delete
    suspend fun deleteBlog(id: String): Result<Unit>
}