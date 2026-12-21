package com.mindpalace.app.domain.usecase.user

import com.mindpalace.app.domain.model.PublicProfile
import com.mindpalace.app.domain.repository.UserRepository

class GetUserProfileUseCase(private val userRepository: UserRepository) {
    suspend operator fun invoke(userId: String): Result<PublicProfile> {
        return userRepository.getProfile(userId)
    }
}