package com.mindpalace.app.presentation.navigation

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import com.mindpalace.app.domain.auth.Destination
import com.mindpalace.app.presentation.components.LocalMessages
import com.mindpalace.app.presentation.components.rememberAnimated
import com.mindpalace.app.presentation.screens.all_fragments.AllFragmentsScreen
import com.mindpalace.app.presentation.screens.auth.login.LoginScreen
import com.mindpalace.app.presentation.screens.auth.login.LoginViewModel
import com.mindpalace.app.presentation.screens.auth.password.NewPasswordScreen
import com.mindpalace.app.presentation.screens.auth.signUp.SignUpScreen
import com.mindpalace.app.presentation.screens.auth.signUp.SignupViewModel
import com.mindpalace.app.presentation.screens.blog.BlogScreen
import com.mindpalace.app.presentation.screens.blog.BlogViewModel
import com.mindpalace.app.presentation.screens.blog.MindBlogEditorScreen
import com.mindpalace.app.presentation.screens.mind_fragment.MindFragmentEditorScreen
import com.mindpalace.app.presentation.screens.onboarding.Entrance
import com.mindpalace.app.presentation.screens.onboarding.EntranceHall
import com.mindpalace.app.presentation.screens.onboarding.EntranceStep
import com.mindpalace.app.presentation.screens.onboarding.LocalEntrance
import com.mindpalace.app.presentation.screens.onboarding.WALK_MILLIS
import com.mindpalace.app.presentation.screens.onboarding.WelcomeScreen
import com.mindpalace.app.presentation.screens.onboarding.first.FirstFragmentScreen
import com.mindpalace.app.presentation.screens.onboarding.splash.SplashScreen
import com.mindpalace.app.presentation.screens.onboarding.splash.SplashViewModel
import com.mindpalace.app.presentation.screens.onboarding.you.YouScreen
import com.mindpalace.app.presentation.screens.profile.ProfileScreen
import com.mindpalace.app.presentation.screens.profile.ProfileViewModel
import com.mindpalace.app.presentation.screens.root.RootScreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The steps on the way in. Every other page is in the palace, or before it. */
private fun entranceStep(route: String?): EntranceStep? = when (route) {
    "welcomeScreen" -> EntranceStep.Welcome
    "createAccountScreen", "loginScreen", "newPasswordScreen" -> EntranceStep.Account
    "youScreen" -> EntranceStep.You
    FIRST_FRAGMENT -> EntranceStep.FirstFragment
    else -> null
}

private const val FIRST_FRAGMENT = "firstFragmentScreen?name={name}"

