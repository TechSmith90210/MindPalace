@file:Suppress("DEPRECATION")

package com.mindpalace.app.presentation.screens.root

import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.google.accompanist.navigation.animation.AnimatedNavHost
import com.mindpalace.app.core.SupabaseClient
import com.mindpalace.app.presentation.components.BottomNavBar
import com.mindpalace.app.presentation.components.LocalBottomBarSpace
import com.mindpalace.app.presentation.components.MessageSpace
import com.mindpalace.app.presentation.components.recordInto
import com.mindpalace.app.presentation.screens.all_fragments.AllFragmentsScreen
import com.mindpalace.app.presentation.screens.blog.BlogScreen
import com.mindpalace.app.presentation.screens.blog.BlogViewModel
import com.mindpalace.app.presentation.screens.blog.MindBlogEditorScreen
import com.mindpalace.app.presentation.screens.home.HomeScreen
import com.mindpalace.app.presentation.screens.mind_fragment.MindFragmentEditorScreen
import com.mindpalace.app.presentation.screens.mind_fragment.MindFragmentViewModel
import com.mindpalace.app.presentation.screens.profile.ProfileScreen
import com.mindpalace.app.presentation.screens.profile.ProfileViewModel
import com.mindpalace.app.presentation.screens.profile.edit_profile.EditProfileScreen
import com.mindpalace.app.presentation.screens.search.SearchScreen
import com.mindpalace.app.presentation.screens.settings.SettingsScreen
import io.github.jan.supabase.auth.auth

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun RootScreen(
    onNavigateToSplashScreen: () -> Unit
) {

    val mindFragmentViewModel: MindFragmentViewModel = hiltViewModel()
    val bottomNavController = rememberNavController()
    val currentUserId = SupabaseClient.client.auth.currentUserOrNull()?.id
    val mindBlogViewModel: BlogViewModel = hiltViewModel()

    // Opened before anything is saved. The editor creates the document once it has some text.
    fun openNewFragment(text: String = "") = bottomNavController.navigate(
        "mind_fragment_editor/${mindFragmentViewModel.newFragmentId(text)}"
    ) { launchSingleTop = true }

    fun openNewBlog() = bottomNavController.navigate(
        "mind_blog_editor/${mindBlogViewModel.newBlogId()}"
    ) { launchSingleTop = true }

    val navBackStackEntry by bottomNavController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showBottomBar = currentRoute?.startsWith("home_screen") == true ||
            currentRoute?.startsWith("search_screen") == true ||
            currentRoute?.startsWith("blogs_screen") == true ||
            currentRoute?.startsWith("profile_screen/") == true


    // Draws behind the navigation bar and leaves room for it itself.
    val onFragment = currentRoute?.startsWith("mind_fragment_editor") == true

    val screenLayer = rememberGraphicsLayer()

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                BottomNavBar(
                    navController = bottomNavController,
                    content = screenLayer,
                    currentUserId = currentUserId ?: "",
                    onCreateNote = ::openNewFragment,
                    onCreateBlog = ::openNewBlog
                )
            }
        },
        content = { padding ->
            // Tab screens draw behind the bar and leave this space at the end of their content.
            val barSpace = if (showBottomBar) padding.calculateBottomPadding() else 0.dp
            // Pages with a sky or plum ground, and the fragment page, draw behind the status bar.
            val belowStatusBar = Modifier.padding(top = padding.calculateTopPadding())
            MessageSpace(barSpace)
            CompositionLocalProvider(LocalBottomBarSpace provides barSpace) {
                AnimatedNavHost(
                    navController = bottomNavController,
                    startDestination = "home_screen",
                    // Consumed so that the screens' own top bars do not add the system bar space again.
                    modifier = Modifier
                        .fillMaxSize()
                        .recordInto(screenLayer)
                        .padding(
                            bottom = if (showBottomBar || onFragment) 0.dp
                            else padding.calculateBottomPadding()
                        )
                        .consumeWindowInsets(padding)
                ) {
                    composable("home_screen") {
                        HomeScreen(
                            userId = currentUserId ?: "",
                            onFragmentClick = { id ->
                                bottomNavController.navigate("mind_fragment_editor/$id")
                            },
                            onCreateFragmentClick = {
                                openNewFragment()
                            },
                            onSpoken = { text -> openNewFragment(text) },
                            onAllFragmentsClick = {
                                bottomNavController.navigate("all_fragments_screen")
                            }
                        )
                    }
                    composable("search_screen") {
                        SearchScreen(
                            onOpenNote = { id ->
                                bottomNavController.navigate("mind_fragment_editor/$id")
                            },
                            onOpenBlog = { id ->
                                bottomNavController.navigate("mind_blog_editor/$id")
                            }
                        )
                    }
                    composable("blogs_screen") {
                        BlogScreen(
                            onOpenBlog = { id ->
                                bottomNavController.navigate("mind_blog_editor/$id")
                            },
                            onWrite = ::openNewBlog
                        )
                    }
                    composable("profile_screen/{id}") { backStackEntry ->
                        val id = backStackEntry.arguments?.getString("id")

                        val viewModel: ProfileViewModel = hiltViewModel()
                        ProfileScreen(
                            userId = id.orEmpty(),
                            isOwn = id == currentUserId,
                            profileViewModel = viewModel,
                            onClickUserBlog = { id ->
                                bottomNavController.navigate("mind_blog_editor/$id")
                            },
                            onCreateBlog = {
                                openNewBlog()
                            },
                            onClickEditProfile = {
                                bottomNavController.navigate("edit_profile_screen")
                            },
                            onClickSettings = {
                                bottomNavController.navigate("settings_screen")
                            },
                            onNavigateBack = { bottomNavController.popBackStack() }
                        )
                    }
                    composable("mind_fragment_editor/{id}") { backStackEntry ->
                        val id = backStackEntry.arguments?.getString("id")
                        if (id != null) {
                            MindFragmentEditorScreen(
                                id = id,
                                onNavigateBack = { bottomNavController.popBackStack() })
                        } else {
                            bottomNavController.navigate("profile_screen")
                        }
                    }
                    composable("mind_blog_editor/{id}") { backStackEntry ->
                        val id = backStackEntry.arguments?.getString("id")
                        if (id != null) {
                            Box(belowStatusBar) {
                                MindBlogEditorScreen(
                                    blogId = id,
                                    onNavigateBack = { bottomNavController.popBackStack() },
                                    onClickAuthor = { id ->
                                        bottomNavController.navigate("profile_screen/$id")
                                    }
                                )
                            }
                        } else {
                            bottomNavController.popBackStack()
                        }
                    }
                    slidingPage("settings_screen", belowStatusBar) {
                        SettingsScreen(
                            onNavigateBack = { bottomNavController.popBackStack() },
                            onEditProfile = {
                                bottomNavController.navigate("edit_profile_screen")
                            },
                            onSignedOut = onNavigateToSplashScreen
                        )
                    }
                    slidingPage("edit_profile_screen", belowStatusBar) {
                        EditProfileScreen(
                            onBackClick = { bottomNavController.popBackStack() }
                        )
                    }
                    composable("all_fragments_screen") {
                        Box(belowStatusBar) {
                            AllFragmentsScreen(
                                onNavigateBack = { bottomNavController.popBackStack() },
                                onFragmentClick = { id ->
                                    bottomNavController.navigate("mind_fragment_editor/$id")
                                },
                                onCreateFragmentClick = {
                                    openNewFragment()
                                }
                            )
                        }
                    }

                }
            }
        }
    )
}

/** A page behind another one: it comes in from the side and leaves the same way. */
@OptIn(ExperimentalAnimationApi::class)
private fun NavGraphBuilder.slidingPage(
    route: String, modifier: Modifier, content: @Composable () -> Unit
) =
    composable(
        route,
        enterTransition = { slideInHorizontally(initialOffsetX = { it }) + fadeIn() },
        exitTransition = { slideOutHorizontally(targetOffsetX = { -it }) + fadeOut() },
        popEnterTransition = { slideInHorizontally(initialOffsetX = { -it }) + fadeIn() },
        popExitTransition = { slideOutHorizontally(targetOffsetX = { it }) + fadeOut() }
    ) { Box(modifier) { content() } }
