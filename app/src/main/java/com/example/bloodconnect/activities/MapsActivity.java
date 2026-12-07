package com.example.bloodconnect.activities;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.PointF;
import android.graphics.RectF;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.bloodconnect.Campagne;
import com.example.bloodconnect.R;
import com.example.bloodconnect.User;
import com.example.bloodconnect.carte.CarteOsm;
import com.example.bloodconnect.carte.OsmNominatim;
import com.example.bloodconnect.database.CampagneDB;
import com.example.bloodconnect.database.LocalisationDB;
import com.example.bloodconnect.database.RendezVousDB;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import org.maplibre.android.camera.CameraUpdateFactory;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.geometry.LatLngBounds;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.Style;
import org.maplibre.android.maps.SupportMapFragment;
import org.maplibre.android.style.expressions.Expression;
import org.maplibre.android.style.layers.Property;
import org.maplibre.android.style.layers.PropertyFactory;
import org.maplibre.android.style.layers.SymbolLayer;
import org.maplibre.android.style.sources.GeoJsonSource;
import org.maplibre.geojson.Feature;
import org.maplibre.geojson.FeatureCollection;
import org.maplibre.geojson.Point;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Centres de don et campagnes à proximité (espace Donneur).
// Carte OpenStreetMap affichée avec MapLibre Native (gratuit, sans clé API).
// Les coordonnées ne sont jamais saisies à la main : le nom du centre ou le
// lieu de la campagne (données SQLite) est géocodé par Nominatim (OSM),
// vérifié, puis mis en cache dans la table « localisation ».
// Acteur : Donneur. Il voit les centres (rouge) et les campagnes (orange), la distance depuis sa position GPS,
// et peut lancer un itinéraire ou prendre un rendez-vous dans le centre choisi.
public class MapsActivity extends BaseActivity {        // héritage : session, filtres et méthodes communes

    private static final int CODE_PERMISSION = 101;     // numéro pour reconnaître notre demande de permission GPS

    // Identifiants MapLibre (source GeoJSON, couche et images des marqueurs)
    private static final String SOURCE_LIEUX = "lieux";
    private static final String COUCHE_LIEUX = "couche-lieux";
    private static final String ICONE_CENTRE = "pin-centre";
    private static final String ICONE_CAMPAGNE = "pin-campagne";
    private static final String ICONE_REFERENCE = "pin-reference";
    private static final String ICONE_POSITION = "point-position";

    private static final String[] DISTANCES = {         // choix du filtre de distance
            "Toutes les distances", "5 km", "10 km", "20 km", "50 km"
    };
    private static final int[] DISTANCES_KM = {0, 5, 10, 20, 50};   // valeurs en km (0 = pas de limite)

    // Un lieu affiché sur la carte : centre de don ou campagne
    static class Lieu {                                 // classe interne : un point à afficher
        boolean estCentre;                              // true = centre, false = campagne
        String nom;
        String requete;      // texte géocodé
        String infos;
        int agentId;                                    // id du centre (pour le rendez-vous)
        LocalisationDB.Point point;                     // latitude, longitude et adresse
        float distanceKm = -1;                          // -1 = distance inconnue
    }

    private EditText edtRecherche;
    private Spinner spinnerDistance;
    private TextView txtNombre, txtMessage;
    private View fiche;                                 // fiche du lieu sélectionné (en bas de l'écran)

    private MapLibreMap carte;                          // la carte MapLibre
    private Style styleCarte;
    private LocalisationDB localisationDB;              // DAO du cache des coordonnées
    private OsmNominatim nominatim;                     // service Internet de géocodage (OkHttp + JSON)
    private FusedLocationProviderClient localisationClient;   // service Google de localisation GPS

    private final ArrayList<Lieu> lieux = new ArrayList<>();   // tous les lieux lus dans SQLite
    private final ArrayList<Lieu> lieuxAffiches = new ArrayList<>();   // lieux après recherche et filtre

    // Point de référence pour les distances : position GPS ou ville recherchée
    private LatLng reference;
    private String origineReference;

    // Dernière position GPS du donneur (point bleu)
    private LatLng maPosition;

    private Lieu lieuSelectionne;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();   // thread d'arrière-plan : le réseau est interdit sur le thread principal
    private final Handler ui = new Handler(Looper.getMainLooper());   // permet de revenir sur le thread principal (interface)

