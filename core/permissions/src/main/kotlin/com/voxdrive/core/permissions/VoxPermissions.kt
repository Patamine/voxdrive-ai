package com.voxdrive.core.permissions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

enum class VoxPermission(val manifestName: String, val explanation: String) {
    MICROPHONE(
        Manifest.permission.RECORD_AUDIO,
        "Nécessaire pour vous écouter. L'audio n'est jamais enregistré ni transmis sans votre consentement.",
    ),
    CONTACTS(
        Manifest.permission.READ_CONTACTS,
        "Nécessaire pour retrouver vos contacts quand vous dites « Appelle Paul ».",
    ),
    PHONE(
        Manifest.permission.CALL_PHONE,
        "Nécessaire pour passer des appels sans toucher l'écran.",
    ),
    SMS(
        Manifest.permission.SEND_SMS,
        "Nécessaire pour envoyer des SMS dictés, toujours après votre confirmation.",
    ),
    NOTIFICATIONS(
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.POST_NOTIFICATIONS else "",
        "Nécessaire pour afficher la notification d'activation de l'assistant.",
    ),
    CALENDAR(
        Manifest.permission.READ_CALENDAR,
        "Nécessaire pour lire vos prochains rendez-vous et lancer la navigation vers le prochain. Jamais transmis au cloud.",
    ),
    BLUETOOTH(
        if (Build.VERSION.SDK_INT >= 31) Manifest.permission.BLUETOOTH_CONNECT else "",
        "Nécessaire pour détecter la connexion à votre voiture et activer le mode conduite.",
    ),
}

data class PermissionStatus(
    val permission: VoxPermission,
    val granted: Boolean,
    val explanation: String,
)

object PermissionChecker {
    fun isGranted(context: Context, permission: VoxPermission): Boolean {
        if (permission.manifestName.isEmpty()) return true
        return ContextCompat.checkSelfPermission(context, permission.manifestName) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun status(context: Context, permission: VoxPermission): PermissionStatus =
        PermissionStatus(permission, isGranted(context, permission), permission.explanation)

    fun all(context: Context): List<PermissionStatus> =
        VoxPermission.entries.map { status(context, it) }
}
