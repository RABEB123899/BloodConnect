# BloodConnect : rapport de la refonte graphique

Date : 28/11/2026 · Émulateur *Medium Phone* (Android 16, API 36, 1080 × 2400) · tests pilotés par ADB.

## 1. Synthèse

| Contrôle | Résultat |
|---|---|
| Compilation `./gradlew assembleDebug assembleDebugAndroidTest` | **OK** |
| Tests unitaires JVM (`testDebugUnitTest`) | **15 / 15 OK** |
| Tests instrumentés sur l'émulateur (`am instrument`) | **48 / 48 OK** |
| Parcours ADB des 4 espaces (74 vérifications) | **73 PASS · 0 FAIL · 1 PARTIEL** |
| Plantages (`logcat -b crash`) pendant tous les parcours | **0** |
| Données SQLite d'avant la refonte (5 tables) | **intactes : 0 ligne perdue ou modifiée** |
| Captures d'écran réelles | **56** dans `Captures_BloodConnect/Refonte_Graphique/` |

Contraintes respectées : 4 acteurs conservés, SQLite conservé (aucun fichier de `database/` ni
classe modèle modifié), comptes existants conservés, aucun service payant, OpenStreetMap
(MapLibre) sans clé API Google, tous les identifiants XML utilisés par le Java conservés.

## 2. Ce qui a été refait

**Système de design centralisé (`res/values`, `res/drawable`, `res/anim`, `res/color`)**
- `colors.xml` : charte rouge `#D3122F` / bordeaux `#8C0A22` / blanc + couleurs de statut
  (succès, attente, info, neutre). Les anciens noms (`blood_red`…) pointent vers la charte.
- `dimens.xml` : espacements (grille de 4 dp), rayons, tailles de texte, hauteurs de composants ;
  `values-h720dp/dimens.xml` adapte l'illustration d'accueil aux écrans courts.
- `styles_bc.xml` : typographie, boutons (principal en dégradé, contour, tonal), champs, recherche,
  listes déroulantes, cartes, cartes de statistiques, pastilles d'icône, barres d'en-tête,
  navigation inférieure, badges, états vides.
- `themes.xml` : Material 3 aux couleurs de la charte (champs, Switch, dialogues arrondis,
  sélecteurs de date), transitions animées entre écrans, mode clair conservé même si le
  téléphone est en mode sombre.
- Plus de 40 icônes vectorielles (Material Icons) à la place des emojis ; animations
  `bc_entree_*`, `bc_liste_cascade` (apparition des cartes en cascade).

**Écrans** : les 31 layouts ont été réécrits (bienvenue, connexion, inscription, 4 tableaux de
bord, listes, formulaires, carte), plus 4 nouveaux : `entete_donneur.xml`, `dialogue_profil.xml`,
`bc_spinner_item.xml`, `bc_spinner_dropdown_item.xml`.