    // Appelée à l'ouverture : contrôle du rôle, carte, boutons, données et GPS
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);             // exécute le onCreate de BaseActivity

        if (!allow(User.ROLE_DONNEUR)) {                // contrôle du rôle : réservé au Donneur
            return;
        }

        // MapLibre doit être prêt avant l'inflation du fragment carte
        CarteOsm.initialiser(this);                     // initialise MapLibre

        setContentView(R.layout.activity_maps);         // affiche le fichier XML de l'écran

        localisationDB = new LocalisationDB(helper);    // crée le DAO du cache
        nominatim = new OsmNominatim(CarteOsm.client());   // client OkHttp partagé
        localisationClient = LocationServices.getFusedLocationProviderClient(this);   // accès à la position GPS

        edtRecherche = findViewById(R.id.edtRechercheCarte);   // récupère les composants du XML
        spinnerDistance = findViewById(R.id.spinnerDistance);
        txtNombre = findViewById(R.id.txtNombreLieux);
        txtMessage = findViewById(R.id.txtMessageCarte);
        fiche = findViewById(R.id.ficheLieu);

        findViewById(R.id.btnRetourCarte).setOnClickListener(v -> finish());   // bouton Retour
        findViewById(R.id.btnFermerFiche).setOnClickListener(v -> fermerFiche());   // ferme la fiche du lieu
        findViewById(R.id.btnItineraire).setOnClickListener(v -> ouvrirItineraire());   // bouton Itinéraire
        findViewById(R.id.btnRdvLieu).setOnClickListener(v -> prendreRendezVous());   // bouton Prendre rendez-vous
        findViewById(R.id.btnLocaliserVille).setOnClickListener(v -> localiserTexte());   // bouton chercher une ville
        findViewById(R.id.btnMaPosition).setOnClickListener(v -> demanderPosition());   // bouton Ma position (GPS)

        // Attribution OpenStreetMap (obligatoire) : lien vers la page des droits
        findViewById(R.id.txtAttributionOsm).setOnClickListener(v ->
                ouvrirLien(Uri.parse(CarteOsm.URL_COPYRIGHT)));

        // Liste des résultats (alternative aux marqueurs : accessibilité,
        // et seule sélection possible si la carte ne peut pas s'afficher)
        txtNombre.setOnClickListener(v -> afficherListeResultats());   // clic sur le nombre : liste des résultats

        edtRecherche.setOnEditorActionListener((v, action, e) -> {   // touche Rechercher du clavier
            if (action == EditorInfo.IME_ACTION_SEARCH) {
                localiserTexte();
                return true;
            }
            return false;
        });

        remplirFiltre(spinnerDistance, DISTANCES, this::afficher);   // Spinner des distances
        surSaisie(edtRecherche, this::afficher);        // filtre à chaque lettre

        chargerLieux();                                 // lit les centres et campagnes dans SQLite

        SupportMapFragment fragment = (SupportMapFragment)   // fragment qui contient la carte dans le XML
                getSupportFragmentManager().findFragmentById(R.id.carte);

        if (fragment != null) {
            fragment.getMapAsync(this::carteprete);     // la carte se charge ; carteprete est appelée quand elle est prête
        }

        demanderPosition();                             // demande la permission GPS puis lit la position
    }

    // ------------------------------------------------------------------
    // Données SQLite : centres actifs et campagnes ouvertes
    // ------------------------------------------------------------------

    // Crée la liste des lieux : un par centre actif et un par campagne ouverte
    private void chargerLieux() {

        int nbCampagnesParCentre;

        ArrayList<Campagne> campagnes = new CampagneDB(helper).consulterCampagnesOuvertes();   // appel DAO : campagnes ouvertes

        for (User centre : new RendezVousDB(helper).listerCentres()) {   // appel DAO : centres actifs

            nbCampagnesParCentre = 0;
            for (Campagne c : campagnes) {
                if (c.getAgentId() == centre.getId()) {   // compte les campagnes de ce centre
                    nbCampagnesParCentre++;
                }
            }

            Lieu l = new Lieu();                        // un lieu pour le centre
            l.estCentre = true;
            l.nom = centre.getNom();
            l.requete = centre.getNom();                // on géocode le nom du centre
            l.agentId = centre.getId();
            l.infos = getString(R.string.carte_infos_centre, nbCampagnesParCentre);
            lieux.add(l);                               // ajoute le lieu
        }

        for (Campagne c : campagnes) {

            Lieu l = new Lieu();
            l.estCentre = false;
            l.nom = c.getTitre();
            l.requete = c.getLieu();                    // on géocode le lieu de la campagne
            l.agentId = c.getAgentId();
            l.infos = getString(R.string.carte_infos_campagne, versAffichage(c.getDate()),
                    com.example.bloodconnect.ui.Traduction.libelle(this, c.getStatut()), texte(c.getNomCentre()));
            lieux.add(l);
        }

        geocoderLieux();                                // cherche les coordonnées
    }

    // Géocodage en arrière-plan (cache SQLite d'abord, puis Nominatim)
    private void geocoderLieux() {

        afficherMessage(getString(R.string.msg_localisation_des_centres_et_campagnes));

        executor.execute(() -> {                        // code exécuté en arrière-plan

            int nonLocalises = 0;

            for (Lieu l : lieux) {

                if (Thread.currentThread().isInterrupted()) {
                    return; // activité fermée
                }

                l.point = localiser(l.requete);         // cache SQLite ou Internet

                if (l.point == null) {
                    nonLocalises++;
                }
            }

            final int nb = nonLocalises;

            ui.post(() -> {                             // retour sur le thread principal pour modifier l'écran
                if (isFinishing()) {                    // l'écran a été fermé entre-temps
                    return;
                }
                if (nb > 0) {
                    afficherMessage(getString(R.string.carte_non_localises, nb));
                } else {
                    masquerMessage();
                }
                calculerDistances();                    // distances depuis la référence
                afficher();                             // met à jour la carte
            });
        });
    }

    // Cache SQLite, sinon Nominatim (résultat enregistré). Thread de fond uniquement.
    private LocalisationDB.Point localiser(String texte) {

        if (texte == null || texte.trim().isEmpty()) {
            return null;
        }

        LocalisationDB.Point p = localisationDB.trouver(texte);   // appel DAO : coordonnées déjà en cache ?

        if (p == null) {
            p = nominatim.chercher(texte);              // sinon requête HTTP à Nominatim
            if (p != null) {
                localisationDB.enregistrer(texte, p, aujourdhui());   // garde le résultat dans SQLite
            }
        }

        return p;
    }

    // ------------------------------------------------------------------
    // Carte (OpenStreetMap / MapLibre)
    // ------------------------------------------------------------------

    // Appelée quand la carte MapLibre est prête : réglages, style OSM et couche des épingles
    private void carteprete(MapLibreMap map) {

        carte = map;                                    // garde la carte

        // Carte de la Tunisie, sans rotation (lecture plus simple)
        carte.moveCamera(CameraUpdateFactory.newLatLngZoom(   // centre la vue sur la Tunisie
                CarteOsm.CENTRE_TUNISIE, CarteOsm.ZOOM_TUNISIE));
        carte.setLatLngBoundsForCameraTarget(CarteOsm.LIMITES_TUNISIE);   // empêche de sortir de la Tunisie
        carte.setMinZoomPreference(4.5);
        carte.setMaxZoomPreference(18);

        carte.getUiSettings().setRotateGesturesEnabled(false);   // pas de rotation
        carte.getUiSettings().setTiltGesturesEnabled(false);
        carte.getUiSettings().setCompassEnabled(false);
        // L'attribution OSM est affichée en permanence par txtAttributionOsm
        carte.getUiSettings().setAttributionEnabled(false);
        carte.getUiSettings().setLogoEnabled(false);

        carte.addOnMapClickListener(this::clicCarte);   // clic sur la carte

        carte.setStyle(new Style.Builder()              // style OpenStreetMap + images des épingles
                .fromJson(CarteOsm.STYLE_OSM)
                .withImage(ICONE_CENTRE, CarteOsm.epingle(this, Color.parseColor("#D3122F")))
                .withImage(ICONE_CAMPAGNE, CarteOsm.epingle(this, Color.parseColor("#F57C00")))
                .withImage(ICONE_REFERENCE, CarteOsm.epingle(this, Color.parseColor("#1A73E8")))
                .withImage(ICONE_POSITION, CarteOsm.pointPosition(this)), style -> {

            style.addSource(new GeoJsonSource(SOURCE_LIEUX));   // source GeoJSON : la liste des points

            SymbolLayer couche = new SymbolLayer(COUCHE_LIEUX, SOURCE_LIEUX)   // couche qui dessine une icône par point
                    .withProperties(
                            PropertyFactory.iconImage(Expression.get("icone")),   // l'icône vient de la propriété icone de chaque point
                            PropertyFactory.iconAnchor(Expression.get("ancre")),
                            PropertyFactory.iconAllowOverlap(true),
                            PropertyFactory.iconIgnorePlacement(true));

            // Les épingles des lieux passent au-dessus du point de position
            couche.setProperties(PropertyFactory.symbolSortKey(Expression.get("ordre")));

            style.addLayer(couche);                     // ajoute la couche à la carte

            styleCarte = style;                         // style prêt
            afficher();                                 // place les épingles
        });
    }

    // Toucher une épingle : afficher sa fiche ; ailleurs : fermer la fiche
    private boolean clicCarte(@NonNull LatLng point) {

        if (carte == null || styleCarte == null) {
            return false;
        }

        PointF ecran = carte.getProjection().toScreenLocation(point);   // position du doigt en pixels
        float d = getResources().getDisplayMetrics().density;

        // Zone de toucher autour du doigt (comparée à l'emprise des épingles)
        RectF zone = new RectF(ecran.x - 12 * d, ecran.y - 12 * d,
                ecran.x + 12 * d, ecran.y + 12 * d);

        for (Feature f : carte.queryRenderedFeatures(zone, COUCHE_LIEUX)) {   // épingles dessinées sous le doigt

            Number index = f.hasProperty("index") ? f.getNumberProperty("index") : null;   // position du lieu dans lieuxAffiches

            if (index != null && index.intValue() >= 0 && index.intValue() < lieuxAffiches.size()) {
                selectionner(lieuxAffiches.get(index.intValue()));   // affiche la fiche de ce lieu
                return true;
            }
        }

        fermerFiche();                                  // clic ailleurs : ferme la fiche
        return true;
    }

    // Afficher les marqueurs qui respectent la recherche et le filtre de distance
    private void afficher() {

        if (txtNombre == null) {
            return;
        }

        String mot = edtRecherche.getText().toString().trim().toLowerCase(Locale.ROOT);   // texte recherché

        int index = spinnerDistance.getSelectedItemPosition();
        int maxKm = index >= 0 ? DISTANCES_KM[index] : 0;   // distance maximale choisie

        lieuxAffiches.clear();

        for (Lieu l : lieux) {

            if (l.point == null) {                      // lieu non localisé : ignoré
                continue;
            }

            if (!contientMot(mot, l.nom, l.requete, l.point.adresse, l.infos)) {   // ne contient pas le mot : ignoré
                continue;
            }

            if (maxKm > 0 && (l.distanceKm < 0 || l.distanceKm > maxKm)) {   // trop loin : ignoré
                continue;
            }

            lieuxAffiches.add(l);                       // lieu affiché
        }

        txtNombre.setText(getString(R.string.carte_nombre, lieuxAffiches.size()));   // nombre de lieux

        if (maxKm > 0 && reference == null) {
            afficherMessage(getString(R.string.carte_filtre_sans_position));
        }

        if (carte == null || styleCarte == null) {      // carte pas encore prête
            return;
        }

        GeoJsonSource source = styleCarte.getSourceAs(SOURCE_LIEUX);   // source GeoJSON des épingles

        if (source == null) {
            return;
        }

        List<Feature> marqueurs = new ArrayList<>();
        List<LatLng> points = new ArrayList<>();

        // Position GPS du donneur : point bleu
        if (maPosition != null) {
            marqueurs.add(marqueur(maPosition, ICONE_POSITION, Property.ICON_ANCHOR_CENTER, -1, 0));   // point bleu de ma position
        }

        // Point de référence (position GPS ou ville recherchée)
        if (reference != null) {
            if (!reference.equals(maPosition)) {
                marqueurs.add(marqueur(reference, ICONE_REFERENCE,
                        Property.ICON_ANCHOR_BOTTOM, -1, 1));
            }
            points.add(reference);
        }

        // Centres (rouge) et campagnes (orange) ; « index » relie l'épingle au lieu
        for (int i = 0; i < lieuxAffiches.size(); i++) {   // une épingle par lieu affiché

            Lieu l = lieuxAffiches.get(i);
            LatLng p = new LatLng(l.point.latitude, l.point.longitude);   // coordonnées du lieu

            marqueurs.add(marqueur(p, l.estCentre ? ICONE_CENTRE : ICONE_CAMPAGNE,
                    Property.ICON_ANCHOR_BOTTOM, i, l.estCentre ? 3 : 2));
            points.add(p);
        }

        source.setGeoJson(FeatureCollection.fromFeatures(marqueurs));   // envoie tous les points à la carte

        cadrer(points);                                 // ajuste le zoom pour tout voir
    }

    // Crée un point GeoJSON avec ses propriétés (icône, ancre, index, ordre)
    private static Feature marqueur(LatLng p, String icone, String ancre, int index, int ordre) {

        Feature f = Feature.fromGeometry(Point.fromLngLat(p.getLongitude(), p.getLatitude()));   // point (longitude, latitude)
        f.addStringProperty("icone", icone);            // propriétés lues par la couche
        f.addStringProperty("ancre", ancre);
        f.addNumberProperty("index", index);
        f.addNumberProperty("ordre", ordre);
        return f;
    }

    // Cadrer la caméra sur les points affichés
    private void cadrer(List<LatLng> points) {

        if (points.isEmpty()) {
            return;
        }

        LatLng premier = points.get(0);
        boolean tousIdentiques = true;

        for (LatLng p : points) {
            if (!p.equals(premier)) {
                tousIdentiques = false;
                break;
            }
        }

        if (tousIdentiques) {                           // un seul endroit : zoom fixe
            carte.moveCamera(CameraUpdateFactory.newLatLngZoom(premier, 12));
            return;
        }

        LatLngBounds.Builder limites = new LatLngBounds.Builder();   // rectangle qui contient tous les points
        for (LatLng p : points) {
            limites.include(p);
        }

        int marge = Math.round(56 * getResources().getDisplayMetrics().density);

        try {
            carte.moveCamera(CameraUpdateFactory.newLatLngBounds(limites.build(), marge));   // zoom pour voir tout le rectangle
        } catch (RuntimeException e) {
            // carte pas encore mesurée : on réessaiera au prochain affichage
        }
    }

    // ------------------------------------------------------------------
    // Fiche du lieu sélectionné
    // ------------------------------------------------------------------

    // Affiche la fiche du lieu choisi (nom, adresse, infos, distance)
    private void selectionner(Lieu l) {

        lieuSelectionne = l;                            // garde le lieu choisi

        ((TextView) findViewById(R.id.txtNomLieu)).setText(l.nom);   // nom du lieu
        ((TextView) findViewById(R.id.txtAdresseLieu)).setText(
                adresseAffichee(l.point.adresse != null ? l.point.adresse : l.requete));
        ((TextView) findViewById(R.id.txtInfosLieu)).setText(l.infos);
        ((ImageView) findViewById(R.id.imgTypeLieu)).setImageResource(   // icône centre ou campagne
                l.estCentre ? R.drawable.ic_centre : R.drawable.ic_campagne);

        TextView distance = findViewById(R.id.txtDistanceLieu);

        if (l.distanceKm >= 0) {                        // distance connue
            distance.setText(getString(R.string.carte_distance,
                    String.format(Locale.FRANCE, "%.1f", l.distanceKm), origineReference));
            com.example.bloodconnect.ui.Badge.succes(distance);   // badge vert
        } else {
            distance.setText(R.string.carte_distance_inconnue);
            com.example.bloodconnect.ui.Badge.attente(distance);   // badge orange
        }

        // Apparition de la fiche : glissement depuis le bas (présentation)
        if (fiche.getVisibility() != View.VISIBLE) {    // fiche cachée : animation d'apparition
            fiche.setAlpha(0f);
            fiche.setTranslationY(80 * getResources().getDisplayMetrics().density);
            fiche.setVisibility(View.VISIBLE);          // rend la fiche visible
            fiche.animate().alpha(1f).translationY(0f).setDuration(280)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f))
                    .start();
        }
    }

    // Mention « position approximative » du géocodage traduite à l'affichage
    private String adresseAffichee(String adresse) {

        String suffixe = com.example.bloodconnect.carte.OsmNominatim.APPROXIMATIF;

        if (adresse != null && adresse.endsWith(suffixe)) {   // adresse approximative
            return adresse.substring(0, adresse.length() - suffixe.length())
                    + " " + getString(R.string.carte_approximatif);
        }

        return adresse;
    }

    // Résultats affichés, triés par distance quand elle est connue
    private void afficherListeResultats() {

        if (lieuxAffiches.isEmpty()) {
            msg(getString(R.string.msg_aucun_lieu_a_afficher));
            return;
        }

        ArrayList<Lieu> tries = new ArrayList<>(lieuxAffiches);   // copie de la liste
        tries.sort((a, b) -> Float.compare(             // tri par distance (inconnue = à la fin)
                a.distanceKm < 0 ? Float.MAX_VALUE : a.distanceKm,
                b.distanceKm < 0 ? Float.MAX_VALUE : b.distanceKm));

        String[] libelles = new String[tries.size()];

        for (int i = 0; i < tries.size(); i++) {        // un texte par lieu
            Lieu l = tries.get(i);
            libelles[i] = getString(l.estCentre ? R.string.carte_libelle_centre : R.string.carte_libelle_campagne, l.nom)
                    + (l.distanceKm >= 0
                    ? String.format(Locale.FRANCE, " — %.1f km", l.distanceKm) : "");
        }

        new androidx.appcompat.app.AlertDialog.Builder(this)   // boîte avec la liste des résultats
                .setTitle(R.string.carte_resultats)
                .setItems(libelles, (d, i) -> {         // clic sur un résultat
                    Lieu l = tries.get(i);
                    selectionner(l);                    // affiche sa fiche
                    if (carte != null) {
                        carte.animateCamera(CameraUpdateFactory.newLatLngZoom(   // zoome sur ce lieu
                                new LatLng(l.point.latitude, l.point.longitude), 14f));
                    }
                })
                .setNegativeButton(R.string.msg_fermer, null)
                .show();
    }

    // Cache la fiche du lieu
    private void fermerFiche() {
        lieuSelectionne = null;
        fiche.setVisibility(View.GONE);                 // cache la fiche
    }

    // Itinéraire : application de navigation installée au choix (URI « geo: »
    // standard : OsmAnd, Organic Maps, Google Maps…), sinon le calcul
    // d'itinéraire du site OpenStreetMap dans le navigateur.
    private void ouvrirItineraire() {

        if (lieuSelectionne == null) {
            return;
        }

        String lat = String.format(Locale.ROOT, "%.6f", lieuSelectionne.point.latitude);   // latitude en texte
        String lng = String.format(Locale.ROOT, "%.6f", lieuSelectionne.point.longitude);

        Uri geo = Uri.parse("geo:" + lat + "," + lng + "?q=" + lat + "," + lng
                + "(" + Uri.encode(lieuSelectionne.nom) + ")");

        // Lancement direct (pas de resolveActivity : sans <queries>, il renvoie
        // toujours null depuis Android 11)
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, geo));   // Intent ACTION_VIEW : ouvre une application de navigation
            return;
        } catch (ActivityNotFoundException e) {         // aucune application ne sait ouvrir geo:
            // aucune application de navigation : site OpenStreetMap
        }

        // Sinon : page d'itinéraire du site OpenStreetMap dans le navigateur
        String depart = maPosition != null
                ? String.format(Locale.ROOT, "%.6f,%.6f",
                maPosition.getLatitude(), maPosition.getLongitude()) : "";

        ouvrirLien(Uri.parse("https://www.openstreetmap.org/directions"
                + "?engine=fossgis_osrm_car&route=" + depart + "%3B" + lat + "%2C" + lng));
    }

    // Ouvre un lien dans le navigateur
    private void ouvrirLien(Uri uri) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));   // Intent : afficher ce lien
        } catch (ActivityNotFoundException e) {
            msg(getString(R.string.msg_aucune_application_pour_ouvrir_ce_lien));   // Toast si aucune application
        }
    }

    // Réservation existante, avec le centre présélectionné
    private void prendreRendezVous() {

        if (lieuSelectionne == null) {
            return;
        }

        Intent intent = intentVers(PrendreRendezVousActivity.class);   // Intent qui garde la session
        intent.putExtra(PrendreRendezVousActivity.EXTRA_CENTRE_ID, lieuSelectionne.agentId);   // envoie l'id du centre à présélectionner
        startActivity(intent);                          // ouvre la prise de rendez-vous
    }

    // ------------------------------------------------------------------
    // Position du donneur
    // ------------------------------------------------------------------

    // Vérifie si l'utilisateur a autorisé la localisation (précise ou approximative)
    private boolean permissionAccordee() {
        return ContextCompat.checkSelfPermission(this,   // permission déjà accordée ?
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    // Lit la position si la permission est accordée, sinon la demande
    private void demanderPosition() {

        if (permissionAccordee()) {
            lirePosition();                             // permission OK : on lit la position
        } else {
            ActivityCompat.requestPermissions(this, new String[]{   // affiche la fenêtre Android Autoriser / Refuser
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            }, CODE_PERMISSION);
        }
    }

    // Appelée par Android après la réponse à la demande de permission
    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {

        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode != CODE_PERMISSION) {           // ce n'est pas notre demande
            return;
        }

        if (permissionAccordee()) {                     // accordée : on lit la position
            lirePosition();
        } else {
            afficherMessage(getString(R.string.carte_permission_refusee));   // refusée : message
        }
    }

    // Lit la position GPS actuelle (sinon la dernière connue)
    @SuppressLint("MissingPermission")
    private void lirePosition() {

        localisationClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)   // demande la position actuelle
                .addOnSuccessListener(position -> {     // appelé quand la position arrive
                    if (position != null) {
                        positionGps(position);          // position reçue
                    } else {
                        localisationClient.getLastLocation().addOnSuccessListener(derniere -> {   // sinon dernière position connue
                            if (derniere != null) {
                                positionGps(derniere);
                            } else {
                                afficherMessage(getString(R.string.carte_position_indisponible));
                            }
                        });
                    }
                })
                .addOnFailureListener(e ->              // échec de la localisation
                        afficherMessage(getString(R.string.carte_position_indisponible)));
    }

    // Recherche manuelle : la ville / adresse saisie devient le point de référence
    private void localiserTexte() {

        String texte = edtRecherche.getText().toString().trim();   // ville ou adresse saisie

        if (texte.length() < 2) {                       // au moins 2 caractères
            edtRecherche.setError(getString(R.string.msg_saisissez_une_ville_ou_une_adresse));
            return;
        }

        afficherMessage(getString(R.string.carte_recherche_de, texte));

        executor.execute(() -> {                        // recherche en arrière-plan (réseau)

            final LocalisationDB.Point resultat = localiser(texte);   // cache SQLite ou Nominatim

            ui.post(() -> {                             // retour sur le thread principal
                if (isFinishing()) {
                    return;
                }
                if (resultat == null) {                 // lieu introuvable
                    afficherMessage(getString(R.string.carte_lieu_introuvable, texte));
                    return;
                }
                masquerMessage();
                // On garde la position trouvée, et on vide le texte pour
                // ne pas filtrer les centres sur le nom de la ville
                edtRecherche.setText("");
                definirReference(resultat.latitude, resultat.longitude, texte);   // la ville devient le point de référence
            });
        });
    }

    // Position GPS reçue : point bleu + référence des distances
    private void positionGps(Location position) {

        if (isFinishing()) {
            return;
        }

        maPosition = new LatLng(position.getLatitude(), position.getLongitude());   // position du donneur
        definirReference(position.getLatitude(), position.getLongitude(),   // référence des distances = ma position
                getString(R.string.carte_ma_position));
    }

    // Change le point de référence puis recalcule distances et affichage
    private void definirReference(double lat, double lng, String origine) {

        reference = new LatLng(lat, lng);               // nouveau point de référence
        origineReference = origine;

        calculerDistances();                            // recalcule toutes les distances
        afficher();                                     // met à jour la carte

        if (lieuSelectionne != null) {
            selectionner(lieuSelectionne);
        }
    }

    // Calcule la distance en km entre la référence et chaque lieu
    private void calculerDistances() {

        float[] resultat = new float[1];                // Android écrit la distance dans ce tableau

        for (Lieu l : lieux) {

            if (reference == null || l.point == null) {   // pas de référence : distance inconnue
                l.distanceKm = -1;
                continue;
            }

            Location.distanceBetween(reference.getLatitude(), reference.getLongitude(),   // distance en mètres entre deux coordonnées
                    l.point.latitude, l.point.longitude, resultat);

            l.distanceKm = resultat[0] / 1000f;         // mètres -> kilomètres
        }
    }

    // Affiche un message sur la carte
    private void afficherMessage(String message) {
        txtMessage.setText(message);
        txtMessage.setVisibility(View.VISIBLE);
    }

    // Cache le message
    private void masquerMessage() {
        txtMessage.setVisibility(View.GONE);
    }

    // Appelée à la fermeture : arrête le thread d'arrière-plan
    @Override
    protected void onDestroy() {
        executor.shutdownNow();                         // stoppe les recherches en cours
        super.onDestroy();
    }
}
