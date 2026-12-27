package com.mindpalace.app.domain.usecase.auth

import com.mindpalace.app.domain.repository.AuthRepository

/** The name the account has already, such as from Google. Empty when there is none. */
class SuggestNameUseCase(private val authRepository: AuthRepository) {
    suspend operator fun invoke(): String =
        runCatching { authRepository.getCurrentUser()?.displayName }.getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: authRepository.nameFromProvider()
}
