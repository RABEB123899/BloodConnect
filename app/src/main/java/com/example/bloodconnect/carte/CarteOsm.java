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
public final class CarteOsm {

    public static final String USER_AGENT =
            "BloodConnect/1.0 (application Android de don de sang; com.example.bloodconnect)";

    public static final String ATTRIBUTION = "© OpenStreetMap contributors";
    public static final String URL_COPYRIGHT = "https://www.openstreetmap.org/copyright";

    // Tunisie : vue initiale et limites de navigation
    public static final LatLng CENTRE_TUNISIE = new LatLng(33.9, 9.55);
    public static final double ZOOM_TUNISIE = 5.4;
    public static final LatLngBounds LIMITES_TUNISIE = new LatLngBounds.Builder()
            .include(new LatLng(37.60, 7.40))   // nord-ouest
            .include(new LatLng(30.10, 11.70))  // sud-est
            .build();

    // Style MapLibre : une seule couche raster (tuiles OSM)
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

    private static OkHttpClient client;

    private CarteOsm() {
    }

    // Client HTTP partagé (tuiles + Nominatim) avec le User-Agent de l'application
    public static synchronized OkHttpClient client() {

        if (client == null) {
            client = new OkHttpClient.Builder()
                    .addNetworkInterceptor(chain -> chain.proceed(chain.request().newBuilder()
                            .header("User-Agent", USER_AGENT)
                            .build()))
                    .build();
        }

        return client;
    }

    // À appeler avant setContentView (le fragment carte en a besoin)
    public static void initialiser(Context context) {
        MapLibre.getInstance(context.getApplicationContext());
        HttpRequestUtil.setOkHttpClient(client());
    }

    // Épingle colorée (marqueur) dessinée à l'écran
    public static Bitmap epingle(Context context, int couleur) {

        float d = context.getResources().getDisplayMetrics().density;

        int w = Math.round(30 * d);
        int h = Math.round(42 * d);

        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        float r = w / 2f - 2 * d;
        float cx = w / 2f;
        float cy = r + 2 * d;

        Path forme = new Path();
        forme.addArc(new RectF(cx - r, cy - r, cx + r, cy + r), 145, 250);
        forme.lineTo(cx, h - 1 * d);
        forme.close();

        // contour blanc
        p.setStyle(Paint.Style.FILL);
        p.setColor(couleur);
        c.drawPath(forme, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2 * d);
        p.setColor(Color.WHITE);
        c.drawPath(forme, p);

        // point central
        p.setStyle(Paint.Style.FILL);
        c.drawCircle(cx, cy, r * 0.38f, p);

        return bmp;
    }

    // Point bleu « ma position »
    public static Bitmap pointPosition(Context context) {

        float d = context.getResources().getDisplayMetrics().density;
        int t = Math.round(22 * d);

        Bitmap bmp = Bitmap.createBitmap(t, t, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        p.setColor(Color.argb(60, 26, 115, 232));
        c.drawCircle(t / 2f, t / 2f, t / 2f, p);
        p.setColor(Color.WHITE);
        c.drawCircle(t / 2f, t / 2f, 7 * d, p);
        p.setColor(Color.rgb(26, 115, 232));
        c.drawCircle(t / 2f, t / 2f, 5 * d, p);

        return bmp;
    }
}
