# Maquettes des principaux écrans

Direction artistique : fond bleu nuit `#0A1428`, accents bleu électrique
`#2E7BFF` et turquoise `#22D3EE`, Material 3, contrastes élevés,
mode clair/sombre.

## 1. Accueil (tableau de bord)

```
┌──────────────────────────────────────┐
│                                      │
│            VoxDrive AI               │
│         « En veille »                │   ← état en turquoise
│                                      │
│             ╭──────╮                 │
│             │  🎤  │                 │   ← bouton central 96 dp
│             ╰──────╯                 │   ← onde sonore animée si écoute
│                                      │
│ ┌──────────────────────────────────┐ │
│ │ Vous avez dit :                  │ │   ← carte transcription
│ │ « appelle maman »                │ │
│ └──────────────────────────────────┘ │
│ ┌──────────────────────────────────┐ │
│ │ VoxDrive :                       │ │   ← carte réponse
│ │ « J'appelle maman sur son mobile»│ │
│ └──────────────────────────────────┘ │
│ ┌──────────────────────────────────┐ │
│ │ Mode conduite            [ON/OFF]│ │
│ └──────────────────────────────────┘ │
│  [Accueil] [Diagnostic] [Réglages]   │   ← barre inférieure
└──────────────────────────────────────┘
```

États affichés : En veille · Je vous écoute · Analyse en cours ·
Confirmation requise · Action en cours · Action terminée · Action indisponible.

## 2. Diagnostic

Liste de capacités avec badges vert/rouge : reconnaissance vocale,
reconnaissance embarquée, synthèse vocale, rôle téléphone par défaut,
accès notifications. Puis tableau des permissions avec explication de
chacune et boutons d'ouverture des réglages système.

## 3. Réglages

Cartes empilées : Mot-clé (mémorisé, moteur à venir) · Vitesse de la voix
(slider 0.5×–2×) · Mode conduite + texte de réponse automatique ·
Confidentialité (historique, consentement IA distante).

## 4. Confirmation vocale (flux)

L'assistant prononce : « Envoyer SMS à Sophie : "j'arrive dans 15 minutes".
Est-ce que je le fais ? » — l'écran passe à l'état « Confirmation requise ».
Réponses acceptées : Oui / Non / Annule.
