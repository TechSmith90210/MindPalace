package com.mindpalace.app.domain.usecase.mind_fragment

import com.mindpalace.app.domain.model.MindFragment
import com.mindpalace.app.domain.repository.MindFragmentRepository

class CreateFragmentUseCase(private val repository: MindFragmentRepository) {
    suspend operator fun invoke(fragment: MindFragment): Result<String> {
        return repository.createFragment(fragment)
    }
}
