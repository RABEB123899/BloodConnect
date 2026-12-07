package com.example.bloodconnect.ui;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import com.example.bloodconnect.R;

// Gestion de la langue de l'application : français (par défaut), anglais, arabe.
// La langue est appliquée avec AppCompatDelegate.setApplicationLocales() :
// - Android 13+ : enregistrée par le système (LocaleManager) ;
// - Android 7 à 12 : enregistrée par AppCompat (service autoStoreLocales du manifeste).
// Une copie est aussi gardée dans les SharedPreferences pour la restaurer si besoin.
// Changer de langue recrée les écrans avec le même Intent : la session (id, nom,
// rôle) est donc conservée.
// Utilisée par tous les acteurs : écran de langue, accueil et menu de chaque espace (via BaseActivity).
public final class Langue {

    public static final String FRANCAIS = "fr";        // code de langue français
    public static final String ANGLAIS = "en";         // code de langue anglais
    public static final String ARABE = "ar-TN";        // code de langue arabe (Tunisie)

    public static final String[] CODES = {FRANCAIS, ANGLAIS, ARABE};   // ordre des choix dans la boîte

    private static final String PREFERENCES = "bloodconnect_langue";   // nom du fichier SharedPreferences
    private static final String CLE_CODE = "code";                     // clé : code de la langue
    private static final String CLE_CHOISIE = "choisie";               // clé : langue déjà choisie ?

    // Constructeur privé : classe utilitaire, on n'en crée pas d'objet
    private Langue() {
    }

    // Code de la langue actuellement appliquée (fr si aucune)
    public static String courante() {

        LocaleListCompat langues = AppCompatDelegate.getApplicationLocales();   // langue choisie pour l'appli

        if (langues.isEmpty() || langues.get(0) == null) {
            return FRANCAIS;                           // aucune langue : français par défaut
        }

        String langue = langues.get(0).getLanguage();  // ex : fr, en ou ar

        if ("ar".equals(langue)) {
            return ARABE;
        }

        return "en".equals(langue) ? ANGLAIS : FRANCAIS;
    }

    // Au démarrage : le français est la langue initiale ; sinon on restaure le
    // dernier choix enregistré si le système ne l'a pas conservé.
    public static void initialiser(Context context) {

        if (AppCompatDelegate.getApplicationLocales().isEmpty()) {   // le système n'a rien gardé

            String code = preferences(context).getString(CLE_CODE, FRANCAIS);   // lit le dernier choix (fr par défaut)

            AppCompatDelegate.setApplicationLocales(
                    LocaleListCompat.forLanguageTags(code));   // applique cette langue à toute l'appli
        }
    }

    // Appliquer une langue (les écrans ouverts sont recréés dans cette langue)
    public static void appliquer(Context context, String code) {

        preferences(context).edit().putString(CLE_CODE, code).apply();   // enregistre le choix dans les SharedPreferences

        if (!code.equals(courante())
                || AppCompatDelegate.getApplicationLocales().isEmpty()) {   // seulement si la langue change

            AppCompatDelegate.setApplicationLocales(
                    LocaleListCompat.forLanguageTags(code));   // change la langue : Android recrée les écrans
        }
    }

    // La langue a-t-elle déjà été choisie (écran de sélection déjà passé) ?
    public static boolean estChoisie(Context context) {
        return preferences(context).getBoolean(CLE_CHOISIE, false);   // false si jamais enregistré
    }

    // Mémorise que la langue a été choisie au premier lancement
    public static void marquerChoisie(Context context) {
        preferences(context).edit()                    // ouvre l'éditeur des SharedPreferences
                .putBoolean(CLE_CHOISIE, true)
                .putString(CLE_CODE, courante())
                .apply();                              // enregistre
    }

    // Abréviation affichée sur le bouton de langue (FR, EN, ع)
    public static String abreviation(Context context) {

        switch (courante()) {
            case ANGLAIS:
                return "EN";
            case ARABE:
                return "ع";
            default:
                return "FR";
        }
    }

    // Boîte de dialogue de changement de langue (profil, menus, accueil)
    public static void afficherChoix(Activity activite) {

        String[] noms = {                              // noms des langues affichés
                activite.getString(R.string.langue_nom_fr),
                activite.getString(R.string.langue_nom_en),
                activite.getString(R.string.langue_nom_ar)
        };

        int actuelle = 0;

        for (int i = 0; i < CODES.length; i++) {       // cherche la langue actuelle pour la cocher
            if (CODES[i].equals(courante())) {
                actuelle = i;
            }
        }

        new AlertDialog.Builder(activite)              // boîte de dialogue
                .setTitle(R.string.langue_changer)
                .setSingleChoiceItems(noms, actuelle, (dialogue, choix) -> {   // liste à choix unique
                    dialogue.dismiss();                // ferme la boîte
                    appliquer(activite, CODES[choix]); // applique la langue choisie
                })
                .setNegativeButton(R.string.msg_annuler, null)
                .show();
    }

    // Renvoie les SharedPreferences : petit fichier clé / valeur pour sauvegarder des réglages
    private static SharedPreferences preferences(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);   // MODE_PRIVATE : lisible seulement par l'appli
    }
}
