package com.mindpalace.app.domain.usecase.mind_blog

import com.mindpalace.app.domain.repository.MindBlogRepository

class PublishBlogUseCase(private val repository: MindBlogRepository) {
    suspend operator fun invoke(blogId: String, authorId: String): Result<Unit> {
        return repository.publishBlog(blogId, authorId)
    }
}
