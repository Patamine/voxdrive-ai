package com.voxdrive.feature.messaging

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import com.voxdrive.core.common.VoxError
import com.voxdrive.core.common.VoxErrorKind
import com.voxdrive.core.common.VoxResult
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

enum class SmsStage { PREPARED, TRANSMITTED, SENT, DELIVERED, FAILED }

/**
 * Envoi de SMS via SmsManager, uniquement avec la permission accordée et
 * après confirmation explicite. Les étapes sont distinctes : préparé,
 * transmis au système, envoyé, livré (lorsque le réseau le signale).
 */
@Singleton
class SmsController @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    fun canSendSms(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) ==
            PackageManager.PERMISSION_GRANTED

    fun send(number: String, message: String, onStage: (SmsStage) -> Unit): VoxResult<Unit> {
        if (!canSendSms()) {
            return VoxResult.Failure(
                VoxError(
                    VoxErrorKind.PERMISSION_DENIED,
                    "Je n'ai pas la permission d'envoyer des SMS. Je peux préparer le message à l'écran à la place.",
                    "SEND_SMS not granted",
                ),
            )
        }
        return runCatching {
            val smsManager = if (android.os.Build.VERSION.SDK_INT >= 31) {
                context.getSystemService(SmsManager::class.java)
            } else {
                @Suppress("DEPRECATION")
                SmsManager.getDefault()
            }
            onStage(SmsStage.PREPARED)
            val sentIntent = android.app.PendingIntent.getBroadcast(
                context,
                (number.hashCode() + message.hashCode()) and 0xFFFF,
                android.content.Intent(ACTION_SENT).setPackage(context.packageName),
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
            )
            val deliveredIntent = android.app.PendingIntent.getBroadcast(
                context,
                (number.hashCode() + message.hashCode() and 0xFFFF) + 1,
                android.content.Intent(ACTION_DELIVERED).setPackage(context.packageName),
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
            )
            smsManager.sendTextMessage(number, null, message, sentIntent, deliveredIntent)
            onStage(SmsStage.TRANSMITTED)
            VoxResult.Success(Unit)
        }.getOrElse {
            VoxResult.Failure(
                VoxError(
                    VoxErrorKind.NOT_SUPPORTED,
                    "L'envoi du SMS a échoué.",
                    it.message,
                    it,
                ),
            )
        }
    }

    fun prepareIntent(number: String, message: String): android.content.Intent =
        android.content.Intent(android.content.Intent.ACTION_SENDTO, android.net.Uri.parse("smsto:$number")).apply {
            putExtra("sms_body", message)
            addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    companion object {
        const val ACTION_SENT = "com.voxdrive.feature.messaging.SMS_SENT"
        const val ACTION_DELIVERED = "com.voxdrive.feature.messaging.SMS_DELIVERED"
    }
}
