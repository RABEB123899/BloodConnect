
package com.example.bloodconnect.database;

import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

// DAO du tableau de bord de l'Agent (centre) : chiffres affichés sur son écran d'accueil.
// Toutes les méthodes renvoient un nombre calculé avec SELECT COUNT(*).
public class DashboardDB {

    private final MyBaseSQLite helper;                  // accès à la base SQLite

    // Constructeur : reçoit le helper de l'activité
    public DashboardDB(MyBaseSQLite helper) {
        this.helper = helper;
    }

    // Nombre de campagnes du centre
    public long countCampagnes(int agentId) {

        SQLiteDatabase db = helper.getReadableDatabase();   // ouvre la base en lecture

        return DatabaseUtils.longForQuery(              // exécute la requête et renvoie le nombre
                db,
                "SELECT COUNT(*) FROM campagne WHERE agent_id = ?",
                new String[]{String.valueOf(agentId)}   // l'id du centre remplace le ?
        );
    }

    // Nombre d'inscriptions aux campagnes du centre
    public long countInscriptions(int agentId) {

        SQLiteDatabase db = helper.getReadableDatabase();

        // Jointure : on compte les inscriptions des campagnes appartenant à ce centre
        return DatabaseUtils.longForQuery(
                db,
                "SELECT COUNT(*) FROM inscription i " +
                        "INNER JOIN campagne c ON i.campagne_id = c.id " +
                        "WHERE c.agent_id = ?",
                new String[]{String.valueOf(agentId)}
        );
    }

    // Nombre de rendez-vous
    public long countRendezVous(int agentId) {

        SQLiteDatabase db = helper.getReadableDatabase();

        return DatabaseUtils.longForQuery(              // nombre de rendez-vous du centre
                db,
                "SELECT COUNT(*) FROM rendez_vous WHERE agent_id = ?",
                new String[]{String.valueOf(agentId)}
        );
    }

    // Nombre de rendez-vous confirmés
    public long countConfirmes(int agentId) {

        SQLiteDatabase db = helper.getReadableDatabase();

        // seulement les rendez-vous au statut Confirmé
        return DatabaseUtils.longForQuery(
                db,
                "SELECT COUNT(*) FROM rendez_vous " +
                        "WHERE agent_id = ? AND statut = ?",
                new String[]{
                        String.valueOf(agentId),
                        "Confirmé"
                }
        );
    }
}