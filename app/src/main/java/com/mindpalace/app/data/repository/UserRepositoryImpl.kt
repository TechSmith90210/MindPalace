package com.mindpalace.app.data.repository

import com.mindpalace.app.core.SupabaseClient
import com.mindpalace.app.domain.auth.fallbackUsername
import com.mindpalace.app.domain.model.PublicProfile
import com.mindpalace.app.domain.model.User
import com.mindpalace.app.domain.repository.UserRepository
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

val client = HttpClient(CIO) {
    install(ContentNegotiation) {
        json(
            Json {
                ignoreUnknownKeys = true
            })
    }
}

@Serializable
data class RandomUserLogin(
    val username: String
)

@Serializable
data class RandomUserResult(
    val login: RandomUserLogin
)

@Serializable
data class RandomUserResponse(
    val results: List<RandomUserResult>
)

private suspend fun fetchRandomUserName(): String? = withTimeoutOrNull(5_000) {
    runCatching {
        client.get("https://randomuser.me/api/").body<RandomUserResponse>()
            .results.firstOrNull()?.login?.username
    }.getOrNull()
}?.takeIf { it.isNotBlank() }

class UserRepositoryImpl(private val supabaseClient: SupabaseClient) : UserRepository {
    /** Finishes onboarding. A name the account already has is kept. */
    override suspend fun updateUserAvatarId(avatarId: String) {
        val users = supabaseClient.client.from("users")
        val uid = supabaseClient.client.auth.currentUserOrNull()?.id ?: error("Not signed in")
        val current = users.select { filter { User::id eq uid } }.decodeSingle<User>()
        val name = current.displayName.ifBlank { fetchRandomUserName() ?: fallbackUsername() }

        users.update(
            {
                set("display_name", name)
                set("avatar_id", avatarId)
                set("onboarding_completed", true)
            }) {
            select()
            filter {
                User::id eq uid
            }
        }.decodeSingle<User>()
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
