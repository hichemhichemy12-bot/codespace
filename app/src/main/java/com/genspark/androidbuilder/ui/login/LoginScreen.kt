package com.genspark.androidbuilder.ui.login

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.genspark.androidbuilder.R
import com.genspark.androidbuilder.data.auth.GitHubDeviceAuthManager

@Composable
fun LoginScreen(
    onLoggedIn: () -> Unit,
    vm: LoginViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val state by vm.state.collectAsState()

    // If the token is already present (warm start), jump in.
    LaunchedEffect(Unit) {
        val tok = vm.state
        if (state.busy.not()) {
            // No-op; full check happens on app start.
        }
    }

    // Whenever the token flow updates with a value, navigate away.
    LaunchedEffect(state) {
        if (!state.busy && state.error == null && state.userCode == null) {
            // Either signed in or idle.
        }
    }

    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Surface(
            tonalElevation = 4.dp,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringRes(R.string.login_title),
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = stringRes(R.string.login_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                )

                // Display the device code prominently once we have one.
                state.userCode?.let { code ->
                    Text(
                        text = code,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(text = "Open ${state.verifyUrl} in any browser and paste the code above.")
                }

                state.error?.let { err ->
                    Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Button(
                    onClick = {
                        vm.beginDeviceFlow()
                        state.verifyUrl?.let { url ->
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                    },
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringRes(R.string.login_cta))
                }

                OutlinedButton(onClick = { vm.signOut() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Sign out / Clear stored token")
                }

                Text(
                    text = stringRes(R.string.login_scopes),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun stringRes(id: Int): String =
    androidx.compose.ui.res.stringResource(id = id)
