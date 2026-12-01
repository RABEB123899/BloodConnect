package com.example.bloodconnect;

public class User {

    // Rôles de l'application
    public static final String ROLE_DONNEUR = "Donneur";
    public static final String ROLE_DEMANDEUR = "Demandeur";
    public static final String ROLE_AGENT = "Agent";
    public static final String ROLE_ADMIN = "Administrateur";

    // Statuts d'un compte
    public static final String STATUT_ACTIF = "Actif";
    public static final String STATUT_DESACTIVE = "Désactivé";

    private int id;
    private String statut = STATUT_ACTIF;
    private String nom;
    private String email;
    private String password;
    private String telephone;
    private String role;

    public User() {
    }

    public User(int id, String nom, String email,
                String password, String telephone,
                String role) {

        this.id = id;
        this.nom = nom;
        this.email = email;
        this.password = password;
        this.telephone = telephone;
        this.role = role;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getTelephone() {
        return telephone;
    }

    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }

    // Un compte désactivé ne peut pas se connecter
    public boolean estActif() {
        return !STATUT_DESACTIVE.equals(statut);
    }
}
