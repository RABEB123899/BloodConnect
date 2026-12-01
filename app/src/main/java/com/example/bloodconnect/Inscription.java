package com.example.bloodconnect;

public class Inscription {

    private int id;
    private int donneurId;
    private int campagneId;
    private String dateInscription;
    private String statut;

    // Informations jointes (donneur et campagne)
    private String nomDonneur;
    private String emailDonneur;
    private String telephoneDonneur;
    private String titreCampagne;

    public Inscription() {
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getDonneurId() {
        return donneurId;
    }

    public void setDonneurId(int donneurId) {
        this.donneurId = donneurId;
    }

    public int getCampagneId() {
        return campagneId;
    }

    public void setCampagneId(int campagneId) {
        this.campagneId = campagneId;
    }

    public String getDateInscription() {
        return dateInscription;
    }

    public void setDateInscription(String dateInscription) {
        this.dateInscription = dateInscription;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }

    public String getNomDonneur() {
        return nomDonneur;
    }

    public void setNomDonneur(String nomDonneur) {
        this.nomDonneur = nomDonneur;
    }

    public String getEmailDonneur() {
        return emailDonneur;
    }

    public void setEmailDonneur(String emailDonneur) {
        this.emailDonneur = emailDonneur;
    }

    public String getTelephoneDonneur() {
        return telephoneDonneur;
    }

    public void setTelephoneDonneur(String telephoneDonneur) {
        this.telephoneDonneur = telephoneDonneur;
    }

    public String getTitreCampagne() {
        return titreCampagne;
    }

    public void setTitreCampagne(String titreCampagne) {
        this.titreCampagne = titreCampagne;
    }
}
