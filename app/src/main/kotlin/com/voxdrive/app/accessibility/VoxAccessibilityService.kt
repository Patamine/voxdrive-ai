package com.voxdrive.app.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.view.accessibility.AccessibilityNodeInfo
import dagger.hilt.android.AndroidEntryPoint

/**
 * Service d'accessibilité encadré par la commande vocale explicite :
 * - une commande utilisateur = une action (lecture d'écran, appui sur un
 *   libellé, défilement) — jamais de suites d'actions planifiées par une IA ;
 * - exécuté uniquement à l'arrêt pour les interactions visuelles ;
 * - les champs sensibles (mots de passe) ne sont jamais lus ni saisis.
 * Conforme aux règles Google Play : l'utilisateur active ce service
 * lui-même dans les réglages d'accessibilité.
 */
@AndroidEntryPoint
class VoxAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: VoxAccessibilityService? = null
            private set

        fun readScreenText(): String? {
            val service = instance ?: return null
            val root = service.rootInActiveWindow ?: return null
            val labels = mutableListOf<String>()
            collectLabels(root, labels, depth = 0)
            return labels.distinct().take(15).joinToString(". ").ifEmpty { null }
        }

        private fun collectLabels(node: AccessibilityNodeInfo?, out: MutableList<String>, depth: Int) {
            if (node == null || depth > 12 || out.size >= 15) return
            node.text?.toString()?.takeIf { it.isNotBlank() }?.let { out.add(it) }
            node.contentDescription?.toString()?.takeIf { it.isNotBlank() }?.let { out.add(it) }
            for (i in 0 until node.childCount) {
                collectLabels(node.getChild(i), out, depth + 1)
            }
        }

        fun tapByLabel(label: String): Boolean {
            val service = instance ?: return false
            val root = service.rootInActiveWindow ?: return false
            val normalized = label.lowercase().trim()
            val target = findNode(root) { node ->
                val text = node.text?.toString()?.lowercase()
                val desc = node.contentDescription?.toString()?.lowercase()
                (text != null && (text == normalized || text.contains(normalized))) ||
                    (desc != null && (desc == normalized || desc.contains(normalized)))
            } ?: return false
            return target.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        }

        private fun findNode(
            node: AccessibilityNodeInfo?,
            predicate: (AccessibilityNodeInfo) -> Boolean,
        ): AccessibilityNodeInfo? {
            if (node == null) return null
            if (predicate(node)) return node
            for (i in 0 until node.childCount) {
                findNode(node.getChild(i), predicate)?.let { return it }
            }
            return null
        }

        fun scroll(down: Boolean): Boolean {
            val service = instance ?: return false
            val root = service.rootInActiveWindow ?: return false
            val scrollable = findNode(root) { it.isScrollable }
                ?: return false
            return scrollable.performAction(
                if (down) AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
                else AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD,
            )
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        setServiceInfo(
            AccessibilityServiceInfo().apply {
                eventTypes =
                    android.view.accessibility.AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                        android.view.accessibility.AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
                feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
                flags = AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS
                notificationTimeout = 100
            },
        )
    }

    override fun onAccessibilityEvent(event: android.view.accessibility.AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }
}
