# Politique de confidentialité (projet — RGPD)

*Document projet à finaliser par l'éditeur avant publication.*

## 1. Données traitées

VoxDrive AI traite les données suivantes, **exclusivement sur l'appareil** :

| Donnée | Usage | Sortie de l'appareil |
|---|---|---|
| Audio du microphone | Reconnaissance vocale en temps réel | Non (moteur local ; si le moteur Google est sélectionné, voir §4) |
| Transcriptions vocales | Interprétation des commandes, écran d'accueil | Non |
| Contacts | Recherche « appelle Paul » | Non |
| SMS envoyés | Envoi après confirmation | Opérateur téléphonique (fonction SMS) |
| Notifications de messagerie | Lecture vocale, réponse | Non |
| Réglages (mot-clé, vitesse de voix, contacts prioritaires) | Personnalisation | Non |
| Historique des commandes (facultatif) | Écran Historique | Non, supprimable à tout moment |

## 2. Ce que nous ne faisons pas

- Aucune conversation enregistrée ou conservée sous forme audio.
- Aucune liste de contacts transmise à un serveur.
- Aucune publicité, aucun traceur, aucun SDK d'analyse.
- Aucune revente ni partage de données avec des tiers.

## 3. IA à distance (option)

Si — et seulement si — l'activate le traitement distant (« consentement
explicite » dans les réglages), certaines demandes non comprises localement
peuvent être envoyées à un service d'IA pour analyse. Ce service ne reçoit
que le texte de la demande, jamais les contacts ni les conversations.
Le consentement est révocable à tout moment et rétablit le mode 100 % local.

## 4. Services système tiers

La reconnaissance vocale et la synthèse vocale peuvent être fournies par le
service du système (Google). Lorsque la reconnaissance en ligne est utilisée
par ce service, ses propres règles de confidentialité s'appliquent. VoxDrive
demande en priorité la reconnaissance embarquée (`EXTRA_PREFER_OFFLINE`).

## 5. Droits des personnes

- Suppression : effacement de l'historique dans l'application ; désinstallation supprime tout.
- Portabilité : aucune donnée serveur, tout est sur l'appareil.
- Consentement : permissions Android révocables dans les réglages du système.

## 6. Sécurité

- Données sensibles stockées via DataStore/Room de l'appareil (bac à sable Android).
- Aucune donnée d'authentification traitée ; l'app ne contourne jamais
  verrouillage, biométrie ou protections bancaires.
- Contenus des messages reçus traités comme données non fiables (jamais exécutés).

## 7. Contact

Délégué à la protection des données : à compléter par l'éditeur.
Base légale : consentement (permissions) et exécution du service demandé.
