package com.mindpalace.app.domain.usecase.mind_fragment

import com.mindpalace.app.domain.repository.MindFragmentRepository

class CountFragmentsUseCase(private val repository: MindFragmentRepository) {
    suspend operator fun invoke(userId: String): Result<Long> = repository.countFragments(userId)
}
