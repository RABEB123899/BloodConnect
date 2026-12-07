package com.example.bloodconnect;

// Modèle (classe métier) d'un utilisateur : une ligne de la table user.
// Utilisé par les 4 acteurs : Donneur, Demandeur, Agent (centre) et Administrateur.
// Il sert à transporter les données entre la base SQLite et les écrans.
public class User {

    // Rôles de l'application
    public static final String ROLE_DONNEUR = "Donneur";   // constantes : évitent les fautes de frappe sur les rôles
    public static final String ROLE_DEMANDEUR = "Demandeur";
    public static final String ROLE_AGENT = "Agent";
    public static final String ROLE_ADMIN = "Administrateur";

    // Statuts d'un compte
    public static final String STATUT_ACTIF = "Actif";
    public static final String STATUT_DESACTIVE = "Désactivé";   // compte bloqué par l'administrateur

    private int id;                                     // identifiant unique (clé primaire)
    private String statut = STATUT_ACTIF;               // Actif par défaut
    private String nom;
    private String email;
    private String password;                            // mot de passe
    private String telephone;
    private String role;

    // Constructeur vide : on remplit ensuite avec les setters
    public User() {
    }

    // Constructeur complet : crée un utilisateur avec toutes ses informations
    public User(int id, String nom, String email,
                String password, String telephone,
                String role) {

        this.id = id;                                   // this = l'objet en cours de création
        this.nom = nom;
        this.email = email;
        this.password = password;
        this.telephone = telephone;
        this.role = role;
    }

    // Renvoie l'identifiant
    public int getId() {
        return id;
    }

    // Modifie l'identifiant
    public void setId(int id) {
        this.id = id;
    }

    // Renvoie le nom
    public String getNom() {
        return nom;
    }

    // Modifie le nom
    public void setNom(String nom) {
        this.nom = nom;
    }

    // Renvoie l'email
    public String getEmail() {
        return email;
    }

    // Modifie l'email
    public void setEmail(String email) {
        this.email = email;
    }

    // Renvoie le mot de passe
    public String getPassword() {
        return password;
    }

    // Modifie le mot de passe
    public void setPassword(String password) {
        this.password = password;
    }

    // Renvoie le téléphone
    public String getTelephone() {
        return telephone;
    }

    // Modifie le téléphone
    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }

    // Renvoie le rôle
    public String getRole() {
        return role;
    }

    // Modifie le rôle
    public void setRole(String role) {
        this.role = role;
    }

    // Renvoie le statut (Actif / Désactivé)
    public String getStatut() {
        return statut;
    }

    // Modifie le statut
    public void setStatut(String statut) {
        this.statut = statut;
    }

    // Un compte désactivé ne peut pas se connecter
    public boolean estActif() {
        return !STATUT_DESACTIVE.equals(statut);        // vrai si le compte n'est pas désactivé
    }
}
