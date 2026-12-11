package com.voxdrive.core.model

enum class AssistantState(val label: String) {
    IDLE("En veille"),
    LISTENING("Je vous écoute"),
    PROCESSING("Analyse en cours"),
    AWAITING_CONFIRMATION("Confirmation requise"),
    ACTING("Action en cours"),
    DONE("Action terminée"),
    UNAVAILABLE("Action indisponible"),
}
