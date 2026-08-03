package com.genspark.androidbuilder.ui.repos

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.genspark.androidbuilder.R
import com.genspark.androidbuilder.ui.components.ErrorState
import com.genspark.androidbuilder.ui.components.LoadingState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReposScreen(
    onOpenCreator: () -> Unit,
    onOpenRepo: (owner: String, repo: String, branch: String) -> Unit,
    vm: ReposViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringRes(R.string.repos_title)) },
                actions = {
                    IconButton(onClick = vm::reload) {
                        Icon(Icons.Default.Refresh, contentDescription = stringRes(R.string.repos_refresh))
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onOpenCreator,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New project") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.user != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = state.user!!.avatarUrl,
                        contentDescription = null,
                        modifier = Modifier.size(36.dp).clip(CircleShape),
                    )
                    Column(modifier = Modifier.padding(start = 12.dp)) {
                        Text(state.user!!.name ?: state.user!!.login, style = MaterialTheme.typography.titleMedium)
                        Text(state.user!!.email ?: "@${state.user!!.login}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            OutlinedTextField(
                value = state.query,
                onValueChange = vm::setQuery,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringRes(R.string.repos_search_hint)) },
                singleLine = true,
            )

            when {
                state.loading -> LoadingState("Loading your repositories…")
                state.error != null -> ErrorState(state.error!!, onRetry = vm::reload)
                vm.filtered().isEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(stringRes(R.string.repos_empty), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(vm.filtered(), key = { it.id }) { repo ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenRepo(repo.fullName.substringBefore("/"), repo.name, repo.defaultBranch) }
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(repo.fullName, style = MaterialTheme.typography.titleMedium)
                                Text(repo.description ?: "(no description)", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    if (repo.isPrivate) "• Private" else "• Public",
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun stringRes(id: Int): String = androidx.compose.ui.res.stringResource(id = id)
