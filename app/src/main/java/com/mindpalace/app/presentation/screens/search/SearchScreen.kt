package com.mindpalace.app.presentation.screens.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.mindpalace.app.R
import com.mindpalace.app.core.highlightQueryInTitle
import com.mindpalace.app.domain.search.HitType
import com.mindpalace.app.domain.search.searchDocuments
import com.mindpalace.app.presentation.components.ErrorState
import com.mindpalace.app.presentation.components.LoadingScreen
import com.mindpalace.app.presentation.components.LocalBottomBarSpace

@Composable
fun SearchScreen(
    onOpenNote: (String) -> Unit,
    onOpenBlog: (String) -> Unit,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) { viewModel.load() }

    when (val current = state) {
        SearchState.Loading -> LoadingScreen()

        SearchState.Failed -> ErrorState(
            message = "Could not load your notes and blogs. Check your connection.",
            onRetry = viewModel::load
        )

        is SearchState.Ready -> {
            val hits = remember(query, current) {
                searchDocuments(query, current.notes, current.blogs)
            }
            Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    shape = RoundedCornerShape(15.dp),
                    placeholder = { Text("Search for notes or blogs") },
                    trailingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.search_line),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                )
                if (hits.isEmpty()) {
                    Box(
                        Modifier.fillMaxSize().padding(bottom = LocalBottomBarSpace.current),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (query.isBlank()) "Type to search your notes and all blogs"
                            else "No results",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(bottom = LocalBottomBarSpace.current)) {
                        items(hits, key = { it.type.name + it.id }) { hit ->
                            ListItem(
                                headlineContent = {
                                    Text(highlightQueryInTitle(hit.title, query.trim()))
                                },
                                supportingContent = { Text(hit.detail) },
                                modifier = Modifier.clickable {
                                    if (hit.type == HitType.NOTE) onOpenNote(hit.id)
                                    else onOpenBlog(hit.id)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
