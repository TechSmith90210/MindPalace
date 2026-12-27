package com.mindpalace.app.presentation.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

/** Text on the ground of the Home view, which is dark at every hour. */
val OnGround = Color(0xFFFCF7FF)
/** Text on a light sky: the same dark as the text of the light theme. */
val OnLightSky = Color(0xFF2C2C2C)
val Moon = Color(0xFFE3D9E0)
val MoonMark = Color(0xFFC9BCC6)

/** The colours of the Home view. */
data class SkyColors(
    val top: Color,
    val low: Color,
    val roof: Color,
    val farSea: Color,
    val midSea: Color,
    val nearSea: Color,
    val stone: Color,
    val ground: Color,
    val sun: Color,
    val wall: Color,
    val cloud: Color,
    val cloudShade: Color,
    val balloon: Color,
    val balloonStripe: Color
) {
    /** True when dark text is readable on the sky. */
    val isLight: Boolean get() = top.luminance() > 0.22f
}

/** Where things are in the Home view, in drawing units. */
data class SkyPlaces(
    /** How far the view has climbed from the sea. */
    val climb: Float,
    val sunY: Float,
    val moonY: Float,
    val balloonY: Float,
    /** 0 is no stars, 1 is all of them. */
    val stars: Float
)

data class Sky(val colors: SkyColors, val places: SkyPlaces)

/** The app's own purples, before the view takes the colours of the time of day. */
val ThemeSky = SkyColors(
    top = Color(0xFF655560), low = Color(0xFFA4969B), roof = Color(0xFF84747F),
    farSea = Color(0xFF93858E), midSea = Color(0xFF85767F), nearSea = Color(0xFF74656F),
    stone = Color(0xFF5A4B55), ground = Color(0xFF4C3F48), sun = Color(0xFFE9DFE7),
    wall = Color(0xFFCDC1CA), cloud = Color(0xFFC6BAC3), cloudShade = Color(0xFF8D7F89),
    balloon = Color(0xFF4C3F48), balloonStripe = Color(0xFFC6BAC3)
)

private const val BELOW = 262f

