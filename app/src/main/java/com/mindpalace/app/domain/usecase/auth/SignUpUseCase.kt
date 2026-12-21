package com.mindpalace.app.domain.usecase.auth

import com.mindpalace.app.domain.auth.SignUpOutcome
import com.mindpalace.app.domain.repository.AuthRepository

class SignUpUseCase (private val authRepository: AuthRepository) {
    suspend fun execute (email:String, password:String): Result<SignUpOutcome> {
        return authRepository.register(email = email, password = password)
    }
}