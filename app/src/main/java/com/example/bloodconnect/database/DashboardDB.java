
package com.example.bloodconnect.database;

import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

public class DashboardDB {

    private final MyBaseSQLite helper;

    public DashboardDB(MyBaseSQLite helper) {
        this.helper = helper;
    }

    // Nombre de campagnes du centre
    public long countCampagnes(int agentId) {

        SQLiteDatabase db = helper.getReadableDatabase();

        return DatabaseUtils.longForQuery(
                db,
                "SELECT COUNT(*) FROM campagne WHERE agent_id = ?",
                new String[]{String.valueOf(agentId)}
        );
    }

    // Nombre d'inscriptions aux campagnes du centre
    public long countInscriptions(int agentId) {

        SQLiteDatabase db = helper.getReadableDatabase();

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

        return DatabaseUtils.longForQuery(
                db,
                "SELECT COUNT(*) FROM rendez_vous WHERE agent_id = ?",
                new String[]{String.valueOf(agentId)}
        );
    }

    // Nombre de rendez-vous confirmés
    public long countConfirmes(int agentId) {

        SQLiteDatabase db = helper.getReadableDatabase();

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