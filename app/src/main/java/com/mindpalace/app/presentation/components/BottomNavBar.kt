package com.mindpalace.app.presentation.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.mindpalace.app.R

/**
 * Space the bottom bar covers. Screens draw behind the bar, so scrolling content adds this
 * at its end. It is zero where the bar is hidden.
 */
val LocalBottomBarSpace = compositionLocalOf { 0.dp }

/** Height above the bar in which the content starts to blur. */
private val FadeHeight = 48.dp

private val BlurRadius = 8.dp

/** How much of the background colour covers the blurred content, so that the names stay readable. */
private const val FrostTint = 0.9f

/** Records what this element draws, so that the bottom bar can show it blurred. */
fun Modifier.recordInto(layer: GraphicsLayer): Modifier = drawWithContent {
    layer.record { this@drawWithContent.drawContent() }
    drawLayer(layer)
}

/**
 * The bar is frosted: [content], the recorded screen, shows blurred behind it. The frost builds up
 * from nothing, so the bar has no edge.
 */
@Composable
fun BottomNavBar(
    navController: NavController,
    content: GraphicsLayer,
    currentUserId: String,
    onCreateNote: () -> Unit,
    onCreateBlog: () -> Unit
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination?.route

    Box {
        Frost(content, Modifier.matchParentSize())
        NavigationBar(
            modifier = Modifier.padding(top = FadeHeight),
            containerColor = Color.Transparent,
            tonalElevation = 0.dp
        ) {
            bottomNavItems(currentUserId).forEachIndexed { index, item ->
                if (index == 2) {
                    CreateButton(
                        createsBlog = currentDestination == "blogs_screen",
                        onCreateNote = onCreateNote,
                        onCreateBlog = onCreateBlog
                    )
                }

                val selected = when {
                    item.route.startsWith("profile_screen/") -> currentDestination?.startsWith("profile_screen/") == true
                    else -> currentDestination == item.route
                }

                NavigationBarItem(
                    label = {
                        Text(
                            item.title,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    },
                    selected = selected, onClick = {
                        if (currentDestination != item.route) {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }, icon = {
                        val iconResource = if (selected) item.selectedIcon else item.unselectedIcon
                        Icon(
                            painter = painterResource(id = iconResource),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }, colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.secondary,
                        unselectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.secondary,
                        unselectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = Color.Transparent
                    )
                )
            }
        }
    }
}

@Composable
private fun Frost(content: GraphicsLayer, modifier: Modifier) {
    val background = MaterialTheme.colorScheme.background
    val blurred = rememberGraphicsLayer()

    Box(
        modifier
            // Its own layer, so that the mask below cuts only the frost.
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawBehind {
                val radius = BlurRadius.toPx()
                blurred.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
                blurred.record {
                    drawRect(background)
                    // Both end at the bottom of the screen.
                    translate(top = size.height - content.size.height) { drawLayer(content) }
                }
                drawLayer(blurred)
                drawRect(background.copy(alpha = FrostTint))
                drawRect(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        FadeHeight.toPx() / size.height to Color.Black
                    ),
                    blendMode = BlendMode.DstIn
                )
            }
    )
}

@Composable
private fun RowScope.CreateButton(
    createsBlog: Boolean,
    onCreateNote: () -> Unit,
    onCreateBlog: () -> Unit
) {
    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
        FilledIconButton(
            onClick = if (createsBlog) onCreateBlog else onCreateNote,
            modifier = Modifier.size(48.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary
            )
        ) {
            Icon(
                painter = painterResource(id = R.drawable.add_fill),
                contentDescription = if (createsBlog) "New blog" else "New fragment",
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

fun bottomNavItems(currentUserId: String) : List<BottomNavItem> = listOf(
    BottomNavItem(
        title = "Home",
        route = "home_screen",
        unselectedIcon = R.drawable.home_line,
        selectedIcon = R.drawable.home_fill
    ),
    BottomNavItem(
        title = "Search",
        route = "search_screen",
        unselectedIcon = R.drawable.search_line,
        selectedIcon = R.drawable.search_fill
    ),
    BottomNavItem(
        title = "Blogs",
        route = "blogs_screen",
        unselectedIcon = R.drawable.book_open_line,
        selectedIcon = R.drawable.book_open_fill
    ),
    BottomNavItem(
        title = "Profile",
        route = "profile_screen/$currentUserId",
        unselectedIcon = R.drawable.account_circle_line,
        selectedIcon = R.drawable.account_circle_fill
    )
)

data class BottomNavItem(
    val title: String,
    val route: String,
    val unselectedIcon: Int,
    val selectedIcon: Int,
)
