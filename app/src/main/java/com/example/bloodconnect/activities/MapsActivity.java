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
public class MapsActivity extends BaseActivity {

    private static final int CODE_PERMISSION = 101;

    // Identifiants MapLibre (source GeoJSON, couche et images des marqueurs)
    private static final String SOURCE_LIEUX = "lieux";
    private static final String COUCHE_LIEUX = "couche-lieux";
    private static final String ICONE_CENTRE = "pin-centre";
    private static final String ICONE_CAMPAGNE = "pin-campagne";
    private static final String ICONE_REFERENCE = "pin-reference";
    private static final String ICONE_POSITION = "point-position";

    private static final String[] DISTANCES = {
            "Toutes les distances", "5 km", "10 km", "20 km", "50 km"
    };
    private static final int[] DISTANCES_KM = {0, 5, 10, 20, 50};

    // Un lieu affiché sur la carte : centre de don ou campagne
    static class Lieu {
        boolean estCentre;
        String nom;
        String requete;      // texte géocodé
        String infos;
        int agentId;
        LocalisationDB.Point point;
        float distanceKm = -1;
    }

    private EditText edtRecherche;
    private Spinner spinnerDistance;
    private TextView txtNombre, txtMessage;
    private View fiche;

    private MapLibreMap carte;
    private Style styleCarte;
    private LocalisationDB localisationDB;
    private OsmNominatim nominatim;
    private FusedLocationProviderClient localisationClient;

    private final ArrayList<Lieu> lieux = new ArrayList<>();
    private final ArrayList<Lieu> lieuxAffiches = new ArrayList<>();

    // Point de référence pour les distances : position GPS ou ville recherchée
    private LatLng reference;
    private String origineReference;

    // Dernière position GPS du donneur (point bleu)
    private LatLng maPosition;

    private Lieu lieuSelectionne;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        if (!allow(User.ROLE_DONNEUR)) {
            return;
        }

        // MapLibre doit être prêt avant l'inflation du fragment carte
        CarteOsm.initialiser(this);

        setContentView(R.layout.activity_maps);

        localisationDB = new LocalisationDB(helper);
        nominatim = new OsmNominatim(CarteOsm.client());
        localisationClient = LocationServices.getFusedLocationProviderClient(this);

        edtRecherche = findViewById(R.id.edtRechercheCarte);
        spinnerDistance = findViewById(R.id.spinnerDistance);
        txtNombre = findViewById(R.id.txtNombreLieux);
        txtMessage = findViewById(R.id.txtMessageCarte);
        fiche = findViewById(R.id.ficheLieu);

        findViewById(R.id.btnRetourCarte).setOnClickListener(v -> finish());
        findViewById(R.id.btnFermerFiche).setOnClickListener(v -> fermerFiche());
        findViewById(R.id.btnItineraire).setOnClickListener(v -> ouvrirItineraire());
        findViewById(R.id.btnRdvLieu).setOnClickListener(v -> prendreRendezVous());
        findViewById(R.id.btnLocaliserVille).setOnClickListener(v -> localiserTexte());
        findViewById(R.id.btnMaPosition).setOnClickListener(v -> demanderPosition());

        // Attribution OpenStreetMap (obligatoire) : lien vers la page des droits
        findViewById(R.id.txtAttributionOsm).setOnClickListener(v ->
                ouvrirLien(Uri.parse(CarteOsm.URL_COPYRIGHT)));

        // Liste des résultats (alternative aux marqueurs : accessibilité,
        // et seule sélection possible si la carte ne peut pas s'afficher)
        txtNombre.setOnClickListener(v -> afficherListeResultats());

        edtRecherche.setOnEditorActionListener((v, action, e) -> {
            if (action == EditorInfo.IME_ACTION_SEARCH) {
                localiserTexte();
                return true;
            }
            return false;
        });

        remplirFiltre(spinnerDistance, DISTANCES, this::afficher);
        surSaisie(edtRecherche, this::afficher);

        chargerLieux();

        SupportMapFragment fragment = (SupportMapFragment)
                getSupportFragmentManager().findFragmentById(R.id.carte);

        if (fragment != null) {
            fragment.getMapAsync(this::carteprete);
        }

