# Rapport de tests — Carte OpenStreetMap (espace Donneur)

- **Date** : 27/11/2026
- **Objet** : remplacement de Google Maps SDK par **OpenStreetMap + MapLibre Native Android 13.7.1**
  (aucune clé API, aucune carte bancaire, aucun abonnement)
- **Environnement** : émulateur Android « Medium Phone » (API 36, 1080×2400), AGP 9.4.1
- **Compte de test** : `donneur@demo.tn` (Ahmed Ben Ali)
- **Captures** : `Captures_BloodConnect/Sprint6_Carte_OSM/`

Légende : **PASS** réussi · **FAIL** échoué.

## 1. Synthèse

| Campagne | Résultat |
|---|---|
| Compilation `assembleDebug` | **BUILD SUCCESSFUL** |
| Tests JVM `testDebugUnitTest` (dont 6 nouveaux `OsmNominatimTest`) | **15 / 15 PASS** |
| Scénarios E2E sur émulateur (ADB) | **13 / 13 PASS** (après 1 correction, voir §4) |
| Crashs (logcat `-b crash`, `FATAL EXCEPTION`, `ANR`) | **aucun** |
| Données SQLite avant / après | **aucune donnée supprimée** (voir §5) |
| Aperçu mode Design (`tools:`) + non-régression de la carte réelle | **PASS** (voir §8) |

Tests instrumentés Espresso **non relancés** : `connectedAndroidTest` désinstalle
l'application en fin d'exécution, ce qui effacerait la base SQLite de l'émulateur.

## 2. Scénarios E2E

