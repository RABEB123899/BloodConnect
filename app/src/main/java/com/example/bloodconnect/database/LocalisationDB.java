package com.example.bloodconnect.database;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

// Cache des coordonnées géocodées (table « localisation »)
public class LocalisationDB {

    // Coordonnées d'un lieu
    public static class Point {

        public final double latitude;
        public final double longitude;
        public final String adresse;

        public Point(double latitude, double longitude, String adresse) {
            this.latitude = latitude;
            this.longitude = longitude;
            this.adresse = adresse;
        }
    }

    private final MyBaseSQLite helper;

    public LocalisationDB(MyBaseSQLite helper) {
        this.helper = helper;
    }

    // Retrouver un lieu déjà géocodé (null si absent)
    public Point trouver(String requete) {

        Cursor cursor = helper.getReadableDatabase().rawQuery(
                "SELECT latitude, longitude, adresse FROM localisation WHERE requete = ?",
                new String[]{requete});

        try {
            if (cursor.moveToFirst()) {
                return new Point(cursor.getDouble(0), cursor.getDouble(1), cursor.getString(2));
            }
            return null;
        } finally {
            cursor.close();
        }
    }

    // Enregistrer (ou mettre à jour) un résultat de géocodage
    public void enregistrer(String requete, Point point, String date) {

        ContentValues values = new ContentValues();
        values.put("requete", requete);
        values.put("latitude", point.latitude);
        values.put("longitude", point.longitude);
        values.put("adresse", point.adresse);
        values.put("date_maj", date);

        helper.getWritableDatabase().insertWithOnConflict(
                "localisation", null, values, SQLiteDatabase.CONFLICT_REPLACE);
    }
}
