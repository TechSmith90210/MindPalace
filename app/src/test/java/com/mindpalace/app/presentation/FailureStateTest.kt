package com.mindpalace.app.presentation

import com.mindpalace.app.presentation.screens.mind_fragment.MindFragmentState
import com.mindpalace.app.presentation.screens.mind_fragment.fragmentListState
import com.mindpalace.app.presentation.screens.profile.ProfileAction
import com.mindpalace.app.presentation.screens.profile.toProfileAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FailureStateTest {
    private val failed = Result.failure<Nothing>(Exception("offline"))

    @Test
    fun aFailedFetchIsNeverAnEmptyList() {
        assertTrue(fragmentListState(failed) is MindFragmentState.Error)
        assertTrue(
            fragmentListState(Result.success(emptyList()), failed) is MindFragmentState.Error
        )
        assertEquals(
            MindFragmentState.SuccessList(),
            fragmentListState(Result.success(emptyList()))
        )
    }

    @Test
    fun aFailedActionNeverReportsDone() {
        for (done in listOf(ProfileAction.SignedOut, ProfileAction.Updated)) {
            assertEquals(ProfileAction.Failed("no"), failed.toProfileAction(done, "no"))
            assertEquals(done, Result.success(Unit).toProfileAction(done, "no"))
        }
    }
}
