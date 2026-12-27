package com.mindpalace.app.domain.repository

import com.mindpalace.app.domain.model.MindFragment
import com.mindpalace.app.domain.model.MindFragmentSummary

interface MindFragmentRepository {
    //Create. Returns the server version.
    suspend fun createFragment(fragment: MindFragment): Result<String>

    //Read
    // for recently opened fragments
    suspend fun getFragmentsByLastOpened(
        userId: String, limit: Long = 6
    ): Result<List<MindFragmentSummary>>

    //for recently created fragments
    suspend fun getFragmentsByCreatedAt(
        userId: String, limit: Long = 7
    ): Result<List<MindFragmentSummary>>

    suspend fun getAllFragments(userId: String): Result<List<MindFragmentSummary>>

    suspend fun countFragments(userId: String): Result<Long>

    //To get specific Fragment
    suspend fun getFragment(fragmentId: String): Result<MindFragment>

    //Update. Applies only while the server still has the given last-updated version, and
    //otherwise fails with DocumentChangedException.
    suspend fun updateFragment(fragment: MindFragment): Result<String>

    //Delete
    suspend fun deleteFragment(userId: String, fragmentId: String): Result<Unit>
}