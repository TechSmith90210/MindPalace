package com.mindpalace.app.domain.usecase.mind_fragment

import com.mindpalace.app.domain.editor.DocumentKey
import com.mindpalace.app.domain.editor.Draft
import com.mindpalace.app.domain.editor.DraftStore
import com.mindpalace.app.domain.editor.NEW_FRAGMENT
import com.mindpalace.app.domain.editor.textSnapshot
import com.mindpalace.app.domain.repository.AuthRepository
import java.util.UUID

/** Keeps the text on this phone. Home sends it before it loads, and again later if that fails. */
class KeepFirstFragmentUseCase(
    private val authRepository: AuthRepository,
    private val drafts: DraftStore
) {
    suspend operator fun invoke(text: String): Result<Unit> = runCatching {
        val account = authRepository.signedInId() ?: error("Not signed in")
        val key = DocumentKey(account, UUID.randomUUID().toString())
        drafts.save(Draft(key, textSnapshot(text), NEW_FRAGMENT))
    }
}
