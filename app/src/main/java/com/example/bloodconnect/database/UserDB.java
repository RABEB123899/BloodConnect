
package com.example.bloodconnect.database;

import android.content.Context;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.bloodconnect.User;
public class UserDB {

    private SQLiteDatabase db;

    private MyBaseSQLite helper;

    // Constructeur
    public UserDB(Context context) {

        helper = new MyBaseSQLite(context);
    }

    // Constructeur avec un helper fourni (utilisé par les tests)
    public UserDB(MyBaseSQLite helper) {

        this.helper = helper;
    }

    // Ouvrir la connexion
    public void open() {

        db = helper.getWritableDatabase();
    }

    // Fermer la connexion
    public void close() {

        helper.close();

        db = null;
    }

    // Vérifier si un email est déjà utilisé
    public boolean emailExiste(String email) {

        Cursor cursor = base().rawQuery(
                "SELECT 1 FROM user WHERE email = ?",
                new String[]{email}
        );

        boolean existe = cursor.moveToFirst();

        cursor.close();

        return existe;
    }

    // Ajouter un utilisateur
    public long insertUser(User user) {

        ContentValues values = new ContentValues();

        values.put("nom", user.getNom());
        values.put("email", user.getEmail());
        values.put("password", user.getPassword());
        values.put("telephone", user.getTelephone());
        values.put("role", user.getRole());
        values.put("statut", user.getStatut() == null
                ? User.STATUT_ACTIF : user.getStatut());

        return base().insert("user", null, values);
    }

    // Base ouverte par open(), ou base du helper partagé de l'activité
    private SQLiteDatabase base() {

        return db != null ? db : helper.getWritableDatabase();
    }

    // ===================== Administration =====================

    // Tous les utilisateurs (triés par rôle puis par nom)
    public java.util.ArrayList<User> consulterUtilisateurs() {

        java.util.ArrayList<User> liste = new java.util.ArrayList<>();

        Cursor cursor = base().rawQuery(
                "SELECT * FROM user ORDER BY role ASC, nom ASC",
                null);

        try {
            while (cursor.moveToNext()) {
                liste.add(lireLigne(cursor));
            }
        } finally {
            cursor.close();
        }

        return liste;
    }

    // Rechercher un utilisateur par identifiant
    public User findById(int id) {

        Cursor cursor = base().rawQuery(
                "SELECT * FROM user WHERE id = ?",
                new String[]{String.valueOf(id)});

        return lireUser(cursor);
    }

    // Email déjà utilisé par un AUTRE utilisateur (modification)
    public boolean emailExistePourAutre(String email, int id) {

        Cursor cursor = base().rawQuery(
                "SELECT 1 FROM user WHERE email = ? AND id <> ?",
                new String[]{email, String.valueOf(id)});

        try {
            return cursor.moveToFirst();
        } finally {
            cursor.close();
        }
    }

    // Modifier les informations d'un utilisateur.
    // Le mot de passe n'est modifié que s'il est renseigné.
    public boolean modifierUtilisateur(User user) {

        ContentValues values = new ContentValues();

        values.put("nom", user.getNom());
        values.put("email", user.getEmail());
        values.put("telephone", user.getTelephone());
        values.put("role", user.getRole());
        values.put("statut", user.getStatut());

        if (user.getPassword() != null
                && !user.getPassword().isEmpty()) {
            values.put("password", user.getPassword());
        }

        return base().update("user", values, "id = ?",
                new String[]{String.valueOf(user.getId())}) > 0;
    }

    // Activer ou désactiver un compte (l'historique est conservé)
    public boolean changerStatut(int id, String statut) {

        ContentValues values = new ContentValues();

        values.put("statut", statut);

        return base().update("user", values, "id = ?",
                new String[]{String.valueOf(id)}) > 0;
    }

    // Nombre d'administrateurs actifs
    public long compterAdministrateursActifs() {

        return android.database.DatabaseUtils.longForQuery(
                base(),
                "SELECT COUNT(*) FROM user " +
                        "WHERE role = ? AND statut = ?",
                new String[]{User.ROLE_ADMIN, User.STATUT_ACTIF});
    }

