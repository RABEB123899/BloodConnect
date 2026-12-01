package com.example.bloodconnect;

// Modèle d'une demande de sang (table « demande »)
public class Demande {

    // Statuts possibles d'une demande
    public static final String STATUT_EN_ATTENTE = "En attente";
    public static final String STATUT_ACCEPTEE = "Acceptée";
    public static final String STATUT_REFUSEE = "Refusée";
    public static final String STATUT_ANNULEE = "Annulée";

    // Groupes sanguins autorisés
    public static final String[] GROUPES_SANGUINS = {
            "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"
    };

    // Niveaux d'urgence
    public static final String[] NIVEAUX_URGENCE = {
            "Normale", "Urgente", "Critique"
    };

    private int id;
    private int demandeurId;
    private String groupeSanguin;
    private int quantite;
    private String urgence;
    private String etablissement;
    private String dateDemande;   // yyyy-MM-dd
    private String dateLimite;    // yyyy-MM-dd
    private String description;
    private String statut = STATUT_EN_ATTENTE;

    // Nom du demandeur (rempli seulement pour l'affichage des besoins)
    private String nomDemandeur;

    public Demande() {
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getDemandeurId() {
        return demandeurId;
    }

    public void setDemandeurId(int demandeurId) {
        this.demandeurId = demandeurId;
    }

    public String getGroupeSanguin() {
        return groupeSanguin;
    }

    public void setGroupeSanguin(String groupeSanguin) {
        this.groupeSanguin = groupeSanguin;
    }

    public int getQuantite() {
        return quantite;
    }

    public void setQuantite(int quantite) {
        this.quantite = quantite;
    }

    public String getUrgence() {
        return urgence;
    }

    public void setUrgence(String urgence) {
        this.urgence = urgence;
    }

    public String getEtablissement() {
        return etablissement;
    }

    public void setEtablissement(String etablissement) {
        this.etablissement = etablissement;
    }

    public String getDateDemande() {
        return dateDemande;
    }

    public void setDateDemande(String dateDemande) {
        this.dateDemande = dateDemande;
    }

    public String getDateLimite() {
        return dateLimite;
    }

    public void setDateLimite(String dateLimite) {
        this.dateLimite = dateLimite;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }

    public String getNomDemandeur() {
        return nomDemandeur;
    }

    public void setNomDemandeur(String nomDemandeur) {
        this.nomDemandeur = nomDemandeur;
    }

    // Seule une demande « En attente » peut être modifiée ou annulée
    public boolean estModifiable() {
        return STATUT_EN_ATTENTE.equals(statut);
    }

    // Vérifier qu'un groupe sanguin fait partie de la liste autorisée
    public static boolean groupeValide(String groupe) {

        for (String g : GROUPES_SANGUINS) {
            if (g.equals(groupe)) {
                return true;
            }
        }

        return false;
    }
}
