package com.example.bloodconnect;

// Modèle d'une campagne de don de sang : une ligne de la table campagne.
// Créée par l'Agent (centre de transfusion), consultée par le Donneur et le Demandeur.
public class Campagne {

    private int id;                                     // identifiant unique
    private String titre;
    private String description;
    private String date;                                // date au format AAAA-MM-JJ
    private String lieu;
    private String statut;                              // Active, Planifiée, Terminée ou Annulée
    private int agentId;                                // id du centre qui organise la campagne

    // Constructeur vide
    public Campagne() {
    }

    // Constructeur utilisé pour créer une nouvelle campagne (l'id est donné par SQLite)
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

    // Renvoie l'identifiant
    public int getId() {
        return id;
    }

    // Modifie l'identifiant
    public void setId(int id) {
        this.id = id;
    }

    // Renvoie le titre
    public String getTitre() {
        return titre;
    }

    // Modifie le titre
    public void setTitre(String titre) {
        this.titre = titre;
    }

    // Renvoie la description
    public String getDescription() {
        return description;
    }

    // Modifie la description
    public void setDescription(String description) {
        this.description = description;
    }

    // Renvoie la date
    public String getDate() {
        return date;
    }

    // Modifie la date
    public void setDate(String date) {
        this.date = date;
    }

    // Renvoie le lieu
    public String getLieu() {
        return lieu;
    }

    // Modifie le lieu
    public void setLieu(String lieu) {
        this.lieu = lieu;
    }

    // Renvoie le statut
    public String getStatut() {
        return statut;
    }

    // Modifie le statut
    public void setStatut(String statut) {
        this.statut = statut;
    }

    // Nom du centre (rempli seulement pour l'affichage côté donneur)
    private String nomCentre;

    // Renvoie le nom du centre
    public String getNomCentre() {
        return nomCentre;
    }

    // Modifie le nom du centre
    public void setNomCentre(String nomCentre) {
        this.nomCentre = nomCentre;
    }

    // Renvoie l'id du centre organisateur
    public int getAgentId() {
        return agentId;
    }

    // Modifie l'id du centre organisateur
    public void setAgentId(int agentId) {
        this.agentId = agentId;
    }
}
