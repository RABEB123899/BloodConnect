
package com.example.bloodconnect.database;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.bloodconnect.Campagne;

import java.util.ArrayList;

public class CampagneDB {

    private final MyBaseSQLite helper;

    public CampagneDB(MyBaseSQLite helper) {

        this.helper = helper;
    }

    // Ajouter une campagne

    public long ajouterCampagne(Campagne campagne) {

        SQLiteDatabase db = helper.getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("titre", campagne.getTitre());
        values.put("description", campagne.getDescription());
        values.put("date", campagne.getDate());
        values.put("lieu", campagne.getLieu());
        values.put("statut", campagne.getStatut());
        values.put("agent_id", campagne.getAgentId());

        return db.insert("campagne", null, values);
    }

    // Consulter les campagnes du centre

    public ArrayList<Campagne> consulterCampagnes(int agentId) {

        ArrayList<Campagne> liste = new ArrayList<>();

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT * FROM campagne WHERE agent_id = ? " +
                        "ORDER BY date ASC",
                new String[]{String.valueOf(agentId)}
        );

        try {

            while (cursor.moveToNext()) {

                Campagne campagne = new Campagne();

                campagne.setId(cursor.getInt(
                        cursor.getColumnIndexOrThrow("id")));

                campagne.setTitre(cursor.getString(
                        cursor.getColumnIndexOrThrow("titre")));

                campagne.setDescription(cursor.getString(
                        cursor.getColumnIndexOrThrow("description")));

                campagne.setDate(cursor.getString(
                        cursor.getColumnIndexOrThrow("date")));

                campagne.setLieu(cursor.getString(
                        cursor.getColumnIndexOrThrow("lieu")));

                campagne.setStatut(cursor.getString(
                        cursor.getColumnIndexOrThrow("statut")));

                campagne.setAgentId(cursor.getInt(
                        cursor.getColumnIndexOrThrow("agent_id")));

                liste.add(campagne);
            }

        } finally {

            cursor.close();
        }

        return liste;
    }

    // Campagnes ouvertes aux donneurs (tous les centres) :
    // statut Active ou Planifiée et date non dépassée.

    public ArrayList<Campagne> consulterCampagnesOuvertes() {

        ArrayList<Campagne> liste = new ArrayList<>();

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT c.*, u.nom AS nom_centre FROM campagne c " +
                        "INNER JOIN user u ON c.agent_id = u.id " +
                        "WHERE c.statut IN ('Active', 'Planifiée') " +
                        "AND c.date >= date('now', 'localtime') " +
                        "ORDER BY c.date ASC",
                null
        );

        try {

            while (cursor.moveToNext()) {

                Campagne campagne = new Campagne();

                campagne.setId(cursor.getInt(
                        cursor.getColumnIndexOrThrow("id")));

                campagne.setTitre(cursor.getString(
                        cursor.getColumnIndexOrThrow("titre")));

                campagne.setDescription(cursor.getString(
                        cursor.getColumnIndexOrThrow("description")));

                campagne.setDate(cursor.getString(
                        cursor.getColumnIndexOrThrow("date")));

                campagne.setLieu(cursor.getString(
                        cursor.getColumnIndexOrThrow("lieu")));

                campagne.setStatut(cursor.getString(
                        cursor.getColumnIndexOrThrow("statut")));

                campagne.setAgentId(cursor.getInt(
                        cursor.getColumnIndexOrThrow("agent_id")));

                campagne.setNomCentre(cursor.getString(
                        cursor.getColumnIndexOrThrow("nom_centre")));

                liste.add(campagne);
            }

        } finally {

            cursor.close();
        }

        return liste;
    }

    // Modifier une campagne

    public boolean modifierCampagne(Campagne campagne) {

        SQLiteDatabase db = helper.getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("titre", campagne.getTitre());
        values.put("description", campagne.getDescription());
        values.put("date", campagne.getDate());
        values.put("lieu", campagne.getLieu());
        values.put("statut", campagne.getStatut());

        int resultat = db.update(
                "campagne",
                values,
                "id = ? AND agent_id = ?",
                new String[]{
                        String.valueOf(campagne.getId()),
                        String.valueOf(campagne.getAgentId())
                }
        );

        return resultat > 0;
    }

    // Supprimer une campagne

    public boolean supprimerCampagne(int id, int agentId) {

        SQLiteDatabase db = helper.getWritableDatabase();

        int resultat = db.delete(
                "campagne",
                "id = ? AND agent_id = ?",
                new String[]{
                        String.valueOf(id),
                        String.valueOf(agentId)
                }
        );

        return resultat > 0;
    }
}

