package com.example.bloodconnect;

// Modèle d'une demande de sang (table « demande »)
// Créée par le Demandeur (hôpital, patient), acceptée ou refusée par l'Agent (centre).
// Les donneurs voient les demandes dans l'écran Besoins en sang.
public class Demande {

    // Statuts possibles d'une demande
    public static final String STATUT_EN_ATTENTE = "En attente";
    public static final String STATUT_ACCEPTEE = "Acceptée";
    public static final String STATUT_REFUSEE = "Refusée";
    public static final String STATUT_ANNULEE = "Annulée";

    // Groupes sanguins autorisés
    public static final String[] GROUPES_SANGUINS = {   // tableau des 8 groupes possibles
            "A+", "A-", "B+", "B-", "AB+", "AB-", "O+", "O-"
    };

    // Niveaux d'urgence
    public static final String[] NIVEAUX_URGENCE = {
            "Normale", "Urgente", "Critique"
    };

    private int id;
    private int demandeurId;
    private String groupeSanguin;                       // ex : O+
    private int quantite;                               // nombre de poches demandées
    private String urgence;                             // Normale, Urgente ou Critique
    private String etablissement;                       // hôpital ou clinique
    private String dateDemande;   // yyyy-MM-dd
    private String dateLimite;    // yyyy-MM-dd
    private String description;
    private String statut = STATUT_EN_ATTENTE;          // En attente par défaut

    // Nom du demandeur (rempli seulement pour l'affichage des besoins)
    private String nomDemandeur;

    // Constructeur vide : les valeurs sont remplies avec les setters
    public Demande() {
    }

    // Renvoie l'identifiant
    public int getId() {
        return id;
    }

    // Modifie l'identifiant
    public void setId(int id) {
        this.id = id;
    }

    // Renvoie l'id du demandeur
    public int getDemandeurId() {
        return demandeurId;
    }

    // Modifie l'id du demandeur
    public void setDemandeurId(int demandeurId) {
        this.demandeurId = demandeurId;
    }

    // Renvoie le groupe sanguin
    public String getGroupeSanguin() {
        return groupeSanguin;
    }

    // Modifie le groupe sanguin
    public void setGroupeSanguin(String groupeSanguin) {
        this.groupeSanguin = groupeSanguin;
    }

    // Renvoie la quantité
    public int getQuantite() {
        return quantite;
    }

    // Modifie la quantité
    public void setQuantite(int quantite) {
        this.quantite = quantite;
    }

    // Renvoie le niveau d'urgence
    public String getUrgence() {
        return urgence;
    }

    // Modifie le niveau d'urgence
    public void setUrgence(String urgence) {
        this.urgence = urgence;
    }

    // Renvoie l'établissement
    public String getEtablissement() {
        return etablissement;
    }

    // Modifie l'établissement
    public void setEtablissement(String etablissement) {
        this.etablissement = etablissement;
    }

    // Renvoie la date de la demande
    public String getDateDemande() {
        return dateDemande;
    }

    // Modifie la date de la demande
    public void setDateDemande(String dateDemande) {
        this.dateDemande = dateDemande;
    }

    // Renvoie la date limite
    public String getDateLimite() {
        return dateLimite;
    }

    // Modifie la date limite
    public void setDateLimite(String dateLimite) {
        this.dateLimite = dateLimite;
    }

    // Renvoie la description
    public String getDescription() {
        return description;
    }

    // Modifie la description
    public void setDescription(String description) {
        this.description = description;
    }

    // Renvoie le statut
    public String getStatut() {
        return statut;
    }

    // Modifie le statut
    public void setStatut(String statut) {
        this.statut = statut;
    }

    // Renvoie le nom du demandeur
    public String getNomDemandeur() {
        return nomDemandeur;
    }

    // Modifie le nom du demandeur
    public void setNomDemandeur(String nomDemandeur) {
        this.nomDemandeur = nomDemandeur;
    }

    // Seule une demande « En attente » peut être modifiée ou annulée
    public boolean estModifiable() {
        return STATUT_EN_ATTENTE.equals(statut);        // vrai seulement si le statut est En attente
    }

    // Vérifier qu'un groupe sanguin fait partie de la liste autorisée
    public static boolean groupeValide(String groupe) {   // static : s'appelle sans objet, Demande.groupeValide(...)

        for (String g : GROUPES_SANGUINS) {             // parcourt les 8 groupes autorisés
            if (g.equals(groupe)) {
                return true;                            // groupe trouvé
            }
        }

        return false;
    }
}
