package com.mindpalace.app.domain.usecase.user

import com.mindpalace.app.domain.repository.UserRepository

class FinishOnboardingUseCase(private val userRepository: UserRepository) {
    suspend operator fun invoke(avatarId: String, displayName: String): Result<Unit> =
        userRepository.finishOnboarding(avatarId, displayName)
}
