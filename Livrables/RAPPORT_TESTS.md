# Rapport de tests — BloodConnect

- **Date** : 27/11/2026
- **Environnement** : émulateur Android « Medium Phone » (sdk_gphone64_x86_64, API 36, 1080×2400),
  JDK Android Studio (jbr), Gradle 9.6, AGP 9.4.1
- **APK testé** : `Livrables/BloodConnect-demo-debug.apk` (version finale ; mise à jour du 27/11/2026 avec la page de bienvenue, voir §9)

Légende : **PASS** réussi · **FAIL** échoué · **BLOQUÉ** impossible à exécuter · **NON IMPLÉMENTÉ** fonctionnalité absente.

Moyens d'exécution :
- **E2E** : parcours réel sur l'émulateur piloté par ADB (`input tap/text`, `uiautomator dump`), résultat vérifié à l'écran **et** dans la base `bloodconnect.db` extraite de l'appareil.
- **Espresso** : tests instrumentés `app/src/androidTest` lancés par `am instrument`.
- **DB** : tests instrumentés sur une base SQLite **en mémoire** (la base réelle n'est pas touchée).
- **JVM** : tests unitaires `app/src/test`.

## 1. Synthèse

| Campagne | Résultat |
|---|---|
| Tests JVM (`testDebugUnitTest`) | **9 / 9 PASS** (15 / 15 depuis l'ajout de `OsmNominatimTest`, relancés avec la page de bienvenue) |
| Tests instrumentés (Espresso + DB, suite complète) | **48 / 48 PASS** |
| Scénarios E2E sur émulateur | **tous PASS** après correction (voir §8) |
| Logcat (crash buffer + recherche `FATAL EXCEPTION`, `SQLiteException`, `NullPointerException`) | aucun crash |
| `PRAGMA integrity_check` / `foreign_key_check` sur la base finale | `ok` / aucune violation |
| Page de bienvenue (`AccueilActivity`) : affichage, navigation, bouton Retour, petit écran | **11 / 11 PASS** après 1 correction (voir §9) |

## 2. Authentification

| # | Test | Moyen | Résultat |
|---|---|---|---|
| A1 | Identifiants incorrects → « Identifiants incorrects » | E2E + Espresso | PASS |
| A2 | Email vide / invalide, mot de passe vide à la connexion | Espresso (`LoginUiTest`) | PASS |
| A3 | Inscription : nom obligatoire, email invalide, téléphone invalide, mot de passe < 6, confirmation différente | Espresso (`AuthRolesUiTest`) + E2E | PASS |
| A4 | Inscription : email déjà utilisé refusé (aucune ligne créée) | Espresso + E2E (vérif. base) | PASS |
| A5 | Création d'un compte **Demandeur** (leila.trabelsi@demo.tn) enregistré avec rôle et statut Actif | E2E + base | PASS |
| A6 | Création d'un compte **Donneur** (yassine.mejri@demo.tn) puis connexion → dashboard Donneur | E2E + base | PASS |
| A7 | Inscription publique limitée à Donneur / Demandeur (seuls choix proposés) | E2E (écran) | PASS |
| A8 | Redirection selon le rôle : Donneur, Demandeur, Agent, Administrateur | E2E | PASS |
| A9 | Compte désactivé → connexion refusée « Ce compte est désactivé » | E2E | PASS |
| A10 | Compte réactivé → connexion de nouveau possible | E2E | PASS |
| A11 | Déconnexion avec confirmation, retour arrière impossible vers l'espace | E2E | PASS |
| A12 | Écran d'un autre rôle refusé (Admin ← Donneur/Demandeur/Agent, Demandeur ← Donneur/Admin, sans session) | Espresso (`AuthRolesUiTest`) | PASS |
| A13 | Lancement direct d'une activité interne depuis l'extérieur refusé (`exported=false`) | E2E (`am start` → SecurityException) | PASS |
| A14 | Connexion Google | — | **BLOQUÉ** : `google_web_client_id` non configuré (fonction préexistante, non modifiée) |

## 3. Donneur

| # | Test | Moyen | Résultat |
|---|---|---|---|
| D1 | Liste des campagnes ouvertes (3) ; campagne **Annulée** masquée | E2E | PASS |
| D2 | Recherche d'une campagne (« lac » → 1) | E2E | PASS |
| D3 | Inscription avec confirmation, statut « En attente » affiché | E2E + base | PASS |
| D4 | Désinscription avec confirmation (ligne supprimée) | E2E + base | PASS |
| D5 | Inscription en double refusée (contrainte UNIQUE) | DB | PASS |
| D6 | Inscription à une campagne annulée, terminée ou passée refusée | DB | PASS |
| D7 | Prise de RDV : sans date → erreur | E2E + Espresso | PASS |
| D8 | Prise de RDV dans le passé (aujourd'hui 08:18) → refus | E2E | PASS |
| D9 | Jour passé non sélectionnable dans le calendrier | E2E | PASS |
| D10 | Prise de RDV valide (03/12/2026 10:00) enregistrée « En attente » | E2E + base | PASS |
| D11 | Même créneau une 2ᵉ fois → refus, pas de doublon en base | E2E + base | PASS |
| D12 | Centre désactivé absent de la liste des centres | DB | PASS |
| D13 | Disponibilité : Indisponible → `disponibilite = 0`, Disponible → `1` | E2E + base + DB | PASS |
| D14 | Besoins en sang : 2 demandes actives affichées, demande annulée exclue | E2E | PASS |
| D15 | Besoins en sang : filtre par groupe (A- → 1) ; demandes périmées exclues | E2E + DB | PASS |
| D16 | Profil lu depuis SQLite | E2E | PASS |
| D17 | Données conservées après arrêt forcé et relance de l'application | E2E | PASS |

## 4. Demandeur

| # | Test | Moyen | Résultat |
|---|---|---|---|
| R1 | Connexion → dashboard avec nom ; compteurs initiaux 0/0/0/0 | E2E | PASS |
| R2 | Formulaire d'ajout : 8 groupes, quantité, urgence, établissement, date de demande (auto), date limite, description, statut initial « En attente » | E2E | PASS |
| R3 | Quantité hors bornes (25) refusée, rien en base | E2E + base | PASS |
| R4 | Date limite passée ou absente refusée ; quantité 0 refusée par SQLite (CHECK) | JVM + DB | PASS |
| R5 | Ajout de 3 demandes enregistrées « En attente » pour le bon demandeur | E2E + base | PASS |
| R6 | Compteurs actualisés après ajout (1/1 puis 3/3) | E2E | PASS |
| R7 | Liste : uniquement les demandes du demandeur connecté | E2E + DB | PASS |
| R8 | Recherche (« manar » → 1, « xyz » → message « Aucune demande trouvée ») | E2E | PASS |
| R9 | Filtre par statut (Annulée → 1, En attente → 2, Refusée → vide) | E2E | PASS |
| R10 | Détails d'une demande (boîte de dialogue) | E2E | PASS |
| R11 | Modification : anciennes valeurs chargées, enregistrement en base (4 poches, Critique) | E2E + base | PASS |
| R12 | Modification / annulation interdites pour un autre demandeur | DB | PASS |
| R13 | Annulation avec confirmation (« Non » ne change rien, « Oui » → Annulée, ligne conservée) | E2E + base | PASS |
| R14 | Demande annulée non modifiable / non ré-annulable | DB + E2E (boutons masqués) | PASS |
| R15 | Compteurs après annulation (3 total, 2 en attente) | E2E | PASS |
| R16 | Campagnes en lecture seule (3, aucun bouton d'inscription) | E2E | PASS |
| R17 | Profil, déconnexion, navigation (Accueil, Demandes, Campagnes, Profil) | E2E | PASS |
| R18 | Compteurs « Acceptées » / « Refusées » alimentés par un traitement réel | — | **NON IMPLÉMENTÉ** : aucun acteur n'accepte/refuse une demande (règle non définie, voir BILAN §6). Le comptage lui-même est testé en DB. |

## 5. Agent de don

| # | Test | Moyen | Résultat |
|---|---|---|---|
| G1 | Connexion → dashboard ; statistiques = base (campagnes, inscriptions, RDV, confirmés) | E2E + base | PASS |
| G2 | Ajout de 5 campagnes (titre, description, date, lieu, statut) | E2E + base | PASS |
| G3 | Liste « Mes campagnes (5) » et recherche (« sousse » → 1) | E2E | PASS |
| G4 | Modification (titre et lieu) enregistrée | E2E + base | PASS |
| G5 | Annulation d'une campagne (statut Annulée) | E2E + base | PASS |
| G6 | Suppression avec confirmation | E2E + base | PASS |
| G7 | Inscriptions : liste (2), recherche donneur, confirmation, annulation | E2E + base | PASS |
| G8 | Un autre centre ne voit / ne modifie pas les inscriptions | DB | PASS |
| G9 | RDV : liste (5), filtre « En attente », recherche donneur | E2E | PASS |
| G10 | RDV : confirmation (dialogue) et annulation enregistrées | E2E + base | PASS |
| G11 | Statistiques actualisées (RDV confirmés 2 → 3) | E2E | PASS |

## 6. Administrateur

| # | Test | Moyen | Résultat |
|---|---|---|---|
| M1 | Connexion → dashboard ; 8 indicateurs identiques aux comptages SQL | E2E + base | PASS |
| M2 | Ajout d'un Agent (sfax@demo.tn) et d'un Donneur (nour.bensalah@demo.tn) ; compteurs mis à jour | E2E + base | PASS |
| M3 | Ajout : email en doublon refusé, confirmation différente refusée | E2E | PASS |
| M4 | Compte créé par l'admin → connexion réelle OK | E2E | PASS |
| M5 | Liste (8 puis 9), recherche par nom et par email | E2E | PASS |
| M6 | Filtres rôle (Demandeur → 3) et statut (Désactivé → vide puis 1) | E2E | PASS |
| M7 | Détails d'un utilisateur (avec indication d'historique) | E2E | PASS |
| M8 | Modification : valeurs chargées, email d'un autre compte refusé, enregistrement, mot de passe inchangé si vide | E2E + base + DB | PASS |
| M9 | Rôle verrouillé pour un compte ayant un historique ; modifiable sinon | E2E | PASS |
| M10 | Désactivation avec confirmation, historique conservé (3 demandes) | E2E + base | PASS |
| M11 | Auto-désactivation impossible | E2E | PASS |
| M12 | Dernier administrateur actif protégé | DB (comptage) + code | PASS (règle testée via `compterAdministrateursActifs`; scénario UI non rejouable avec un seul admin, couvert par M11) |
| M13 | Réactivation (raccourci « Comptes désactivés ») | E2E + base | PASS |
| M14 | Statistiques détaillées (TableLayout) cohérentes avec la base | E2E | PASS après correction du bug B1 |
| M15 | Table inconnue refusée par `AdministrateurDB` (anti-injection) | DB | PASS |

## 7. Tests transversaux

| # | Test | Moyen | Résultat |
|---|---|---|---|
| T1 | Accès selon les rôles | Espresso + E2E | PASS |
| T2 | Données après redémarrage de l'application | E2E | PASS |
| T3 | Champs invalides (tous les formulaires) | E2E + Espresso + JVM | PASS |
| T4 | Absence de doublons (emails, inscriptions, créneaux) | DB + requêtes sur la base finale | PASS |
| T5 | Intégrité SQLite (`integrity_check`, `foreign_key_check`, FK demandeur inexistant refusée) | base finale + DB | PASS |
| T6 | Logcat : aucun crash pendant toute la campagne | E2E | PASS |
| T7 | Non-régression : suite complète relancée sur la version finale (48 + 9) | Espresso + JVM | PASS |
| T8 | Interfaces sur l'émulateur (captures vérifiées visuellement) | E2E | PASS |
| T9 | Autres tailles d'écran (tablette, petit téléphone) | — | **BLOQUÉ** : un seul AVD disponible ; les écrans utilisent des poids et `ScrollView` mais n'ont pas été testés sur d'autres résolutions |

## 8. Anomalies trouvées pendant les tests

| ID | Anomalie | Correction | Re-test |
|---|---|---|---|
| B1 | Écran Statistiques : valeurs numériques invisibles (enfants de `TableRow` en `MATCH_PARENT`) | `TableRow.LayoutParams` explicites (poids 1 pour le libellé) | PASS |
| B2 | `PrendreRendezVousUiTest` (test existant) supposait que « Centre de Transfusion de Tunis » était le 1er centre du Spinner ; faux dès qu'un 2ᵉ centre existe | Le test vérifie maintenant la présence du centre dans l'adaptateur | PASS |

## 9. Page de bienvenue (`AccueilActivity`)

Nouvelle page affichée au lancement, avant l'authentification : logo, illustration
du don de sang, titre, description, cartes Donner / Localiser / Réserver, boutons
« Se connecter » et « Créer un compte », pied de page, animation d'apparition.
Point d'entrée `LAUNCHER` déplacé de `MainActivity` vers `AccueilActivity`
(`AndroidManifest.xml`). Base SQLite non utilisée par cette page.

Captures : `Captures_BloodConnect/Sprint7_Accueil/`.

| # | Test | Moyen | Résultat attendu | Résultat |
|---|---|---|---|---|
| W1 | Lancement depuis l'icône (`monkey -c LAUNCHER`) ; `aapt dump badging` de l'APK | E2E | `launchable-activity` = `AccueilActivity`, page affichée | PASS — `accueil_1_page_bienvenue.png` |
| W2 | Contenu de la page | E2E (`uiautomator dump` + capture) | Logo, illustration, titre (« une nouvelle vie » en rouge), description, 3 cartes, 2 boutons, « BloodConnect © 2026 » | PASS |
| W3 | « Se connecter » | E2E | `CentreLoginActivity` | PASS — `accueil_2_connexion.png` |
| W4 | Retour depuis la connexion | E2E | Retour à la page de bienvenue | PASS |
| W5 | « Créer un compte » | E2E | `CreerCompteActivity` | PASS — `accueil_3_creer_compte.png` |
| W6 | Retour depuis la création de compte | E2E | Connexion, puis page de bienvenue | PASS |
| W7 | « Déjà un compte ? Se connecter » (création de compte) | E2E | Écran de connexion | PASS (après correction B3) |
| W8 | Parcours complet : bienvenue → connexion `donneur@demo.tn` | E2E | `DonneurActivity` « Bonjour, Ahmed Ben Ali » | PASS |
| W9 | Retour depuis la page de bienvenue | E2E | L'application se ferme (lanceur Android) | PASS |
| W10 | Petit écran 360×640 dp (`wm size 720x1280`, `wm density 320`, puis rétablis) | E2E | Aucun élément coupé ; défilement jusqu'aux boutons et au pied de page | PASS — `accueil_4_petit_ecran_haut.png`, `accueil_5_petit_ecran_bas.png` |
| W11 | Crashs pendant tous les tests | `logcat -b crash` | Aucun | PASS |

Contrôles complémentaires :
- **Lint** (`lintDebug`) : BUILD SUCCESSFUL, 0 erreur. Les 2 avertissements des nouveaux
  fichiers ont été corrigés (`VectorRaster` : taille intrinsèque de l'illustration ramenée
  à 200 dp ; `UnusedResources` : couleur `accueil_vert` utilisée par le badge).
- **Tests JVM** : 15 / 15 PASS.
- **Espresso** : non relancés (la commande désinstallerait l'application et effacerait la
  base de l'émulateur). Ils ne dépendent pas du point d'entrée : ils lancent directement
  `CentreLoginActivity`, `CreerCompteActivity` et `PrendreRendezVousActivity`.
- **Animation** : implémentée dans `AccueilActivity` (apparition en cascade : fondu +
  glissement de 18 dp, 520 ms). Seul l'état final a été vérifié sur les captures ; le
  déroulement de l'animation n'a pas été capturé.
- **APK de démonstration** : `Livrables/BloodConnect-demo-debug.apk` (23,0 Mo, `arm64-v8a`),
  SHA-256 `38e2bd6111ea510d6f4c274cf24a3bd31c6a72909d39aa2b2a9d4bff590de18f`, installé
  tel quel sur l'émulateur et re-testé (W1, W3).

### Anomalies et changements de comportement

| ID | Constat | Décision | Re-test |
|---|---|---|---|
| B3 | « Créer un compte » ouvrait directement `CreerCompteActivity`. Comme cet écran se ferme (`finish()`) après « compte créé » ou « Déjà un compte ? », l'utilisateur revenait sur la page de bienvenue au lieu de l'écran de connexion. | La page de bienvenue ouvre la connexion **sous** la création de compte (`startActivities`), comme dans le parcours d'origine. `CreerCompteActivity` n'est pas modifiée. | W6, W7 PASS |
| C1 | Retour depuis un espace connecté (ex. Donneur) ramène maintenant à la page de bienvenue ; avant, il fermait l'application. | Comportement conservé (la session n'est pas mémorisée : revenir à l'accueil revient à se déconnecter). | Constaté en E2E |
| C2 | La déconnexion (`logout()`) ouvre toujours directement l'écran de connexion. | Inchangé (`BaseActivity` non modifiée). | — |
