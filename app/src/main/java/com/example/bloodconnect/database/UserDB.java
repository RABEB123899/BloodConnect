
package com.example.bloodconnect.database;

import android.content.Context;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.bloodconnect.User;
// DAO de la table user : toutes les requêtes SQL sur les utilisateurs sont ici
// DAO = Data Access Object. Utilisé par la connexion, l'inscription (Donneur, Demandeur),
// le profil, la disponibilité du Donneur et la gestion des comptes par l'Administrateur.
public class UserDB {

    private SQLiteDatabase db;                 // la base ouverte

    private MyBaseSQLite helper;               // objet qui crée et ouvre la base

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

        db = helper.getWritableDatabase();     // ouvre la base en lecture/écriture
    }

    // Fermer la connexion
    public void close() {

        helper.close();

        db = null;
    }

    // Vérifier si un email est déjà utilisé
    public boolean emailExiste(String email) {

        Cursor cursor = base().rawQuery(       // rawQuery exécute un SELECT et renvoie un Cursor
                "SELECT 1 FROM user WHERE email = ?",   // ? sera remplacé par l'email (protège des injections SQL)
                new String[]{email}            // valeur qui remplace le ?
        );

        boolean existe = cursor.moveToFirst(); // vrai s'il y a au moins une ligne

        cursor.close();                        // on ferme toujours le Cursor

        return existe;
    }

    // Ajouter un utilisateur
    public long insertUser(User user) {

        ContentValues values = new ContentValues();   // ContentValues = couples colonne / valeur

        values.put("nom", user.getNom());              // colonne nom
        values.put("email", user.getEmail());          // colonne email
        values.put("password", user.getPassword());    // colonne password
        values.put("telephone", user.getTelephone());  // colonne telephone
        values.put("role", user.getRole());            // colonne role
        values.put("statut", user.getStatut() == null
                ? User.STATUT_ACTIF : user.getStatut());   // Actif par défaut

        return base().insert("user", null, values);    // INSERT : renvoie le nouvel id, ou -1 si erreur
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
                null);                         // pas de ? donc pas de paramètres

        try {
            while (cursor.moveToNext()) {      // parcourt les lignes une par une
                liste.add(lireLigne(cursor));  // transforme la ligne en objet User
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
                new String[]{String.valueOf(id)});   // l'id remplace le ?

        return lireUser(cursor);
    }

    // Email déjà utilisé par un AUTRE utilisateur (modification)
    public boolean emailExistePourAutre(String email, int id) {

        Cursor cursor = base().rawQuery(
                "SELECT 1 FROM user WHERE email = ? AND id <> ?",   // <> veut dire différent
                new String[]{email, String.valueOf(id)});           // un paramètre par ?, dans l'ordre

        try {
            return cursor.moveToFirst();
        } finally {
            cursor.close();
        }
    }

    // Modifier les informations d'un utilisateur.
    // Le mot de passe n'est modifié que s'il est renseigné.
    public boolean modifierUtilisateur(User user) {

        ContentValues values = new ContentValues();   // nouvelles valeurs des colonnes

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
                new String[]{String.valueOf(user.getId())}) > 0;   // UPDATE : vrai si au moins une ligne modifiée
    }

    // Activer ou désactiver un compte (l'historique est conservé)
    public boolean changerStatut(int id, String statut) {

        ContentValues values = new ContentValues();

        values.put("statut", statut);                  // seule la colonne statut change

        return base().update("user", values, "id = ?",
                new String[]{String.valueOf(id)}) > 0; // UPDATE de la ligne avec cet id
    }

    // Nombre d'administrateurs actifs
    public long compterAdministrateursActifs() {

        return android.database.DatabaseUtils.longForQuery(   // exécute la requête et renvoie un nombre
                base(),
                "SELECT COUNT(*) FROM user " +
                        "WHERE role = ? AND statut = ?",
                new String[]{User.ROLE_ADMIN, User.STATUT_ACTIF});
    }

    // L'utilisateur possède-t-il un historique lié à son rôle ?
    // (campagnes, inscriptions, rendez-vous ou demandes)
    public boolean possedeHistorique(int id) {

        String uid = String.valueOf(id);

        // Additionne le nombre de campagnes, inscriptions, rendez-vous et demandes liés à cet id ; chaque ? reçoit l'id
        return android.database.DatabaseUtils.longForQuery(
                base(),
                "SELECT (SELECT COUNT(*) FROM campagne WHERE agent_id = ?)" +
                        " + (SELECT COUNT(*) FROM inscription WHERE donneur_id = ?)" +
                        " + (SELECT COUNT(*) FROM rendez_vous " +
                        "WHERE donneur_id = ? OR agent_id = ?)" +
                        " + (SELECT COUNT(*) FROM demande WHERE demandeur_id = ?)",
                new String[]{uid, uid, uid, uid, uid}) > 0;   // 5 fois l'id pour les 5 ?
    }

    // Vérifier les identifiants
    public User checkUser(String email, String password) {

        // Cherche le compte qui a cet email ET ce mot de passe ; les deux ? reçoivent email et password
        Cursor cursor = base().rawQuery(
                "SELECT * FROM user " +
                        "WHERE email = ? AND password = ?",
                new String[]{email, password}  // remplacent les deux ?
        );

        return lireUser(cursor);               // null si aucun compte trouvé
    }

    // Connexion Google : retrouver l'utilisateur par email,
    // ou le créer comme Donneur s'il n'existe pas encore
    public User findOrCreateGoogleUser(String email, String nom) {

        User user = findByEmail(email);

        if (user != null) {
            return user;                       // déjà inscrit : on le renvoie
        }

        User nouveau = new User();             // sinon on crée un nouveau Donneur
        nouveau.setNom(nom != null && !nom.isEmpty() ? nom : email);
        nouveau.setEmail(email);
        // Mot de passe aléatoire : ce compte se connecte via Google
        nouveau.setPassword(java.util.UUID.randomUUID().toString());
        nouveau.setTelephone("");
        nouveau.setRole("Donneur");

        if (insertUser(nouveau) == -1) {       // insertion échouée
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

        if (cursor.moveToFirst()) {            // va sur la première ligne si elle existe

            user = lireLigne(cursor);
        }

        cursor.close();

        return user;
    }

    // Convertir la ligne courante du curseur en objet User
    private User lireLigne(Cursor cursor) {

        User user = new User();

        user.setId(cursor.getInt(
                cursor.getColumnIndexOrThrow("id")));          // lit la colonne id

        user.setNom(cursor.getString(
                cursor.getColumnIndexOrThrow("nom")));         // lit la colonne nom

        user.setEmail(cursor.getString(
                cursor.getColumnIndexOrThrow("email")));

        user.setTelephone(cursor.getString(
                cursor.getColumnIndexOrThrow("telephone")));

        user.setRole(cursor.getString(
                cursor.getColumnIndexOrThrow("role")));

        int colStatut = cursor.getColumnIndex("statut");       // -1 si la colonne n'existe pas

        if (colStatut >= 0 && !cursor.isNull(colStatut)) {
            user.setStatut(cursor.getString(colStatut));
        }

        return user;
    }
    // Indique si le donneur est disponible pour donner son sang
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
                return cursor.getInt(0) == 1;  // colonne 0 = disponibilite ; 1 veut dire disponible
            }

            throw new IllegalStateException(
                    "Donneur introuvable");

        } finally {

            cursor.close();
        }
    }
    // Change la disponibilité du donneur (1 = disponible, 0 = indisponible)
    public boolean modifierDisponibilite(
            int userId,
            boolean disponible) {

        SQLiteDatabase db = helper.getWritableDatabase();

        ContentValues values = new ContentValues();

        values.put("disponibilite", disponible ? 1 : 0);

        int resultat = db.update(              // UPDATE : renvoie le nombre de lignes modifiées
                "user",                        // table
                values,                        // nouvelles valeurs
                "id = ? AND role = ?",          // condition WHERE
                new String[]{
                        String.valueOf(userId),
                        "Donneur"
                }
        );

        return resultat > 0;
    }
}