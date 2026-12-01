# BloodConnect — Application Android de gestion des dons de sang

Projet universitaire : application mobile native (Java + XML) avec base locale SQLite.
Quatre acteurs : **Donneur**, **Demandeur**, **Agent de don** (centre de transfusion) et **Administrateur**.

> Prototype local : la base SQLite `bloodconnect.db` est stockée sur le téléphone.
> Elle ne synchronise pas les données entre plusieurs appareils. Toutes les données sont fictives.

---

## 1. Technologies

| Élément | Choix |
|---|---|
| Interfaces | XML Android (LinearLayout, ScrollView, TableLayout, ListView) |
| Logique | Java 11, activités, `Intent`, `findViewById`, `OnClickListener` |
| Données | SQLite via `SQLiteOpenHelper` (`MyBaseSQLite`) + classes DAO |
| Listes | `BaseAdapter` personnalisés |
| SDK | minSdk 24, targetSdk / compileSdk 37 |
| Build | Gradle 9.6 (wrapper), Android Gradle Plugin 9.4.1 |

Aucune dépendance Firebase, Kotlin, Compose, Spring Boot ou MySQL.

## 2. Installation

### Avec Android Studio
1. Ouvrir le dossier `BloodConnect4` (File > Open).
2. Laisser Gradle synchroniser le projet.
3. Démarrer un émulateur (testé sur *Medium Phone*, Android 16 / API 36) ou brancher un téléphone.
4. Run ▶ `app`.

### En ligne de commande (Windows, Git Bash)
```bash
export JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```
Un APK prêt à installer est fourni : `Livrables/BloodConnect-demo-debug.apk`.

> `adb install -r` met à jour l'application **sans effacer** la base existante.

## 3. Comptes de démonstration

| Rôle | Email | Mot de passe | Remarque |
|---|---|---|---|
| Administrateur | `admin@demo.tn` | `Demo1234` | créé automatiquement par `MyBaseSQLite` |
| Agent (centre) | `agent@demo.tn` | `Demo1234` | Centre de Transfusion de Tunis, créé automatiquement |
| Agent (centre) | `sfax@demo.tn` | `Sfax2026` | ajouté par l'administrateur pendant les tests |
| Donneur | `donneur@demo.tn` | `Demo1234` | Ahmed Ben Ali |
| Donneur | `sami.test@demo.tn` | `Test1234` | Sami Testeur |
| Donneur | `yassine.mejri@demo.tn` | `Yassine26` | créé via l'inscription publique |
| Donneur | `nour.bensalah@demo.tn` | `Nour2026` | créé par l'administrateur |
| Demandeur | `leila.trabelsi@demo.tn` | `Leila2026` | 3 demandes (2 en attente, 1 annulée) |
| Demandeur | `demandeur@demo.tn` | `Demo1234` | Mohamed Ben Ali |

Ces comptes (sauf admin et agent@demo.tn) existent dans la base fournie `Livrables/bloodconnect.db`.
Sur une installation neuve, seuls `admin@demo.tn` et `agent@demo.tn` sont créés ; les autres comptes
peuvent être créés depuis l'écran « Créer un compte » ou l'espace Administrateur.

### Restaurer la base de démonstration sur l'émulateur
```bash
adb push Livrables/bloodconnect.db /data/local/tmp/bloodconnect.db
adb shell am force-stop com.example.bloodconnect
adb shell run-as com.example.bloodconnect cp /data/local/tmp/bloodconnect.db databases/bloodconnect.db
```
⚠️ Cette commande **remplace** la base présente sur l'appareil.

## 4. Fonctionnalités par acteur

- **Authentification** : connexion pour les 4 rôles avec redirection vers le bon tableau de bord,
  inscription publique limitée à Donneur / Demandeur, validations (champs, email, téléphone,
  mot de passe ≥ 6, confirmation, unicité de l'email), comptes désactivés bloqués, déconnexion.
- **Donneur** : campagnes ouvertes (recherche), inscription / désinscription avec statut,
  besoins en sang (demandes en cours, filtre par groupe), prise de rendez-vous (pas de date passée,
  pas de doublon de créneau), disponibilité 0/1, profil, déconnexion.
- **Demandeur** : tableau de bord avec compteurs réels, ajout / consultation / recherche /
  filtre / détails / modification / annulation (historique conservé) des demandes de sang,
  campagnes en lecture seule, profil, déconnexion.
- **Agent** : tableau de bord, campagnes (ajout, recherche, modification, annulation, suppression),
  inscriptions (recherche, filtre par campagne, confirmation / annulation),
  rendez-vous (filtre, recherche, confirmation / annulation). Uniquement les données de son centre.
- **Administrateur** : tableau de bord global (8 indicateurs), ajout / consultation / recherche /
  filtres rôle et statut / détails / modification d'utilisateurs, désactivation et réactivation,
  statistiques détaillées (TableLayout).

## 5. Structure du code

```
app/src/main/java/com/example/bloodconnect/
├── User, Campagne, Inscription, RendezVous, Demande   (modèles)
├── MainActivity                                       (redirige vers la connexion)
├── activities/   écrans + navigation (tous héritent de BaseActivity)
├── adapters/     CampagneAdapter, CampagneDonneurAdapter, InscriptionAdapter,
│                 RendezVousAdapter, DemandeAdapter, UtilisateurAdapter
└── database/     MyBaseSQLite (SQLiteOpenHelper) + DAO : UserDB, CampagneDB,
                  InscriptionDB, RendezVousDB, DemandeDB, DashboardDB, AdministrateurDB
app/src/main/res/  layout/ (interfaces), drawable/ (icônes), values/ (textes, couleurs, styles)
```

## 6. Base de données

Fichier `bloodconnect.db`, version de schéma **3**. Tables : `user`, `campagne`, `inscription`,
`rendez_vous`, `demande`. Clés étrangères activées (`onConfigure`), contrainte
`UNIQUE(donneur_id, campagne_id)`, `CHECK (quantite > 0)`, email `UNIQUE`.
Les migrations de `onUpgrade()` sont non destructives (aucun `DROP TABLE`).
Toutes les requêtes utilisent des paramètres `?`.

## 7. Tests

```bash
./gradlew testDebugUnitTest                 # tests JVM
./gradlew assembleDebug assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w com.example.bloodconnect.test/androidx.test.runner.AndroidJUnitRunner
```
⚠️ Éviter `./gradlew connectedAndroidTest` : à la fin, Gradle **désinstalle** l'application,
ce qui efface la base de démonstration. Les tests de base de données utilisent une base en mémoire.

Rapport détaillé : `Livrables/RAPPORT_TESTS.md`. Captures : `Captures_BloodConnect/`.

## 8. Refonte graphique

Charte rouge / bordeaux / blanc centralisée dans `res/values` (`colors.xml`, `dimens.xml`,
`styles_bc.xml`, `themes.xml`), icônes vectorielles dans `res/drawable`, animations dans `res/anim`.
Rapport et résultats PASS/FAIL : `Livrables/RAPPORT_REFONTE_GRAPHIQUE.md`.
Captures : `Captures_BloodConnect/Refonte_Graphique/`. Sources d'origine : `Livrables/sauvegarde_avant_refonte/`.
