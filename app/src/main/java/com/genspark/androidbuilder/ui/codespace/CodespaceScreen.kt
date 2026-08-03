package com.genspark.androidbuilder.ui.codespace

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import android.content.Intent
import android.net.Uri
import com.genspark.androidbuilder.domain.model.EntryType
import com.genspark.androidbuilder.ui.components.ErrorState
import com.genspark.androidbuilder.ui.components.LoadingState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodespaceScreen(
    owner: String,
    repo: String,
    branch: String,
    onOpenFile: (String) -> Unit,
    vm: CodespaceViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val state by vm.state.collectAsState()

    LaunchedEffect(owner, repo, branch) { vm.load(owner, repo, branch) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("$owner/$repo @ $branch") }) }
    ) { pad ->
        Column(modifier = Modifier.fillMaxSize().padding(pad).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ElevatedButton(
                onClick = { vm.startCodespace(owner, repo, branch) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.openInProgress,
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null)
                Text(if (state.openInProgress) " Creating…" else " Start Codespace")
            }

            if (state.codespaces.isNotEmpty()) {
                Text("Codespaces (${state.codespaces.size})", style = MaterialTheme.typography.titleSmall)
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    items(state.codespaces, key = { it.id }) { cs ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(cs.repositoryFullName + " : " + cs.name, style = MaterialTheme.typography.bodyMedium)
                                Text("state: ${cs.state}", style = MaterialTheme.typography.labelSmall)
                                Row {
                                    IconButton(onClick = {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(cs.webUrl))
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }) { Icon(Icons.Default.OpenInBrowser, contentDescription = "Open in browser") }
                                    IconButton(onClick = { vm.stopCodespace(cs.name) }) {
                                        Icon(Icons.Default.Stop, contentDescription = "Stop")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            when {
                state.loading -> LoadingState("Listing files…")
                state.error != null -> ErrorState(state.error!!, onRetry = { vm.load(owner, repo, branch) })
                else -> {
                    Text("Files at root", style = MaterialTheme.typography.titleSmall)
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                        items(state.entries, key = { it.path }) { entry ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = entry.type == EntryType.FILE) {
                                        if (entry.type == EntryType.FILE) onOpenFile(entry.path)
                                    }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(entry.path, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        if (entry.type == EntryType.DIR) "directory" else "${entry.size} bytes",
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
}

@Composable
private fun Row(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    androidx.compose.foundation.layout.Row { content() }
}
