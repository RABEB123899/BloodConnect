
package com.example.bloodconnect.activities;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.bloodconnect.R;
import com.example.bloodconnect.database.DashboardDB;

// Écran d'accueil (tableau de bord) de l'Agent, c'est-à-dire le centre de transfusion.
// Acteur : Agent. Affiche ses chiffres (campagnes, inscriptions, rendez-vous) et ouvre ses écrans de gestion.
public class AgentActivity extends BaseActivity {       // héritage : session, profil, langue, déconnexion viennent de BaseActivity

    private TextView txtNomCentre;                      // nom du centre connecté
    private TextView txtNbCampagnes;                    // compteurs du tableau de bord
    private TextView txtNbInscriptions;
    private TextView txtNbRendezVous;
    private TextView txtNbConfirmes;

    private DashboardDB dashboardDB;                    // DAO des statistiques du centre

    private boolean interfacePrete = false;             // vrai quand l'écran est prêt

    // Appelée à l'ouverture : contrôle du rôle, liaison du XML et des boutons
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);             // exécute le onCreate de BaseActivity (lit la session)

        // Vérifier le rôle de l'utilisateur
        if (!allow("Agent")) {                          // contrôle du rôle : seul un Agent peut ouvrir cet écran
            return;                                     // sinon allow() a déjà fermé l'écran
        }

        setContentView(R.layout.activity_agent);        // affiche le fichier XML de l'écran

        // Initialisation de la base
        dashboardDB = new DashboardDB(helper);          // crée le DAO avec le helper de BaseActivity

        // Récupération des composants XML
        txtNomCentre = findViewById(R.id.txtNomCentre);   // récupère le texte du nom du centre

        txtNbCampagnes = findViewById(R.id.txtNbCampagnes);   // récupère les compteurs

        txtNbInscriptions = findViewById(R.id.txtNbInscriptions);

        txtNbRendezVous = findViewById(R.id.txtNbRendezVous);

        txtNbConfirmes = findViewById(R.id.txtNbConfirmes);

        // Afficher le nom du centre connecté
        if (nom != null) {
            txtNomCentre.setText(nom);                  // nom reçu par l'Intent après la connexion
        }

        // Initialiser les événements
        initialiserBoutons();                           // prépare tous les clics

        interfacePrete = true;
    }

    // Charger les statistiques depuis SQLite
    private void chargerStatistiques() {

        txtNbCampagnes.setText(                         // appel DAO : COUNT des campagnes du centre
                String.valueOf(
                        dashboardDB.countCampagnes(uid)
                )
        );

        txtNbInscriptions.setText(                      // COUNT des inscriptions
                String.valueOf(
                        dashboardDB.countInscriptions(uid)
                )
        );

        txtNbRendezVous.setText(                        // COUNT des rendez-vous
                String.valueOf(
                        dashboardDB.countRendezVous(uid)
                )
        );

        txtNbConfirmes.setText(                         // COUNT des rendez-vous confirmés
                String.valueOf(
                        dashboardDB.countConfirmes(uid)
                )
        );
    }

    // Gestion des événements
    private void initialiserBoutons() {

        // Gérer les campagnes
        findViewById(R.id.btnCampagnes)                 // bouton, carte et onglet ouvrent la gestion des campagnes
                .setOnClickListener(v -> ouvrirCampagnes());

        findViewById(R.id.cardCampagnes)
                .setOnClickListener(v -> ouvrirCampagnes());

        findViewById(R.id.navCampagnes)
                .setOnClickListener(v -> ouvrirCampagnes());

        // Ajouter une campagne
        findViewById(R.id.btnAjouterCampagne)           // bouton Ajouter une campagne
                .setOnClickListener(v -> ajouterCampagne());

        // Consulter les inscriptions
        findViewById(R.id.btnInscriptions)              // ouvre la liste des inscriptions
                .setOnClickListener(v -> ouvrirInscriptions());

        findViewById(R.id.cardInscriptions)
                .setOnClickListener(v -> ouvrirInscriptions());

        findViewById(R.id.navInscriptions)
                .setOnClickListener(v -> ouvrirInscriptions());

        // Gérer les rendez-vous
        findViewById(R.id.btnRendezVous)                // ouvre la gestion des rendez-vous
                .setOnClickListener(v -> ouvrirRendezVous());

        findViewById(R.id.cardRendezVous)
                .setOnClickListener(v -> ouvrirRendezVous());

        findViewById(R.id.cardConfirmes)
                .setOnClickListener(v -> ouvrirRendezVous());

        findViewById(R.id.navRendezVous)
                .setOnClickListener(v -> ouvrirRendezVous());

        // Actualiser l'accueil
        findViewById(R.id.navAccueil)                   // barre du bas : actualise les chiffres
                .setOnClickListener(v -> chargerStatistiques());

        // Menu Plus
        findViewById(R.id.navPlus)                      // barre du bas : menu Plus
                .setOnClickListener(v -> afficherMenu());
    }

    // Ouvre la gestion des campagnes
    private void ouvrirCampagnes() {
        go(CampagneActivity.class);                     // Intent avec la session (id, nom, rôle)
    }

    // Ouvre le formulaire d'ajout de campagne
    private void ajouterCampagne() {

        go(AjouterCampagneActivity.class);
    }

    // Ouvre la liste des inscriptions
    private void ouvrirInscriptions() {

        go(InscriptionActivity.class);
    }

    // Ouvre la gestion des rendez-vous
    private void ouvrirRendezVous() {

        go(RendezVousActivity.class);
    }

    // Menu Plus : mon centre, profil, langue ou déconnexion
    private void afficherMenu() {

        String[] options = {                            // les 4 choix du menu
                getString(R.string.msg_mon_centre),
                getString(R.string.menu_mon_profil),
                getString(R.string.menu_langue),
                getString(R.string.menu_deconnexion)
        };

        new AlertDialog.Builder(this)                   // boîte de dialogue avec une liste
                .setTitle(R.string.msg_bloodconnect)
                .setItems(options, (dialog, choix) -> {   // choix = position cliquée

                    if (choix == 0) {

                        new AlertDialog.Builder(this)   // 0 : petite boîte avec le nom du centre
                                .setTitle(R.string.msg_mon_centre)
                                .setMessage(nom)
                                .setPositiveButton(R.string.msg_ok, null)
                                .show();

                    } else if (choix == 1) {

                        afficherProfil();               // 1 : profil (BaseActivity)

                    } else if (choix == 2) {

                        choisirLangue();                // 2 : langue

                    } else {

                        confirmerDeconnexion();         // 3 : déconnexion
                    }
                })
                .show();
    }

    // Demande confirmation avant de se déconnecter
    private void confirmerDeconnexion() {

        new AlertDialog.Builder(this)                   // boîte de confirmation
                .setTitle(R.string.msg_deconnexion)
                .setMessage(R.string.msg_voulez_vous_vous_deconnecter)
                .setPositiveButton(R.string.msg_oui,
                        (dialog, which) -> logout())    // Oui : retour à la connexion (BaseActivity)
                .setNegativeButton(R.string.msg_non, null)
                .show();
    }

    // Appelée à chaque retour sur l'écran : recharge les chiffres
    @Override
    protected void onResume() {

        super.onResume();

        if (interfacePrete) {

            chargerStatistiques();                      // données à jour
        }
    }
}
