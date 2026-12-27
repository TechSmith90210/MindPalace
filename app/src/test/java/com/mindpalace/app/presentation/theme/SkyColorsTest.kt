package com.mindpalace.app.presentation.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SkyColorsTest {
    @Test
    fun `the view climbs from dawn to night`() {
        val climb = (10..44).map { skyAt(it / 2f).places.climb }
        assertEquals(climb.sorted(), climb)
        assertEquals(0f, climb.first(), 0.01f)
        assertEquals(560f, climb.last(), 0.01f)
    }

    @Test
    fun `there are stars at night and none by day`() {
        assertEquals(1f, skyAt(0f).places.stars, 0f)
        assertEquals(1f, skyAt(23.9f).places.stars, 0f)
        assertEquals(0f, skyAt(12f).places.stars, 0f)
        assertTrue(skyAt(12f).colors.isLight)
        assertFalse(skyAt(22f).colors.isLight)
    }

    @Test
    fun `every minute has a sky and midnight does not jump`() {
        (0..1440).forEach { skyAt(it / 60f) }
        assertEquals(skyAt(24f), skyAt(0f))
    }

    @Test
    fun `the colours start with the theme and end with the time of day`() {
        val noon = skyAt(12f).colors
        assertEquals(ThemeSky, lerp(ThemeSky, noon, 0f))
        assertEquals(noon, lerp(ThemeSky, noon, 1f))
    }
}
