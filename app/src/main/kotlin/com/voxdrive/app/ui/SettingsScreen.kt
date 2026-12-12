package com.voxdrive.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

@Composable
fun SettingsScreen(viewModel: DashboardViewModel = hiltViewModel()) {
    val settings by viewModel.settings.collectAsState()
    var wakeWord by remember { mutableStateOf(settings.wakeWord) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Réglages", style = MaterialTheme.typography.headlineMedium)

        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Mot-clé d'activation", style = MaterialTheme.typography.titleLarge)
                Text(
                    "La détection locale du mot-clé nécessite un moteur embarqué (Porcupine). " +
                        "En attendant, l'assistant s'active par la notification, le bouton ou le Bluetooth.",
                    style = MaterialTheme.typography.bodyLarge,
                )
                OutlinedTextField(
                    value = wakeWord,
                    onValueChange = { wakeWord = it },
                    label = { Text("Mot-clé (mémorisé)") },
                )
                TextButton(onClick = { viewModel.setWakeWordEnabled(!settings.wakeWordEnabled) }) {
                    Text(if (settings.wakeWordEnabled) "Mot-clé : activé (si moteur disponible)" else "Mot-clé : désactivé")
                }
            }
        }

        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Vitesse de la voix", style = MaterialTheme.typography.titleLarge)
                Slider(
                    value = settings.speechRate,
                    onValueChange = { viewModel.setSpeechRate(it) },
                    valueRange = 0.5f..2.0f,
                )
                Text("Vitesse : ${"%.1f".format(settings.speechRate)}x")
            }
        }

        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Commandes personnalisées", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Associez une phrase courte à une commande existante. Exemple : « papa » → « appelle papa ».",
                    style = MaterialTheme.typography.bodyLarge,
                )
                var newTrigger by remember { mutableStateOf("") }
                var newAction by remember { mutableStateOf("") }
                OutlinedTextField(value = newTrigger, onValueChange = { newTrigger = it }, label = { Text("Phrase déclencheuse") })
                OutlinedTextField(value = newAction, onValueChange = { newAction = it }, label = { Text("Commande associée") })
                TextButton(
                    onClick = {
                        viewModel.addCustomCommand(newTrigger, newAction)
                        newTrigger = ""
                        newAction = ""
                    },
                ) { Text("Ajouter") }
                settings.customCommands.forEach { (trigger, action) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("« $trigger » → $action", modifier = Modifier.weight(1f))
                        TextButton(onClick = { viewModel.removeCustomCommand(trigger) }) { Text("Supprimer") }
                    }
                }
            }
        }

        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Intelligence distante (optionnel)", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Désactivé par défaut. Si vous l'activez, seules les demandes que je ne comprends pas " +
                        "en local sont envoyées à un modèle distant (avec une clé que vous configurez). " +
                        "Vos contacts, messages et brouillons ne sont jamais transmis.",
                    style = MaterialTheme.typography.bodyLarge,
                )
                Switch(
                    checked = settings.cloudAiConsent,
                    onCheckedChange = { viewModel.setCloudAiConsent(it) },
                )
            }
        }

        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Mode conduite", style = MaterialTheme.typography.titleLarge)
                Text("Réponse automatique pendant la conduite :", style = MaterialTheme.typography.bodyLarge)
                Text(settings.autoReplyText, style = MaterialTheme.typography.bodyLarge)
                Switch(
                    checked = settings.autoReplyEnabled,
                    onCheckedChange = { viewModel.setAutoReply(it) },
                )
            }
        }

        Card {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Confidentialité", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Aucune conversation n'est enregistrée. Les contacts ne quittent jamais le téléphone. " +
                        "L'IA distante est désactivée par défaut et ne s'activera qu'avec votre consentement explicite.",
                    style = MaterialTheme.typography.bodyLarge,
                )
                TextButton(onClick = { viewModel.setWakeWordEnabled(settings.wakeWordEnabled) }) {
                    Text("Historique des commandes : désactivable dans les réglages avancés")
                }
            }
        }
    }
}
