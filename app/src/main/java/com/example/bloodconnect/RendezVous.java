
package com.example.bloodconnect;

// Modèle d'un rendez-vous de don : une ligne de la table rendez_vous.
// Pris par le Donneur, confirmé ou annulé par l'Agent (centre).
public class RendezVous {

    private final int id;                               // final : la valeur ne change plus après la création
    private final int donneurId;
    private final String nomDonneur;                    // infos du donneur (lues par jointure SQL)
    private final String email;
    private final String telephone;
    private final String date;                          // AAAA-MM-JJ
    private final String heure;                         // HH:mm
    private final String statut;                        // En attente, Confirmé ou Annulé

    // Constructeur : reçoit toutes les colonnes lues dans la base
    public RendezVous(int id,
                      int donneurId,
                      String nomDonneur,
                      String email,
                      String telephone,
                      String date,
                      String heure,
                      String statut) {

        this.id = id;
        this.donneurId = donneurId;
        this.nomDonneur = nomDonneur;
        this.email = email;
        this.telephone = telephone;
        this.date = date;
        this.heure = heure;
        this.statut = statut;
    }

    // Renvoie l'identifiant
    public int getId() {
        return id;
    }

    // Renvoie l'id du donneur
    public int getDonneurId() {
        return donneurId;
    }

    // Renvoie le nom du donneur
    public String getNomDonneur() {
        return nomDonneur;
    }

    // Renvoie l'email du donneur
    public String getEmail() {
        return email;
    }

    // Renvoie le téléphone du donneur
    public String getTelephone() {
        return telephone;
    }

    // Renvoie la date
    public String getDate() {
        return date;
    }

    // Renvoie l'heure
    public String getHeure() {
        return heure;
    }

    // Renvoie le statut
    public String getStatut() {
        return statut;
    }
}
