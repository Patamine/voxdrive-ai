package com.voxdrive.feature.messaging

import android.service.notification.StatusBarNotification

/** Dernières notifications capturées, pour la lecture et la réponse vocale. */
object NotificationRegistry {
    @Volatile var lastReplyable: StatusBarNotification? = null

    @Volatile var lastMessageText: String? = null
}
