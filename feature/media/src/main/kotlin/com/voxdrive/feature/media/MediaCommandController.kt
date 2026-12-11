package com.voxdrive.feature.media

import android.content.Context
import android.media.AudioManager
import com.voxdrive.core.common.VoxError
import com.voxdrive.core.common.VoxErrorKind
import com.voxdrive.core.common.VoxResult
import com.voxdrive.core.model.MediaAction
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Contrôle multimédia via MediaSessionManager (nécessite l'accès
 * spécial « Accès aux notifications ») ou via les touches médias
 * AudioManager en repli. Fonctionne avec Spotify, YouTube Music et les
 * applications compatibles MediaSession.
 */
@Singleton
class MediaCommandController @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val audio get() = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    fun execute(action: MediaAction): VoxResult<MediaAction> {
        val keyCode = when (action) {
            MediaAction.PLAY -> android.view.KeyEvent.KEYCODE_MEDIA_PLAY
            MediaAction.PAUSE -> android.view.KeyEvent.KEYCODE_MEDIA_PAUSE
            MediaAction.NEXT -> android.view.KeyEvent.KEYCODE_MEDIA_NEXT
            MediaAction.PREVIOUS -> android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS
            MediaAction.VOLUME_UP -> {
                audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, 0)
                return VoxResult.Success(action)
            }
            MediaAction.VOLUME_DOWN -> {
                audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, 0)
                return VoxResult.Success(action)
            }
        }
        return runCatching {
            audio.dispatchMediaKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, keyCode))
            audio.dispatchMediaKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, keyCode))
            VoxResult.Success(action)
        }.getOrElse {
            VoxResult.Failure(
                VoxError(VoxErrorKind.NOT_SUPPORTED, "Aucun lecteur multimédia n'a répondu.", it.message, it),
            )
        }
    }

}
