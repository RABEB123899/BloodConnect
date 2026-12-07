package com.example.bloodconnect.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.bloodconnect.R;
import com.example.bloodconnect.User;
import com.example.bloodconnect.database.AdministrateurDB;

// Tableau de bord de l'administrateur : statistiques globales et actions
// Acteur : Administrateur. Ouvert par CentreLoginActivity après la connexion.
public class AdministrateurActivity extends BaseActivity {   // héritage : session, profil, langue, déconnexion viennent de BaseActivity

    private TextView txtUtilisateurs, txtDonneurs, txtDemandeurs, txtAgents,   // compteurs affichés dans les cartes
            txtCampagnes, txtDemandes, txtInscriptions, txtRdv;

    private AdministrateurDB adminDB;                   // DAO des statistiques globales

    private boolean interfacePrete = false;

    // Appelée à l'ouverture : contrôle du rôle, liaison du XML et des boutons
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);             // exécute le onCreate de BaseActivity (lit la session)

        if (!allow(User.ROLE_ADMIN)) {                  // contrôle du rôle : seul l'Administrateur peut ouvrir cet écran
            return;                                     // sinon allow() a déjà fermé l'écran
        }

        setContentView(R.layout.activity_administrateur);   // affiche le fichier XML de l'écran

        adminDB = new AdministrateurDB(helper);         // crée le DAO avec le helper de BaseActivity

        txtUtilisateurs = findViewById(R.id.txtNbUtilisateurs);   // récupère chaque compteur du XML
        txtDonneurs = findViewById(R.id.txtNbDonneurs);
        txtDemandeurs = findViewById(R.id.txtNbDemandeurs);
        txtAgents = findViewById(R.id.txtNbAgents);
        txtCampagnes = findViewById(R.id.txtNbCampagnesAdmin);
        txtDemandes = findViewById(R.id.txtNbDemandesAdmin);
        txtInscriptions = findViewById(R.id.txtNbInscriptionsAdmin);
        txtRdv = findViewById(R.id.txtNbRdvAdmin);

        if (nom != null) {
            ((TextView) findViewById(R.id.txtNomAdmin)).setText(nom);   // affiche le nom de l'administrateur
        }

        // Cartes de statistiques : ouvrir la liste filtrée par rôle
        findViewById(R.id.cardUtilisateurs).setOnClickListener(v -> ouvrirUtilisateurs(null, null));   // clic sur une carte : liste filtrée
        findViewById(R.id.cardDonneurs).setOnClickListener(v -> ouvrirUtilisateurs(User.ROLE_DONNEUR, null));
        findViewById(R.id.cardDemandeurs).setOnClickListener(v -> ouvrirUtilisateurs(User.ROLE_DEMANDEUR, null));
        findViewById(R.id.cardAgents).setOnClickListener(v -> ouvrirUtilisateurs(User.ROLE_AGENT, null));

        findViewById(R.id.cardCampagnesAdmin).setOnClickListener(v -> go(StatistiquesActivity.class));   // clic : écran des statistiques
        findViewById(R.id.cardDemandesAdmin).setOnClickListener(v -> go(StatistiquesActivity.class));
        findViewById(R.id.cardInscriptionsAdmin).setOnClickListener(v -> go(StatistiquesActivity.class));
        findViewById(R.id.cardRdvAdmin).setOnClickListener(v -> go(StatistiquesActivity.class));

        // Actions rapides
        findViewById(R.id.btnAjouterUtilisateur).setOnClickListener(v -> go(AjouterUtilisateurActivity.class));   // ouvre le formulaire d'ajout
        findViewById(R.id.btnConsulterUtilisateurs).setOnClickListener(v -> ouvrirUtilisateurs(null, null));
        findViewById(R.id.btnStatistiques).setOnClickListener(v -> go(StatistiquesActivity.class));
        findViewById(R.id.btnComptesDesactives).setOnClickListener(v -> ouvrirUtilisateurs(null, User.STATUT_DESACTIVE));   // liste filtrée sur les comptes désactivés

        // Navigation
        findViewById(R.id.navAccueilAdmin).setOnClickListener(v -> chargerStatistiques());   // barre du bas : actualise les chiffres
        findViewById(R.id.navUtilisateursAdmin).setOnClickListener(v -> ouvrirUtilisateurs(null, null));
        findViewById(R.id.navStatistiquesAdmin).setOnClickListener(v -> go(StatistiquesActivity.class));
        findViewById(R.id.navPlusAdmin).setOnClickListener(v -> afficherMenu());
        findViewById(R.id.btnMenuAdmin).setOnClickListener(v -> afficherMenu());

        interfacePrete = true;
    }

    // Statistiques globales lues dans SQLite
    private void chargerStatistiques() {

        txtUtilisateurs.setText(String.valueOf(adminDB.compter("user")));   // appel DAO : COUNT de la table user
        txtDonneurs.setText(String.valueOf(adminDB.compterRole(User.ROLE_DONNEUR)));   // COUNT par rôle
        txtDemandeurs.setText(String.valueOf(adminDB.compterRole(User.ROLE_DEMANDEUR)));
        txtAgents.setText(String.valueOf(adminDB.compterRole(User.ROLE_AGENT)));
        txtCampagnes.setText(String.valueOf(adminDB.compter("campagne")));   // COUNT des autres tables
        txtDemandes.setText(String.valueOf(adminDB.compter("demande")));
        txtInscriptions.setText(String.valueOf(adminDB.compter("inscription")));
        txtRdv.setText(String.valueOf(adminDB.compter("rendez_vous")));
    }

    // Ouvrir la liste des utilisateurs avec un filtre initial (rôle, statut)
    private void ouvrirUtilisateurs(String filtreRole, String filtreStatut) {

        Intent intent = intentVers(UtilisateurActivity.class);   // Intent qui garde la session

        intent.putExtra(UtilisateurActivity.EXTRA_FILTRE_ROLE, filtreRole);   // envoie le filtre de rôle (null = tous)
        intent.putExtra(UtilisateurActivity.EXTRA_FILTRE_STATUT, filtreStatut);   // envoie le filtre de statut

        startActivity(intent);                          // ouvre la liste des utilisateurs
    }

    // Menu : profil, langue ou déconnexion
    private void afficherMenu() {

        String[] options = {
                getString(R.string.menu_mon_profil),
                getString(R.string.menu_langue),
                getString(R.string.menu_deconnexion)
        };

        new AlertDialog.Builder(this)                   // boîte de dialogue avec une liste
                .setTitle(R.string.msg_bloodconnect)
                .setItems(options, (d, choix) -> {      // choix = position cliquée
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

    // Appelée à chaque retour sur l'écran : recharge les chiffres
    @Override
    protected void onResume() {

        super.onResume();

        if (interfacePrete) {
            chargerStatistiques();
        }
    }
}
