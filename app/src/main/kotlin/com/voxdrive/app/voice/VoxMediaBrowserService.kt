package com.voxdrive.app.voice

import android.os.Bundle
import android.support.v4.media.MediaBrowserCompat
import android.support.v4.media.MediaDescriptionCompat
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.media.MediaBrowserServiceCompat
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import javax.inject.Inject

/**
 * MediaBrowserService complet pour Android Auto et les clients multimédia
 * compatibles. L'arborescence expose les fonctions vocales de l'assistant ;
 * toute demande (« play from search ») passe par le même pipeline que la voix :
 * NLU → moteur de sécurité → IntentRouter → synthèse. Aucune action directe
 * non validée n'est exécutée depuis l'écran du véhicule.
 */
@AndroidEntryPoint
class VoxMediaBrowserService : MediaBrowserServiceCompat() {

    @Inject
    lateinit var orchestrator: VoiceOrchestrator

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private lateinit var mediaSession: MediaSessionCompat

    override fun onCreate() {
        super.onCreate()
        mediaSession = MediaSessionCompat(this, SESSION_TAG).apply {
            setCallback(VoxSessionCallback())
            setPlaybackState(
                PlaybackStateCompat.Builder()
                    .setActions(
                        PlaybackStateCompat.ACTION_PLAY or
                            PlaybackStateCompat.ACTION_PAUSE or
                            PlaybackStateCompat.ACTION_PLAY_PAUSE or
                            PlaybackStateCompat.ACTION_STOP,
                    )
                    .setState(PlaybackStateCompat.STATE_PAUSED, 0L, 0f)
                    .build(),
            )
            setMetadata(
                MediaMetadataCompat.Builder()
                    .putString(MediaMetadataCompat.METADATA_KEY_TITLE, "VoxDrive AI")
                    .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, "Assistant vocal")
                    .build(),
            )
        }
        sessionToken = mediaSession.sessionToken
    }

    override fun onGetRoot(clientPackageName: String, clientUid: Int, rootHints: Bundle?): BrowserRoot? {
        val allowed = clientPackageName == packageName ||
            clientPackageName in AUTO_PACKAGES ||
            clientPackageName.startsWith("com.android.") ||
            clientPackageName.startsWith("com.google.android.")
        return if (allowed) BrowserRoot(ROOT_ID, null) else null
    }

    override fun onLoadChildren(parentId: String, result: Result<MutableList<MediaBrowserCompat.MediaItem>>) {
        if (parentId != ROOT_ID) {
            result.sendResult(null)
            return
        }
        result.sendResult(
            mutableListOf(
                browsableItem(MEDIA_ID_ASSISTANT, "Activer l'assistant", "« Je vous écoute » — dictez votre demande"),
                browsableItem(MEDIA_ID_MESSAGES, "Lire mes messages", "Lecture vocale des messages récents"),
                browsableItem(MEDIA_ID_DRIVING, "Activer le mode conduite", "Réponses courtes, moins de distractions"),
            ),
        )
    }

    private fun browsableItem(mediaId: String, title: String, subtitle: String): MediaBrowserCompat.MediaItem =
        MediaBrowserCompat.MediaItem(
            MediaDescriptionCompat.Builder()
                .setMediaId(mediaId)
                .setTitle(title)
                .setSubtitle(subtitle)
                .build(),
            MediaBrowserCompat.MediaItem.FLAG_PLAYABLE,
        )

    private fun setPlaying(playing: Boolean) {
        mediaSession.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(
                    PlaybackStateCompat.ACTION_PLAY or
                        PlaybackStateCompat.ACTION_PAUSE or
                        PlaybackStateCompat.ACTION_PLAY_PAUSE or
                        PlaybackStateCompat.ACTION_STOP,
                )
                .setState(
                    if (playing) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED,
                    0L,
                    0f,
                )
                .build(),
        )
    }

    private fun runUtterance(utterance: String) {
        orchestrator.handleUtterance(utterance, serviceScope)
    }

    private inner class VoxSessionCallback : MediaSessionCompat.Callback() {
        override fun onPlay() {
            runUtterance("aide")
            setPlaying(true)
        }

        override fun onPlayFromSearch(query: String?, extras: Bundle?) {
            val spoken = query?.trim().orEmpty()
            if (spoken.isEmpty()) {
                orchestrator.startListening()
            } else {
                runUtterance(spoken)
            }
            setPlaying(true)
        }

        override fun onPause() {
            orchestrator.stopEverything()
            setPlaying(false)
        }

        override fun onStop() {
            orchestrator.stopEverything()
            setPlaying(false)
        }
    }

    override fun onDestroy() {
        mediaSession.release()
        serviceScope.cancel()
        super.onDestroy()
    }

    private companion object {
        const val SESSION_TAG = "VoxDriveAssistant"
        const val ROOT_ID = "vox_root"
        const val MEDIA_ID_ASSISTANT = "assistant"
        const val MEDIA_ID_MESSAGES = "messages"
        const val MEDIA_ID_DRIVING = "driving"

        val AUTO_PACKAGES = setOf(
            "com.google.android.projection.gearhead",
            "com.google.android.autosimulator",
            "com.google.android.carassistant",
            "com.android.systemui",
        )
    }
}
