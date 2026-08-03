package com.genspark.androidbuilder.ui.export

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.genspark.androidbuilder.ui.components.ProgressOverlay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportScreen() {
    val context = LocalContext.current
    var archivePath by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableStateOf(0f) }
    var busy by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Export project") }) }
    ) { pad ->
        Column(
            modifier = Modifier.fillMaxSize().padding(pad).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "The latest project you created is ready as a ZIP file in the app's cache. " +
                    "Tap Share to send it to Android Studio or any file receiver."
            )
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            Button(
                onClick = {
                    busy = true
                    // Reuse the most recent zip produced by CreatorViewModel.
                    val exports = java.io.File(context.cacheDir, "exports")
                    val last = exports.listFiles()?.sortedByDescending { it.lastModified() }?.firstOrNull()
                    archivePath = last?.absolutePath
                    progress = if (last != null) 1f else 0f
                    busy = false
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
            ) { Text("Locate archive") }
            Button(
                onClick = {
                    val file = archivePath?.let { java.io.File(it) } ?: return@Button
                    val uri = FileProvider.getUriForFile(
                        context,
                        context.packageName + ".fileprovider",
                        file,
                    )
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "application/zip"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(send, "Share ZIP").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                },
                enabled = archivePath != null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Share ZIP") }

            archivePath?.let { Text("Archive: $it", style = MaterialTheme.typography.bodySmall) }
        }

        if (busy) {
            ProgressOverlay(title = "Building archive…", progress = progress, bytes = "")
        }
    }
}