        demanderPosition();
    }

    // ------------------------------------------------------------------
    // Données SQLite : centres actifs et campagnes ouvertes
    // ------------------------------------------------------------------

    private void chargerLieux() {

        int nbCampagnesParCentre;

        ArrayList<Campagne> campagnes = new CampagneDB(helper).consulterCampagnesOuvertes();

        for (User centre : new RendezVousDB(helper).listerCentres()) {

            nbCampagnesParCentre = 0;
            for (Campagne c : campagnes) {
                if (c.getAgentId() == centre.getId()) {
                    nbCampagnesParCentre++;
                }
            }

            Lieu l = new Lieu();
            l.estCentre = true;
            l.nom = centre.getNom();
            l.requete = centre.getNom();
            l.agentId = centre.getId();
            l.infos = getString(R.string.carte_infos_centre, nbCampagnesParCentre);
            lieux.add(l);
        }

        for (Campagne c : campagnes) {

            Lieu l = new Lieu();
            l.estCentre = false;
            l.nom = c.getTitre();
            l.requete = c.getLieu();
            l.agentId = c.getAgentId();
            l.infos = getString(R.string.carte_infos_campagne, versAffichage(c.getDate()),
                    com.example.bloodconnect.ui.Traduction.libelle(this, c.getStatut()), texte(c.getNomCentre()));
            lieux.add(l);
        }

        geocoderLieux();
    }

    // Géocodage en arrière-plan (cache SQLite d'abord, puis Nominatim)
    private void geocoderLieux() {

        afficherMessage(getString(R.string.msg_localisation_des_centres_et_campagnes));

        executor.execute(() -> {

            int nonLocalises = 0;

            for (Lieu l : lieux) {

                if (Thread.currentThread().isInterrupted()) {
                    return; // activité fermée
                }

                l.point = localiser(l.requete);

                if (l.point == null) {
                    nonLocalises++;
                }
            }

            final int nb = nonLocalises;

            ui.post(() -> {
                if (isFinishing()) {
                    return;
                }
                if (nb > 0) {
                    afficherMessage(getString(R.string.carte_non_localises, nb));
                } else {
                    masquerMessage();
                }
                calculerDistances();
                afficher();
            });
        });
    }

    // Cache SQLite, sinon Nominatim (résultat enregistré). Thread de fond uniquement.
    private LocalisationDB.Point localiser(String texte) {

        if (texte == null || texte.trim().isEmpty()) {
            return null;
        }

        LocalisationDB.Point p = localisationDB.trouver(texte);

        if (p == null) {
            p = nominatim.chercher(texte);
            if (p != null) {
                localisationDB.enregistrer(texte, p, aujourdhui());
            }
        }

        return p;
    }

    // ------------------------------------------------------------------
    // Carte (OpenStreetMap / MapLibre)
    // ------------------------------------------------------------------

    private void carteprete(MapLibreMap map) {

        carte = map;

        // Carte de la Tunisie, sans rotation (lecture plus simple)
        carte.moveCamera(CameraUpdateFactory.newLatLngZoom(
                CarteOsm.CENTRE_TUNISIE, CarteOsm.ZOOM_TUNISIE));
        carte.setLatLngBoundsForCameraTarget(CarteOsm.LIMITES_TUNISIE);
        carte.setMinZoomPreference(4.5);
        carte.setMaxZoomPreference(18);

        carte.getUiSettings().setRotateGesturesEnabled(false);
        carte.getUiSettings().setTiltGesturesEnabled(false);
        carte.getUiSettings().setCompassEnabled(false);
        // L'attribution OSM est affichée en permanence par txtAttributionOsm
        carte.getUiSettings().setAttributionEnabled(false);
        carte.getUiSettings().setLogoEnabled(false);

        carte.addOnMapClickListener(this::clicCarte);

        carte.setStyle(new Style.Builder()
                .fromJson(CarteOsm.STYLE_OSM)
                .withImage(ICONE_CENTRE, CarteOsm.epingle(this, Color.parseColor("#D3122F")))
                .withImage(ICONE_CAMPAGNE, CarteOsm.epingle(this, Color.parseColor("#F57C00")))
                .withImage(ICONE_REFERENCE, CarteOsm.epingle(this, Color.parseColor("#1A73E8")))
                .withImage(ICONE_POSITION, CarteOsm.pointPosition(this)), style -> {

            style.addSource(new GeoJsonSource(SOURCE_LIEUX));

            SymbolLayer couche = new SymbolLayer(COUCHE_LIEUX, SOURCE_LIEUX)
                    .withProperties(
                            PropertyFactory.iconImage(Expression.get("icone")),
                            PropertyFactory.iconAnchor(Expression.get("ancre")),
                            PropertyFactory.iconAllowOverlap(true),
                            PropertyFactory.iconIgnorePlacement(true));

            // Les épingles des lieux passent au-dessus du point de position
            couche.setProperties(PropertyFactory.symbolSortKey(Expression.get("ordre")));

            style.addLayer(couche);

            styleCarte = style;
            afficher();
        });
    }

    // Toucher une épingle : afficher sa fiche ; ailleurs : fermer la fiche
    private boolean clicCarte(@NonNull LatLng point) {

        if (carte == null || styleCarte == null) {
            return false;
        }

        PointF ecran = carte.getProjection().toScreenLocation(point);
        float d = getResources().getDisplayMetrics().density;

        // Zone de toucher autour du doigt (comparée à l'emprise des épingles)
        RectF zone = new RectF(ecran.x - 12 * d, ecran.y - 12 * d,
                ecran.x + 12 * d, ecran.y + 12 * d);

        for (Feature f : carte.queryRenderedFeatures(zone, COUCHE_LIEUX)) {

            Number index = f.hasProperty("index") ? f.getNumberProperty("index") : null;

            if (index != null && index.intValue() >= 0 && index.intValue() < lieuxAffiches.size()) {
                selectionner(lieuxAffiches.get(index.intValue()));
                return true;
            }
        }

        fermerFiche();
        return true;
    }

    // Afficher les marqueurs qui respectent la recherche et le filtre de distance
    private void afficher() {

        if (txtNombre == null) {
            return;
        }

        String mot = edtRecherche.getText().toString().trim().toLowerCase(Locale.ROOT);

        int index = spinnerDistance.getSelectedItemPosition();
        int maxKm = index >= 0 ? DISTANCES_KM[index] : 0;

        lieuxAffiches.clear();

        for (Lieu l : lieux) {

            if (l.point == null) {
                continue;
            }

            if (!contientMot(mot, l.nom, l.requete, l.point.adresse, l.infos)) {
                continue;
            }

            if (maxKm > 0 && (l.distanceKm < 0 || l.distanceKm > maxKm)) {
                continue;
            }

            lieuxAffiches.add(l);
        }

        txtNombre.setText(getString(R.string.carte_nombre, lieuxAffiches.size()));

        if (maxKm > 0 && reference == null) {
            afficherMessage(getString(R.string.carte_filtre_sans_position));
        }

        if (carte == null || styleCarte == null) {
            return;
        }

        GeoJsonSource source = styleCarte.getSourceAs(SOURCE_LIEUX);

        if (source == null) {
            return;
        }

        List<Feature> marqueurs = new ArrayList<>();
        List<LatLng> points = new ArrayList<>();

        // Position GPS du donneur : point bleu
        if (maPosition != null) {
            marqueurs.add(marqueur(maPosition, ICONE_POSITION, Property.ICON_ANCHOR_CENTER, -1, 0));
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
        for (int i = 0; i < lieuxAffiches.size(); i++) {

            Lieu l = lieuxAffiches.get(i);
            LatLng p = new LatLng(l.point.latitude, l.point.longitude);

            marqueurs.add(marqueur(p, l.estCentre ? ICONE_CENTRE : ICONE_CAMPAGNE,
                    Property.ICON_ANCHOR_BOTTOM, i, l.estCentre ? 3 : 2));
            points.add(p);
        }

        source.setGeoJson(FeatureCollection.fromFeatures(marqueurs));

        cadrer(points);
    }

    private static Feature marqueur(LatLng p, String icone, String ancre, int index, int ordre) {

        Feature f = Feature.fromGeometry(Point.fromLngLat(p.getLongitude(), p.getLatitude()));
        f.addStringProperty("icone", icone);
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

        if (tousIdentiques) {
            carte.moveCamera(CameraUpdateFactory.newLatLngZoom(premier, 12));
            return;
        }

        LatLngBounds.Builder limites = new LatLngBounds.Builder();
        for (LatLng p : points) {
            limites.include(p);
        }

        int marge = Math.round(56 * getResources().getDisplayMetrics().density);

        try {
            carte.moveCamera(CameraUpdateFactory.newLatLngBounds(limites.build(), marge));
        } catch (RuntimeException e) {
            // carte pas encore mesurée : on réessaiera au prochain affichage
        }
    }

    // ------------------------------------------------------------------
    // Fiche du lieu sélectionné
    // ------------------------------------------------------------------

    private void selectionner(Lieu l) {

        lieuSelectionne = l;

        ((TextView) findViewById(R.id.txtNomLieu)).setText(l.nom);
        ((TextView) findViewById(R.id.txtAdresseLieu)).setText(
                adresseAffichee(l.point.adresse != null ? l.point.adresse : l.requete));
        ((TextView) findViewById(R.id.txtInfosLieu)).setText(l.infos);
        ((ImageView) findViewById(R.id.imgTypeLieu)).setImageResource(
                l.estCentre ? R.drawable.ic_centre : R.drawable.ic_campagne);

        TextView distance = findViewById(R.id.txtDistanceLieu);

        if (l.distanceKm >= 0) {
            distance.setText(getString(R.string.carte_distance,
                    String.format(Locale.FRANCE, "%.1f", l.distanceKm), origineReference));
            com.example.bloodconnect.ui.Badge.succes(distance);
        } else {
            distance.setText(R.string.carte_distance_inconnue);
            com.example.bloodconnect.ui.Badge.attente(distance);
        }

        // Apparition de la fiche : glissement depuis le bas (présentation)
        if (fiche.getVisibility() != View.VISIBLE) {
            fiche.setAlpha(0f);
            fiche.setTranslationY(80 * getResources().getDisplayMetrics().density);
            fiche.setVisibility(View.VISIBLE);
            fiche.animate().alpha(1f).translationY(0f).setDuration(280)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator(1.6f))
                    .start();
        }
    }

    // Mention « position approximative » du géocodage traduite à l'affichage
    private String adresseAffichee(String adresse) {

        String suffixe = com.example.bloodconnect.carte.OsmNominatim.APPROXIMATIF;

        if (adresse != null && adresse.endsWith(suffixe)) {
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

        ArrayList<Lieu> tries = new ArrayList<>(lieuxAffiches);
        tries.sort((a, b) -> Float.compare(
                a.distanceKm < 0 ? Float.MAX_VALUE : a.distanceKm,
                b.distanceKm < 0 ? Float.MAX_VALUE : b.distanceKm));

        String[] libelles = new String[tries.size()];

        for (int i = 0; i < tries.size(); i++) {
            Lieu l = tries.get(i);
            libelles[i] = getString(l.estCentre ? R.string.carte_libelle_centre : R.string.carte_libelle_campagne, l.nom)
                    + (l.distanceKm >= 0
                    ? String.format(Locale.FRANCE, " — %.1f km", l.distanceKm) : "");
        }

        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle(R.string.carte_resultats)
                .setItems(libelles, (d, i) -> {
                    Lieu l = tries.get(i);
                    selectionner(l);
                    if (carte != null) {
                        carte.animateCamera(CameraUpdateFactory.newLatLngZoom(
                                new LatLng(l.point.latitude, l.point.longitude), 14f));
                    }
                })
                .setNegativeButton(R.string.msg_fermer, null)
                .show();
    }

    private void fermerFiche() {
        lieuSelectionne = null;
        fiche.setVisibility(View.GONE);
    }

    // Itinéraire : application de navigation installée au choix (URI « geo: »
    // standard : OsmAnd, Organic Maps, Google Maps…), sinon le calcul
    // d'itinéraire du site OpenStreetMap dans le navigateur.
    private void ouvrirItineraire() {

        if (lieuSelectionne == null) {
            return;
        }

        String lat = String.format(Locale.ROOT, "%.6f", lieuSelectionne.point.latitude);
        String lng = String.format(Locale.ROOT, "%.6f", lieuSelectionne.point.longitude);

        Uri geo = Uri.parse("geo:" + lat + "," + lng + "?q=" + lat + "," + lng
                + "(" + Uri.encode(lieuSelectionne.nom) + ")");

        // Lancement direct (pas de resolveActivity : sans <queries>, il renvoie
        // toujours null depuis Android 11)
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, geo));
            return;
        } catch (ActivityNotFoundException e) {
            // aucune application de navigation : site OpenStreetMap
        }

        String depart = maPosition != null
                ? String.format(Locale.ROOT, "%.6f,%.6f",
                maPosition.getLatitude(), maPosition.getLongitude()) : "";

        ouvrirLien(Uri.parse("https://www.openstreetmap.org/directions"
                + "?engine=fossgis_osrm_car&route=" + depart + "%3B" + lat + "%2C" + lng));
    }

    private void ouvrirLien(Uri uri) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException e) {
            msg(getString(R.string.msg_aucune_application_pour_ouvrir_ce_lien));
        }
    }

    // Réservation existante, avec le centre présélectionné
    private void prendreRendezVous() {

        if (lieuSelectionne == null) {
            return;
        }

        Intent intent = intentVers(PrendreRendezVousActivity.class);
        intent.putExtra(PrendreRendezVousActivity.EXTRA_CENTRE_ID, lieuSelectionne.agentId);
        startActivity(intent);
    }

    // ------------------------------------------------------------------
    // Position du donneur
    // ------------------------------------------------------------------

    private boolean permissionAccordee() {
        return ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void demanderPosition() {

        if (permissionAccordee()) {
            lirePosition();
        } else {
            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            }, CODE_PERMISSION);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {

        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode != CODE_PERMISSION) {
            return;
        }

        if (permissionAccordee()) {
            lirePosition();
        } else {
            afficherMessage(getString(R.string.carte_permission_refusee));
        }
    }

    @SuppressLint("MissingPermission")
    private void lirePosition() {

        localisationClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
                .addOnSuccessListener(position -> {
                    if (position != null) {
                        positionGps(position);
                    } else {
                        localisationClient.getLastLocation().addOnSuccessListener(derniere -> {
                            if (derniere != null) {
                                positionGps(derniere);
                            } else {
                                afficherMessage(getString(R.string.carte_position_indisponible));
                            }
                        });
                    }
                })
                .addOnFailureListener(e ->
                        afficherMessage(getString(R.string.carte_position_indisponible)));
    }

    // Recherche manuelle : la ville / adresse saisie devient le point de référence
    private void localiserTexte() {

        String texte = edtRecherche.getText().toString().trim();

        if (texte.length() < 2) {
            edtRecherche.setError(getString(R.string.msg_saisissez_une_ville_ou_une_adresse));
            return;
        }

        afficherMessage(getString(R.string.carte_recherche_de, texte));

        executor.execute(() -> {

            final LocalisationDB.Point resultat = localiser(texte);

            ui.post(() -> {
                if (isFinishing()) {
                    return;
                }
                if (resultat == null) {
                    afficherMessage(getString(R.string.carte_lieu_introuvable, texte));
                    return;
                }
                masquerMessage();
                // On garde la position trouvée, et on vide le texte pour
                // ne pas filtrer les centres sur le nom de la ville
                edtRecherche.setText("");
                definirReference(resultat.latitude, resultat.longitude, texte);
            });
        });
    }

    // Position GPS reçue : point bleu + référence des distances
    private void positionGps(Location position) {

        if (isFinishing()) {
            return;
        }

        maPosition = new LatLng(position.getLatitude(), position.getLongitude());
        definirReference(position.getLatitude(), position.getLongitude(),
                getString(R.string.carte_ma_position));
    }

    private void definirReference(double lat, double lng, String origine) {

        reference = new LatLng(lat, lng);
        origineReference = origine;

        calculerDistances();
        afficher();

        if (lieuSelectionne != null) {
            selectionner(lieuSelectionne);
        }
    }

    private void calculerDistances() {

        float[] resultat = new float[1];

        for (Lieu l : lieux) {

            if (reference == null || l.point == null) {
                l.distanceKm = -1;
                continue;
            }

            Location.distanceBetween(reference.getLatitude(), reference.getLongitude(),
                    l.point.latitude, l.point.longitude, resultat);

            l.distanceKm = resultat[0] / 1000f;
        }
    }

    private void afficherMessage(String message) {
        txtMessage.setText(message);
        txtMessage.setVisibility(View.VISIBLE);
    }

    private void masquerMessage() {
        txtMessage.setVisibility(View.GONE);
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
