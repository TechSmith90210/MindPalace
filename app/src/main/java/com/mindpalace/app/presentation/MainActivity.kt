package com.mindpalace.app.presentation

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.navigation.compose.rememberNavController
import com.mindpalace.app.presentation.components.MessageArea
import com.mindpalace.app.presentation.navigation.AuthLinkViewModel
import com.mindpalace.app.presentation.navigation.MindNavigator
import com.mindpalace.app.presentation.screens.onboarding.splash.LOADER_DELAY_MILLIS
import com.mindpalace.app.presentation.theme.MindPalaceTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val links: AuthLinkViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // A restored activity already has its screen.
        var started = savedInstanceState != null
        // Android's splash screen cannot show a loader, so a slow start continues in SplashScreen.
        val slowAt = SystemClock.uptimeMillis() + LOADER_DELAY_MILLIS
        installSplashScreen().apply {
            setKeepOnScreenCondition { !started && SystemClock.uptimeMillis() < slowAt }
            // Android would fade the logo out first, so it would blink before SplashScreen's own.
            setOnExitAnimationListener { splash ->
                val bars = WindowCompat.getInsetsController(window, window.decorView)
                val darkStatus = bars.isAppearanceLightStatusBars
                val darkNavigation = bars.isAppearanceLightNavigationBars
                splash.remove()
                // remove() sets the icon colours of the splash theme.
                bars.isAppearanceLightStatusBars = darkStatus
                bars.isAppearanceLightNavigationBars = darkNavigation
            }
        }
        super.onCreate(savedInstanceState)
        // Opening the app from the list of recent apps repeats the intent.
        val repeated = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (savedInstanceState == null && !repeated) links.received(intent.dataString)
        enableEdgeToEdge(
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        // Otherwise Android draws a pale strip behind the 3-button navigation bar.
        window.isNavigationBarContrastEnforced = false

        setContent {
            MindPalaceTheme {
                // Setting up the NavController
                val navController = rememberNavController()

                // Passing everything into the NotesApp composable
                MessageArea {
                    MindNavigator(
                        navController = navController,
                        links = links,
                        onStarted = { started = true }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        links.received(intent.dataString)
    }
}
