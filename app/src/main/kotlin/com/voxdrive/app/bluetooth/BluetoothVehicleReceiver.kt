package com.voxdrive.app.bluetooth

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.voxdrive.core.data.SettingsRepository
import com.voxdrive.feature.driving.DrivingModeManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Connexion automatique du mode conduite à la connexion d'un véhicule
 * Bluetooth enregistré. Respecte les permissions BLUETOOTH_CONNECT.
 */
@AndroidEntryPoint
class BluetoothVehicleReceiver : BroadcastReceiver() {

    @Inject
    lateinit var driving: DrivingModeManager

    @Inject
    lateinit var settings: SettingsRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            BluetoothDevice.ACTION_ACL_CONNECTED -> {
                val device = intent.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE) ?: return
                val canRead = ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                    PackageManager.PERMISSION_GRANTED
                val address = if (canRead) runCatching { device.address }.getOrNull() ?: return else return
                scope.launch {
                    val registered = settings.settings.first().registeredBluetoothDevices
                    if (address in registered) {
                        driving.setDriving(true)
                        driving.setVehicleStopped(true)
                    }
                }
            }
            BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                driving.setVehicleStopped(false)
                scope.launch {
                    val autoOff = settings.settings.first().drivingModeEnabled
                    if (!autoOff) driving.setDriving(false)
                }
            }
        }
    }
}
