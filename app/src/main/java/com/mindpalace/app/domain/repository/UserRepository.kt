package com.mindpalace.app.domain.repository

import com.mindpalace.app.domain.model.PublicProfile

interface UserRepository {
    suspend fun finishOnboarding(avatarId: String, displayName: String): Result<Unit>
    suspend fun updateProfile(avatarId: String, displayName: String, bio: String?): Result<Unit>
    suspend fun getProfile(
        userId: String,
    ): Result<PublicProfile>
}