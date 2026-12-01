package com.example.bloodconnect.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.bloodconnect.R;
import com.example.bloodconnect.User;
import com.example.bloodconnect.database.AdministrateurDB;

// Tableau de bord de l'administrateur : statistiques globales et actions
public class AdministrateurActivity extends BaseActivity {

    private TextView txtUtilisateurs, txtDonneurs, txtDemandeurs, txtAgents,
            txtCampagnes, txtDemandes, txtInscriptions, txtRdv;

    private AdministrateurDB adminDB;

    private boolean interfacePrete = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        if (!allow(User.ROLE_ADMIN)) {
            return;
        }

        setContentView(R.layout.activity_administrateur);

        adminDB = new AdministrateurDB(helper);

        txtUtilisateurs = findViewById(R.id.txtNbUtilisateurs);
        txtDonneurs = findViewById(R.id.txtNbDonneurs);
        txtDemandeurs = findViewById(R.id.txtNbDemandeurs);
        txtAgents = findViewById(R.id.txtNbAgents);
        txtCampagnes = findViewById(R.id.txtNbCampagnesAdmin);
        txtDemandes = findViewById(R.id.txtNbDemandesAdmin);
        txtInscriptions = findViewById(R.id.txtNbInscriptionsAdmin);
        txtRdv = findViewById(R.id.txtNbRdvAdmin);

        if (nom != null) {
            ((TextView) findViewById(R.id.txtNomAdmin)).setText(nom);
        }

        // Cartes de statistiques : ouvrir la liste filtrée par rôle
        findViewById(R.id.cardUtilisateurs).setOnClickListener(v -> ouvrirUtilisateurs(null, null));
        findViewById(R.id.cardDonneurs).setOnClickListener(v -> ouvrirUtilisateurs(User.ROLE_DONNEUR, null));
        findViewById(R.id.cardDemandeurs).setOnClickListener(v -> ouvrirUtilisateurs(User.ROLE_DEMANDEUR, null));
        findViewById(R.id.cardAgents).setOnClickListener(v -> ouvrirUtilisateurs(User.ROLE_AGENT, null));

        findViewById(R.id.cardCampagnesAdmin).setOnClickListener(v -> go(StatistiquesActivity.class));
        findViewById(R.id.cardDemandesAdmin).setOnClickListener(v -> go(StatistiquesActivity.class));
        findViewById(R.id.cardInscriptionsAdmin).setOnClickListener(v -> go(StatistiquesActivity.class));
        findViewById(R.id.cardRdvAdmin).setOnClickListener(v -> go(StatistiquesActivity.class));

        // Actions rapides
        findViewById(R.id.btnAjouterUtilisateur).setOnClickListener(v -> go(AjouterUtilisateurActivity.class));
        findViewById(R.id.btnConsulterUtilisateurs).setOnClickListener(v -> ouvrirUtilisateurs(null, null));
        findViewById(R.id.btnStatistiques).setOnClickListener(v -> go(StatistiquesActivity.class));
        findViewById(R.id.btnComptesDesactives).setOnClickListener(v -> ouvrirUtilisateurs(null, User.STATUT_DESACTIVE));

        // Navigation
        findViewById(R.id.navAccueilAdmin).setOnClickListener(v -> chargerStatistiques());
        findViewById(R.id.navUtilisateursAdmin).setOnClickListener(v -> ouvrirUtilisateurs(null, null));
        findViewById(R.id.navStatistiquesAdmin).setOnClickListener(v -> go(StatistiquesActivity.class));
        findViewById(R.id.navPlusAdmin).setOnClickListener(v -> afficherMenu());
        findViewById(R.id.btnMenuAdmin).setOnClickListener(v -> afficherMenu());

        interfacePrete = true;
    }

    // Statistiques globales lues dans SQLite
    private void chargerStatistiques() {

        txtUtilisateurs.setText(String.valueOf(adminDB.compter("user")));
        txtDonneurs.setText(String.valueOf(adminDB.compterRole(User.ROLE_DONNEUR)));
        txtDemandeurs.setText(String.valueOf(adminDB.compterRole(User.ROLE_DEMANDEUR)));
        txtAgents.setText(String.valueOf(adminDB.compterRole(User.ROLE_AGENT)));
        txtCampagnes.setText(String.valueOf(adminDB.compter("campagne")));
        txtDemandes.setText(String.valueOf(adminDB.compter("demande")));
        txtInscriptions.setText(String.valueOf(adminDB.compter("inscription")));
        txtRdv.setText(String.valueOf(adminDB.compter("rendez_vous")));
    }

    // Ouvrir la liste des utilisateurs avec un filtre initial (rôle, statut)
    private void ouvrirUtilisateurs(String filtreRole, String filtreStatut) {

        Intent intent = intentVers(UtilisateurActivity.class);

        intent.putExtra(UtilisateurActivity.EXTRA_FILTRE_ROLE, filtreRole);
        intent.putExtra(UtilisateurActivity.EXTRA_FILTRE_STATUT, filtreStatut);

        startActivity(intent);
    }

    private void afficherMenu() {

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

    @Override
    protected void onResume() {

        super.onResume();

        if (interfacePrete) {
            chargerStatistiques();
        }
    }
}
