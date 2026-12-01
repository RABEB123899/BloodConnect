package com.example.bloodconnect.database;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import com.example.bloodconnect.Demande;

import java.util.ArrayList;

// Accès aux données de la table « demande » (demandes de sang)
public class DemandeDB {

    private final MyBaseSQLite helper;

    public DemandeDB(MyBaseSQLite helper) {

        this.helper = helper;
    }

    // Ajouter une demande : le statut initial est toujours « En attente »
    public long ajouterDemande(Demande demande) {

        SQLiteDatabase db = helper.getWritableDatabase();

        ContentValues values = valeurs(demande);

        values.put("demandeur_id", demande.getDemandeurId());
        values.put("date_demande", demande.getDateDemande());
        values.put("statut", Demande.STATUT_EN_ATTENTE);

        return db.insert("demande", null, values);
    }

    // Consulter les demandes du demandeur connecté (les plus récentes d'abord)
    public ArrayList<Demande> consulterDemandes(int demandeurId) {

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT * FROM demande WHERE demandeur_id = ? " +
                        "ORDER BY date_demande DESC, id DESC",
                new String[]{String.valueOf(demandeurId)});

        return lireListe(cursor);
    }

    // Besoins en sang visibles par les donneurs :
    // demandes en attente ou acceptées dont la date limite n'est pas dépassée
    public ArrayList<Demande> consulterBesoins() {

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT d.*, u.nom AS nom_demandeur FROM demande d " +
                        "INNER JOIN user u ON d.demandeur_id = u.id " +
                        "WHERE d.statut IN (?, ?) " +
                        "AND d.date_limite >= date('now', 'localtime') " +
                        "ORDER BY CASE d.urgence " +
                        "WHEN 'Critique' THEN 0 WHEN 'Urgente' THEN 1 " +
                        "ELSE 2 END, d.date_limite ASC",
                new String[]{
                        Demande.STATUT_EN_ATTENTE,
                        Demande.STATUT_ACCEPTEE
                });

        return lireListe(cursor);
    }

    // Retrouver une demande appartenant au demandeur (null sinon)
    public Demande trouverDemande(int id, int demandeurId) {

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT * FROM demande WHERE id = ? AND demandeur_id = ?",
                new String[]{
                        String.valueOf(id),
                        String.valueOf(demandeurId)
                });

        ArrayList<Demande> liste = lireListe(cursor);

        return liste.isEmpty() ? null : liste.get(0);
    }

    // Modifier une demande : seulement si elle appartient au demandeur
    // et qu'elle est encore « En attente »
    public boolean modifierDemande(Demande demande) {

        SQLiteDatabase db = helper.getWritableDatabase();

        int resultat = db.update(
                "demande",
                valeurs(demande),
                "id = ? AND demandeur_id = ? AND statut = ?",
                new String[]{
                        String.valueOf(demande.getId()),
                        String.valueOf(demande.getDemandeurId()),
                        Demande.STATUT_EN_ATTENTE
                });

        return resultat > 0;
    }

    // Annuler une demande : le statut passe à « Annulée »,
    // la ligne est conservée pour l'historique
    public boolean annulerDemande(int id, int demandeurId) {

        SQLiteDatabase db = helper.getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("statut", Demande.STATUT_ANNULEE);

        int resultat = db.update(
                "demande",
                values,
                "id = ? AND demandeur_id = ? AND statut = ?",
                new String[]{
                        String.valueOf(id),
                        String.valueOf(demandeurId),
                        Demande.STATUT_EN_ATTENTE
                });

        return resultat > 0;
    }

    // Nombre total de demandes du demandeur
    public long compterDemandes(int demandeurId) {

        return DatabaseUtils.longForQuery(
                helper.getReadableDatabase(),
                "SELECT COUNT(*) FROM demande WHERE demandeur_id = ?",
                new String[]{String.valueOf(demandeurId)});
    }

    // Nombre de demandes du demandeur ayant un statut donné
    public long compterParStatut(int demandeurId, String statut) {

        return DatabaseUtils.longForQuery(
                helper.getReadableDatabase(),
                "SELECT COUNT(*) FROM demande " +
                        "WHERE demandeur_id = ? AND statut = ?",
                new String[]{String.valueOf(demandeurId), statut});
    }

    // Champs modifiables d'une demande
    private ContentValues valeurs(Demande demande) {

        ContentValues values = new ContentValues();

        values.put("groupe_sanguin", demande.getGroupeSanguin());
        values.put("quantite", demande.getQuantite());
        values.put("urgence", demande.getUrgence());
        values.put("etablissement", demande.getEtablissement());
        values.put("date_limite", demande.getDateLimite());
        values.put("description", demande.getDescription());

        return values;
    }

    // Convertir un curseur en liste (le curseur est fermé)
    private ArrayList<Demande> lireListe(Cursor cursor) {

        ArrayList<Demande> liste = new ArrayList<>();

        try {

            int colNom = cursor.getColumnIndex("nom_demandeur");

            while (cursor.moveToNext()) {

                Demande d = new Demande();

                d.setId(cursor.getInt(cursor.getColumnIndexOrThrow("id")));
                d.setDemandeurId(cursor.getInt(
                        cursor.getColumnIndexOrThrow("demandeur_id")));
                d.setGroupeSanguin(cursor.getString(
                        cursor.getColumnIndexOrThrow("groupe_sanguin")));
                d.setQuantite(cursor.getInt(
                        cursor.getColumnIndexOrThrow("quantite")));
                d.setUrgence(cursor.getString(
                        cursor.getColumnIndexOrThrow("urgence")));
                d.setEtablissement(cursor.getString(
                        cursor.getColumnIndexOrThrow("etablissement")));
                d.setDateDemande(cursor.getString(
                        cursor.getColumnIndexOrThrow("date_demande")));
                d.setDateLimite(cursor.getString(
                        cursor.getColumnIndexOrThrow("date_limite")));
                d.setDescription(cursor.getString(
                        cursor.getColumnIndexOrThrow("description")));
                d.setStatut(cursor.getString(
                        cursor.getColumnIndexOrThrow("statut")));

                if (colNom >= 0) {
                    d.setNomDemandeur(cursor.getString(colNom));
                }

                liste.add(d);
            }

        } finally {

            cursor.close();
        }

        return liste;
    }
}
