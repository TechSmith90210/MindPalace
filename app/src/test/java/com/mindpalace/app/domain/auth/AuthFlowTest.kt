package com.mindpalace.app.domain.auth

import com.mindpalace.app.domain.model.User
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class AuthFlowTest {
    private val user = User("id", "a@example.test", "", "2026-01-01", "2026-01-01", "", "")

    @Test
    fun onlyACompletedProfileSkipsOnboarding() {
        assertEquals(Destination.ONBOARDING, user.destination())
        assertEquals(Destination.HOME, user.copy(onboardingCompleted = true).destination())
    }

    @Test
    fun serverErrorsNeverExposeRequestDetails() {
        val raw = "invalid_credentials URL: https://example.test Headers: [apikey=secret]"
        assertEquals("Wrong email or password.", authErrorMessage(raw))
        assertFalse(authErrorMessage("boom apikey=secret").contains("secret"))
    }

    @Test
    fun fallbackUsernameIsAlwaysUsable() {
        repeat(50) { assertTrue(fallbackUsername(Random(it)).matches(Regex("[a-z]+\\d{3}"))) }
    }
}
