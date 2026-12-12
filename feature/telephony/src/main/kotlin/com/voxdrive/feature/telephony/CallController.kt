package com.voxdrive.feature.telephony

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.telecom.TelecomManager
import androidx.core.content.ContextCompat
import com.voxdrive.core.common.VoxError
import com.voxdrive.core.common.VoxErrorKind
import com.voxdrive.core.common.VoxResult
import com.voxdrive.core.permissions.PermissionChecker
import com.voxdrive.core.permissions.VoxPermission
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Contrôle des appels avec les API publiques Android :
 * - ACTION_CALL / ACTION_DIAL pour composer ;
 * - TelecomManager.placeCall pour le routage correct via le composeur ;
 * - VoxInCallService (voir app) pour décrocher, refuser, raccrocher lorsque
 *   l'application est téléphone par défaut (rôle ROLE_DIALER).
 *
 * Limites honnêtes : sans le rôle de téléphone par défaut, décrocher,
 * raccrocher ou refuser un appel entrant dépend de
 * Manifest.permission.ANSWER_PHONE_CALLS et de la version d'Android ;
 * le haut-parleur et la bascule d'appels ne sont garantis qu'avec ce rôle.
 */
@Singleton
class CallController @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    fun canPlaceDirectCall(): Boolean =
        PermissionChecker.isGranted(context, VoxPermission.PHONE)

    fun placeCall(number: String): VoxResult<Unit> {
        val callPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE)
        return if (callPermission == PackageManager.PERMISSION_GRANTED) {
            runCatching {
                val telecom = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
                if (Build.VERSION.SDK_INT >= 26) {
                    telecom.placeCall(Uri.parse("tel:" + Uri.encode(number)), null)
                } else {
                    context.startActivity(
                        Intent(Intent.ACTION_CALL, Uri.parse("tel:" + Uri.encode(number)))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
                VoxResult.Success(Unit)
            }.getOrElse {
                VoxResult.Failure(
                    VoxError(
                        VoxErrorKind.NOT_SUPPORTED,
                        "Je n'ai pas réussi à lancer l'appel.",
                        it.message,
                        it,
                    ),
                )
            }
        } else {
            context.startActivity(
                Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(number)))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
            VoxResult.Failure(
                VoxError(
                    VoxErrorKind.PERMISSION_DENIED,
                    "J'ai préparé l'appel à l'écran. Pour que je l'appelle directement, accordez la permission Téléphone.",
                    "CALL_PHONE not granted",
                ),
            )
        }
    }

    fun isDefaultDialer(): Boolean {
        val roleManager = context.getSystemService(Context.ROLE_SERVICE) as? android.app.role.RoleManager
        return if (Build.VERSION.SDK_INT >= 29 && roleManager != null) {
            roleManager.isRoleHeld(android.app.role.RoleManager.ROLE_DIALER)
        } else {
            false
        }
    }

    fun canRequestDialerRole(): Boolean {
        val roleManager = context.getSystemService(Context.ROLE_SERVICE) as? android.app.role.RoleManager
        return Build.VERSION.SDK_INT >= 29 && roleManager != null &&
            roleManager.isRoleAvailable(android.app.role.RoleManager.ROLE_DIALER)
    }

    /**
     * Intent système de demande assistée du rôle de téléphone par défaut.
     * L'utilisateur confirme lui-même dans la fenêtre Android ; l'application
     * ne modifie jamais ce réglage sans son accord explicite.
     */
    fun createDialerRoleRequestIntent(): Intent? {
        val roleManager = context.getSystemService(Context.ROLE_SERVICE) as? android.app.role.RoleManager
        if (Build.VERSION.SDK_INT < 29 || roleManager == null) return null
        return if (roleManager.isRoleAvailable(android.app.role.RoleManager.ROLE_DIALER)) {
            roleManager.createRequestRoleIntent(android.app.role.RoleManager.ROLE_DIALER)
        } else {
            null
        }
    }

    fun canControlCalls(): Boolean = isDefaultDialer()
}
