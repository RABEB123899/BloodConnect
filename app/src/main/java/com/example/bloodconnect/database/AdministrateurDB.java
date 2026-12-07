package com.example.bloodconnect.database;

import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import java.util.LinkedHashMap;
import java.util.Map;

// Statistiques globales de l'application (espace Administrateur)
// DAO utilisé par l'Administrateur (écran Statistiques) : il ne fait que des comptages en lecture.
public class AdministrateurDB {

    // Tables autorisées pour les comptages (évite toute injection SQL,
    // les noms de table ne pouvant pas être passés en paramètre)
    private static final String[] TABLES = {            // liste blanche des tables autorisées
            "user", "campagne", "demande", "inscription", "rendez_vous"
    };

    private final MyBaseSQLite helper;                  // accès à la base SQLite

    // Constructeur : reçoit le helper de l'activité
    public AdministrateurDB(MyBaseSQLite helper) {

        this.helper = helper;
    }

    // Renvoie la base ouverte en lecture
    private SQLiteDatabase db() {

        return helper.getReadableDatabase();
    }

    // Vérifie que le nom de table fait partie de la liste blanche (sinon erreur)
    private static String verifierTable(String table) {

        for (String t : TABLES) {
            if (t.equals(table)) {                      // table autorisée
                return t;
            }
        }

        throw new IllegalArgumentException("Table inconnue : " + table);   // table inconnue : on refuse
    }

    // Nombre total de lignes d'une table
    public long compter(String table) {

        // longForQuery exécute un SELECT COUNT et renvoie directement le nombre
        return DatabaseUtils.longForQuery(db(),
                "SELECT COUNT(*) FROM " + verifierTable(table), null);
    }

    // Nombre d'utilisateurs ayant un rôle donné
    public long compterRole(String role) {

        // le ? reçoit le rôle (protection contre l'injection SQL)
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

        // compte les Donneurs dont disponibilite vaut 1
        return DatabaseUtils.longForQuery(db(),
                "SELECT COUNT(*) FROM user WHERE role = ? AND disponibilite = 1",
                new String[]{"Donneur"});
    }

    // Répartition d'une table par statut : statut -> nombre
    public Map<String, Long> repartitionStatuts(String table) {

        Map<String, Long> resultat = new LinkedHashMap<>();

        // GROUP BY statut : une ligne par statut avec son nombre (COALESCE remplace un statut vide par -)
        Cursor cursor = db().rawQuery(
                "SELECT COALESCE(statut, '-'), COUNT(*) FROM "
                        + verifierTable(table)
                        + " GROUP BY statut ORDER BY COUNT(*) DESC",
                null);

        try {
            while (cursor.moveToNext()) {               // parcourt chaque ligne du Cursor
                resultat.put(cursor.getString(0), cursor.getLong(1));   // colonne 0 = statut, colonne 1 = nombre
            }
        } finally {
            cursor.close();                             // ferme le Cursor
        }

        return resultat;
    }

    // Poches demandées par groupe sanguin (demandes non annulées)
    public Map<String, Long> pochesParGroupe() {

        Map<String, Long> resultat = new LinkedHashMap<>();

        // SUM(quantite) additionne les poches par groupe sanguin, sans les demandes Annulées
        Cursor cursor = db().rawQuery(
                "SELECT groupe_sanguin, SUM(quantite) FROM demande " +
                        "WHERE statut <> ? GROUP BY groupe_sanguin " +
                        "ORDER BY SUM(quantite) DESC",
                new String[]{"Annulée"});

        try {
            while (cursor.moveToNext()) {
                resultat.put(cursor.getString(0), cursor.getLong(1));   // colonne 0 = groupe, colonne 1 = total des poches
            }
        } finally {
            cursor.close();                             // ferme le Cursor
        }

        return resultat;
    }
}