    // L'utilisateur possède-t-il un historique lié à son rôle ?
    // (campagnes, inscriptions, rendez-vous ou demandes)
    public boolean possedeHistorique(int id) {

        String uid = String.valueOf(id);

        return android.database.DatabaseUtils.longForQuery(
                base(),
                "SELECT (SELECT COUNT(*) FROM campagne WHERE agent_id = ?)" +
                        " + (SELECT COUNT(*) FROM inscription WHERE donneur_id = ?)" +
                        " + (SELECT COUNT(*) FROM rendez_vous " +
                        "WHERE donneur_id = ? OR agent_id = ?)" +
                        " + (SELECT COUNT(*) FROM demande WHERE demandeur_id = ?)",
                new String[]{uid, uid, uid, uid, uid}) > 0;
    }

    // Vérifier les identifiants
    public User checkUser(String email, String password) {

        Cursor cursor = base().rawQuery(
                "SELECT * FROM user " +
                        "WHERE email = ? AND password = ?",
                new String[]{email, password}
        );

        return lireUser(cursor);
    }

    // Connexion Google : retrouver l'utilisateur par email,
    // ou le créer comme Donneur s'il n'existe pas encore
    public User findOrCreateGoogleUser(String email, String nom) {

        User user = findByEmail(email);

        if (user != null) {
            return user;
        }

        User nouveau = new User();
        nouveau.setNom(nom != null && !nom.isEmpty() ? nom : email);
        nouveau.setEmail(email);
        // Mot de passe aléatoire : ce compte se connecte via Google
        nouveau.setPassword(java.util.UUID.randomUUID().toString());
        nouveau.setTelephone("");
        nouveau.setRole("Donneur");

        if (insertUser(nouveau) == -1) {
            return null;
        }

        return findByEmail(email);
    }

    // Rechercher un utilisateur par email
    public User findByEmail(String email) {

        Cursor cursor = base().rawQuery(
                "SELECT * FROM user WHERE email = ?",
                new String[]{email}
        );

        return lireUser(cursor);
    }

    // Lire le premier utilisateur d'un curseur (puis le fermer)
    private User lireUser(Cursor cursor) {

        User user = null;

        if (cursor.moveToFirst()) {

            user = lireLigne(cursor);
        }

        cursor.close();

        return user;
    }

    // Convertir la ligne courante du curseur en objet User
    private User lireLigne(Cursor cursor) {

        User user = new User();

        user.setId(cursor.getInt(
                cursor.getColumnIndexOrThrow("id")));

        user.setNom(cursor.getString(
                cursor.getColumnIndexOrThrow("nom")));

        user.setEmail(cursor.getString(
                cursor.getColumnIndexOrThrow("email")));

        user.setTelephone(cursor.getString(
                cursor.getColumnIndexOrThrow("telephone")));

        user.setRole(cursor.getString(
                cursor.getColumnIndexOrThrow("role")));

        int colStatut = cursor.getColumnIndex("statut");

        if (colStatut >= 0 && !cursor.isNull(colStatut)) {
            user.setStatut(cursor.getString(colStatut));
        }

        return user;
    }
    public boolean consulterDisponibilite(int userId) {


        Cursor cursor = base().rawQuery(
                "SELECT disponibilite FROM user " +
                        "WHERE id = ? AND role = ?",
                new String[]{
                        String.valueOf(userId),
                        "Donneur"
                }
        );

        try {

            if (cursor.moveToFirst()) {
                return cursor.getInt(0) == 1;
            }

            throw new IllegalStateException(
                    "Donneur introuvable");

        } finally {

            cursor.close();
        }
    }
    public boolean modifierDisponibilite(
            int userId,
            boolean disponible) {

        SQLiteDatabase db = helper.getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("disponibilite", disponible ? 1 : 0);

        int resultat = db.update(
                "user",
                values,
                "id = ? AND role = ?",
                new String[]{
                        String.valueOf(userId),
                        "Donneur"
                }
        );

        return resultat > 0;
    }
}