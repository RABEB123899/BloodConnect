
package com.example.bloodconnect.activities;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.bloodconnect.Demande;
import com.example.bloodconnect.R;
import com.example.bloodconnect.database.DemandeDB;

public class DemandeurActivity extends BaseActivity {

    private TextView txtNomDemandeur;

    private TextView txtTotalDemandes;

    private TextView txtDemandesAttente;

    private TextView txtDemandesAcceptees;

    private TextView txtDemandesRefusees;

    private DemandeDB demandeDB;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        // Vérifier le rôle de l'utilisateur

        if (!allow("Demandeur")) {
            return;
        }

        setContentView(R.layout.activity_demandeur);

        demandeDB = new DemandeDB(helper);

        // Récupérer les composants XML

        txtNomDemandeur = findViewById(
                R.id.txtNomDemandeur);

        txtTotalDemandes = findViewById(
                R.id.txtTotalDemandes);

        txtDemandesAttente = findViewById(
                R.id.txtDemandesAttente);

        txtDemandesAcceptees = findViewById(
                R.id.txtDemandesAcceptees);

        txtDemandesRefusees = findViewById(
                R.id.txtDemandesRefusees);

        // Afficher le nom du demandeur connecté

        if (nom != null) {

            txtNomDemandeur.setText(nom);

        } else {

            txtNomDemandeur.setText(R.string.msg_espace_demandeur);
        }

        // Initialiser les statistiques

        chargerStatistiques();

        // Ajouter une demande

        findViewById(R.id.btnAjouterDemande)
                .setOnClickListener(v ->
                        ouvrirAjouterDemande());

        // Consulter mes demandes

        findViewById(R.id.btnConsulterDemandes)
                .setOnClickListener(v ->
                        ouvrirDemandes());

        // Modifier une demande

        findViewById(R.id.btnModifierDemande)
                .setOnClickListener(v ->
                        ouvrirDemandes());

        // Consulter les campagnes

        findViewById(R.id.btnCampagnesDemandeur)
                .setOnClickListener(v ->
                        ouvrirCampagnes());

        // Déconnexion

        findViewById(R.id.btnDeconnexionDemandeur)
                .setOnClickListener(v ->
                        confirmerDeconnexion());

        // Navigation : Accueil

        findViewById(R.id.navAccueilDemandeur)
                .setOnClickListener(v ->
                        chargerStatistiques());

        // Navigation : Demandes

        findViewById(R.id.navDemandesDemandeur)
                .setOnClickListener(v ->
                        ouvrirDemandes());

        // Navigation : Campagnes

        findViewById(R.id.navCampagnesDemandeur)
                .setOnClickListener(v ->
                        ouvrirCampagnes());

        // Navigation : Profil

        findViewById(R.id.navProfilDemandeur)
                .setOnClickListener(v ->
                        ouvrirProfil());
    }

    // Statistiques du demandeur

    private void chargerStatistiques() {

        // Compteurs réels lus dans la table « demande »
        // (uniquement les demandes du demandeur connecté)

        txtTotalDemandes.setText(String.valueOf(
                demandeDB.compterDemandes(uid)));

        txtDemandesAttente.setText(String.valueOf(
                demandeDB.compterParStatut(uid, Demande.STATUT_EN_ATTENTE)));

        txtDemandesAcceptees.setText(String.valueOf(
                demandeDB.compterParStatut(uid, Demande.STATUT_ACCEPTEE)));

        txtDemandesRefusees.setText(String.valueOf(
                demandeDB.compterParStatut(uid, Demande.STATUT_REFUSEE)));
    }

    // Ajouter une demande de sang

    private void ouvrirAjouterDemande() {

        go(AjouterDemandeActivity.class);
    }

    // Consulter, modifier et annuler les demandes

    private void ouvrirDemandes() {

        go(DemandeActivity.class);
    }

    // Consulter les campagnes (lecture seule)

    private void ouvrirCampagnes() {

        go(CampagnesLectureActivity.class);
    }

    // Consulter le profil (lu depuis SQLite)

    private void ouvrirProfil() {

        afficherProfil();
    }

    // Menu : profil ou déconnexion

    private void confirmerDeconnexion() {

        String[] options = {
                getString(R.string.menu_mon_profil),
                getString(R.string.menu_langue),
                getString(R.string.menu_deconnexion)
        };

        new AlertDialog.Builder(this)
                .setTitle(R.string.msg_bloodconnect)
                .setItems(options, (d, choix) -> {
                    if (choix == 0) {
                        afficherProfil();
                    } else if (choix == 1) {
                        choisirLangue();
                    } else {
                        demanderDeconnexion();
                    }
                })
                .show();
    }

    // Actualiser les statistiques

    @Override
    protected void onResume() {

        super.onResume();

        if (txtTotalDemandes != null) {

            chargerStatistiques();
        }
    }
}

