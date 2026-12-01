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
public final class Langue {

    public static final String FRANCAIS = "fr";
    public static final String ANGLAIS = "en";
    public static final String ARABE = "ar-TN";

    public static final String[] CODES = {FRANCAIS, ANGLAIS, ARABE};

    private static final String PREFERENCES = "bloodconnect_langue";
    private static final String CLE_CODE = "code";
    private static final String CLE_CHOISIE = "choisie";

    private Langue() {
    }

    // Code de la langue actuellement appliquée (fr si aucune)
    public static String courante() {

        LocaleListCompat langues = AppCompatDelegate.getApplicationLocales();

        if (langues.isEmpty() || langues.get(0) == null) {
            return FRANCAIS;
        }

        String langue = langues.get(0).getLanguage();

        if ("ar".equals(langue)) {
            return ARABE;
        }

        return "en".equals(langue) ? ANGLAIS : FRANCAIS;
    }

    // Au démarrage : le français est la langue initiale ; sinon on restaure le
    // dernier choix enregistré si le système ne l'a pas conservé.
    public static void initialiser(Context context) {

        if (AppCompatDelegate.getApplicationLocales().isEmpty()) {

            String code = preferences(context).getString(CLE_CODE, FRANCAIS);

            AppCompatDelegate.setApplicationLocales(
                    LocaleListCompat.forLanguageTags(code));
        }
    }

    // Appliquer une langue (les écrans ouverts sont recréés dans cette langue)
    public static void appliquer(Context context, String code) {

        preferences(context).edit().putString(CLE_CODE, code).apply();

        if (!code.equals(courante())
                || AppCompatDelegate.getApplicationLocales().isEmpty()) {

            AppCompatDelegate.setApplicationLocales(
                    LocaleListCompat.forLanguageTags(code));
        }
    }

    // La langue a-t-elle déjà été choisie (écran de sélection déjà passé) ?
    public static boolean estChoisie(Context context) {
        return preferences(context).getBoolean(CLE_CHOISIE, false);
    }

    public static void marquerChoisie(Context context) {
        preferences(context).edit()
                .putBoolean(CLE_CHOISIE, true)
                .putString(CLE_CODE, courante())
                .apply();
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

        String[] noms = {
                activite.getString(R.string.langue_nom_fr),
                activite.getString(R.string.langue_nom_en),
                activite.getString(R.string.langue_nom_ar)
        };

        int actuelle = 0;

        for (int i = 0; i < CODES.length; i++) {
            if (CODES[i].equals(courante())) {
                actuelle = i;
            }
        }

        new AlertDialog.Builder(activite)
                .setTitle(R.string.langue_changer)
                .setSingleChoiceItems(noms, actuelle, (dialogue, choix) -> {
                    dialogue.dismiss();
                    appliquer(activite, CODES[choix]);
                })
                .setNegativeButton(R.string.msg_annuler, null)
                .show();
    }

    private static SharedPreferences preferences(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
    }
}
