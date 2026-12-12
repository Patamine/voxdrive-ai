package com.voxdrive.app.ui

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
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

@Composable
fun DiagnosticScreen(viewModel: DashboardViewModel = hiltViewModel()) {
    val capabilities by viewModel.capabilities.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(Unit) { viewModel.refreshCapabilities() }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { viewModel.refreshCapabilities() }

    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { viewModel.refreshCapabilities() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Diagnostic des fonctionnalités", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Chaque fonctionnalité est indiquée honnêtement selon les API disponibles sur ce téléphone et les permissions accordées.",
            style = MaterialTheme.typography.bodyLarge,
        )

        val report = capabilities
        if (report != null) {
            CapabilityRow("Reconnaissance vocale", report.speechRecognitionAvailable)
            CapabilityRow("Reconnaissance embarquée (hors connexion)", report.onDeviceRecognitionAvailable)
            CapabilityRow("Synthèse vocale", report.ttsAvailable)
            CapabilityRow("Peut être téléphone par défaut", report.canBeDefaultDialer)
            CapabilityRow("Téléphone par défaut actuel", report.isDefaultDialer)
            CapabilityRow("Accès aux notifications", report.notificationListenerGranted)
        }

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Permissions", style = MaterialTheme.typography.titleLarge)
                report?.grantedPermissions?.forEach { status ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(status.permission.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Text(
                            if (status.granted) "Accordée" else "Refusée",
                            color = if (status.granted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                        )
                    }
                    Text(status.explanation, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }

        Button(
            onClick = {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.RECORD_AUDIO,
                        Manifest.permission.READ_CONTACTS,
                        Manifest.permission.CALL_PHONE,
                        Manifest.permission.SEND_SMS,
                        Manifest.permission.POST_NOTIFICATIONS,
                        Manifest.permission.READ_CALENDAR,
                    ),
                )
            },
        ) {
            Text("Demander les permissions")
        }
        Button(
            onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
        ) {
            Text("Accès aux notifications (lecture des messages)")
        }
        Button(
            onClick = { context.startActivity(Intent(android.provider.Settings.ACTION_VOICE_INPUT_SETTINGS)) },
        ) {
            Text("Assistant vocal par défaut (rôle système)")
        }
        Button(
            onClick = { context.startActivity(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
        ) {
            Text("Navigation vocale (service d'accessibilité)")
        }
        if (report?.isDefaultDialer == false) {
            Button(
                enabled = report.canBeDefaultDialer && viewModel.dialerRoleRequestIntent() != null,
                onClick = {
                    viewModel.dialerRoleRequestIntent()?.let { roleLauncher.launch(it) }
                },
            ) {
                Text("Définir comme téléphone par défaut (décrocher, raccrocher, fusionner)")
            }
        }
    }
}

@Composable
private fun CapabilityRow(label: String, value: Boolean) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(
                if (value) "Disponible" else "Indisponible",
                color = if (value) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
            )
        }
    }
}
