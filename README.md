# Treasure-My

Application Android 100 % locale de sauvegarde des données personnelles (SMS, journal
d'appels, contacts, photos, vidéos, musiques), avec export en ZIP (chiffrement AES-256
optionnel) et transfert à proximité via Nearby Connections. Voir [CAHIER_DES_CHARGES.md](./CAHIER_DES_CHARGES.md).

## État du code (v1)

Implémenté :
- Sélection des 6 sources, export JSON/CSV/vCard, limite de taille par section (médias)
- Archive ZIP standard ou chiffrée AES-256 (mot de passe), vérification SHA-256
- Copie automatique de l'archive dans `Téléchargements/`
- Écrans Configuration / Progression / Résultat (Compose, Material 3, thème sombre)
- Transfert à proximité (Nearby Connections) : envoi et réception

Non implémenté en v1 (voir cahier des charges, section "Bonus", hors scope de ce premier
jet) : sauvegarde automatique planifiée, export incrémental, réimport/restauration,
mot de passe distinct par section. Icône : placeholder vectoriel en attendant le brief
graphique final.

**Point d'attention** : `READ_SMS` et `READ_CALL_LOG` sont des permissions restreintes
sur le Play Store (réservées de fait aux apps SMS/téléphone par défaut). Cette v1 cible
une distribution en side-load (APK direct), pas le Play Store, tant que ce point n'est
pas tranché.

## Build local

```bash
./gradlew assembleDebug
```

L'APK est généré dans `app/build/outputs/apk/debug/app-debug.apk`.

## Build via CI

Le workflow [`.github/workflows/build-apk.yml`](./.github/workflows/build-apk.yml)
compile l'APK debug à chaque push sur `main` et le publie comme artefact du run
(onglet **Actions** → run → **Artifacts** → `treasure-my-debug-apk`).

## Structure du projet

```
app/src/main/java/com/treasuremy/app/
├── model/       # Modèles de données (config export, manifeste)
├── export/      # Exporteurs par source (SMS, appels, contacts, médias)
├── zip/         # Construction de l'archive (standard / AES-256 via zip4j)
├── backup/      # Orchestration de l'export (BackupManager)
├── nearby/      # Transfert à proximité (Nearby Connections)
├── util/        # SHA-256, vCard, CSV, formatage, écriture dans Téléchargements
└── ui/          # Compose : ViewModel + écrans Configuration/Progression/Résultat
```
