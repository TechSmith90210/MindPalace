package com.mindpalace.app.domain.usecase.auth

import com.mindpalace.app.domain.model.User
import com.mindpalace.app.domain.repository.AuthRepository

class SendPasswordResetUseCase(private val authRepository: AuthRepository) {
    suspend operator fun invoke(email: String): Result<Unit> =
        authRepository.sendPasswordReset(email)
}

/** For the account that is signed in, such as through the link in the email. */
class ChangePasswordUseCase(private val authRepository: AuthRepository) {
    suspend operator fun invoke(password: String): Result<User> =
        authRepository.changePassword(password)
}
