package com.mindpalace.app.domain.usecase.auth

import com.mindpalace.app.domain.auth.AuthLink
import com.mindpalace.app.domain.model.User
import com.mindpalace.app.domain.repository.AuthRepository

class OpenAuthLinkUseCase(private val authRepository: AuthRepository) {
    suspend operator fun invoke(link: AuthLink): Result<User> = authRepository.openLink(link)
}
