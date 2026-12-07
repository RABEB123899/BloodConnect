
package com.example.bloodconnect.activities;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.bloodconnect.Demande;
import com.example.bloodconnect.R;
import com.example.bloodconnect.database.DemandeDB;

// Écran d'accueil du Demandeur (hôpital, patient) : statistiques de ses demandes et raccourcis.
// Acteur : Demandeur. Ouvert par CentreLoginActivity après la connexion.
public class DemandeurActivity extends BaseActivity {   // héritage : session, profil, langue, déconnexion viennent de BaseActivity

    private TextView txtNomDemandeur;                   // nom affiché en haut

    private TextView txtTotalDemandes;                  // compteurs affichés dans les cartes

    private TextView txtDemandesAttente;

    private TextView txtDemandesAcceptees;

    private TextView txtDemandesRefusees;

    private DemandeDB demandeDB;                        // DAO de la table demande

    // Appelée à l'ouverture : contrôle du rôle, liaison du XML et des boutons
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);             // exécute le onCreate de BaseActivity (lit la session)

        // Vérifier le rôle de l'utilisateur

        if (!allow("Demandeur")) {                      // contrôle du rôle : seul un Demandeur peut ouvrir cet écran
            return;                                     // sinon allow() a déjà fermé l'écran
        }

        setContentView(R.layout.activity_demandeur);    // affiche le fichier XML de l'écran

        demandeDB = new DemandeDB(helper);              // crée le DAO avec le helper de BaseActivity

        // Récupérer les composants XML

        txtNomDemandeur = findViewById(                 // récupère le texte du nom
                R.id.txtNomDemandeur);

        txtTotalDemandes = findViewById(                // récupère le compteur total
                R.id.txtTotalDemandes);

        txtDemandesAttente = findViewById(
                R.id.txtDemandesAttente);

        txtDemandesAcceptees = findViewById(
                R.id.txtDemandesAcceptees);

        txtDemandesRefusees = findViewById(
                R.id.txtDemandesRefusees);

        // Afficher le nom du demandeur connecté

        if (nom != null) {

            txtNomDemandeur.setText(nom);               // affiche le nom reçu par l'Intent

        } else {

            txtNomDemandeur.setText(R.string.msg_espace_demandeur);
        }

        // Initialiser les statistiques

        chargerStatistiques();                          // remplit les compteurs

        // Ajouter une demande

        findViewById(R.id.btnAjouterDemande)            // bouton Ajouter une demande
                .setOnClickListener(v ->
                        ouvrirAjouterDemande());

        // Consulter mes demandes

        findViewById(R.id.btnConsulterDemandes)         // bouton Mes demandes
                .setOnClickListener(v ->
                        ouvrirDemandes());

        // Modifier une demande

        findViewById(R.id.btnModifierDemande)
                .setOnClickListener(v ->
                        ouvrirDemandes());

        // Consulter les campagnes

        findViewById(R.id.btnCampagnesDemandeur)        // bouton Campagnes
                .setOnClickListener(v ->
                        ouvrirCampagnes());

        // Déconnexion

        findViewById(R.id.btnDeconnexionDemandeur)      // bouton menu en haut
                .setOnClickListener(v ->
                        confirmerDeconnexion());

        // Navigation : Accueil

        findViewById(R.id.navAccueilDemandeur)          // barre de navigation du bas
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

        txtTotalDemandes.setText(String.valueOf(        // appel DAO : COUNT de toutes ses demandes
                demandeDB.compterDemandes(uid)));

        txtDemandesAttente.setText(String.valueOf(      // COUNT des demandes En attente
                demandeDB.compterParStatut(uid, Demande.STATUT_EN_ATTENTE)));

        txtDemandesAcceptees.setText(String.valueOf(    // COUNT des demandes Acceptées
                demandeDB.compterParStatut(uid, Demande.STATUT_ACCEPTEE)));

        txtDemandesRefusees.setText(String.valueOf(     // COUNT des demandes Refusées
                demandeDB.compterParStatut(uid, Demande.STATUT_REFUSEE)));
    }

    // Ajouter une demande de sang

    private void ouvrirAjouterDemande() {

        go(AjouterDemandeActivity.class);               // Intent avec la session vers le formulaire
    }

    // Consulter, modifier et annuler les demandes

    private void ouvrirDemandes() {

        go(DemandeActivity.class);                      // Intent vers la liste des demandes
    }

    // Consulter les campagnes (lecture seule)

    private void ouvrirCampagnes() {

        go(CampagnesLectureActivity.class);             // Intent vers les campagnes en lecture seule
    }

    // Consulter le profil (lu depuis SQLite)

    private void ouvrirProfil() {

        afficherProfil();                               // AlertDialog du profil (BaseActivity)
    }

    // Menu : profil ou déconnexion

    private void confirmerDeconnexion() {

        String[] options = {                            // les 3 choix du menu
                getString(R.string.menu_mon_profil),
                getString(R.string.menu_langue),
                getString(R.string.menu_deconnexion)
        };

        new AlertDialog.Builder(this)                   // boîte de dialogue avec une liste de choix
                .setTitle(R.string.msg_bloodconnect)
                .setItems(options, (d, choix) -> {      // choix = position cliquée
                    if (choix == 0) {
                        afficherProfil();               // 0 : Mon profil
                    } else if (choix == 1) {
                        choisirLangue();                // 1 : Langue
                    } else {
                        demanderDeconnexion();          // 2 : Déconnexion (avec confirmation)
                    }
                })
                .show();
    }

    // Actualiser les statistiques

    @Override
    protected void onResume() {                         // appelée à chaque retour sur l'écran

        super.onResume();

        if (txtTotalDemandes != null) {

            chargerStatistiques();                      // recharge les chiffres à jour
        }
    }
}

