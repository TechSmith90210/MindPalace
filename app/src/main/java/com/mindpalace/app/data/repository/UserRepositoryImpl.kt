package com.mindpalace.app.data.repository

import com.mindpalace.app.core.SupabaseClient
import com.mindpalace.app.domain.model.PublicProfile
import com.mindpalace.app.domain.model.User
import com.mindpalace.app.domain.repository.UserRepository
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.CancellationException

class UserRepositoryImpl(private val supabaseClient: SupabaseClient) : UserRepository {
    override suspend fun finishOnboarding(avatarId: String, displayName: String): Result<Unit> {
        return try {
            val uid = supabaseClient.client.auth.currentUserOrNull()?.id ?: error("Not signed in")
            supabaseClient.client.from("users").update(
                {
                    User::displayName setTo displayName
                    User::avatarId setTo avatarId
                    User::onboardingCompleted setTo true
                }) {
                select()
                filter {
                    User::id eq uid
                }
            }.decodeSingle<User>()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateProfile(
        avatarId: String, displayName: String, bio: String?
    ): Result<Unit> {
        return try {
            val uid = supabaseClient.client.auth.currentUserOrNull()?.id ?: error("Not signed in")
            supabaseClient.client.from("users").update(
                {
                    User::avatarId setTo avatarId
                    User::displayName setTo displayName
                    User::bio setTo bio
                }) {
                select()
                filter {
                    User::id eq uid
                }
            }.decodeSingle<User>()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getProfile(userId: String): Result<PublicProfile> {
        return try {
            val profile = supabaseClient.client.from("public_profiles").select {
                filter {
                    eq("id", userId)
                }
            }.decodeSingle<PublicProfile>()
            Result.success(profile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
