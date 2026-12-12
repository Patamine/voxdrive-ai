package com.voxdrive.feature.messaging

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import com.voxdrive.core.common.VoxError
import com.voxdrive.core.common.VoxErrorKind
import com.voxdrive.core.common.VoxResult
import com.voxdrive.core.model.FileKind
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Partage vocal de fichiers via les mécanismes officiels Android :
 * MediaStore pour la recherche, ACTION_SEND pour le partage.
 * La position utilise ACTION_VIEW sur un URI geo:, ouvrant l'application
 * de cartographie de l'utilisateur. Aucun envoi direct n'est effectué :
 * l'application cible affiche toujours l'écran de validation.
 */
@Singleton
class SendFileController @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    fun latestMedia(kind: FileKind): VoxResult<Uri> {
        if (kind == FileKind.POSITION) {
            return VoxResult.Failure(
                VoxError(VoxErrorKind.NOT_SUPPORTED, "La position s'envoie via le partage direct.", null, null),
            )
        }
        val collection: Uri = when (kind) {
            FileKind.PHOTO -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            FileKind.DOCUMENT -> MediaStore.Downloads.EXTERNAL_CONTENT_URI
            else -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }
        return runCatching {
            context.contentResolver.query(
                collection,
                arrayOf(MediaStore.MediaColumns._ID),
                null,
                null,
                "${MediaStore.MediaColumns.DATE_ADDED} DESC",
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val id = cursor.getLong(0)
                    VoxResult.Success(Uri.withAppendedPath(collection, id.toString()))
                } else {
                    VoxResult.Failure(
                        VoxError(VoxErrorKind.NOT_SUPPORTED, "Je n'ai trouvé aucun ${kind.displayName} récent.", null, null),
                    )
                }
            } ?: VoxResult.Failure(
                VoxError(VoxErrorKind.NOT_SUPPORTED, "Je n'ai pas accès au stockage multimédia.", null, null),
            )
        }.getOrElse {
            VoxResult.Failure(
                VoxError(VoxErrorKind.NOT_SUPPORTED, "Recherche multimédia impossible.", it.message, it),
            )
        }
    }

    fun recentDocument(named: String?): VoxResult<Uri> {
        return runCatching {
            val selection = if (named.isNullOrBlank()) null else "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?"
            val args = named?.takeIf { it.isNotBlank() }?.let { arrayOf("%$it%") }
            context.contentResolver.query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                arrayOf(MediaStore.MediaColumns._ID),
                selection,
                args,
                "${MediaStore.MediaColumns.DATE_ADDED} DESC",
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    VoxResult.Success(Uri.withAppendedPath(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cursor.getLong(0).toString()))
                } else {
                    VoxResult.Failure(
                        VoxError(VoxErrorKind.NOT_SUPPORTED, "Aucun document trouvé pour « $named ».", null, null),
                    )
                }
            } ?: VoxResult.Failure(
                VoxError(VoxErrorKind.NOT_SUPPORTED, "Je n'ai pas accès au stockage.", null, null),
            )
        }.getOrElse {
            VoxResult.Failure(
                VoxError(VoxErrorKind.NOT_SUPPORTED, "Recherche de document impossible.", it.message, it),
            )
        }
    }

    fun buildShareIntent(uri: Uri, mime: String): Intent =
        Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

    fun buildLocationIntent(): Intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0"))

    fun spokenFor(kind: FileKind, recipient: String?): String =
        "Envoyer ${kind.displayName}${recipient?.let { " à $it" } ?: ""} ?"
}
