package com.mindpalace.app.domain.auth

import com.mindpalace.app.domain.model.User
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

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
    fun linksFromEmailsAreRecognised() {
        assertEquals(AuthLink(true, "abc-1"), authLink("$RESET_LINK?code=abc-1"))
        assertEquals(AuthLink(false, "x"), authLink("$CONFIRM_LINK?a=b&code=x#"))
        assertEquals(AuthLink(true, null, failed = true), authLink("$RESET_LINK?error=access_denied#error=x"))
        assertTrue(authLink("$CONFIRM_LINK#access_token=x&type=signup")!!.onlyConfirms)
        assertFalse(authLink("$CONFIRM_LINK#error=access_denied")!!.onlyConfirms)
        assertFalse(authLink("$CONFIRM_LINK?code=x")!!.onlyConfirms)
        assertNull(authLink("com.mindpalace.app://auth/other?code=x"))
        assertNull(authLink("https://example.test/reset?code=x"))
        assertNull(authLink(null))
    }

    @Test
    fun questionsUseOnlyAShortFirstName() {
        assertEquals("June", firstName(" June Park "))
        assertNull(firstName("Wolfeschlegelsteinhausen"))
        assertNull(firstName(" "))
    }
}
