package com.example.bloodconnect.database;

import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import java.util.LinkedHashMap;
import java.util.Map;

// Statistiques globales de l'application (espace Administrateur)
public class AdministrateurDB {

    // Tables autorisées pour les comptages (évite toute injection SQL,
    // les noms de table ne pouvant pas être passés en paramètre)
    private static final String[] TABLES = {
            "user", "campagne", "demande", "inscription", "rendez_vous"
    };

    private final MyBaseSQLite helper;

    public AdministrateurDB(MyBaseSQLite helper) {

        this.helper = helper;
    }

    private SQLiteDatabase db() {

        return helper.getReadableDatabase();
    }

    private static String verifierTable(String table) {

        for (String t : TABLES) {
            if (t.equals(table)) {
                return t;
            }
        }

        throw new IllegalArgumentException("Table inconnue : " + table);
    }

    // Nombre total de lignes d'une table
    public long compter(String table) {

        return DatabaseUtils.longForQuery(db(),
                "SELECT COUNT(*) FROM " + verifierTable(table), null);
    }

    // Nombre d'utilisateurs ayant un rôle donné
    public long compterRole(String role) {

        return DatabaseUtils.longForQuery(db(),
                "SELECT COUNT(*) FROM user WHERE role = ?",
                new String[]{role});
    }

    // Nombre d'utilisateurs ayant un statut donné (Actif / Désactivé)
    public long compterStatutUtilisateur(String statut) {

        return DatabaseUtils.longForQuery(db(),
                "SELECT COUNT(*) FROM user WHERE statut = ?",
                new String[]{statut});
    }

    // Nombre de donneurs disponibles (disponibilite = 1)
    public long compterDonneursDisponibles() {

        return DatabaseUtils.longForQuery(db(),
                "SELECT COUNT(*) FROM user WHERE role = ? AND disponibilite = 1",
                new String[]{"Donneur"});
    }

    // Répartition d'une table par statut : statut -> nombre
    public Map<String, Long> repartitionStatuts(String table) {

        Map<String, Long> resultat = new LinkedHashMap<>();

        Cursor cursor = db().rawQuery(
                "SELECT COALESCE(statut, '-'), COUNT(*) FROM "
                        + verifierTable(table)
                        + " GROUP BY statut ORDER BY COUNT(*) DESC",
                null);

        try {
            while (cursor.moveToNext()) {
                resultat.put(cursor.getString(0), cursor.getLong(1));
            }
        } finally {
            cursor.close();
        }

        return resultat;
    }

    // Poches demandées par groupe sanguin (demandes non annulées)
    public Map<String, Long> pochesParGroupe() {

        Map<String, Long> resultat = new LinkedHashMap<>();

        Cursor cursor = db().rawQuery(
                "SELECT groupe_sanguin, SUM(quantite) FROM demande " +
                        "WHERE statut <> ? GROUP BY groupe_sanguin " +
                        "ORDER BY SUM(quantite) DESC",
                new String[]{"Annulée"});

        try {
            while (cursor.moveToNext()) {
                resultat.put(cursor.getString(0), cursor.getLong(1));
            }
        } finally {
            cursor.close();
        }

        return resultat;
    }
}
