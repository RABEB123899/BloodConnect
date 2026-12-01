package com.example.bloodconnect;

public class Campagne {

    private int id;
    private String titre;
    private String description;
    private String date;
    private String lieu;
    private String statut;
    private int agentId;

    public Campagne() {
    }

    public Campagne(String titre,
                    String description,
                    String date,
                    String lieu,
                    String statut,
                    int agentId) {

        this.titre = titre;
        this.description = description;
        this.date = date;
        this.lieu = lieu;
        this.statut = statut;
        this.agentId = agentId;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTitre() {
        return titre;
    }

    public void setTitre(String titre) {
        this.titre = titre;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getLieu() {
        return lieu;
    }

    public void setLieu(String lieu) {
        this.lieu = lieu;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }

    // Nom du centre (rempli seulement pour l'affichage côté donneur)
    private String nomCentre;

    public String getNomCentre() {
        return nomCentre;
    }

    public void setNomCentre(String nomCentre) {
        this.nomCentre = nomCentre;
    }

    public int getAgentId() {
        return agentId;
    }

    public void setAgentId(int agentId) {
        this.agentId = agentId;
    }
}
