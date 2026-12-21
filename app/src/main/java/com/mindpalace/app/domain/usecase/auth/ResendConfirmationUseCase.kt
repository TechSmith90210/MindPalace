package com.mindpalace.app.domain.usecase.auth

import com.mindpalace.app.domain.repository.AuthRepository

class ResendConfirmationUseCase(private val authRepository: AuthRepository) {
    suspend operator fun invoke(email: String): Result<Unit> =
        authRepository.resendConfirmation(email)
}