@Composable
fun MindNavigator(
    navController: NavHostController,
    links: AuthLinkViewModel,
    /** The first screen is known, so the splash screen can go. */
    onStarted: () -> Unit
) {

    // Removes the finished splash, sign-in and onboarding screens from the back stack.
    fun replaceAll(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.id) { inclusive = true }
            launchSingleTop = true
        }
    }

    val entrance = remember { Entrance() }
    val scope = rememberCoroutineScope()
    val animated = rememberAnimated()

    // Through the door, and then Home fades in over what is behind it.
    fun walkIn() {
        if (entrance.walking) return
        if (!animated) return replaceAll("rootScreen")
        entrance.walking = true
        scope.launch {
            delay(WALK_MILLIS - 350L)
            replaceAll("rootScreen")
            delay(PAGE_FADE_MILLIS + 100L)
            entrance.walking = false
        }
    }

    fun goTo(destination: Destination) = when (destination) {
        Destination.HOME -> walkIn()
        Destination.ONBOARDING -> replaceAll("youScreen")
    }

    val route = navController.currentBackStackEntryAsState().value?.destination?.route
    val step = entranceStep(route)

    val waiting by links.waiting.collectAsState()
    val messages = LocalMessages.current
    LaunchedEffect(waiting, route == null || route == "splashScreen") {
        if (waiting != null && route != null && route != "splashScreen") links.open()
    }
    LaunchedEffect(links) {
        links.outcomes.collect { outcome ->
            when (outcome) {
                LinkOutcome.ChooseNewPassword -> replaceAll("newPasswordScreen")
                LinkOutcome.Confirmed -> {
                    messages.show("Your email is confirmed. You can sign in now.")
                    val page = navController.currentDestination?.route
                    if (page == "welcomeScreen" || page == "createAccountScreen") {
                        navController.navigate("loginScreen") { popUpTo("welcomeScreen") }
                    }
                }

                is LinkOutcome.SignedIn -> goTo(outcome.destination)
                is LinkOutcome.Failed -> messages.show(outcome.message, problem = true)
            }
        }
    }

    CompositionLocalProvider(LocalEntrance provides entrance) {
        if (step != null || entrance.walking) EntranceHall(entrance, step)

        // The first screen is simply there when the splash screen goes.
        NavHost(
            navController = navController,
            startDestination = "splashScreen",
            enterTransition = {
                when {
                    initialState.destination.route == "splashScreen" -> EnterTransition.None
                    entranceStep(targetState.destination.route) != null ->
                        fadeIn(tween(350, delayMillis = 150))

                    else -> fadeIn(tween(PAGE_FADE_MILLIS))
                }
            },
            exitTransition = {
                when {
                    initialState.destination.route == "splashScreen" -> ExitTransition.None
                    entranceStep(initialState.destination.route) != null -> fadeOut(tween(150))
                    else -> fadeOut(tween(PAGE_FADE_MILLIS))
                }
            }
        ) {
            // splash screen nav
            composable("splashScreen") {
                val splashViewModel: SplashViewModel = hiltViewModel()

                SplashScreen(
                    onNavigateToWelcome = { replaceAll("welcomeScreen"); onStarted() },
                    onNavigateToHome = { replaceAll("rootScreen"); onStarted() },
                    onNavigateToOnboarding = { replaceAll("youScreen"); onStarted() },
                    viewModel = splashViewModel
                )
            }

            // The way in. The hall behind these pages is EntranceHall.
            composable("welcomeScreen") {
                WelcomeScreen(
                    onGetStartedClick = {
                        navController.navigate("createAccountScreen") { launchSingleTop = true }
                    },
                    onLoginClick = {
                        navController.navigate("loginScreen") { launchSingleTop = true }
                    }
                )
            }
            composable("createAccountScreen") {
                SignUpScreen(
                    onBack = { navController.popBackStack("welcomeScreen", inclusive = false) },
                    onNavigateToHome = ::walkIn,
                    onNavigateToOnboarding = { replaceAll("youScreen") },
                    onNavigateToLogin = {
                        navController.navigate("loginScreen") {
                            popUpTo("createAccountScreen") { inclusive = true }
                        }
                    },
                    viewModel = hiltViewModel<SignupViewModel>()
                )
            }
            composable("loginScreen") {
                LoginScreen(
                    onBack = { navController.popBackStack("welcomeScreen", inclusive = false) },
                    onNavigateToHome = ::walkIn,
                    onNavigateToOnboarding = { replaceAll("youScreen") },
                    viewModel = hiltViewModel<LoginViewModel>()
                )
            }
            composable("newPasswordScreen") { NewPasswordScreen(onDone = ::goTo) }
            composable("youScreen") {
                YouScreen(onSaved = { name ->
                    replaceAll("firstFragmentScreen?name=${Uri.encode(name)}")
                })
            }
            composable(FIRST_FRAGMENT) { entry ->
                FirstFragmentScreen(
                    name = entry.arguments?.getString("name").orEmpty(), onDone = ::walkIn
                )
            }
            // Nested root screen graph
            navigation(
                startDestination = "rootScreen", route = "rootGraph"
            ) {
                // RootScreen that contains the Scaffold and BottomNavBar
                composable("rootScreen") {
                    RootScreen(
                        onNavigateToSplashScreen = {
                            navController.navigate("splashScreen") {
                                popUpTo("rootScreen") { inclusive = true }
                            }
                        })
                }

                composable("all_fragments_screen") {
                    AllFragmentsScreen(
                        onNavigateBack = { navController.popBackStack() },
                        onFragmentClick = { id ->
                            navController.navigate("mind_fragment_editor/$id")
                        },
                        onCreateFragmentClick = {
                            navController.navigate("mind_fragment_editor")
                        })

                }
    //            composable("search_screen") { SearchScreen(Modifier) }
                composable("blogs_screen") {
                    val blogViewModel: BlogViewModel = hiltViewModel()
                    BlogScreen(
                        onOpenBlog = { id -> navController.navigate("mind_blog_editor/$id") },
                        onWrite = {
                            navController.navigate("mind_blog_editor/${blogViewModel.newBlogId()}")
                        },
                        viewModel = blogViewModel
                    )
                }
                composable("profile_screen/{id}") { backStackEntry ->
                    val id = backStackEntry.arguments?.getString("id")

                    val viewModel: ProfileViewModel = hiltViewModel()
                    val blogViewModel: BlogViewModel = hiltViewModel()

                    ProfileScreen(
                        userId = id.orEmpty(),
                        isOwn = false,
                        profileViewModel = viewModel,
                        onClickUserBlog = { id ->
                            navController.navigate("mind_blog_editor/$id")
                        },
                        onCreateBlog = {
                            navController.navigate("mind_blog_editor/${blogViewModel.newBlogId()}")
                        },
                        onClickEditProfile = {
                            navController.navigate("edit_profile_screen")
                        },
                        onClickSettings = { navController.navigate("settings_screen") },
                        onNavigateBack = { navController.popBackStack() }
                    )
                }
                composable("mind_fragment_editor/{id}") { backStackEntry ->
                    val id = backStackEntry.arguments?.getString("id")
                    if (id != null) {
                        MindFragmentEditorScreen(
                            id = id, onNavigateBack = { navController.popBackStack() })
                    } else {
                        navController.popBackStack()
                    }
                }
                composable("mind_blog_editor/{id}") { backStackEntry ->
                    val id = backStackEntry.arguments?.getString("id")
                    if (id != null) {
                        MindBlogEditorScreen(
                            blogId = id,
                            onNavigateBack = { navController.popBackStack() },
                            onClickAuthor = { userId ->
                                navController.navigate("profile_screen/$userId")
                            })
                    } else {
                        navController.popBackStack()
                    }
                }
            }
        }
        if (entrance.walking) {
            // Nothing can be pressed or left halfway through the door.
            BackHandler {}
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) awaitPointerEvent().changes.forEach { it.consume() }
                        }
                    }
            )
        }
    }
}

private const val PAGE_FADE_MILLIS = 700
