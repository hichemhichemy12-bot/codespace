package com.genspark.androidbuilder.ui.creator

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.genspark.androidbuilder.R
import com.genspark.androidbuilder.domain.model.ProjectTemplate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatorScreen(
    onCreated: () -> Unit,
    onExport: () -> Unit,
    vm: CreatorViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsState()

    LaunchedEffect(state.done) { if (state.done) { onCreated(); onExport() } }

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringRes(R.string.creator_title)) }) }
    ) { pad ->
        Column(
            modifier = Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(value = state.name, onValueChange = vm::setName, label = { Text("Project name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = state.packageName, onValueChange = vm::setPackage, label = { Text("Package (com.example.app)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = state.description, onValueChange = vm::setDescription, label = { Text("Description (optional)") }, modifier = Modifier.fillMaxWidth())

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Template", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ProjectTemplate.values().forEach { tmpl ->
                            AssistChip(
                                onClick = { vm.setTemplate(tmpl) },
                                label = { Text(tmpl.display) },
                            )
                        }
                    }
                    Text(state.template.description, style = MaterialTheme.typography.bodySmall)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("minSdk: ${state.minSdk}")
                Text("targetSdk: ${state.targetSdk}")
            }
            // Simplified integer fields — adjust via two buttons.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { vm.setMinSdk(state.minSdk - 1) }) { Text("- minSdk") }
                Button(onClick = { vm.setMinSdk(state.minSdk + 1) }) { Text("+ minSdk") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { vm.setTargetSdk(state.targetSdk - 1) }) { Text("- targetSdk") }
                Button(onClick = { vm.setTargetSdk(state.targetSdk + 1) }) { Text("+ targetSdk") }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = state.pushToGitHub, onCheckedChange = vm::setPush)
                Text("Push commit to GitHub", modifier = Modifier.padding(start = 8.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = state.createCodespace, onCheckedChange = vm::setCreateCodespace)
                Text("Open a Codespace afterwards", modifier = Modifier.padding(start = 8.dp))
            }

            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            Button(onClick = vm::create, enabled = !state.busy, modifier = Modifier.fillMaxWidth()) {
                Text(if (state.busy) "Building…" else "Create project")
            }
        }
    }
}

@Composable
private fun stringRes(id: Int): String = androidx.compose.ui.res.stringResource(id = id)
