package com.example.bloodconnect.database;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.bloodconnect.Inscription;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

// DAO de la table inscription : inscriptions des donneurs aux campagnes
// Utilisé par le Donneur (s'inscrire, se désinscrire) et par l'Agent (consulter, confirmer, annuler).
public class InscriptionDB {

    public static final String STATUT_EN_ATTENTE = "En attente";   // statuts possibles d'une inscription
    public static final String STATUT_CONFIRME = "Confirmé";
    public static final String STATUT_ANNULE = "Annulé";

    // Code retourné par inscrire() pour une campagne non ouverte
    public static final long CAMPAGNE_FERMEE = -2;

    private final MyBaseSQLite helper;         // accès à la base SQLite

    // Constructeur : reçoit le helper de l'activité
    public InscriptionDB(MyBaseSQLite helper) {

        this.helper = helper;
    }

    // Consulter les inscriptions aux campagnes du centre
    // campagneId = -1 : toutes les campagnes du centre

    public ArrayList<Inscription> consulterInscriptions(
            int agentId,
            int campagneId) {

        ArrayList<Inscription> liste = new ArrayList<>();

        SQLiteDatabase db = helper.getReadableDatabase();      // ouvre la base en lecture

        // Requête avec deux INNER JOIN : on récupère aussi le titre de la campagne et le nom, email, téléphone du donneur ;
        // WHERE c.agent_id = ? garde seulement les campagnes du centre connecté
        String sql = "SELECT i.id, i.donneur_id, i.campagne_id, " +
                "i.date_inscription, i.statut, " +
                "u.nom, u.email, u.telephone, c.titre " +
                "FROM inscription i " +
                "INNER JOIN campagne c ON i.campagne_id = c.id " +
                "INNER JOIN user u ON i.donneur_id = u.id " +
                "WHERE c.agent_id = ?";

        String[] args;                                         // valeurs des ?

        if (campagneId == -1) {

            args = new String[]{String.valueOf(agentId)};      // un seul ? : le centre

        } else {

            sql += " AND c.id = ?";                            // filtre sur une campagne précise

            args = new String[]{
                    String.valueOf(agentId),
                    String.valueOf(campagneId)
            };
        }

        sql += " ORDER BY i.date_inscription DESC";            // les plus récentes en premier

        Cursor cursor = db.rawQuery(sql, args);                // exécute la requête

        try {

            while (cursor.moveToNext()) {                      // pour chaque ligne du résultat

                Inscription inscription = new Inscription();

                inscription.setId(cursor.getInt(0));           // colonne 0 : i.id
                inscription.setDonneurId(cursor.getInt(1));    // colonne 1 : i.donneur_id
                inscription.setCampagneId(cursor.getInt(2));
                inscription.setDateInscription(cursor.getString(3));
                inscription.setStatut(cursor.getString(4));
                inscription.setNomDonneur(cursor.getString(5));
                inscription.setEmailDonneur(cursor.getString(6));
                inscription.setTelephoneDonneur(cursor.getString(7));
                inscription.setTitreCampagne(cursor.getString(8));   // colonne 8 : c.titre

                liste.add(inscription);
            }

        } finally {

            cursor.close();                                    // ferme le Cursor
        }

        return liste;
    }

    // Inscrire un donneur à une campagne

    // Retourne l'id créé, -1 si déjà inscrit,
    // ou CAMPAGNE_FERMEE si la campagne est annulée, terminée ou passée.
    public long inscrire(int donneurId, int campagneId) {

        SQLiteDatabase db = helper.getWritableDatabase();      // ouvre la base en écriture

        // Règle de gestion : inscription seulement aux campagnes ouvertes
        // Compte les campagnes avec cet id, au statut Active ou Planifiée, dont la date n'est pas passée
        long ouverte = android.database.DatabaseUtils.longForQuery(
                db,
                "SELECT COUNT(*) FROM campagne WHERE id = ? " +
                        "AND statut IN ('Active', 'Planifiée') " +
                        "AND date >= date('now', 'localtime')",
                new String[]{String.valueOf(campagneId)});

        if (ouverte == 0) {
            return CAMPAGNE_FERMEE;                            // campagne fermée : pas d'inscription
        }

        ContentValues values = new ContentValues();            // valeurs de la nouvelle ligne

        values.put("donneur_id", donneurId);
        values.put("campagne_id", campagneId);
        values.put("date_inscription",
                new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
                        .format(new Date()));                  // date du jour
        values.put("statut", STATUT_EN_ATTENTE);

        // -1 si le donneur est déjà inscrit (contrainte UNIQUE)
        return db.insert("inscription", null, values);         // INSERT dans la table inscription
    }

    // Se désinscrire d'une campagne

    public boolean desinscrire(int donneurId, int campagneId) {

        SQLiteDatabase db = helper.getWritableDatabase();

        int resultat = db.delete(                              // DELETE : renvoie le nombre de lignes supprimées
                "inscription",
                "donneur_id = ? AND campagne_id = ?",          // condition WHERE
                new String[]{
                        String.valueOf(donneurId),
                        String.valueOf(campagneId)
                }
        );

        return resultat > 0;                                   // vrai si une ligne a été supprimée
    }

    // Statut des inscriptions d'un donneur : campagne_id -> statut

    public Map<Integer, String> statutsDonneur(int donneurId) {

        Map<Integer, String> statuts = new HashMap<>();

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT campagne_id, statut FROM inscription " +
                        "WHERE donneur_id = ?",
                new String[]{String.valueOf(donneurId)}        // remplace le ?
        );

        try {

            while (cursor.moveToNext()) {

                statuts.put(cursor.getInt(0), cursor.getString(1));   // campagne_id -> statut
            }

        } finally {

            cursor.close();
        }

        return statuts;
    }

    // Modifier le statut d'une inscription (seulement pour
    // une campagne appartenant au centre connecté)

    public boolean modifierStatut(
            int inscriptionId,
            int agentId,
            String statut) {

        SQLiteDatabase db = helper.getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("statut", statut);                          // nouvelle valeur du statut

        // La sous-requête (SELECT id FROM campagne WHERE agent_id = ?) vérifie que la campagne appartient au centre
        int resultat = db.update(                              // UPDATE de l'inscription
                "inscription",
                values,
                "id = ? AND campagne_id IN " +
                        "(SELECT id FROM campagne WHERE agent_id = ?)",
                new String[]{
                        String.valueOf(inscriptionId),
                        String.valueOf(agentId)
                }
        );

        return resultat > 0;
    }
}