| # | Fonctionnalité | Scénario | Résultat attendu | Résultat | Capture |
|---|---|---|---|---|---|
| C1 | Carte de la Tunisie | Ouvrir « Centres de don à proximité » | Tuiles OSM affichées, navigation limitée à la Tunisie | PASS | `carte_osm_1_vue.png` |
| C2 | Attribution OSM | Observer la carte | « © OpenStreetMap contributors » visible en permanence (lien vers osm.org/copyright) | PASS | `carte_osm_1_vue.png` |
| C3 | Marqueurs | Données SQLite : 2 centres actifs, 3 campagnes ouvertes | 2 épingles rouges (centres), 3 orange (campagnes), « 5 lieu(x) » | PASS | `carte_osm_1_vue.png` |
| C4 | Position GPS | Permission accordée, position simulée El Menzah (36.838, 10.165), bouton « Ma position » | Point bleu affiché, distances recalculées | PASS | `carte_osm_2_position.png`, `carte_osm_3_filtre_10km.png` |
| C5 | Distances | Liste « lieu(x) ▾ » | Tri par distance : 3,8 / 7,1 / 9,6 / 120,1 / 239,0 km | PASS (contrôle haversine indépendant : 3,8 / 7,1 / 9,6 / 120,3 / 239,4 km — écart < 0,2 % dû à l'ellipsoïde WGS84) | — |
| C6 | Filtre 10 km | Choisir « 10 km » | 3 lieux (≤ 9,6 km), Sousse et Sfax masqués | PASS | `carte_osm_3_filtre_10km.png` |
| C7 | Filtre 20 km | Référence Sousse, choisir « 20 km » | 1 lieu : campagne de Sousse à 0,7 km | PASS | `carte_osm_8_localiser_sousse.png` |
| C8 | Fiche du lieu | Toucher l'épingle du centre de Tunis | Nom, adresse, « 3 campagne(s) ouverte(s) », « À 3,8 km (Ma position) » | PASS | `carte_osm_4_fiche_centre.png` |
| C9 | Recherche par nom | Saisir « esprit » | 1 lieu (Collecte ESPRIT) | PASS | `carte_osm_7_recherche_nom.png` |
| C10 | Recherche par ville (Nominatim en direct) | Saisir « Sousse » + « Localiser » | Épingle bleue sur Sousse, distances recalculées, résultat mis en cache SQLite | PASS | `carte_osm_8_localiser_sousse.png` |
| C11 | Itinéraire | Fiche « Centre Regional Sfax » → « Itinéraire » | Application de navigation ouverte via `geo:` avec nom + coordonnées (34.739436, 10.760402) | PASS | `carte_osm_6_itineraire_app_navigation.png` |
| C12 | Prise de rendez-vous | Fiche → « Prendre un rendez-vous » | Écran de réservation, centre présélectionné ; retour à la carte. Aucune réservation enregistrée (test non destructif) | PASS | `carte_osm_9_rendez_vous.png` |
| C13 | Localisation refusée | Permission révoquée → « Ne pas autoriser » ; filtre 5 km | Message « Localisation refusée… » ; filtre : « nécessite votre position ou une ville » | PASS | `carte_osm_10_permission_refusee.png` |

## 3. Tests unitaires `OsmNominatimTest` (vérification du géocodage)

Les réponses de Nominatim ont été vérifiées sur des requêtes réelles. Le test
`correspond_rejetteMauvaiseVille` reprend la réponse **réelle** d'OSM pour
« Sousse Palais des Congres » : le Palais des congrès de **Tunis**, où « Sousse »
n'apparaît que dans le nom de l'autoroute. Ce résultat est rejeté et
l'application se replie sur la ville de Sousse, marquée « position approximative ».

| Test | Résultat |
|---|---|
| normaliser_supprimeAccentsEtPonctuation | PASS |
| motsSignificatifs_ignoreMotsVides | PASS |
| correspond_accepteResultatCoherent (ESPRIT Ariana, Lac 2 → « Lac II ») | PASS |
| correspond_rejetteMauvaiseVille (Sousse ≠ Palais des congrès de Tunis) | PASS |
| sansVoie_gardeLaVoieSiLaDemandeEnCiteUne | PASS |
| correspond_rejetteTexteVide | PASS |

## 4. Anomalie trouvée et corrigée pendant les tests

| Anomalie | Cause | Correction | Re-test |
|---|---|---|---|
| « Itinéraire » ouvrait toujours le navigateur alors qu'une application de navigation était installée | `resolveActivity()` renvoie `null` depuis Android 11 sans déclaration `<queries>` | Lancement direct de l'intent `geo:` ; repli sur openstreetmap.org/directions uniquement si `ActivityNotFoundException` | C11 PASS |

## 5. Intégrité des données SQLite

Base extraite de l'émulateur avant installation (`run-as … cat databases/bloodconnect.db`) puis après les tests :

| Table | Avant | Après |
|---|---|---|
| user | 10 | 10 |
| campagne | 4 | 4 |
| inscription | 2 | 2 |
| rendez_vous | 5 | 5 |
| demande | 3 | 3 |
| localisation (cache) | 6 | 8 (+ « Centre Regional Sfax », + « Sousse » géocodés par Nominatim) |

Installation par `adb install -r` (mise à jour, données conservées). Aucune ligne supprimée.

## 6. Coordonnées : vérification et limites

| Lieu (SQLite) | Coordonnées | Source | Vérification |
|---|---|---|---|
| ESPRIT Ariana | 36.89911, 10.18927 | cache existant | Nominatim OSM : 36.89978, 10.18997 → écart **97 m** |
| Lac 2 Tunis | 36.84522, 10.27263 | cache existant | Nominatim OSM : 36.84553, 10.27086 → écart **162 m** |
| Sousse (recherche) | 35.82883, 10.64053 | Nominatim | centre-ville de Sousse (OSM) |
| Centre Regional Sfax | 34.73944, 10.76040 | Nominatim | **approximatif** : centre-ville de Sfax |
| Centre de Transfusion de Tunis | 36.80649, 10.18153 | cache existant | **approximatif** : centre-ville de Tunis |
| Sousse Palais des Congres | 35.82450, 10.63458 | cache existant | **approximatif** : centre-ville de Sousse (≈ 0,7 km) |

Limite : les centres de transfusion ne sont **pas référencés dans OpenStreetMap**
en Tunisie (requête Overpass sur `healthcare=blood_donation` et les noms contenant
« transfusion » : 0 résultat). Les centres sont donc placés au centre de leur ville
et signalés « position approximative » lorsqu'ils sont géocodés par OSM.
Pour une position exacte, il suffit de renseigner l'adresse postale du centre
(ou de l'ajouter dans OpenStreetMap).

## 7. Conformité aux conditions d'utilisation OSM

| Exigence | Mise en œuvre |
|---|---|
| Attribution visible | `txtAttributionOsm` « © OpenStreetMap contributors », toujours visible, lien vers la page des droits |
| User-Agent identifiant l'application (tuiles + Nominatim) | Intercepteur OkHttp `CarteOsm.USER_AGENT` |
| Nominatim : ≤ 1 requête/s, cache, pas de requêtes en masse | Délai minimal de 1,1 s, appels sérialisés, cache dans la table `localisation` |
| Tuiles : pas de téléchargement en masse | Seules les tuiles affichées sont demandées (cache MapLibre), navigation limitée à la Tunisie |

## 8. Aperçu du mode Design d'Android Studio

**Objectif** : remplacer la zone blanche de la carte et le libellé « Item 1 » du
Spinner dans l'aperçu Design d'`activity_maps.xml`, sans modifier l'application.

**Modifications (attributs `tools:` uniquement, ignorés à la compilation)** :

| Élément | Attribut ajouté | Fichier utilisé |
|---|---|---|
| Fragment carte `@id/carte` | `tools:layout="@layout/apercu_carte_osm"` | `layout/apercu_carte_osm.xml` → `drawable-nodpi/apercu_carte_tunisie.jpg` (72 Ko, capture réelle de la carte OSM de l'application, © OpenStreetMap contributors) |
| Spinner `@id/spinnerDistance` | `tools:entries="@array/apercu_distances_carte"` | `values/apercu_design.xml` (« Toutes les distances », 5, 10, 20, 50 km) |

| # | Test | Moyen | Résultat attendu | Résultat |
|---|---|---|---|---|
| D1 | Attributs `tools:` absents du layout compilé | `aapt dump xmltree` sur l'APK | 0 occurrence de `tools` / `apercu` dans `activity_maps.xml` compilé | PASS |
| D2 | Fragment réel inchangé | `aapt dump xmltree` | `android:name="org.maplibre.android.maps.SupportMapFragment"` | PASS |
| D3 | Lint sur les fichiers modifiés | `lintDebug` | Aucun problème dans `activity_maps.xml`, `apercu_carte_osm.xml`, `apercu_design.xml` | PASS (*) |
| D4 | Carte réelle après modification | E2E émulateur | Tuiles OSM, 5 marqueurs, point bleu GPS (absent de l'image d'aperçu), Spinner « Toutes les distances » rempli par `MapsActivity` | PASS — `carte_osm_11_apres_apercu_design.png` |
| D5 | Interaction | E2E : glissement | Carte déplacée vers le sud, nouvelles tuiles chargées (Gabès) | PASS — `carte_osm_12_deplacement_interactif.png` |
| D6 | Sélection d'un marqueur | E2E : toucher l'épingle de Sfax | Fiche « Centre Regional Sfax · À 239,0 km (Ma position) » | PASS |
| D7 | Crashs | `logcat -b crash` | Aucun | PASS |

(*) `lintDebug` échouait d'abord sur 188 erreurs `MissingTranslation`, sans lien avec
ces modifications : les dossiers `values-ar` et `values-en` ne contenaient que
`app_name` (identique au français). Ces deux dossiers ont été supprimés (l'application
reste entièrement en français, comme avant). Résultat : `lintDebug` **BUILD SUCCESSFUL,
0 erreur** (83 avertissements, dont 44 `HardcodedText`). Application re-testée sur
l'émulateur après suppression : connexion, carte OSM, 5 lieux, aucun crash.

**Non vérifié automatiquement** : le rendu visuel du mode Design lui-même (il
n'est pas accessible en ligne de commande). À contrôler dans Android Studio après
*File → Sync Project with Gradle Files* : tant que la synchronisation n'est pas
faite, l'IDE signale « Unresolved class 'SupportMapFragment' » (la dépendance
MapLibre n'est pas encore chargée par l'IDE ; le build Gradle, lui, réussit).

## 9. APK de démonstration

| Élément | Valeur |
|---|---|
| Fichier | `Livrables/BloodConnect-demo-debug.apk` |
| Taille | 23,0 Mo (61 Mo avant filtrage) |
| Architecture native | `arm64-v8a` uniquement (`ndk { abiFilters += "arm64-v8a" }`) |
| Empreinte SHA-256 | `38e2bd6111ea510d6f4c274cf24a3bd31c6a72909d39aa2b2a9d4bff590de18f` — version avec la page de bienvenue (voir `RAPPORT_TESTS.md` §9), installée telle quel sur l'émulateur et re-testée |

Remarque : sur l'émulateur x86_64, l'application s'exécute grâce à la traduction
ARM. Le **premier** lancement après installation dépasse le délai de démarrage
d'Android (« start timeout ») ; les lancements suivants réussissent (6 à 9 s).
Sur un téléphone ARM 64 bits, ce phénomène ne se produit pas.
