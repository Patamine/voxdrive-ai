package com.voxdrive.core.permissions

import android.content.Context
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.telecom.TelecomManager
import android.app.role.RoleManager
import android.os.Build

data class CapabilityReport(
    val speechRecognitionAvailable: Boolean,
    val onDeviceRecognitionAvailable: Boolean,
    val ttsAvailable: Boolean,
    val canBeDefaultDialer: Boolean,
    val isDefaultDialer: Boolean,
    val notificationListenerGranted: Boolean,
    val grantedPermissions: List<PermissionStatus>,
)

object CapabilityInspector {

    fun inspect(context: Context): CapabilityReport {
        val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
        val roleManager = context.getSystemService(Context.ROLE_SERVICE) as? RoleManager
        val isDialer = if (Build.VERSION.SDK_INT >= 29 && roleManager != null) {
            roleManager.isRoleHeld(RoleManager.ROLE_DIALER)
        } else {
            telecom?.defaultDialerPackage == context.packageName
        }
        return CapabilityReport(
            speechRecognitionAvailable = SpeechRecognizer.isRecognitionAvailable(context),
            onDeviceRecognitionAvailable = try {
                @Suppress("DEPRECATION")
                SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
            } catch (e: Throwable) {
                false
            },
            ttsAvailable = hasTtsEngine(context),
            canBeDefaultDialer = roleManager?.isRoleAvailable(RoleManager.ROLE_DIALER) ?: false,
            isDefaultDialer = isDialer,
            notificationListenerGranted =
                android.provider.Settings.Secure.getString(
                    context.contentResolver,
                    "enabled_notification_listeners",
                )?.contains(context.packageName) == true,
            grantedPermissions = PermissionChecker.all(context),
        )
    }

    private fun hasTtsEngine(context: Context): Boolean {
        val pm = context.packageManager
        return pm.getLaunchIntentForPackage("com.google.android.tts") != null ||
            pm.resolveActivity(
                android.content.Intent(TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE).setPackage("com.google.android.tts"),
                0,
            ) != null ||
            pm.queryIntentServices(
                android.content.Intent(TextToSpeech.Engine.INTENT_ACTION_TTS_SERVICE),
                0,
            ).isNotEmpty()
    }
}
