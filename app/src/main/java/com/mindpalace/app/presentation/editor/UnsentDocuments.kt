package com.mindpalace.app.presentation.editor

import com.mindpalace.app.domain.editor.Draft
import com.mindpalace.app.domain.editor.DraftStore
import com.mindpalace.app.domain.editor.NEW_BLOG
import com.mindpalace.app.domain.editor.sendNewDrafts
import com.mindpalace.app.domain.model.MindBlog
import com.mindpalace.app.domain.model.newMindFragment
import com.mindpalace.app.domain.usecase.mind_blog.MindBlogUseCases
import com.mindpalace.app.domain.usecase.mind_fragment.MindFragmentUseCases
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/** Finishes creating new documents, so that lists loaded afterwards include them. */
@Singleton
class UnsentDocuments @Inject constructor(
    private val sessions: EditorSessions,
    private val drafts: DraftStore,
    private val fragments: MindFragmentUseCases,
    private val blogs: MindBlogUseCases
) {
    private val lock = Mutex()

    /**
     * Call before loading a list. Waits a few seconds at most; slower work continues after that,
     * and whatever fails stays on the device for the next call.
     */
    suspend fun send() {
        val work = sessions.scope.launch {
            lock.withLock {
                sessions.uncreated().forEach { it.flush() }
                runCatching { drafts.sendNewDrafts({ sessions.find(it) != null }, ::create) }
            }
        }
        withTimeoutOrNull(WAIT_MILLIS) { work.join() }
    }

    private suspend fun create(draft: Draft): Result<String> {
        val (accountId, id) = draft.key
        val snapshot = draft.snapshot
        if (draft.baseVersion != NEW_BLOG) {
            return fragments.createFragment(
                newMindFragment(id, accountId, snapshot.title, snapshot.content)
            )
        }
        val now = Instant.now().toString()
        return blogs.createBlogUseCase(
            MindBlog(
                id = id,
                authorId = accountId,
                title = snapshot.title,
                description = snapshot.description,
                content = snapshot.content,
                publishDate = now,
                lastUpdated = now,
                published = false
            )
        )
    }

    private companion object {
        const val WAIT_MILLIS = 3_000L
    }
}
