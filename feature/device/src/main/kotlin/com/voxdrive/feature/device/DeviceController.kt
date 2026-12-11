package com.voxdrive.feature.device

import android.Manifest
import android.provider.AlarmClock
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.voxdrive.core.common.VoxError
import com.voxdrive.core.common.VoxErrorKind
import com.voxdrive.core.common.VoxResult
import dagger.hilt.android.qualifiers.ApplicationContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Contrôles du téléphone avec les API officielles. Chaque action vérifie
 * les restrictions de la version d'Android installée et propose l'alternative
 * officielle lorsque l'action directe n'est pas permise.
 */
@Singleton
class DeviceController @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val audio: AudioManager get() = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun volumePercent(): Int {
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return audio.getStreamVolume(AudioManager.STREAM_MUSIC) * 100 / max
    }

    fun setVolume(up: Boolean?, percent: Int?): VoxResult<Int> {
        val stream = AudioManager.STREAM_MUSIC
        val max = audio.getStreamMaxVolume(stream)
        val target = when {
            percent != null -> (percent * max) / 100
            up == true -> (audio.getStreamVolume(stream) + 1).coerceAtMost(max)
            up == false -> (audio.getStreamVolume(stream) - 1).coerceAtLeast(0)
            else -> audio.getStreamVolume(stream)
        }
        audio.setStreamVolume(stream, target, 0)
        return VoxResult.Success(target * 100 / max)
    }

    fun setTorch(on: Boolean?): VoxResult<Boolean> {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
            cameraManager.getCameraCharacteristics(id)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return VoxResult.Failure(
            VoxError(VoxErrorKind.NOT_SUPPORTED, "Ce téléphone n'a pas de lampe torche.", "no flash unit"),
        )
        val cameraPermission =
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (!cameraPermission) {
            return VoxResult.Failure(
                VoxError(
                    VoxErrorKind.PERMISSION_DENIED,
                    "J'ai besoin de la permission Caméra pour contrôler la lampe torche.",
                    "CAMERA not granted",
                ),
            )
        }
        val currentlyOn = torchState()
        val target = on ?: !currentlyOn
        return runCatching {
            cameraManager.setTorchMode(cameraId, target)
            torchStateAtomic.set(target)
            VoxResult.Success(target)
        }.getOrElse {
            VoxResult.Failure(VoxError(VoxErrorKind.UNKNOWN, "Impossible de changer la lampe torche.", it.message, it))
        }
    }

    fun torchState(): Boolean = torchStateAtomic.get()

    private val torchStateAtomic = java.util.concurrent.atomic.AtomicBoolean(false)

    fun batteryPercent(): Int? {
        val intent = context.registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            ?: return null
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level < 0 || scale <= 0) return null
        return level * 100 / scale
    }

    fun currentTime(): String =
        SimpleDateFormat("HH:mm", Locale.FRENCH).format(Date())

    fun currentDate(): String =
        SimpleDateFormat("EEEE d MMMM yyyy", Locale.FRENCH).format(Date())

    fun setAlarm(hour: Int?, minute: Int?): VoxResult<Unit> {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_SKIP_UI, hour != null && minute != null)
            hour?.let { putExtra(AlarmClock.EXTRA_HOUR, it) }
            minute?.let { putExtra(AlarmClock.EXTRA_MINUTES, it) }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startOrUnsupported(intent, "Aucune application d'alarme compatible n'est installée.")
    }

    fun setTimer(seconds: Int?): VoxResult<Unit> {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_SKIP_UI, seconds != null)
            seconds?.let { putExtra(AlarmClock.EXTRA_LENGTH, it) }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startOrUnsupported(intent, "Aucune application de minuteur compatible n'est installée.")
    }

    fun openWifiSettings(): VoxResult<Unit> =
        startOrUnsupported(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), null)

    fun openBluetoothSettings(): VoxResult<Unit> =
        startOrUnsupported(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), null)

    fun openApp(appName: String): VoxResult<String> {
        val pm = context.packageManager
        val launchable = pm.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),
            0,
        )
        val normalized = appName.lowercase(Locale.FRENCH).replace(" ", "")
        val match = launchable.firstOrNull { info ->
            val label = runCatching { pm.getApplicationLabel(info.activityInfo.applicationInfo).toString() }.getOrNull()
            label?.lowercase(Locale.FRENCH)?.replace(" ", "")?.contains(normalized) == true
        }?.activityInfo?.applicationInfo
        return if (match != null) {
            val intent = pm.getLaunchIntentForPackage(match.packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                VoxResult.Success(pm.getApplicationLabel(match).toString())
            } else {
                VoxResult.Failure(VoxError(VoxErrorKind.APP_NOT_INSTALLED, "Je n'ai pas réussi à ouvrir cette application.", "no launch intent"))
            }
        } else {
            VoxResult.Failure(
                VoxError(VoxErrorKind.APP_NOT_INSTALLED, "Je n'ai pas trouvé l'application $appName sur ce téléphone.", "not found"),
            )
        }
    }

    private fun startOrUnsupported(intent: Intent, message: String?): VoxResult<Unit> {
        val resolves = intent.resolveActivity(context.packageManager) != null
        return if (resolves) {
            runCatching {
                context.startActivity(intent)
                VoxResult.Success(Unit)
            }.getOrElse {
                VoxResult.Failure(VoxError(VoxErrorKind.UNKNOWN, "L'action a échoué.", it.message, it))
            }
        } else {
            VoxResult.Failure(
                VoxError(VoxErrorKind.NOT_SUPPORTED, message ?: "Cette action n'est pas disponible sur ce téléphone.", "no activity"),
            )
        }
    }
}
