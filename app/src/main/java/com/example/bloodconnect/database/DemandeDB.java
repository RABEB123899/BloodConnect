package com.example.bloodconnect.database;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import com.example.bloodconnect.Demande;

import java.util.ArrayList;

// Accès aux données de la table « demande » (demandes de sang)
// Utilisé par le Demandeur (créer, modifier, annuler ses demandes)
// et par le Donneur (écran Besoins en sang).
public class DemandeDB {

    private final MyBaseSQLite helper;                  // accès à la base SQLite

    // Constructeur : reçoit le helper de l'activité
    public DemandeDB(MyBaseSQLite helper) {

        this.helper = helper;
    }

    // Ajouter une demande : le statut initial est toujours « En attente »
    public long ajouterDemande(Demande demande) {

        SQLiteDatabase db = helper.getWritableDatabase();   // ouvre la base en écriture

        ContentValues values = valeurs(demande);        // ContentValues avec les champs communs

        values.put("demandeur_id", demande.getDemandeurId());   // qui a fait la demande
        values.put("date_demande", demande.getDateDemande());
        values.put("statut", Demande.STATUT_EN_ATTENTE);   // statut de départ

        return db.insert("demande", null, values);      // INSERT : renvoie le nouvel id, ou -1 en cas d'erreur
    }

    // Consulter les demandes du demandeur connecté (les plus récentes d'abord)
    public ArrayList<Demande> consulterDemandes(int demandeurId) {

        SQLiteDatabase db = helper.getReadableDatabase();

        // Demandes de ce demandeur (demandeur_id = ?), les plus récentes en premier
        Cursor cursor = db.rawQuery(
                "SELECT * FROM demande WHERE demandeur_id = ? " +
                        "ORDER BY date_demande DESC, id DESC",
                new String[]{String.valueOf(demandeurId)});

        return lireListe(cursor);                       // transforme le Cursor en liste d'objets Demande
    }

    // Besoins en sang visibles par les donneurs :
    // demandes en attente ou acceptées dont la date limite n'est pas dépassée
    public ArrayList<Demande> consulterBesoins() {

        SQLiteDatabase db = helper.getReadableDatabase();

        // Jointure avec user pour le nom du demandeur ; statut En attente ou Acceptée ; date limite pas dépassée ;
        // CASE trie par urgence : Critique d'abord, puis Urgente, puis Normale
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

        // Les deux ? reçoivent l'id de la demande et l'id du demandeur : on ne lit que ses propres demandes
        Cursor cursor = db.rawQuery(
                "SELECT * FROM demande WHERE id = ? AND demandeur_id = ?",
                new String[]{
                        String.valueOf(id),
                        String.valueOf(demandeurId)
                });

        ArrayList<Demande> liste = lireListe(cursor);

        return liste.isEmpty() ? null : liste.get(0);   // null si la demande n'existe pas ou n'est pas à lui
    }

    // Modifier une demande : seulement si elle appartient au demandeur
    // et qu'elle est encore « En attente »
    public boolean modifierDemande(Demande demande) {

        SQLiteDatabase db = helper.getWritableDatabase();

        int resultat = db.update(                       // UPDATE : renvoie le nombre de lignes modifiées
                "demande",
                valeurs(demande),
                "id = ? AND demandeur_id = ? AND statut = ?",   // seulement si la demande est à lui et encore En attente
                new String[]{
                        String.valueOf(demande.getId()),
                        String.valueOf(demande.getDemandeurId()),
                        Demande.STATUT_EN_ATTENTE
                });

        return resultat > 0;                            // vrai si la demande a été modifiée
    }

    // Annuler une demande : le statut passe à « Annulée »,
    // la ligne est conservée pour l'historique
    public boolean annulerDemande(int id, int demandeurId) {

        SQLiteDatabase db = helper.getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("statut", Demande.STATUT_ANNULEE);   // on change le statut au lieu de supprimer la ligne

        int resultat = db.update(                       // UPDATE du statut
                "demande",
                values,
                "id = ? AND demandeur_id = ? AND statut = ?",
                new String[]{
                        String.valueOf(id),
                        String.valueOf(demandeurId),
                        Demande.STATUT_EN_ATTENTE
                });

        return resultat > 0;                            // vrai si la demande a été annulée
    }

    // Nombre total de demandes du demandeur
    public long compterDemandes(int demandeurId) {

        return DatabaseUtils.longForQuery(              // COUNT : renvoie directement un nombre
                helper.getReadableDatabase(),
                "SELECT COUNT(*) FROM demande WHERE demandeur_id = ?",
                new String[]{String.valueOf(demandeurId)});
    }

    // Nombre de demandes du demandeur ayant un statut donné
    public long compterParStatut(int demandeurId, String statut) {

        return DatabaseUtils.longForQuery(              // COUNT avec deux ? : demandeur et statut
                helper.getReadableDatabase(),
                "SELECT COUNT(*) FROM demande " +
                        "WHERE demandeur_id = ? AND statut = ?",
                new String[]{String.valueOf(demandeurId), statut});
    }

    // Champs modifiables d'une demande
    private ContentValues valeurs(Demande demande) {

        ContentValues values = new ContentValues();     // couples colonne / valeur

        values.put("groupe_sanguin", demande.getGroupeSanguin());   // colonne groupe_sanguin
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

            int colNom = cursor.getColumnIndex("nom_demandeur");   // -1 si la colonne nom_demandeur n'existe pas dans ce résultat

            while (cursor.moveToNext()) {               // parcourt chaque ligne

                Demande d = new Demande();              // un objet par ligne

                d.setId(cursor.getInt(cursor.getColumnIndexOrThrow("id")));   // lit chaque colonne par son nom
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
                    d.setNomDemandeur(cursor.getString(colNom));   // seulement pour la requête des besoins
                }

                liste.add(d);                           // ajoute la demande à la liste
            }

        } finally {

            cursor.close();                             // ferme toujours le Cursor
        }

        return liste;
    }
}
