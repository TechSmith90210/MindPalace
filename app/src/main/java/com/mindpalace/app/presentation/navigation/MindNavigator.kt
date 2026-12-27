package com.mindpalace.app.presentation.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import com.mindpalace.app.presentation.screens.all_fragments.AllFragmentsScreen
import com.mindpalace.app.presentation.screens.auth.login.LoginScreen
import com.mindpalace.app.presentation.screens.auth.login.LoginViewModel
import com.mindpalace.app.presentation.screens.auth.signUp.SignUpScreen
import com.mindpalace.app.presentation.screens.auth.signUp.SignupViewModel
import com.mindpalace.app.presentation.screens.blog.BlogScreen
import com.mindpalace.app.presentation.screens.blog.BlogViewModel
import com.mindpalace.app.presentation.screens.blog.MindBlogEditorScreen
import com.mindpalace.app.presentation.screens.mind_fragment.MindFragmentEditorScreen
import com.mindpalace.app.presentation.screens.onboarding.WelcomeScreen
import com.mindpalace.app.presentation.screens.onboarding.avatarSelection.AvatarSelectionViewModel
import com.mindpalace.app.presentation.screens.onboarding.avatarSelection.AvatarSelectorScreen
import com.mindpalace.app.presentation.screens.onboarding.splash.SplashScreen
import com.mindpalace.app.presentation.screens.onboarding.splash.SplashViewModel
import com.mindpalace.app.presentation.screens.profile.ProfileScreen
import com.mindpalace.app.presentation.screens.profile.ProfileViewModel
import com.mindpalace.app.presentation.screens.root.RootScreen

@Composable
fun MindNavigator(
    navController: NavHostController,
    /** The first screen is known, so the splash screen can go. */
    onStarted: () -> Unit,
    modifier: Modifier = Modifier
) {

    // Removes the finished splash, sign-in and onboarding screens from the back stack.
    fun replaceAll(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.id) { inclusive = true }
            launchSingleTop = true
        }
    }

    // The first screen is simply there when the splash screen goes.
    NavHost(
        navController = navController,
        startDestination = "splashScreen",
        enterTransition = {
            if (initialState.destination.route == "splashScreen") EnterTransition.None
            else fadeIn(tween(700))
        },
        exitTransition = {
            if (initialState.destination.route == "splashScreen") ExitTransition.None
            else fadeOut(tween(700))
        }
    ) {
        // splash screen nav
        composable("splashScreen") {
            val splashViewModel: SplashViewModel = hiltViewModel()

            SplashScreen(
                onNavigateToWelcome = { replaceAll("welcomeScreen"); onStarted() },
                onNavigateToHome = { replaceAll("rootScreen"); onStarted() },
                onNavigateToOnboarding = { replaceAll("avatarSelectorScreen"); onStarted() },
                viewModel = splashViewModel
            )
        }

        //onboarding screens
        composable("welcomeScreen") {
            WelcomeScreen(
                onGetStartedClick = { navController.navigate("createAccountScreen") },
                onLoginClick = { navController.navigate("loginScreen") },
                modifier = modifier
            )
        }
        composable("createAccountScreen") {
            val signupViewModel: SignupViewModel = hiltViewModel()
            SignUpScreen(
                modifier = modifier,
                navController = navController,
                viewModel = signupViewModel,
                onNavigateToHome = { replaceAll("rootScreen") },
                onNavigateToOnboarding = { replaceAll("avatarSelectorScreen") },
                onNavigateToLogin = {
                    navController.navigate("loginScreen") {
                        popUpTo("createAccountScreen") { inclusive = true }
                    }
                }
            )
        }
        composable("loginScreen") {
            val loginViewModel: LoginViewModel = hiltViewModel()
            LoginScreen(
                modifier = modifier,
                navController = navController,
                viewModel = loginViewModel,
                onNavigateToHome = { replaceAll("rootScreen") },
                onNavigateToOnboarding = { replaceAll("avatarSelectorScreen") })
        }
        composable("avatarSelectorScreen") {
            val avatarSelectionViewModel: AvatarSelectionViewModel = hiltViewModel()
            AvatarSelectorScreen(
                modifier = modifier,
                navController = navController,
                viewModel = avatarSelectionViewModel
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
}
