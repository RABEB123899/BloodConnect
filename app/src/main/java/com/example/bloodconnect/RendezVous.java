
package com.example.bloodconnect;

public class RendezVous {

    private final int id;
    private final int donneurId;
    private final String nomDonneur;
    private final String email;
    private final String telephone;
    private final String date;
    private final String heure;
    private final String statut;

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

    public int getId() {
        return id;
    }

    public int getDonneurId() {
        return donneurId;
    }

    public String getNomDonneur() {
        return nomDonneur;
    }

    public String getEmail() {
        return email;
    }

    public String getTelephone() {
        return telephone;
    }

    public String getDate() {
        return date;
    }

    public String getHeure() {
        return heure;
    }

    public String getStatut() {
        return statut;
    }
}
