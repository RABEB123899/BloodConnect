package com.example.bloodconnect.database;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

// Cache des coordonnées géocodées (table « localisation »)
// Utilisé par la carte (MapsActivity, OsmNominatim) : évite de redemander à Internet
// les coordonnées d'un lieu déjà trouvé. Tous les acteurs qui ouvrent la carte en profitent.
public class LocalisationDB {

    // Coordonnées d'un lieu
    public static class Point {                         // petite classe interne : une position sur la carte

        public final double latitude;                   // final : ne change plus après la création
        public final double longitude;
        public final String adresse;

        // Constructeur : crée un point avec ses coordonnées
        public Point(double latitude, double longitude, String adresse) {
            this.latitude = latitude;
            this.longitude = longitude;
            this.adresse = adresse;
        }
    }

    private final MyBaseSQLite helper;                  // accès à la base SQLite

    // Constructeur : reçoit le helper de l'activité
    public LocalisationDB(MyBaseSQLite helper) {
        this.helper = helper;
    }

    // Retrouver un lieu déjà géocodé (null si absent)
    public Point trouver(String requete) {

        // Cherche le lieu dans la table ; le ? reçoit le texte recherché
        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT latitude, longitude, adresse FROM localisation WHERE requete = ?",
                new String[]{requete});

        try {
            if (cursor.moveToFirst()) {                 // une ligne trouvée
                return new Point(cursor.getDouble(0), cursor.getDouble(1), cursor.getString(2));   // colonnes 0, 1 et 2 : latitude, longitude, adresse
            }
            return null;                                // lieu jamais géocodé
        } finally {
            cursor.close();                             // ferme toujours le Cursor
        }
    }

    // Enregistrer (ou mettre à jour) un résultat de géocodage
    public void enregistrer(String requete, Point point, String date) {

        ContentValues values = new ContentValues();     // couples colonne / valeur
        values.put("requete", requete);
        values.put("latitude", point.latitude);
        values.put("longitude", point.longitude);
        values.put("adresse", point.adresse);
        values.put("date_maj", date);

        // CONFLICT_REPLACE : si le lieu existe déjà, la ligne est remplacée (mise à jour)
        helper.getWritableDatabase().insertWithOnConflict(
                "localisation", null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }
}
