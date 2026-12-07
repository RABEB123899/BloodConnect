
package com.example.bloodconnect.database;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import android.database.DatabaseUtils;

import com.example.bloodconnect.RendezVous;
import com.example.bloodconnect.User;

import java.util.ArrayList;

// DAO de la table rendez_vous : prise, confirmation et annulation des rendez-vous
// Utilisé par le Donneur (prendre un rendez-vous) et par l'Agent (consulter, confirmer, annuler).
public class RendezVousDB {

    public static final String STATUT_EN_ATTENTE = "En attente";
    public static final String STATUT_CONFIRME = "Confirmé";

    private final MyBaseSQLite helper;         // accès à la base SQLite

    // Constructeur : reçoit le helper de l'activité
    public RendezVousDB(MyBaseSQLite helper) {

        this.helper = helper;
    }

    // Consulter les rendez-vous du centre

    public ArrayList<RendezVous> consulterRendezVous(
            int agentId) {

        ArrayList<RendezVous> liste = new ArrayList<>();

        SQLiteDatabase db =
                helper.getReadableDatabase();              // ouvre la base en lecture

        // INNER JOIN avec user pour avoir le nom, l'email et le téléphone du donneur ;
        // seulement les rendez-vous du centre (agent_id = ?), triés par date puis par heure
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
                new String[]{String.valueOf(agentId)}      // remplace le ?
        );

        try {

            while (cursor.moveToNext()) {                  // pour chaque ligne

                RendezVous rdv = new RendezVous(           // crée un objet à partir des colonnes

                        cursor.getInt(
                                cursor.getColumnIndexOrThrow("id")),   // lit la colonne par son nom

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

            cursor.close();                                // ferme le Cursor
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
                new String[]{"Agent", "Actif"}             // valeurs des deux ?
        );

        try {

            while (cursor.moveToNext()) {

                User centre = new User();

                centre.setId(cursor.getInt(0));            // colonne 0 : id
                centre.setNom(cursor.getString(1));        // colonne 1 : nom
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

        return DatabaseUtils.longForQuery(                 // renvoie le résultat du COUNT
                db,
                "SELECT COUNT(*) FROM rendez_vous " +
                        "WHERE donneur_id = ? AND date = ? AND heure = ? " +
                        "AND statut IN (?, ?)",
                new String[]{                              // 5 valeurs pour les 5 ?
                        String.valueOf(donneurId),
                        date,
                        heure,
                        STATUT_EN_ATTENTE,
                        STATUT_CONFIRME
                }
        ) > 0;                                             // vrai si au moins un RDV existe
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

            return -1;                                     // créneau déjà pris
        }

        SQLiteDatabase db = helper.getWritableDatabase();  // ouvre la base en écriture

        ContentValues values = new ContentValues();        // colonnes de la nouvelle ligne

        values.put("donneur_id", donneurId);
        values.put("agent_id", agentId);
        values.put("date", date);
        values.put("heure", heure);
        values.put("statut", STATUT_EN_ATTENTE);

        return db.insert("rendez_vous", null, values);     // INSERT : renvoie le nouvel id ou -1
    }

    // Confirmer un rendez-vous en attente

    public boolean confirmerRDV(int id, int agentId) {

        SQLiteDatabase db =
                helper.getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("statut", "Confirmé");                  // nouveau statut

        int resultat = db.update(                          // UPDATE du rendez-vous
                "rendez_vous",
                values,
                "id = ? AND agent_id = ? AND statut = ?",  // seulement s'il appartient au centre et est en attente
                new String[]{
                        String.valueOf(id),
                        String.valueOf(agentId),
                        "En attente"
                }
        );

        return resultat > 0;                               // vrai si une ligne a été modifiée
    }

    // Annuler un rendez-vous

    public boolean annulerRDV(int id, int agentId) {

        SQLiteDatabase db =
                helper.getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("statut", "Annulé");                    // nouveau statut

        // Annulation possible seulement si le rendez-vous est En attente ou Confirmé (statut IN (?, ?))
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
    // Renvoie un Cursor avec tous les centres (id, nom)
    public Cursor consulterCentres() {

        SQLiteDatabase db = helper.getReadableDatabase();

        return db.rawQuery(
                "SELECT id, nom FROM user " +
                        "WHERE role = ? ORDER BY nom",
                new String[]{"Agent"}
        );
    }
    // Ajoute un rendez-vous en attente (sans vérifier le créneau)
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

        return db.insert("rendez_vous", null, values);     // INSERT dans rendez_vous
    }
}

