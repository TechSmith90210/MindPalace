package com.mindpalace.app.presentation.screens.onboarding.splash

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.mindpalace.app.R
import com.mindpalace.app.presentation.components.StatusBarIcons
import com.mindpalace.app.presentation.components.TrailingLoader
import com.mindpalace.app.presentation.theme.OnGround
import com.mindpalace.app.presentation.theme.ThemeSky
import kotlinx.coroutines.delay

/** How long opening may take before a loader appears. */
const val LOADER_DELAY_MILLIS = 2_000L

/**
 * Decides where the app opens. It looks like Android's splash screen, which covers it at first, and
 * adds a loader when opening is slow.
 */
@Composable
fun SplashScreen(
    onNavigateToHome: () -> Unit,
    onNavigateToWelcome: () -> Unit,
    onNavigateToOnboarding: () -> Unit,
    viewModel: SplashViewModel = hiltViewModel()
) {
    val start by viewModel.start.collectAsState()

    LaunchedEffect(start) {
        when (start) {
            StartScreen.HOME -> onNavigateToHome()
            StartScreen.ONBOARDING -> onNavigateToOnboarding()
            StartScreen.WELCOME -> onNavigateToWelcome()
            null -> Unit
        }
    }

    var slow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(LOADER_DELAY_MILLIS)
        slow = true
    }

    // Set back before the next screen opens, because Home then sets its own.
    StatusBarIcons(dark = start != null && !isSystemInDarkTheme())

    Box(
        Modifier
            .fillMaxSize()
            .background(ThemeSky.top),
        contentAlignment = Alignment.Center
    ) {
        Image(painterResource(R.drawable.splash_logo), contentDescription = null)
        AnimatedVisibility(
            visible = slow,
            modifier = Modifier.offset(y = 136.dp),
            enter = fadeIn(),
            exit = ExitTransition.None
        ) {
            TrailingLoader(color = OnGround)
        }
    }
}
