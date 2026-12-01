package com.example.bloodconnect.database;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class MyBaseSQLite extends SQLiteOpenHelper {

    private static final String DB_NAME = "bloodconnect.db";

    // Version 3 : statut des comptes, table demande, compte administrateur
    // Version 4 : table localisation (cache du géocodage pour la carte)
    private static final int DB_VERSION = 4;

    public MyBaseSQLite(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    // Base nommée (name = null : base en mémoire, utilisée par les tests)
    public MyBaseSQLite(Context context, String name) {
        super(context, name, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        // 1. Table user

        db.execSQL("CREATE TABLE user (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "nom TEXT NOT NULL," +
                "email TEXT UNIQUE NOT NULL," +
                "password TEXT NOT NULL," +
                "telephone TEXT," +
                "role TEXT NOT NULL," +
                "disponibilite INTEGER DEFAULT 1," +
                "statut TEXT NOT NULL DEFAULT 'Actif')");

        // Compte de test du centre

        db.execSQL("INSERT INTO user " +
                "(nom, email, password, telephone, role) " +
                "VALUES (" +
                "'Centre de Transfusion de Tunis'," +
                "'agent@demo.tn'," +
                "'Demo1234'," +
                "'00000000'," +
                "'Agent')");

        // Création des nouvelles tables

        creerTablesAgent(db);

        creerTableDemande(db);

        ajouterCompteAdministrateur(db);

        creerTableLocalisation(db);
    }

    // 6. Table localisation : cache des coordonnées obtenues par géocodage
    // (nom d'un centre ou lieu d'une campagne -> latitude / longitude).
    // Aucune coordonnée n'est saisie à la main : elles viennent du Geocoder.
    private void creerTableLocalisation(SQLiteDatabase db) {

        db.execSQL("CREATE TABLE IF NOT EXISTS localisation (" +
                "requete TEXT PRIMARY KEY," +
                "latitude REAL NOT NULL," +
                "longitude REAL NOT NULL," +
                "adresse TEXT," +
                "date_maj TEXT NOT NULL)");
    }

    // 5. Table demande (demandes de sang des demandeurs)
    private void creerTableDemande(SQLiteDatabase db) {

        db.execSQL("CREATE TABLE IF NOT EXISTS demande (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "demandeur_id INTEGER NOT NULL," +
                "groupe_sanguin TEXT NOT NULL," +
                "quantite INTEGER NOT NULL CHECK (quantite > 0)," +
                "urgence TEXT NOT NULL," +
                "etablissement TEXT NOT NULL," +
                "date_demande TEXT NOT NULL," +
                "date_limite TEXT NOT NULL," +
                "description TEXT," +
                "statut TEXT NOT NULL DEFAULT 'En attente'," +
                "FOREIGN KEY(demandeur_id) REFERENCES user(id))");
    }

    // Compte administrateur de démonstration (créé une seule fois)
    private void ajouterCompteAdministrateur(SQLiteDatabase db) {

        db.execSQL("INSERT INTO user " +
                "(nom, email, password, telephone, role, statut) " +
                "SELECT 'Administrateur BloodConnect', " +
                "'admin@demo.tn', 'Demo1234', '00000000', " +
                "'Administrateur', 'Actif' " +
                "WHERE NOT EXISTS (SELECT 1 FROM user " +
                "WHERE email = 'admin@demo.tn')");
    }

    private void creerTablesAgent(SQLiteDatabase db) {

        // 2. Table campagne

        db.execSQL("CREATE TABLE IF NOT EXISTS campagne (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "titre TEXT NOT NULL," +
                "description TEXT," +
                "date TEXT NOT NULL," +
                "lieu TEXT NOT NULL," +
                "statut TEXT DEFAULT 'Active'," +
                "agent_id INTEGER NOT NULL," +
                "FOREIGN KEY(agent_id) REFERENCES user(id))");


        // 3. Table inscription

        db.execSQL("CREATE TABLE IF NOT EXISTS inscription (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "donneur_id INTEGER NOT NULL," +
                "campagne_id INTEGER NOT NULL," +
                "date_inscription TEXT NOT NULL," +
                "statut TEXT DEFAULT 'En attente'," +
                "FOREIGN KEY(donneur_id) REFERENCES user(id)," +
                "FOREIGN KEY(campagne_id) REFERENCES campagne(id)," +
                "UNIQUE(donneur_id, campagne_id))");


        // 4. Table rendez_vous

        db.execSQL("CREATE TABLE IF NOT EXISTS rendez_vous (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "donneur_id INTEGER NOT NULL," +
                "agent_id INTEGER NOT NULL," +
                "date TEXT NOT NULL," +
                "heure TEXT NOT NULL," +
                "statut TEXT DEFAULT 'En attente'," +
                "FOREIGN KEY(donneur_id) REFERENCES user(id)," +
                "FOREIGN KEY(agent_id) REFERENCES user(id))");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db,
                          int oldVersion,
                          int newVersion) {

        if (oldVersion < 2) {

            creerTablesAgent(db);
        }

        // Migration non destructive vers la version 3 :
        // aucune table supprimée, les données existantes sont conservées
        if (oldVersion < 3) {

            db.execSQL("ALTER TABLE user ADD COLUMN " +
                    "statut TEXT NOT NULL DEFAULT 'Actif'");

            creerTableDemande(db);

            ajouterCompteAdministrateur(db);
        }

        // Migration non destructive vers la version 4 : nouvelle table seulement
        if (oldVersion < 4) {

            creerTableLocalisation(db);
        }
    }
}