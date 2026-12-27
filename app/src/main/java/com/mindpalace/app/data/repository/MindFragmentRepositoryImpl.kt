package com.mindpalace.app.data.repository

import com.mindpalace.app.core.SupabaseClient
import com.mindpalace.app.data.model.WriteReceipt
import com.mindpalace.app.domain.editor.DocumentChangedException
import com.mindpalace.app.domain.editor.DocumentSnapshot
import com.mindpalace.app.domain.model.MindFragment
import com.mindpalace.app.domain.model.MindFragmentSummary
import com.mindpalace.app.domain.repository.MindFragmentRepository
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Count
import io.github.jan.supabase.postgrest.query.Order
import java.time.Instant

class MindFragmentRepositoryImpl(supabaseClient: SupabaseClient) : MindFragmentRepository {

    private val auth: Auth = supabaseClient.client.auth
    private val supcli = supabaseClient.client

    // An upsert, so that repeating a create whose reply was lost does not fail.
    override suspend fun createFragment(fragment: MindFragment): Result<String> {
        return try {
            val receipt = supcli.from("mind_fragments").upsert(fragment) {
                select(Columns.list("id", "last_updated"))
            }.decodeSingleOrNull<WriteReceipt>()
            val version = receipt?.lastUpdated
                ?: return Result.failure(Exception("The fragment could not be created"))
            Result.success(version)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // this gets the most recently opened fragments, used for the recent fragments carousel in home page
    override suspend fun getFragmentsByLastOpened(
        userId: String, limit: Long
    ): Result<List<MindFragmentSummary>> {
        return try {
            val currentUserId =
                auth.currentUserOrNull()?.id ?: return Result.failure(Exception("User is null"))
            val response = supcli.from("mind_fragments").select {
                filter {
                    eq("user_id", currentUserId)
                }
                order(column = "last_opened_at", order = Order.DESCENDING)
                limit(count = limit)
            }.decodeAs<List<MindFragmentSummary>>()
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getFragmentsByCreatedAt(
        userId: String, limit: Long
    ): Result<List<MindFragmentSummary>> {
        return try {
            val currentUserId =
                auth.currentUserOrNull()?.id ?: return Result.failure(Exception("User is null"))
            val response = supcli.from("mind_fragments").select {
                filter {
                    eq("user_id", currentUserId)
                }
                order(column = "created_at", order = Order.DESCENDING)
                limit(count = limit)
            }.decodeAs<List<MindFragmentSummary>>()
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getAllFragments(userId: String): Result<List<MindFragmentSummary>> {
        return try {
            val response = supcli.from("mind_fragments").select {
                filter {
                    eq("user_id", userId)
                }
                order(column = "created_at", order = Order.DESCENDING)
            }.decodeAs<List<MindFragmentSummary>>()
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun countFragments(userId: String): Result<Long> {
        return try {
            val count = supcli.from("mind_fragments").select {
                head = true
                count(Count.EXACT)
                filter {
                    eq("user_id", userId)
                }
            }.countOrNull() ?: return Result.failure(Exception("The count is missing"))
            Result.success(count)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getFragment(
        fragmentId: String
    ): Result<MindFragment> {
        val currentUserId =
            auth.currentUserOrNull()?.id ?: return Result.failure(Exception("User is null"))
        return try {
            val response = supcli.from("mind_fragments").select {
                filter {
                    eq("user_id", currentUserId)
                    eq("id", fragmentId)
                }
                limit(count = 1)
            }.decodeSingle<MindFragment>()

            //updating the last_opened_at of the fragment when the fragment is accessed
            try {
                supcli.from("mind_fragments").update(
                    {
                        set("last_opened_at", Instant.now().toString())
                    }
                )
                {
                    filter {
                        eq("user_id", currentUserId)
                        eq("id", fragmentId)
                    }
                }
            } catch (e: Exception) {
                // Opening still works; only the recent order is not updated.
            }

            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateFragment(fragment: MindFragment): Result<String> {
        return try {
            val now = Instant.now().toString()
            val receipt = supcli.from("mind_fragments").update({
                set("title", fragment.title)
                set("content", fragment.content)
                set("last_updated", now)
                set("last_opened_at", now)
            }) {
                select(Columns.list("id", "last_updated"))
                filter {
                    eq("id", fragment.id)
                    eq("user_id", fragment.userId)
                    eq("last_updated", fragment.lastUpdatedAt)
                }
            }.decodeSingleOrNull<WriteReceipt>()
            val version = receipt?.lastUpdated ?: return Result.failure(refusedUpdate(fragment))
            Result.success(version)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /** Why no row was updated: another version is stored, or there is no row to change. */
    private suspend fun refusedUpdate(fragment: MindFragment): Exception {
        val current = supcli.from("mind_fragments").select {
            filter {
                eq("id", fragment.id)
                eq("user_id", fragment.userId)
            }
        }.decodeSingleOrNull<MindFragment>()
        return if (current == null || current.lastUpdatedAt == fragment.lastUpdatedAt) {
            Exception("The fragment was not found or cannot be changed")
        } else {
            DocumentChangedException(
                DocumentSnapshot(current.title, "", current.content), current.lastUpdatedAt
            )
        }
    }

    override suspend fun deleteFragment(
        userId: String,
        fragmentId: String
    ): Result<Unit> {
        return try {
            val deleted = supcli.from("mind_fragments").delete {
                select(Columns.list("id"))
                filter {
                    eq("user_id", userId)
                    eq("id", fragmentId)
                }
            }.decodeList<WriteReceipt>()
            if (deleted.isEmpty()) {
                Result.failure(Exception("The fragment was not found or cannot be deleted"))
            } else {
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

}
