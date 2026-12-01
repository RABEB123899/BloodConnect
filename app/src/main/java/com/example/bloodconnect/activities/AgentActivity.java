
package com.example.bloodconnect.activities;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.bloodconnect.R;
import com.example.bloodconnect.database.DashboardDB;

public class AgentActivity extends BaseActivity {

    private TextView txtNomCentre;
    private TextView txtNbCampagnes;
    private TextView txtNbInscriptions;
    private TextView txtNbRendezVous;
    private TextView txtNbConfirmes;

    private DashboardDB dashboardDB;

    private boolean interfacePrete = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        // Vérifier le rôle de l'utilisateur
        if (!allow("Agent")) {
            return;
        }

        setContentView(R.layout.activity_agent);

        // Initialisation de la base
        dashboardDB = new DashboardDB(helper);

        // Récupération des composants XML
        txtNomCentre = findViewById(R.id.txtNomCentre);

        txtNbCampagnes = findViewById(R.id.txtNbCampagnes);

        txtNbInscriptions = findViewById(R.id.txtNbInscriptions);

        txtNbRendezVous = findViewById(R.id.txtNbRendezVous);

        txtNbConfirmes = findViewById(R.id.txtNbConfirmes);

        // Afficher le nom du centre connecté
        if (nom != null) {
            txtNomCentre.setText(nom);
        }

        // Initialiser les événements
        initialiserBoutons();

        interfacePrete = true;
    }

    // Charger les statistiques depuis SQLite
    private void chargerStatistiques() {

        txtNbCampagnes.setText(
                String.valueOf(
                        dashboardDB.countCampagnes(uid)
                )
        );

        txtNbInscriptions.setText(
                String.valueOf(
                        dashboardDB.countInscriptions(uid)
                )
        );

        txtNbRendezVous.setText(
                String.valueOf(
                        dashboardDB.countRendezVous(uid)
                )
        );

        txtNbConfirmes.setText(
                String.valueOf(
                        dashboardDB.countConfirmes(uid)
                )
        );
    }

    // Gestion des événements
    private void initialiserBoutons() {

        // Gérer les campagnes
        findViewById(R.id.btnCampagnes)
                .setOnClickListener(v -> ouvrirCampagnes());

        findViewById(R.id.cardCampagnes)
                .setOnClickListener(v -> ouvrirCampagnes());

        findViewById(R.id.navCampagnes)
                .setOnClickListener(v -> ouvrirCampagnes());

        // Ajouter une campagne
        findViewById(R.id.btnAjouterCampagne)
                .setOnClickListener(v -> ajouterCampagne());

        // Consulter les inscriptions
        findViewById(R.id.btnInscriptions)
                .setOnClickListener(v -> ouvrirInscriptions());

        findViewById(R.id.cardInscriptions)
                .setOnClickListener(v -> ouvrirInscriptions());

        findViewById(R.id.navInscriptions)
                .setOnClickListener(v -> ouvrirInscriptions());

        // Gérer les rendez-vous
        findViewById(R.id.btnRendezVous)
                .setOnClickListener(v -> ouvrirRendezVous());

        findViewById(R.id.cardRendezVous)
                .setOnClickListener(v -> ouvrirRendezVous());

        findViewById(R.id.cardConfirmes)
                .setOnClickListener(v -> ouvrirRendezVous());

        findViewById(R.id.navRendezVous)
                .setOnClickListener(v -> ouvrirRendezVous());

        // Actualiser l'accueil
        findViewById(R.id.navAccueil)
                .setOnClickListener(v -> chargerStatistiques());

        // Menu Plus
        findViewById(R.id.navPlus)
                .setOnClickListener(v -> afficherMenu());
    }

    private void ouvrirCampagnes() {
        go(CampagneActivity.class);
    }

    private void ajouterCampagne() {

        go(AjouterCampagneActivity.class);
    }

    private void ouvrirInscriptions() {

        go(InscriptionActivity.class);
    }

    private void ouvrirRendezVous() {

        go(RendezVousActivity.class);
    }

    private void afficherMenu() {

        String[] options = {
                getString(R.string.msg_mon_centre),
                getString(R.string.menu_mon_profil),
                getString(R.string.menu_langue),
                getString(R.string.menu_deconnexion)
        };

        new AlertDialog.Builder(this)
                .setTitle(R.string.msg_bloodconnect)
                .setItems(options, (dialog, choix) -> {

                    if (choix == 0) {

                        new AlertDialog.Builder(this)
                                .setTitle(R.string.msg_mon_centre)
                                .setMessage(nom)
                                .setPositiveButton(R.string.msg_ok, null)
                                .show();

                    } else if (choix == 1) {

                        afficherProfil();

                    } else if (choix == 2) {

                        choisirLangue();

                    } else {

                        confirmerDeconnexion();
                    }
                })
                .show();
    }

    private void confirmerDeconnexion() {

        new AlertDialog.Builder(this)
                .setTitle(R.string.msg_deconnexion)
                .setMessage(R.string.msg_voulez_vous_vous_deconnecter)
                .setPositiveButton(R.string.msg_oui,
                        (dialog, which) -> logout())
                .setNegativeButton(R.string.msg_non, null)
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