**Java (présentation uniquement)**
- `ui/Badge.java` (nouveau) : statuts affichés en badges colorés.
- `BaseActivity` : affichage bord à bord (en-tête sous la barre d'état, clavier géré),
  fiche « Mon profil » illustrée, masquage des zones d'erreur vides.
- `DonneurActivity` : en-tête défilant (statistiques, bannière carte, actions rapides),
  barre de navigation inférieure (Accueil, Carte, RDV, Besoins, Profil).
- Adapters : badges de statut, badge d'urgence (Normale / Urgente / Critique), couleur par rôle.
- `MapsActivity` : distance en badge, apparition animée de la fiche du centre.
- `StatistiquesActivity`, `DisponibiliteActivity`, `CampagneActivity` : couleurs de la charte.
- Listes déroulantes : élément compact commun (`bc_spinner_item`).
- Icône de l'application : le logo BloodConnect existant (inchangé) remplace l'icône Android par défaut.

Sauvegardes : `Livrables/sauvegarde_avant_refonte/` (sources `main/` d'origine, base de
l'émulateur avant refonte, ancien APK). Nouvel APK : `Livrables/BloodConnect-demo-debug.apk`.

## 3. Résultats des tests ADB (PASS / FAIL)

Comptes utilisés : `donneur@demo.tn`, `leila.trabelsi@demo.tn`, `agent@demo.tn`, `admin@demo.tn`.
Les actions destructives (inscription, annulation, désactivation) ont été ouvertes puis
**annulées** : aucune donnée n'a été modifiée par les tests.

### Accueil et authentification

| N° | Vérification | Résultat |
|---|---|---|
| T01 | Page de bienvenue affichée (logo, illustration, slogan, 2 boutons) | **PASS** |
| T02 | Bienvenue -> « Se connecter » ouvre la connexion | **PASS** |
| T03 | Connexion : email vide -> erreur « Email obligatoire » (message vérifié par le test Espresso LoginUiTest) | **PASS** |
| T04 | Identifiants incorrects -> encadré d'erreur visible | **PASS** |
| T05 | Œil : affichage du mot de passe en clair | **PASS** |
| T06 | Lien « Créer un compte » -> inscription | **PASS** |
| T07 | Inscription : sélection du type « Demandeur » (carte) | **PASS** |
| T08 | Inscription : formulaire vide -> erreur « Nom obligatoire » (icône sur la capture 06 ; message vérifié par le test Espresso AuthRolesUiTest) | **PASS** |
| T09 | Lien « Déjà un compte ? » -> connexion | **PASS** |

### Espace Donneur et carte OpenStreetMap

| N° | Vérification | Résultat |
|---|---|---|
| T10 | Connexion Donneur -> tableau de bord Donneur | **PASS** |
| T11 | Donneur : message de bienvenue personnalisé (nom) | **PASS** |
| T12 | Donneur : cartes de statistiques (campagnes, inscriptions, disponibilité) | **PASS** |
| T13 | Donneur : liste des campagnes en cartes + badge de statut | **PASS** |
| T14 | Carte Disponibilité -> écran Ma disponibilité | **PASS** |
| T15 | Tuile Rendez-vous -> prise de rendez-vous | **PASS** |
| T16 | Prise de RDV sans date -> message d'erreur encadré | **PASS** |
| T17 | Tuile Besoins en sang -> demandes en cours (lecture seule) | **PASS** |
| T18 | Bannière « Centres de don à proximité » -> carte OpenStreetMap | **PASS** |
| T19 | Carte : recherche, filtre distance, légende, bouton position, attribution OSM | **PASS** |
| T20 | Carte : fiche du centre avec boutons Itinéraire et Rendez-vous | **PASS** |
| T21 | Fiche : bouton Rendez-vous -> prise de RDV | **PASS** |
| T22 | Retour depuis la carte -> tableau de bord Donneur | **PASS** |
| T23 | Navigation inférieure : Profil -> menu (profil / déconnexion) | **PASS** |
| T24 | Menu -> Mon profil (données SQLite) | **PASS** |
| T25 | Navigation inférieure : Besoins | **PASS** |
| T26 | Navigation inférieure : RDV | **PASS** |
| T27 | Navigation inférieure : Carte | **PASS** |
| T28 | Déconnexion Donneur (confirmation) -> retour à la connexion | **PASS** |
| T29 | Donneur : « S'inscrire » -> dialogue de confirmation | **PASS** |

### Espace Demandeur

| N° | Vérification | Résultat |
|---|---|---|
| T30 | Connexion Demandeur -> tableau de bord Demandeur | **PASS** |
| T31 | Demandeur : 4 compteurs (total, attente, acceptées, refusées) | **PASS** |
| T32 | « Ajouter une demande » -> formulaire | **PASS** |
| T33 | Formulaire de demande vide -> erreur « Entre 1 et 20 poches » (vérifié sur la capture 32) | **PASS** |
| T34 | « Consulter mes demandes » -> liste en cartes (groupe, urgence, statut) | **PASS** |
| T35 | Recherche d'une demande (« Manar ») | **PASS** |
| T36 | « Consulter les campagnes » -> campagnes en lecture seule | **PASS** |
| T37 | Navigation inférieure Demandeur : Demandes | **PASS** |
| T38 | Navigation inférieure Demandeur : Campagnes | **PASS** |
| T39 | Navigation inférieure Demandeur : Profil | **PASS** |

### Espace Agent de don

| N° | Vérification | Résultat |
|---|---|---|
| T40 | Connexion Agent -> tableau de bord Agent (nom du centre) | **PASS** |
| T41 | Agent : 4 indicateurs (campagnes, inscriptions, RDV, confirmés) | **PASS** |
| T42 | Gestion des campagnes : liste en cartes + badge statut + actions | **PASS** |
| T43 | Modifier une campagne -> dialogue de modification | **PASS** |
| T44 | « + Ajouter une campagne » -> formulaire | **PASS** |
| T45 | Formulaire campagne vide -> erreur « Le titre est obligatoire » (vérifié sur la capture 44) | **PASS** |
| T46 | Gestion des inscriptions : stats, filtre campagne, recherche, cartes | **PASS** |
| T47 | Gestion des rendez-vous : 4 indicateurs, filtre statut, cartes + actions | **PASS** |
| T48 | Navigation Agent : Campagnes | **PASS** |
| T49 | Navigation Agent : RDV | **PASS** |
| T50 | Navigation Agent : Inscrits | **PASS** |
| T51 | Navigation Agent : Plus -> menu | **PASS** |
| T52 | Déconnexion Agent -> connexion | **PASS** |

### Espace Administrateur

| N° | Vérification | Résultat |
|---|---|---|
| T53 | Connexion Administrateur -> tableau de bord Admin | **PASS** |
| T54 | Admin : cartes statistiques (utilisateurs, rôles, activité) | **PASS** |
| T55 | Consulter les utilisateurs : cartes, badges rôle/statut, actions | **PASS** |
| T56 | Recherche d'utilisateur (« ben ») | **PASS** |
| T57 | Carte « Agents » -> liste filtrée par rôle Agent | **PASS** |
| T58 | Ajouter un utilisateur -> formulaire (rôle, statut) | **PASS** |
| T59 | Statistiques générales (tableaux SQLite + badges) | **PASS** |
| T60 | Comptes désactivés -> liste filtrée | **PASS** |
| T61 | Navigation Admin : Utilisateurs | **PASS** |
| T62 | Navigation Admin : Statistiques | **PASS** |
| T63 | Navigation Admin : Plus -> Mon profil | **PASS** |
| T64 | Déconnexion Administrateur -> connexion | **PASS** |

### Compléments (carte, formulaires, dialogues)

| N° | Vérification | Résultat |
|---|---|---|
| T65 | Carte : filtre par distance (10 km) | **PASS** |
| T66 | Demandeur : Modifier une demande -> formulaire pré-rempli | **PASS** |
| T67 | Demandeur : Annuler une demande -> confirmation (non validée) | **PASS** |
| T68 | Carte : recherche « Tunis » + filtre 20 km -> lieux filtrés | **PASS** |
| T69 | Admin : Modifier un utilisateur -> formulaire pré-rempli | **PASS** |
| T70 | Admin : Désactiver un compte -> dialogue de confirmation (annulé) | **PASS** |

### Adaptation aux petits écrans (360 × 640 dp)

| N° | Vérification | Résultat |
|---|---|---|
| T72 | Petit écran (360x640 dp) : page de bienvenue complète par défilement | **PASS** |
| T73 | Petit écran : tableau de bord Donneur + navigation inférieure visible | **PASS** |
| T74 | Petit écran : carte OSM — barre de recherche, filtre, légende et bouton position adaptés ; fond de carte noir uniquement en simulation « wm size » (rendu OpenGL de l’émulateur), carte affichée en résolution native (capture 16) | **PARTIEL** |
| T75 | Petit écran : tableau de bord Administrateur | **PASS** |

## 4. Tests automatisés du projet

```
./gradlew testDebugUnitTest
  ExampleUnitTest 1 · OsmNominatimTest 6 · DemandeValidationTest 5 · PrendreRendezVousValidationTest 3   -> 15/15 OK

adb shell am instrument -w com.example.bloodconnect.test/androidx.test.runner.AndroidJUnitRunner
  AuthRolesUiTest 4 · DatabaseTest 19 · DemandeAdminDatabaseTest 16 · ExampleInstrumentedTest 1
  LoginUiTest 5 · PrendreRendezVousUiTest 3                                                             -> OK (48 tests)
```

`AuthRolesUiTest` et `LoginUiTest` valident les messages d'erreur sur les nouveaux champs Material
(identifiants `email`, `password`, `edtNom`… conservés).

## 5. Intégrité des données SQLite

Comparaison table par table de la base de l'émulateur, avant refonte
(`sauvegarde_avant_refonte/bloodconnect_emulateur.db`) et après tous les tests :

| Table | Avant | Après | Lignes d'avant perdues ou modifiées |
|---|---|---|---|
| user | 10 | 11 | 0 |
| campagne | 4 | 4 | 0 |
| inscription | 2 | 2 | 0 |
| rendez_vous | 5 | 5 | 0 |
| demande | 3 | 4 | 0 |

Les 2 lignes ajoutées (compte Demandeur `marwa@gmail.com` et sa demande A+ « Clinique Tunis » du
28/11/2026) **ne proviennent pas des scripts de test** : elles ont été saisies sur l'émulateur
pendant la session, en dehors des parcours automatisés.

## 6. Captures d'écran (`Captures_BloodConnect/Refonte_Graphique/`)

| Espace | Fichiers |
|---|---|
| Accueil et authentification | `01`–`06` : bienvenue, connexion, erreur, mot de passe visible, inscription, validation |
| Donneur | `10`–`22` : tableau de bord, campagnes, disponibilité, prise de RDV (+ erreur), besoins en sang, menu, profil, déconnexion, dialogue d'inscription |
| Carte OpenStreetMap | `16`, `17`, `18`, `19b` : carte + légende, fiche du centre (Itinéraire / Rendez-vous), RDV depuis la fiche, filtre 20 km autour de Tunis |
| Demandeur | `30`–`38` : tableau de bord, ajout (+ erreur), mes demandes, recherche, campagnes, menu, modification, annulation |
| Agent de don | `40`–`48` : tableau de bord, campagnes, modification, ajout (+ erreur), inscriptions, rendez-vous, filtre, menu |
| Administrateur | `50`–`62` : tableau de bord, utilisateurs, recherche, filtre Agents, ajout, statistiques, comptes désactivés, menu, profil, modification, désactivation |
| Petit écran 360 × 640 dp | `70`–`73` : bienvenue (haut et bas), Donneur, carte, Administrateur |

## 7. Limites et remarques

- **T74 (PARTIEL)** : en simulation petit écran (`adb shell wm size 720x1280`), les éléments de la
  carte s'adaptent mais le fond OpenStreetMap apparaît noir sur la capture : c'est le rendu
  OpenGL de l'émulateur après le changement de résolution. En résolution native, la carte
  s'affiche normalement (captures 16 à 19b).
- Les messages d'erreur `setError()` s'affichent dans une bulle qu'`uiautomator` ne lit pas :
  T08, T33 et T45 ont été vérifiés sur capture et, pour l'inscription, par `AuthRolesUiTest`.
- Après une installation, le premier lancement sur l'émulateur prend environ 15 s (optimisation
  du code par Android) ; les lancements suivants sont immédiats.
- Le mode sombre du téléphone n'est plus appliqué : l'application garde sa charte claire.

## 8. Reproduire les tests

```bash
export JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"
./gradlew assembleDebug assembleDebugAndroidTest testDebugUnitTest
adb install -r app/build/outputs/apk/debug/app-debug.apk          # conserve la base
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w com.example.bloodconnect.test/androidx.test.runner.AndroidJUnitRunner
```
