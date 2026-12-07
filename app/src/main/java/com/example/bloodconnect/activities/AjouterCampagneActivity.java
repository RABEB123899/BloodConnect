
package com.example.bloodconnect.activities;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import com.example.bloodconnect.Campagne;
import com.example.bloodconnect.R;
import com.example.bloodconnect.database.CampagneDB;

import java.util.Calendar;
import java.util.Locale;

// Formulaire pour créer une nouvelle campagne de don de sang.
// Acteur : Agent (centre). La campagne est enregistrée dans la table campagne avec son id.
public class AjouterCampagneActivity extends BaseActivity {   // héritage : session, value, msg viennent de BaseActivity

    private EditText edtTitre;                          // champs du formulaire
    private EditText edtDescription;
    private EditText edtDate;
    private EditText edtLieu;

    private Spinner spinnerStatut;                      // liste déroulante des statuts

    private TextView txtErreur;

    private CampagneDB campagneDB;                      // DAO de la table campagne

    private String dateSQLite = "";                     // date choisie au format AAAA-MM-JJ

    // Appelée à l'ouverture : contrôle du rôle, formulaire et boutons
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);             // exécute le onCreate de BaseActivity

        // Vérification du rôle

        if (!allow("Agent")) {                          // contrôle du rôle : réservé à l'Agent
            return;
        }

        setContentView(R.layout.activity_ajouter_campagne);   // affiche le fichier XML du formulaire

        // Initialisation de la base

        campagneDB = new CampagneDB(helper);            // crée le DAO

        // Récupération des composants

        edtTitre = findViewById(R.id.edtTitre);         // récupère chaque champ du XML

        edtDescription = findViewById(R.id.edtDescription);

        edtDate = findViewById(R.id.edtDate);

        edtLieu = findViewById(R.id.edtLieu);

        spinnerStatut = findViewById(R.id.spinnerStatut);

        txtErreur = findViewById(R.id.txtErreur);

        // Remplir le Spinner

        String[] statuts = {                            // choix possibles du statut
                "Active",
                "Planifiée",
                "Terminée",
                "Annulée"
        };

        ArrayAdapter<String> adapter = new com.example.bloodconnect.ui.AdaptateurTraduit(this, statuts);   // adapter = relie le tableau au Spinner (textes traduits)

        adapter.setDropDownViewResource(
                com.example.bloodconnect.R.layout.bc_spinner_dropdown_item
        );

        spinnerStatut.setAdapter(adapter);              // remplit le Spinner

        // Restaurer la date après une rotation

        if (savedInstanceState != null) {               // l'écran a été recréé (rotation)

            dateSQLite = savedInstanceState.getString(   // on récupère la date sauvegardée
                    "dateSQLite", "");
        }

        // Sélectionner la date

        edtDate.setOnClickListener(v -> choisirDate());   // clic sur la date : ouvre le calendrier

        // Bouton Ajouter

        findViewById(R.id.btnEnregistrerCampagne)       // bouton Ajouter
                .setOnClickListener(v -> enregistrerCampagne());

        // Bouton Retour

        findViewById(R.id.btnRetour)                    // bouton Retour : ferme l'écran
                .setOnClickListener(v -> finish());

        // Bouton Annuler

        findViewById(R.id.btnAnnuler)                   // bouton Annuler : ferme l'écran
                .setOnClickListener(v -> finish());
    }

    // Afficher le calendrier

    private void choisirDate() {

        Calendar calendar = Calendar.getInstance();     // date d'aujourd'hui

        int annee = calendar.get(Calendar.YEAR);

        int mois = calendar.get(Calendar.MONTH);

        int jour = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog dialog = new DatePickerDialog(   // boîte calendrier
                this,

                (view, year, month, dayOfMonth) -> {    // appelée quand la date est choisie

                    String dateAffichage = String.format(   // JJ/MM/AAAA pour l'écran
                            Locale.FRANCE,
                            "%02d/%02d/%04d",
                            dayOfMonth,
                            month + 1,
                            year
                    );

                    edtDate.setText(dateAffichage);     // affiche la date dans le champ

                    dateSQLite = String.format(         // AAAA-MM-JJ pour la base
                            Locale.US,
                            "%04d-%02d-%02d",
                            year,
                            month + 1,
                            dayOfMonth
                    );
                },

                annee,                                  // date proposée à l'ouverture
                mois,
                jour
        );

        // Interdire les dates passées

        calendar.set(Calendar.HOUR_OF_DAY, 0);          // minuit aujourd'hui
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        dialog.getDatePicker().setMinDate(              // interdit les dates passées
                calendar.getTimeInMillis()
        );

        dialog.show();                                  // affiche le calendrier
    }

    // Enregistrer la campagne

    private void enregistrerCampagne() {

        txtErreur.setVisibility(View.GONE);             // cache l'ancienne erreur

        String titre = value(R.id.edtTitre);            // lit le titre (méthode de BaseActivity)

        String description = value(R.id.edtDescription);

        String lieu = value(R.id.edtLieu);

        String statut = spinnerStatut                   // statut choisi
                .getSelectedItem()
                .toString();

        // Vérifier le titre

        if (titre.isEmpty()) {                          // titre obligatoire

            edtTitre.setError(getString(R.string.msg_le_titre_est_obligatoire));   // message sous le champ

            edtTitre.requestFocus();

            return;
        }

        // Vérifier la date

        if (dateSQLite.isEmpty()) {                     // date obligatoire

            afficherErreur(getString(R.string.msg_veuillez_selectionner_une_date));

            return;
        }

        // Vérifier le lieu

        if (lieu.isEmpty()) {                           // lieu obligatoire

            edtLieu.setError(getString(R.string.msg_le_lieu_est_obligatoire));

            edtLieu.requestFocus();

            return;
        }

        // Créer un objet Campagne

        Campagne campagne = new Campagne(               // objet avec les valeurs du formulaire
                titre,
                description,
                dateSQLite,
                lieu,
                statut,
                uid                                     // id du centre connecté (agent_id)
        );

        // Insérer dans SQLite

        long resultat = campagneDB.ajouterCampagne(campagne);   // appel DAO : INSERT dans la table campagne

        // Vérifier le résultat

        if (resultat != -1) {                           // -1 = échec de l'insertion

            msg(getString(R.string.msg_campagne_ajoutee_avec_succes));   // Toast de succès

            finish();                                   // retour à l'écran précédent

        } else {

            afficherErreur(getString(R.string.msg_erreur_lors_de_l_ajout_de));
        }
    }

    // Affiche un message d'erreur sous le formulaire
    private void afficherErreur(String message) {

        txtErreur.setText(message);

        txtErreur.setVisibility(View.VISIBLE);
    }

    // Appelée avant une rotation : sauvegarde la date choisie
    @Override
    protected void onSaveInstanceState(Bundle outState) {

        outState.putString("dateSQLite", dateSQLite);   // met la date dans le Bundle

        super.onSaveInstanceState(outState);
    }
}

