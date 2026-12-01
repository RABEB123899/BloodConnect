
package com.example.bloodconnect.database;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import android.database.DatabaseUtils;

import com.example.bloodconnect.RendezVous;
import com.example.bloodconnect.User;

import java.util.ArrayList;

public class RendezVousDB {

    public static final String STATUT_EN_ATTENTE = "En attente";
    public static final String STATUT_CONFIRME = "Confirmé";

    private final MyBaseSQLite helper;

    public RendezVousDB(MyBaseSQLite helper) {

        this.helper = helper;
    }

    // Consulter les rendez-vous du centre

    public ArrayList<RendezVous> consulterRendezVous(
            int agentId) {

        ArrayList<RendezVous> liste = new ArrayList<>();

        SQLiteDatabase db =
                helper.getReadableDatabase();

        String sql =
                "SELECT r.id, r.donneur_id, " +
                        "u.nom, u.email, u.telephone, " +
                        "r.date, r.heure, r.statut " +
                        "FROM rendez_vous r " +
                        "INNER JOIN user u " +
                        "ON r.donneur_id = u.id " +
                        "WHERE r.agent_id = ? " +
                        "ORDER BY r.date ASC, r.heure ASC";

        Cursor cursor = db.rawQuery(
                sql,
                new String[]{String.valueOf(agentId)}
        );

        try {

            while (cursor.moveToNext()) {

                RendezVous rdv = new RendezVous(

                        cursor.getInt(
                                cursor.getColumnIndexOrThrow("id")),

                        cursor.getInt(
                                cursor.getColumnIndexOrThrow("donneur_id")),

                        cursor.getString(
                                cursor.getColumnIndexOrThrow("nom")),

                        cursor.getString(
                                cursor.getColumnIndexOrThrow("email")),

                        cursor.getString(
                                cursor.getColumnIndexOrThrow("telephone")),

                        cursor.getString(
                                cursor.getColumnIndexOrThrow("date")),

                        cursor.getString(
                                cursor.getColumnIndexOrThrow("heure")),

                        cursor.getString(
                                cursor.getColumnIndexOrThrow("statut"))
                );

                liste.add(rdv);
            }

        } finally {

            cursor.close();
        }

        return liste;
    }

    // Liste des centres (utilisateurs de rôle Agent) : id -> nom

    public ArrayList<User> listerCentres() {

        ArrayList<User> centres = new ArrayList<>();

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                // Seuls les centres actifs peuvent recevoir un rendez-vous
                "SELECT id, nom FROM user WHERE role = ? AND statut = ? " +
                        "ORDER BY nom ASC",
                new String[]{"Agent", "Actif"}
        );

        try {

            while (cursor.moveToNext()) {

                User centre = new User();

                centre.setId(cursor.getInt(0));
                centre.setNom(cursor.getString(1));
                centre.setRole("Agent");

                centres.add(centre);
            }

        } finally {

            cursor.close();
        }

        return centres;
    }

    // Le donneur a-t-il déjà un rendez-vous actif à ce créneau ?

    public boolean creneauDejaPris(int donneurId, String date, String heure) {

        SQLiteDatabase db = helper.getReadableDatabase();

        return DatabaseUtils.longForQuery(
                db,
                "SELECT COUNT(*) FROM rendez_vous " +
                        "WHERE donneur_id = ? AND date = ? AND heure = ? " +
                        "AND statut IN (?, ?)",
                new String[]{
                        String.valueOf(donneurId),
                        date,
                        heure,
                        STATUT_EN_ATTENTE,
                        STATUT_CONFIRME
                }
        ) > 0;
    }

    // Prendre un rendez-vous (donneur) : statut « En attente »
    // date au format yyyy-MM-dd, heure au format HH:mm
    // Retourne l'id créé, ou -1 si le créneau est déjà pris
    // ou si l'insertion échoue.

    public long prendreRendezVous(int donneurId,
                                  int agentId,
                                  String date,
                                  String heure) {

        if (creneauDejaPris(donneurId, date, heure)) {

            return -1;
        }

        SQLiteDatabase db = helper.getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("donneur_id", donneurId);
        values.put("agent_id", agentId);
        values.put("date", date);
        values.put("heure", heure);
        values.put("statut", STATUT_EN_ATTENTE);

        return db.insert("rendez_vous", null, values);
    }

    // Confirmer un rendez-vous en attente

    public boolean confirmerRDV(int id, int agentId) {

        SQLiteDatabase db =
                helper.getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("statut", "Confirmé");

        int resultat = db.update(
                "rendez_vous",
                values,
                "id = ? AND agent_id = ? AND statut = ?",
                new String[]{
                        String.valueOf(id),
                        String.valueOf(agentId),
                        "En attente"
                }
        );

        return resultat > 0;
    }

    // Annuler un rendez-vous

    public boolean annulerRDV(int id, int agentId) {

        SQLiteDatabase db =
                helper.getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("statut", "Annulé");

        int resultat = db.update(
                "rendez_vous",
                values,
                "id = ? AND agent_id = ? " +
                        "AND statut IN (?, ?)",
                new String[]{
                        String.valueOf(id),
                        String.valueOf(agentId),
                        "En attente",
                        "Confirmé"
                }
        );

        return resultat > 0;
    }
    public Cursor consulterCentres() {

        SQLiteDatabase db = helper.getReadableDatabase();

        return db.rawQuery(
                "SELECT id, nom FROM user " +
                        "WHERE role = ? ORDER BY nom",
                new String[]{"Agent"}
        );
    }
    public long ajouterRendezVous(
            int donneurId,
            int agentId,
            String date,
            String heure) {

        SQLiteDatabase db = helper.getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("donneur_id", donneurId);
        values.put("agent_id", agentId);
        values.put("date", date);
        values.put("heure", heure);
        values.put("statut", "En attente");

        return db.insert("rendez_vous", null, values);
    }
}

