# Treasure-My — Cahier des Charges

## Identité
- **Nom** : Treasure-My
- **Plataforme** : Android (app native Kotlin + Jetpack Compose, Material 3)
- **Icône** : Safe box isométrique, palette sombre (noir/anthracite) avec accent vert néon,
  une clé USB qui en sort, fond dégradé sombre. Style flat/moderne, pas de texte dans
  l'icône, format carré avec coins arrondis (Android adaptive icon).

## Positionnement
Application 100 % locale de sauvegarde des données personnelles du téléphone :
SMS, journal d'appels, photos, vidéos, musiques, contacts.
Aucune donnée ne quitte l'appareil. Transfert à proximité optionnel
(Nearby Connections API, type AirDrop, sans Wi-Fi réseau).

## Fonctionnalités

### 1. Sources de données (6 cases à cocher, indépendantes)
| Source | Formats exportés |
|--------|-----------------|
| SMS | JSON + CSV |
| Journal d'appels | JSON + CSV + vCard |
| Photos (JPEG/PNG/HEIC) | Copie des fichiers |
| Vidéos (MP4/MOV/3GP) | Copie des fichiers |
| Musiques (MP3/M4A/FLAC/WAV) | Copie des fichiers |
| Contacts | vCard |

Chaque section a une limite de taille optionnelle (curseur ou champ « X Mo max »).
L'app calcule la taille totale AVANT l'export et l'affiche.

### 2. Export
- **Format des données structurées** : JSON + CSV (les deux)
- **Archive** : ZIP standard (rapide) OU ZIP chiffré **AES-256** avec mot de passe
- **Chemin de sortie** : `Téléchargements/treasuremy_YYYYMMDD_HHMM.zip`
- **Intégrité** : vérification SHA-256 du ZIP, affichée en fin d'export
  (message OK + liste des fichiers inclus + taille)
- **Journal de l'export** : sections incluses, nb d'items par section, taille par section

### 3. Transfert à proximité (Nearby Connections)
- **API** : Nearby Connections (Wi-Fi Direct + BLE pour la découverte)
- **Deux modes** :
  - **Envoi** : l'app devient émetteur, l'autre appareil (même app) se connecte
    et reçoit le ZIP
  - **Réception** : l'app est en mode « attendre un envoi », détecte les
    émetteurs à proximité
- **Nom visible** : nom de la session ex. « Mon-Téléphone »
- **Pas de réseau Wi-Fi requis** : totalement autonome
- **Progression** : affichée sur les deux côtés (barre + taille)
- **Sécurité** : le ZIP chiffré reste chiffré pendant le transfert

### 4. Interface (Jetpack Compose, Material 3)

**Écran 1 — Configuration**
- 6 toglés (SMS, Appels, Photos, Vidéos, Musiques, Contacts)
- Options :
  - Chiffrer ? (oui/non) + champ mot de passe (si oui)
  - Limite taille par section (optionnelle)
  - Format sortie : JSON, CSV, ou les deux
- Bouton principal : « Exporter »
- Bouton secondaire : « Mode réception » (attente d'un envoi)

**Écran 2 — Progression**
- Barre de progression (parsing / copie / zippage)
- Stats en temps réel : fichiers traités, taille courante
- Annulable

**Écran 3 — Résultat**
- Résumé : sections, nb d'items, taille totale, SHA-256
- Boutons :
  - **Partager** (intent Android → WhatsApp, email, Drive, ADrive…)
  - **Sauver** (déjà dans Téléchargements)
  - **Envoyer à proximité** (lance Nearby Connections)

### 5. Bonus
| Fonctionnalité | Description |
|---------------|-------------|
| Sauvegarde auto | WorkManager, quotidienne (heure configurable) |
| Incrémental | N'exporte que les nouveaux items depuis la dernière sauvegarde |
| Réimport | Dézipper + restaurer SMS, appels, contacts, galerie |
| Mot de passe différent | Par type de données (section SMS vs sections fichiers) |

## Permissions Android
- `READ_SMS` (SMS)
- `READ_CALL_LOG` (journal d'appels)
- `READ_CONTACTS` (contacts)
- `READ_MEDIA_IMAGES` (photos)
- `READ_MEDIA_VIDEO` (vidéos)
- `READ_MEDIA_AUDIO` (musiques)
- `NEARBY_WIFI_DEVICES` (Nearby Connections)
- `BLE_SCAN` + `BLE_CONNECT` (Nearby Connections BLE)
- `CHANGE_WIFI_STATE` + `CHANGE_NETWORK_STATE` (Wi-Fi Direct)
- `POST_NOTIFICATIONS` (notification mode réception)

À **aucune** permission réseau Internet. À **aucune** permission caméra/micro.

## Stack technique
- **Langage** : Kotlin 1.9+
- **UI** : Jetpack Compose + Material 3, dark theme
- **Asynchrone** : Coroutines + Flow
- **Stockage temporaire** : cacheDir pendant l'export
- **ZIP** : `java.util.zip` (standard) ou `commons-compress` (AES-256)
- **JSON** : kotlinx.serialization
- **CSV** : Écriture manuelle (simple et fiable)
- **vCard** : `android.vcard` (API système)
- **Photos/vidéos/musiques** : MediaStore + ContentResolver
- **Nearby Connections** : Google Play services API
- **Min SDK** : 26 (Android 8.0) — Nearby Connections req

## Sécurité
- ZIP AES-256 (PKZip) avec mot de passe fourni par l'utilisateur
- Pas de stockage du mot de passe (session uniquement)
- Pas de transmission réseau : Nearby Connections = canal local chiffré par Google
- SHA-256 du ZIP pour garantir l'intégrité
- Journal des actions (log local, optionnel)

## Hors périmètre (v1)
- Chiffrement au repos des fichiers de backup
- Sauvegarde de données d'applications tierces
- Synchronisation multi-appareils automatique
- Sauvegarde des MMS (images/joannés)
- Export en base SQL (MySQL/PostgreSQL)

## Livrables
1. APK installable
2. Code source complet (repo GitHub)
3. README + guide d'installation
4. Brief icône (à générer plus tard)
