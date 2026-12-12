package com.voxdrive.feature.device

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.CalendarContract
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
 * Lecture des prochains rendez-vous via le fournisseur de calendrier Android
 * (CalendarContract.Instances). Lecture seule, locale, aucune donnée
 * transmise au cloud. Nécessite READ_CALENDAR accordée par l'utilisateur.
 */
@Singleton
class CalendarController @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    data class Appointment(
        val title: String,
        val location: String?,
        val startsAt: Long,
    )

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED

    fun nextAppointments(count: Int = 5): VoxResult<List<Appointment>> {
        if (!hasPermission()) {
            return VoxResult.Failure(
                VoxError(
                    VoxErrorKind.PERMISSION_DENIED,
                    "Pour lire vos rendez-vous, accordez l'accès au calendrier dans les réglages.",
                    "READ_CALENDAR not granted",
                    null,
                ),
            )
        }
        val now = System.currentTimeMillis()
        val uriBuilder = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(uriBuilder, now)
        ContentUris.appendId(uriBuilder, now + WEEK_MS)
        return runCatching {
            val appointments = mutableListOf<Appointment>()
            context.contentResolver.query(
                uriBuilder.build(),
                arrayOf(
                    CalendarContract.Instances.TITLE,
                    CalendarContract.Instances.EVENT_LOCATION,
                    CalendarContract.Instances.BEGIN,
                ),
                "${CalendarContract.Instances.ALL_DAY}=0",
                null,
                "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { cursor ->
                while (cursor.moveToNext() && appointments.size < count) {
                    appointments += Appointment(
                        title = cursor.getString(0) ?: "Sans titre",
                        location = cursor.getString(1)?.takeIf { it.isNotBlank() },
                        startsAt = cursor.getLong(2),
                    )
                }
            }
            if (appointments.isEmpty()) {
                VoxResult.Failure(
                    VoxError(VoxErrorKind.NOT_SUPPORTED, "Vous n'avez aucun rendez-vous à venir cette semaine.", null, null),
                )
            } else {
                VoxResult.Success(appointments)
            }
        }.getOrElse {
            VoxResult.Failure(
                VoxError(VoxErrorKind.NOT_SUPPORTED, "Lecture du calendrier impossible.", it.message, it),
            )
        }
    }

    fun nextWithLocation(): VoxResult<Appointment> {
        return when (val r = nextAppointments(count = 10)) {
            is VoxResult.Success -> {
                val withLocation = r.value.firstOrNull { it.location != null }
                if (withLocation != null) {
                    VoxResult.Success(withLocation)
                } else {
                    VoxResult.Failure(
                        VoxError(
                            VoxErrorKind.NOT_SUPPORTED,
                            "Aucun de vos prochains rendez-vous n'a d'adresse enregistrée.",
                            null,
                            null,
                        ),
                    )
                }
            }
            is VoxResult.Failure -> r
        }
    }

    fun spokenSummary(appointment: Appointment): String {
        val format = SimpleDateFormat("EEEE 'à' HH'h'mm", Locale.FRENCH)
        return "${appointment.title}, ${format.format(Date(appointment.startsAt))}"
    }

    fun geoUri(destination: String): Uri = Uri.parse("geo:0,0?q=${Uri.encode(destination)}")

    private companion object {
        const val WEEK_MS = 7L * 24 * 60 * 60 * 1000
    }
}
