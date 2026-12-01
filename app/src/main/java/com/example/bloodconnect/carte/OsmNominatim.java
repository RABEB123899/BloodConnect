package com.example.bloodconnect.carte;

import com.example.bloodconnect.database.LocalisationDB;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

// Géocodage gratuit (sans clé) avec Nominatim, le service de recherche
// d'OpenStreetMap. Politique d'utilisation respectée
// (https://operations.osmfoundation.org/policies/nominatim/) :
//  - au plus 1 requête par seconde (appels sérialisés + délai minimal) ;
//  - User-Agent identifiant l'application (voir CarteOsm.USER_AGENT) ;
//  - résultats mis en cache dans SQLite (table « localisation ») par l'appelant ;
//  - aucune requête en masse : uniquement les lieux de l'application.
//
// Les résultats sont vérifiés : un résultat n'est accepté que s'il contient
// tous les mots significatifs demandés (ex. « Sousse Palais des Congres » ne
// doit pas renvoyer le Palais des congrès de Tunis). Sinon, on se replie sur
// la ville citée, signalée comme position approximative.
public class OsmNominatim {

    private static final String URL_RECHERCHE = "https://nominatim.openstreetmap.org/search";

    // Délai minimal entre deux requêtes (politique : 1 requête / seconde max)
    private static final long DELAI_MS = 1100;

    public static final String APPROXIMATIF = " (position approximative)";

    // Mots ignorés lors de la vérification
    private static final Set<String> MOTS_VIDES = new HashSet<>(Arrays.asList(
            "de", "des", "du", "la", "le", "les", "et", "au", "aux", "en", "sur",
            "rue", "avenue", "av", "bd", "boulevard", "tunisie", "tunisia"));

    private static long dernierAppel = 0;

    private final OkHttpClient client;

    public OsmNominatim(OkHttpClient client) {
        this.client = client;
    }

    // Lieu en Tunisie ; null si introuvable ou réseau indisponible
    public LocalisationDB.Point chercher(String texte) {

        try {
            List<String> mots = motsSignificatifs(texte);

            // 0. Un seul mot (« Ariana ») : la ville plutôt que le gouvernorat
            if (mots.size() == 1) {
                JSONObject v = premier(texte, true);
                if (v != null && normaliser(v.optString("name")).equals(mots.get(0))) {
                    return point(v, v.optString("display_name"));
                }
            }

            // 1. Recherche exacte, vérifiée
            JSONObject r = premier(texte, false);
            if (r != null && correspond(texte, texteVerifiable(texte, r))) {
                return point(r, r.optString("display_name"));
            }

            // 2. Repli : la ville / localité citée dans le texte (dernier mot d'abord)
            //    (un seul mot : déjà essayé à l'étape 0)
            for (int i = mots.size() > 1 ? mots.size() - 1 : -1; i >= 0; i--) {
                String mot = mots.get(i);
                if (mot.length() < 3 || mot.chars().allMatch(Character::isDigit)) {
                    continue;
                }
                JSONObject v = premier(mot, true);
                if (v != null && normaliser(v.optString("name")).equals(mot)) {
                    return point(v, v.optString("name") + ", Tunisie" + APPROXIMATIF);
                }
            }

        } catch (IOException | JSONException e) {
            // réseau indisponible ou réponse invalide : lieu non localisé
        }

        return null;
    }

    // Première réponse de Nominatim (null si aucune)
    private JSONObject premier(String q, boolean localite) throws IOException, JSONException {

        HttpUrl.Builder url = HttpUrl.get(URL_RECHERCHE).newBuilder()
                .addQueryParameter("q", q)
                .addQueryParameter("format", "jsonv2")
                .addQueryParameter("countrycodes", "tn")
                .addQueryParameter("limit", "1")
                .addQueryParameter("accept-language", "fr")
                .addQueryParameter("addressdetails", "1");

        if (localite) {
            url.addQueryParameter("featureType", "settlement");
        }

        attendreTour();

        Request requete = new Request.Builder().url(url.build()).build();

        try (Response reponse = client.newCall(requete).execute()) {

            ResponseBody corps = reponse.body();
            if (!reponse.isSuccessful() || corps == null) {
                throw new IOException("HTTP " + reponse.code());
            }

            JSONArray res = new JSONArray(corps.string());
            return res.length() > 0 ? res.getJSONObject(0) : null;
        }
    }

    private static synchronized void attendreTour() {

        long attente = dernierAppel + DELAI_MS - System.currentTimeMillis();

        if (attente > 0) {
            try {
                Thread.sleep(attente);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        dernierAppel = System.currentTimeMillis();
    }

    private static LocalisationDB.Point point(JSONObject r, String adresse) {
        return new LocalisationDB.Point(
                Double.parseDouble(r.optString("lat")),
                Double.parseDouble(r.optString("lon")),
                adresse);
    }

    // Texte du résultat utilisé pour la vérification
    private static String texteVerifiable(String demande, JSONObject r) {
        JSONObject adresse = r.optJSONObject("address");
        String voie = adresse != null ? adresse.optString("road", null) : null;
        return sansVoie(demande, r.optString("display_name"), voie);
    }

    // ------------------------------------------------------------------
    // Vérification (logique pure, testée par OsmNominatimTest)
    // ------------------------------------------------------------------

    // Mots qui désignent une voie dans la demande
    private static final Set<String> MOTS_VOIE = new HashSet<>(Arrays.asList(
            "rue", "avenue", "av", "bd", "boulevard", "route", "autoroute", "impasse", "place"));

    // Retirer le nom de la voie du résultat, sauf si la demande cite une voie :
    // « Autoroute Tunis - Sousse - Sfax » ne prouve pas que le lieu est à Sousse.
    public static String sansVoie(String demande, String resultat, String voie) {

        if (resultat == null || voie == null || voie.isEmpty()) {
            return resultat;
        }

        for (String mot : normaliser(demande).split(" ")) {
            if (MOTS_VOIE.contains(mot)) {
                return resultat;
            }
        }

        return resultat.replace(voie, "");
    }

    // Minuscules, sans accents ni ponctuation
    public static String normaliser(String s) {

        if (s == null) {
            return "";
        }

        String sansAccents = Normalizer.normalize(s, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");

        return sansAccents.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]+", " ")
                .trim();
    }

    // Mots à retrouver dans le résultat
    public static List<String> motsSignificatifs(String texte) {

        List<String> mots = new ArrayList<>();

        for (String mot : normaliser(texte).split(" ")) {
            if (mot.length() >= 2 && !MOTS_VIDES.contains(mot)) {
                mots.add(mot);
            }
        }

        return mots;
    }

    // Le résultat contient-il tous les mots significatifs (hors nombres) ?
    public static boolean correspond(String demande, String resultat) {

        List<String> mots = motsSignificatifs(demande);
        Set<String> motsResultat = new HashSet<>(Arrays.asList(normaliser(resultat).split(" ")));

        boolean auMoinsUn = false;

        for (String mot : mots) {
            if (mot.chars().allMatch(Character::isDigit)) {
                continue; // « Lac 2 » s'écrit « Lac II » dans OSM
            }
            if (!motsResultat.contains(mot)) {
                return false;
            }
            auMoinsUn = true;
        }

        return auMoinsUn;
    }
}
