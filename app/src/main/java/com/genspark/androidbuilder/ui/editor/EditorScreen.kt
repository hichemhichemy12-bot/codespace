package com.genspark.androidbuilder.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.genspark.androidbuilder.ui.components.ErrorState
import com.genspark.androidbuilder.ui.components.LoadingState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    owner: String,
    repo: String,
    branch: String,
    path: String,
    vm: EditorViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        val name = uri.lastPathSegment?.substringAfterLast('/') ?: "upload.bin"
        val targetPath = path.trimEnd('/') + "/uploads/" + name
        val tmp = java.io.File(context.cacheDir, "upload_" + System.currentTimeMillis())
        context.contentResolver.openInputStream(uri)?.use { input ->
            tmp.outputStream().use { input.copyTo(it) }
        }
        viewModelScopedUpload(vm, owner, repo, branch, targetPath, tmp, snackbar)
    }

    LaunchedEffect(owner, repo, branch, path) { vm.load(owner, repo, branch, path) }
    LaunchedEffect(state.error) { state.error?.let { snackbar.showSnackbar(it); vm.consumeError() } }
    LaunchedEffect(state.message) { state.message?.let { snackbar.showSnackbar(it); vm.consumeMessage() } }

    Scaffold(
        topBar = { TopAppBar(title = { Text(path) }) },
        snackbarHost = { SnackbarHost(snackbar) { Snackbar(snackbarData = it) } }
    ) { pad ->
        Column(
            modifier = Modifier.fillMaxSize().padding(pad).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when {
                state.loading -> LoadingState("Fetching $path …")
                state.error != null && state.content.isEmpty() ->
                    ErrorState(state.error!!, onRetry = { vm.load(owner, repo, branch, path) })
                else -> Column(modifier = Modifier.fillMaxSize()) {
                    OutlinedTextField(
                        value = state.content,
                        onValueChange = vm::onContentChange,
                        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        label = { Text("Editing: $path") },
                    )
                    Button(
                        onClick = {
                            vm.commit(owner, repo, branch, path, "Edit $path via Android Builder")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.inProgress,
                    ) { Icon(Icons.Default.Save, contentDescription = null); Text(" Commit") }
                    LinearProgressIndicator(
                        progress = { state.progress },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/**
 * The ViewModel is created via Hilt and shadowed by `vm` parameter, so to
 * ask the VM to upload we have to invoke it from this Composable scope.
 */
private fun viewModelScopedUpload(
    vm: EditorViewModel,
    owner: String,
    repo: String,
    branch: String,
    path: String,
    file: java.io.File,
    @Suppress("UNUSED_PARAMETER") snackbar: SnackbarHostState,
) {
    vm.uploadLocalFile(owner, repo, branch, path, file, "Upload ${file.name} via Android Builder")
}
