package com.example.bloodconnect;

// Modèle d'une inscription d'un Donneur à une campagne : une ligne de la table inscription.
// Créée par le Donneur, confirmée ou annulée par l'Agent (centre).
public class Inscription {

    private int id;
    private int donneurId;                              // id du donneur inscrit
    private int campagneId;                             // id de la campagne choisie
    private String dateInscription;
    private String statut;                              // En attente, Confirmé ou Annulé

    // Informations jointes (donneur et campagne)
    private String nomDonneur;
    private String emailDonneur;
    private String telephoneDonneur;
    private String titreCampagne;

    // Constructeur vide : les valeurs sont remplies avec les setters
    public Inscription() {
    }

    // Renvoie l'identifiant
    public int getId() {
        return id;
    }

    // Modifie l'identifiant
    public void setId(int id) {
        this.id = id;
    }

    // Renvoie l'id du donneur
    public int getDonneurId() {
        return donneurId;
    }

    // Modifie l'id du donneur
    public void setDonneurId(int donneurId) {
        this.donneurId = donneurId;
    }

    // Renvoie l'id de la campagne
    public int getCampagneId() {
        return campagneId;
    }

    // Modifie l'id de la campagne
    public void setCampagneId(int campagneId) {
        this.campagneId = campagneId;
    }

    // Renvoie la date d'inscription
    public String getDateInscription() {
        return dateInscription;
    }

    // Modifie la date d'inscription
    public void setDateInscription(String dateInscription) {
        this.dateInscription = dateInscription;
    }

    // Renvoie le statut
    public String getStatut() {
        return statut;
    }

    // Modifie le statut
    public void setStatut(String statut) {
        this.statut = statut;
    }

    // Renvoie le nom du donneur
    public String getNomDonneur() {
        return nomDonneur;
    }

    // Modifie le nom du donneur
    public void setNomDonneur(String nomDonneur) {
        this.nomDonneur = nomDonneur;
    }

    // Renvoie l'email du donneur
    public String getEmailDonneur() {
        return emailDonneur;
    }

    // Modifie l'email du donneur
    public void setEmailDonneur(String emailDonneur) {
        this.emailDonneur = emailDonneur;
    }

    // Renvoie le téléphone du donneur
    public String getTelephoneDonneur() {
        return telephoneDonneur;
    }

    // Modifie le téléphone du donneur
    public void setTelephoneDonneur(String telephoneDonneur) {
        this.telephoneDonneur = telephoneDonneur;
    }

    // Renvoie le titre de la campagne
    public String getTitreCampagne() {
        return titreCampagne;
    }

    // Modifie le titre de la campagne
    public void setTitreCampagne(String titreCampagne) {
        this.titreCampagne = titreCampagne;
    }
}