private val dawn = Sky(
    SkyColors(
        top = Color(0xFFC9B6C6), low = Color(0xFFF3DFE2), roof = Color(0xFFC2ADBC),
        farSea = Color(0xFFD3BFCB), midSea = Color(0xFFBFA9B7), nearSea = Color(0xFF9A8493),
        stone = Color(0xFF7D6877), ground = Color(0xFF5C4D57), sun = Color(0xFFFFF6F3),
        wall = Color(0xFFE9DCE4), cloud = Color(0xFFFFF7F6), cloudShade = Color(0xFFE6D3DB),
        balloon = Color(0xFF7D6877), balloonStripe = Color(0xFFE3CFD9)
    ),
    SkyPlaces(climb = 0f, sunY = 148f, moonY = BELOW, balloonY = 122f, stars = 0.15f)
)
private val morning = Sky(
    SkyColors(
        top = Color(0xFFFAF4F8), low = Color(0xFFE9DBE5), roof = Color(0xFFD0BFCB),
        farSea = Color(0xFFDCCDD8), midSea = Color(0xFFC8B6C3), nearSea = Color(0xFFA892A2),
        stone = Color(0xFF8C7686), ground = Color(0xFF655560), sun = Color(0xFFFFFFFF),
        wall = Color(0xFFF6EFF4), cloud = Color(0xFFFFFFFF), cloudShade = Color(0xFFDDCEDA),
        balloon = Color(0xFF8C7686), balloonStripe = Color(0xFFE3D5DF)
    ),
    SkyPlaces(climb = 18f, sunY = 84f, moonY = BELOW, balloonY = 104f, stars = 0f)
)
private val midday = Sky(
    morning.colors.copy(
        top = Color(0xFFF0E7EF), low = Color(0xFFE0D1DD),
        cloudShade = Color(0xFFCFBECB), balloonStripe = Color(0xFFF1E8EF)
    ),
    SkyPlaces(climb = 172f, sunY = 74f, moonY = BELOW, balloonY = 112f, stars = 0f)
)
private val sunset = Sky(
    SkyColors(
        top = Color(0xFFB59BAC), low = Color(0xFFF2DADF), roof = Color(0xFFB79CAD),
        farSea = Color(0xFFD2B9C5), midSea = Color(0xFFAE94A4), nearSea = Color(0xFF876F7F),
        stone = Color(0xFF6F5968), ground = Color(0xFF4D3F49), sun = Color(0xFFFFF3F0),
        wall = Color(0xFFE3CFD9), cloud = Color(0xFFFBEBEA), cloudShade = Color(0xFFCDB0BE),
        balloon = Color(0xFF6F5968), balloonStripe = Color(0xFFE7CFD8)
    ),
    SkyPlaces(climb = 330f, sunY = 132f, moonY = BELOW, balloonY = 100f, stars = 0f)
)
private val dusk = Sky(
    SkyColors(
        top = Color(0xFF574854), low = Color(0xFF957D8C), roof = Color(0xFF8A7382),
        farSea = Color(0xFF7A6573), midSea = Color(0xFF6C5865), nearSea = Color(0xFF5D4B57),
        stone = Color(0xFF5D4B57), ground = Color(0xFF3D3239), sun = Color(0xFFFFE9E6),
        wall = Color(0xFF8A7382), cloud = Color(0xFFB79FAD), cloudShade = Color(0xFF7D6877),
        balloon = Color(0xFF4D3F49), balloonStripe = Color(0xFFB79FAD)
    ),
    SkyPlaces(climb = 440f, sunY = BELOW, moonY = 200f, balloonY = 100f, stars = 0.5f)
)
private val night = Sky(
    SkyColors(
        top = Color(0xFF1D181C), low = Color(0xFF4A3E47), roof = Color(0xFF7A6874),
        farSea = Color(0xFF51454E), midSea = Color(0xFF5C4D57), nearSea = Color(0xFF483C44),
        stone = Color(0xFF75636F), ground = Color(0xFF2B2429), sun = Color(0xFFE3D9E0),
        wall = Color(0xFF7A6874), cloud = Color(0xFF6A5964), cloudShade = Color(0xFF54464F),
        balloon = Color(0xFF75636F), balloonStripe = Color(0xFFBBA9B5)
    ),
    SkyPlaces(climb = 560f, sunY = BELOW, moonY = 92f, balloonY = 112f, stars = 1f)
)

private val day = listOf(
    0f to night, 4f to night, 5f to dawn, 9f to morning, 13f to midday,
    17.5f to sunset, 19.6f to dusk, 22f to night, 24f to night
)

/** The view starts at the sea at dawn and climbs to the stars. [hour] runs from 0 to 24. */
fun skyAt(hour: Float): Sky {
    val at = hour.coerceIn(0f, 24f)
    val next = day.indexOfFirst { it.first >= at }.coerceAtLeast(1)
    val (startHour, from) = day[next - 1]
    val (endHour, to) = day[next]
    val part = (at - startHour) / (endHour - startHour)
    val eased = part * part * (3 - 2 * part)
    fun move(place: (SkyPlaces) -> Float) =
        place(from.places) + (place(to.places) - place(from.places)) * eased
    return Sky(
        colors = lerp(from.colors, to.colors, part),
        places = SkyPlaces(
            climb = move { it.climb },
            sunY = move { it.sunY },
            moonY = move { it.moonY },
            balloonY = move { it.balloonY },
            stars = move { it.stars }
        )
    )
}

fun lerp(from: SkyColors, to: SkyColors, part: Float): SkyColors {
    fun mix(color: (SkyColors) -> Color) = lerp(color(from), color(to), part)
    return SkyColors(
        top = mix { it.top },
        low = mix { it.low },
        roof = mix { it.roof },
        farSea = mix { it.farSea },
        midSea = mix { it.midSea },
        nearSea = mix { it.nearSea },
        stone = mix { it.stone },
        ground = mix { it.ground },
        sun = mix { it.sun },
        wall = mix { it.wall },
        cloud = mix { it.cloud },
        cloudShade = mix { it.cloudShade },
        balloon = mix { it.balloon },
        balloonStripe = mix { it.balloonStripe }
    )
}
