package com.voxdrive.feature.telephony

import android.telecom.Call

/**
 * Références des appels en cours, alimentées par [VoxInCallService]
 * lorsque l'application est téléphone par défaut.
 */
object CallRegistry {
    @Volatile var ringingCall: Call? = null
    @Volatile var activeCall: Call? = null
    @Volatile var heldCall: Call? = null
    @Volatile var service: VoxInCallService? = null
}
