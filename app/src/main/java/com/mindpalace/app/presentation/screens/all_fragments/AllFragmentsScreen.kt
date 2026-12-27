@file:OptIn(ExperimentalMaterial3Api::class)

package com.mindpalace.app.presentation.screens.all_fragments

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import com.mindpalace.app.presentation.components.ErrorState
import com.mindpalace.app.presentation.screens.mind_fragment.FragmentEvent
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.mindpalace.app.R
import com.mindpalace.app.core.SupabaseClient
import com.mindpalace.app.domain.home.toEntry
import com.mindpalace.app.presentation.components.DaySpace
import com.mindpalace.app.presentation.components.EntryRow
import com.mindpalace.app.presentation.components.LoadingScreen
import com.mindpalace.app.presentation.screens.mind_fragment.MindFragmentState
import com.mindpalace.app.presentation.screens.mind_fragment.MindFragmentViewModel
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun AllFragmentsScreen(
    mindFragmentViewModel: MindFragmentViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
    onFragmentClick: (String) -> Unit,
    onCreateFragmentClick: () -> Unit,
) {
    val state by mindFragmentViewModel.state.collectAsState()
    val auth: Auth = SupabaseClient.client.auth
    val searchQuery = remember { mutableStateOf(TextFieldValue("")) }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(Unit) {
        val currentUserId = auth.currentUserOrNull()?.id
        mindFragmentViewModel.getAllFragments(userId = currentUserId.toString())
    }

    val context = LocalContext.current
    LaunchedEffect(Unit) {
        mindFragmentViewModel.events.collect { event ->
            if (event is FragmentEvent.Failed) {
                Toast.makeText(context, event.message, Toast.LENGTH_LONG).show()
            }
        }
    }

    val hiddenIds by mindFragmentViewModel.hiddenIds.collectAsState()
    val undoableDelete by mindFragmentViewModel.undoableDelete.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(undoableDelete) {
        if (undoableDelete == null) return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = "Fragment deleted",
            actionLabel = "Undo",
            duration = SnackbarDuration.Long
        )
        if (result == SnackbarResult.ActionPerformed) mindFragmentViewModel.undoDelete()
        else mindFragmentViewModel.finishDelete()
    }

    when (state) {
        is MindFragmentState.Loading -> {
            LoadingScreen()
        }

        is MindFragmentState.Error -> ErrorState(
            message = (state as MindFragmentState.Error).message,
            onRetry = {
                mindFragmentViewModel.getAllFragments(auth.currentUserOrNull()?.id.toString())
            }
        )

        is MindFragmentState.SuccessList -> {
            val loaded = (state as MindFragmentState.SuccessList).createdList
            val allFragments = remember(loaded, hiddenIds) {
                loaded.filterNot { it.id in hiddenIds }.map { it.toEntry() }
            }
            val searchedFragments = remember(searchQuery.value.text, allFragments) {
                val query = searchQuery.value.text.trim()
                if (query.isBlank()) allFragments
                else allFragments.filter {
                    it.title.contains(query, ignoreCase = true)
                }
            }

            Scaffold(
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        ),
                        title = {
                            TextField(
                                value = searchQuery.value,
                                onValueChange = { searchQuery.value = it },
                                singleLine = true,
                                maxLines = 1,
                                shape = RoundedCornerShape(15.dp),
                                placeholder = {
                                    Text(
                                        text = "Search your fragments",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outline,
                                        shape = RoundedCornerShape(15.dp)
                                    ),
                                textStyle = MaterialTheme.typography.titleSmall,
                                keyboardActions = KeyboardActions(
                                    onDone = { focusManager.clearFocus() }
                                ),
                                trailingIcon = {
                                    Icon(
                                        painter = painterResource(id = R.drawable.search_line),
                                        contentDescription = "Search icon",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.background,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.background,
                                    cursorColor = MaterialTheme.colorScheme.onSurface,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                )
                            )
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = { onNavigateBack() },
                                content = {
                                    Icon(
                                        painter = painterResource(R.drawable.arrow_left_line),
                                        contentDescription = "back",
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            )
                        }
                    )
                },
                content = { padding ->
                    val today = LocalDate.now()
                    val query = searchQuery.value.text.trim()
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 96.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        if (searchedFragments.isEmpty()) item {
                            Text(
                                if (query.isEmpty()) "Nothing here yet. What you write shows up here, day by day."
                                else "No fragments with that name.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                        itemsIndexed(
                            searchedFragments,
                            key = { _, entry -> entry.id }
                        ) { index, entry ->
                            val previous = searchedFragments.getOrNull(index - 1)
                            val newDay = previous == null || previous.day != entry.day
                            val newMonth = previous == null ||
                                    previous.day?.let(YearMonth::from) != entry.day?.let(YearMonth::from)
                            Column(Modifier.animateItem()) {
                                if (newMonth) MonthHeading(entry.day, today)
                                else if (newDay) Spacer(Modifier.height(DaySpace))
                                SwipeToDelete(
                                    onDelete = {
                                        mindFragmentViewModel.deleteFragment(
                                            auth.currentUserOrNull()?.id.toString(), entry.id
                                        )
                                    }
                                ) {
                                    EntryRow(
                                        entry,
                                        showDay = newDay,
                                        today = today,
                                        onClick = { onFragmentClick(entry.id) },
                                        modifier = Modifier.background(MaterialTheme.colorScheme.background),
                                        query = query,
                                        monthShown = true
                                    )
                                }
                            }
                        }
                    }
                },
                snackbarHost = { SnackbarHost(snackbarHostState) },
                floatingActionButton = {
                    FloatingActionButton(
                        onClick = { onCreateFragmentClick() },
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.add_fill),
                            contentDescription = "New fragment"
                        )
                    }
                }
            )
        }

        else -> {}
    }
}

@Composable
private fun MonthHeading(day: LocalDate?, today: LocalDate) {
    val text = day?.format(DateTimeFormatter.ofPattern(if (day.year == today.year) "MMMM" else "MMMM yyyy"))
        ?: "No date"
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 4.dp)
    )
}

@Composable
private fun SwipeToDelete(onDelete: () -> Unit, content: @Composable RowScope.() -> Unit) {
    val currentOnDelete by rememberUpdatedState(onDelete)
    val state = rememberSwipeToDismissBoxState(
        confirmValueChange = {
            if (it == SwipeToDismissBoxValue.EndToStart) currentOnDelete()
            // Never settles as dismissed, so that Undo shows the row again.
            false
        }
    )
    SwipeToDismissBox(
        state = state,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Icon(
                    painter = painterResource(R.drawable.delete_bin_6_line),
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(22.dp)
                )
            }
        },
        content = content
    )
}
