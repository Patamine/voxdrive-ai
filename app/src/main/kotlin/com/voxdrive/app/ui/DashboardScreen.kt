package com.voxdrive.app.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.voxdrive.core.designsystem.MicButton
import com.voxdrive.core.model.AssistantState

@Composable
fun DashboardScreen(viewModel: DashboardViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    val transcript by viewModel.transcript.collectAsState()
    val response by viewModel.response.collectAsState()
    val settings by viewModel.settings.collectAsState()

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) viewModel.listen()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = "VoxDrive AI",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = state.label,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.secondary,
        )
        Spacer(Modifier.height(16.dp))
        MicButton(
            listening = state == AssistantState.LISTENING,
            enabled = true,
            onClick = {
                if (viewModel.micGranted()) {
                    viewModel.listen()
                } else {
                    micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
        )
        Spacer(Modifier.height(16.dp))
        if (transcript.isNotBlank()) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("Vous avez dit :", style = MaterialTheme.typography.labelLarge)
                    Text(transcript, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        if (response.isNotBlank()) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("VoxDrive :", style = MaterialTheme.typography.labelLarge)
                    Text(response, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Mode conduite", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Interface 100 % vocale, notifications filtrées, réponses courtes. " +
                        "Le mode conduite ne remplace pas votre attention : restez concentré sur la route.",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Switch(
                    checked = settings.drivingModeEnabled,
                    onCheckedChange = { viewModel.setDriving(it) },
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
