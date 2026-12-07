package com.example.bloodconnect.carte;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

import org.maplibre.android.MapLibre;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.geometry.LatLngBounds;
import org.maplibre.android.module.http.HttpRequestUtil;

import okhttp3.OkHttpClient;

// Configuration commune de la carte OpenStreetMap (MapLibre Native).
// Gratuit : aucune clé API, aucun compte, aucune carte bancaire.
//
// Tuiles : serveur standard d'OpenStreetMap. Politique d'utilisation
// (https://operations.osmfoundation.org/policies/tiles/) respectée :
//  - User-Agent identifiant l'application (ajouté à chaque requête) ;
//  - attribution « © OpenStreetMap contributors » visible sur la carte ;
//  - pas de téléchargement en masse : seules les tuiles affichées sont
//    demandées, et MapLibre les met en cache (en-têtes HTTP respectés) ;
//  - navigation limitée à la Tunisie.
// Utilisée par MapsActivity (acteur : Donneur). Classe utilitaire : que des méthodes static.
public final class CarteOsm {                           // final : on ne peut pas en hériter

    public static final String USER_AGENT =             // nom de l'application envoyé au serveur OSM
            "BloodConnect/1.0 (application Android de don de sang; com.example.bloodconnect)";

    public static final String ATTRIBUTION = "© OpenStreetMap contributors";   // mention obligatoire des auteurs de la carte
    public static final String URL_COPYRIGHT = "https://www.openstreetmap.org/copyright";

    // Tunisie : vue initiale et limites de navigation
    public static final LatLng CENTRE_TUNISIE = new LatLng(33.9, 9.55);   // latitude, longitude du centre de la Tunisie
    public static final double ZOOM_TUNISIE = 5.4;      // niveau de zoom pour voir tout le pays
    public static final LatLngBounds LIMITES_TUNISIE = new LatLngBounds.Builder()   // rectangle de navigation autorisé
            .include(new LatLng(37.60, 7.40))   // nord-ouest
            .include(new LatLng(30.10, 11.70))  // sud-est
            .build();

    // Style MapLibre : une seule couche raster (tuiles OSM)
    // Style au format JSON : il dit à MapLibre d'afficher les images (tuiles) du serveur OpenStreetMap
    public static final String STYLE_OSM = "{"
            + "\"version\":8,"
            + "\"sources\":{\"osm\":{"
            + "\"type\":\"raster\","
            + "\"tiles\":[\"https://tile.openstreetmap.org/{z}/{x}/{y}.png\"],"
            + "\"tileSize\":256,"
            + "\"minzoom\":0,\"maxzoom\":19,"
            + "\"attribution\":\"" + ATTRIBUTION + "\"}},"
            + "\"layers\":[{\"id\":\"osm\",\"type\":\"raster\",\"source\":\"osm\"}]"
            + "}";

    private static OkHttpClient client;                 // client HTTP OkHttp, créé une seule fois

    // Constructeur privé : classe utilitaire, pas d'objet à créer
    private CarteOsm() {
    }

    // Client HTTP partagé (tuiles + Nominatim) avec le User-Agent de l'application
    public static synchronized OkHttpClient client() {   // un seul thread à la fois

        if (client == null) {                           // création au premier appel seulement
            client = new OkHttpClient.Builder()         // OkHttp : bibliothèque qui envoie les requêtes HTTP
                    .addNetworkInterceptor(chain -> chain.proceed(chain.request().newBuilder()   // ajoute un en-tête à chaque requête
                            .header("User-Agent", USER_AGENT)   // en-tête User-Agent demandé par OSM
                            .build()))
                    .build();
        }

        return client;
    }

    // À appeler avant setContentView (le fragment carte en a besoin)
    public static void initialiser(Context context) {
        MapLibre.getInstance(context.getApplicationContext());   // initialise la bibliothèque MapLibre (affichage de la carte)
        HttpRequestUtil.setOkHttpClient(client());      // MapLibre utilise notre client OkHttp pour les tuiles
    }

    // Épingle colorée (marqueur) dessinée à l'écran
    public static Bitmap epingle(Context context, int couleur) {

        float d = context.getResources().getDisplayMetrics().density;   // densité de l'écran

        int w = Math.round(30 * d);                     // largeur et hauteur en pixels
        int h = Math.round(42 * d);

        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);   // image vide transparente
        Canvas c = new Canvas(bmp);                     // zone de dessin sur l'image
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);     // pinceau (couleur, style)

        float r = w / 2f - 2 * d;
        float cx = w / 2f;
        float cy = r + 2 * d;

        Path forme = new Path();                        // forme de goutte de l'épingle
        forme.addArc(new RectF(cx - r, cy - r, cx + r, cy + r), 145, 250);
        forme.lineTo(cx, h - 1 * d);
        forme.close();

        // contour blanc
        p.setStyle(Paint.Style.FILL);
        p.setColor(couleur);
        c.drawPath(forme, p);                           // remplit l'épingle de la couleur
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2 * d);
        p.setColor(Color.WHITE);
        c.drawPath(forme, p);                           // dessine le contour blanc

        // point central
        p.setStyle(Paint.Style.FILL);
        c.drawCircle(cx, cy, r * 0.38f, p);             // petit rond blanc au centre

        return bmp;                                     // image utilisée comme icône sur la carte
    }

    // Point bleu « ma position »
    public static Bitmap pointPosition(Context context) {

        float d = context.getResources().getDisplayMetrics().density;
        int t = Math.round(22 * d);

        Bitmap bmp = Bitmap.createBitmap(t, t, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        p.setColor(Color.argb(60, 26, 115, 232));
        c.drawCircle(t / 2f, t / 2f, t / 2f, p);        // halo bleu transparent
        p.setColor(Color.WHITE);
        c.drawCircle(t / 2f, t / 2f, 7 * d, p);         // cercle blanc
        p.setColor(Color.rgb(26, 115, 232));
        c.drawCircle(t / 2f, t / 2f, 5 * d, p);         // point bleu au centre

        return bmp;
    }
}
