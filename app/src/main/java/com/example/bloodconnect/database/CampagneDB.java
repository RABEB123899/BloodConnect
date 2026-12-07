
package com.example.bloodconnect.database;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.bloodconnect.Campagne;

import java.util.ArrayList;

// DAO de la table campagne. Utilisé par l'Agent (ajouter, modifier, supprimer ses campagnes)
// et par le Donneur et le Demandeur (consulter les campagnes ouvertes).
public class CampagneDB {

    private final MyBaseSQLite helper;                  // accès à la base SQLite

    // Constructeur : reçoit le helper de l'activité
    public CampagneDB(MyBaseSQLite helper) {

        this.helper = helper;
    }

    // Ajouter une campagne

    public long ajouterCampagne(Campagne campagne) {

        SQLiteDatabase db = helper.getWritableDatabase();   // ouvre la base en écriture

        ContentValues values = new ContentValues();     // ContentValues = couples colonne / valeur à insérer

        values.put("titre", campagne.getTitre());       // colonne titre
        values.put("description", campagne.getDescription());
        values.put("date", campagne.getDate());
        values.put("lieu", campagne.getLieu());
        values.put("statut", campagne.getStatut());
        values.put("agent_id", campagne.getAgentId());   // centre qui crée la campagne

        return db.insert("campagne", null, values);     // INSERT : renvoie le nouvel id, ou -1 en cas d'erreur
    }

    // Consulter les campagnes du centre

    public ArrayList<Campagne> consulterCampagnes(int agentId) {

        ArrayList<Campagne> liste = new ArrayList<>();

        SQLiteDatabase db = helper.getReadableDatabase();   // ouvre la base en lecture

        // Campagnes du centre connecté (agent_id = ?), triées par date
        Cursor cursor = db.rawQuery(
                "SELECT * FROM campagne WHERE agent_id = ? " +
                        "ORDER BY date ASC",
                new String[]{String.valueOf(agentId)}   // l'id du centre remplace le ?
        );

        try {

            while (cursor.moveToNext()) {               // parcourt chaque ligne du résultat

                Campagne campagne = new Campagne();     // un objet par ligne

                campagne.setId(cursor.getInt(           // lit chaque colonne par son nom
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

                liste.add(campagne);                    // ajoute la campagne à la liste
            }

        } finally {

            cursor.close();                             // ferme toujours le Cursor
        }

        return liste;
    }

    // Campagnes ouvertes aux donneurs (tous les centres) :
    // statut Active ou Planifiée et date non dépassée.

    public ArrayList<Campagne> consulterCampagnesOuvertes() {

        ArrayList<Campagne> liste = new ArrayList<>();

        SQLiteDatabase db = helper.getReadableDatabase();

        // Jointure avec user pour avoir le nom du centre ; seulement Active ou Planifiée et date pas encore passée
        Cursor cursor = db.rawQuery(
                "SELECT c.*, u.nom AS nom_centre FROM campagne c " +
                        "INNER JOIN user u ON c.agent_id = u.id " +
                        "WHERE c.statut IN ('Active', 'Planifiée') " +
                        "AND c.date >= date('now', 'localtime') " +
                        "ORDER BY c.date ASC",
                null                                    // pas de ? donc pas de paramètres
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

                campagne.setNomCentre(cursor.getString(   // colonne nom_centre (alias créé par AS dans la requête)
                        cursor.getColumnIndexOrThrow("nom_centre")));

                liste.add(campagne);
            }

        } finally {

            cursor.close();                             // ferme le Cursor
        }

        return liste;
    }

    // Modifier une campagne

    public boolean modifierCampagne(Campagne campagne) {

        SQLiteDatabase db = helper.getWritableDatabase();

        ContentValues values = new ContentValues();     // nouvelles valeurs des colonnes

        values.put("titre", campagne.getTitre());
        values.put("description", campagne.getDescription());
        values.put("date", campagne.getDate());
        values.put("lieu", campagne.getLieu());
        values.put("statut", campagne.getStatut());

        int resultat = db.update(                       // UPDATE : renvoie le nombre de lignes modifiées
                "campagne",
                values,
                "id = ? AND agent_id = ?",              // condition WHERE : seulement une campagne de ce centre
                new String[]{
                        String.valueOf(campagne.getId()),
                        String.valueOf(campagne.getAgentId())
                }
        );

        return resultat > 0;                            // vrai si la campagne a été modifiée
    }

    // Supprimer une campagne

    public boolean supprimerCampagne(int id, int agentId) {

        SQLiteDatabase db = helper.getWritableDatabase();

        int resultat = db.delete(                       // DELETE : supprime la ligne
                "campagne",
                "id = ? AND agent_id = ?",              // un centre ne peut supprimer que ses propres campagnes
                new String[]{
                        String.valueOf(id),
                        String.valueOf(agentId)
                }
        );

        return resultat > 0;                            // vrai si une ligne a été supprimée
    }
}

