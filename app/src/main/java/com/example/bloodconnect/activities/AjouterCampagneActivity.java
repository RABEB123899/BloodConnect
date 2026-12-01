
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

public class AjouterCampagneActivity extends BaseActivity {

    private EditText edtTitre;
    private EditText edtDescription;
    private EditText edtDate;
    private EditText edtLieu;

    private Spinner spinnerStatut;

    private TextView txtErreur;

    private CampagneDB campagneDB;

    private String dateSQLite = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        // Vérification du rôle

        if (!allow("Agent")) {
            return;
        }

        setContentView(R.layout.activity_ajouter_campagne);

        // Initialisation de la base

        campagneDB = new CampagneDB(helper);

        // Récupération des composants

        edtTitre = findViewById(R.id.edtTitre);

        edtDescription = findViewById(R.id.edtDescription);

        edtDate = findViewById(R.id.edtDate);

        edtLieu = findViewById(R.id.edtLieu);

        spinnerStatut = findViewById(R.id.spinnerStatut);

        txtErreur = findViewById(R.id.txtErreur);

        // Remplir le Spinner

        String[] statuts = {
                "Active",
                "Planifiée",
                "Terminée",
                "Annulée"
        };

        ArrayAdapter<String> adapter = new com.example.bloodconnect.ui.AdaptateurTraduit(this, statuts);

        adapter.setDropDownViewResource(
                com.example.bloodconnect.R.layout.bc_spinner_dropdown_item
        );

        spinnerStatut.setAdapter(adapter);

        // Restaurer la date après une rotation

        if (savedInstanceState != null) {

            dateSQLite = savedInstanceState.getString(
                    "dateSQLite", "");
        }

        // Sélectionner la date

        edtDate.setOnClickListener(v -> choisirDate());

        // Bouton Ajouter

        findViewById(R.id.btnEnregistrerCampagne)
                .setOnClickListener(v -> enregistrerCampagne());

        // Bouton Retour

        findViewById(R.id.btnRetour)
                .setOnClickListener(v -> finish());

        // Bouton Annuler

        findViewById(R.id.btnAnnuler)
                .setOnClickListener(v -> finish());
    }

    // Afficher le calendrier

    private void choisirDate() {

        Calendar calendar = Calendar.getInstance();

        int annee = calendar.get(Calendar.YEAR);

        int mois = calendar.get(Calendar.MONTH);

        int jour = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog dialog = new DatePickerDialog(
                this,

                (view, year, month, dayOfMonth) -> {

                    String dateAffichage = String.format(
                            Locale.FRANCE,
                            "%02d/%02d/%04d",
                            dayOfMonth,
                            month + 1,
                            year
                    );

                    edtDate.setText(dateAffichage);

                    dateSQLite = String.format(
                            Locale.US,
                            "%04d-%02d-%02d",
                            year,
                            month + 1,
                            dayOfMonth
                    );
                },

                annee,
                mois,
                jour
        );

        // Interdire les dates passées

        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        dialog.getDatePicker().setMinDate(
                calendar.getTimeInMillis()
        );

        dialog.show();
    }

    // Enregistrer la campagne

    private void enregistrerCampagne() {

        txtErreur.setVisibility(View.GONE);

        String titre = value(R.id.edtTitre);

        String description = value(R.id.edtDescription);

        String lieu = value(R.id.edtLieu);

        String statut = spinnerStatut
                .getSelectedItem()
                .toString();

        // Vérifier le titre

        if (titre.isEmpty()) {

            edtTitre.setError(getString(R.string.msg_le_titre_est_obligatoire));

            edtTitre.requestFocus();

            return;
        }

        // Vérifier la date

        if (dateSQLite.isEmpty()) {

            afficherErreur(getString(R.string.msg_veuillez_selectionner_une_date));

            return;
        }

        // Vérifier le lieu

        if (lieu.isEmpty()) {

            edtLieu.setError(getString(R.string.msg_le_lieu_est_obligatoire));

            edtLieu.requestFocus();

            return;
        }

        // Créer un objet Campagne

        Campagne campagne = new Campagne(
                titre,
                description,
                dateSQLite,
                lieu,
                statut,
                uid
        );

        // Insérer dans SQLite

        long resultat = campagneDB.ajouterCampagne(campagne);

        // Vérifier le résultat

        if (resultat != -1) {

            msg(getString(R.string.msg_campagne_ajoutee_avec_succes));

            finish();

        } else {

            afficherErreur(getString(R.string.msg_erreur_lors_de_l_ajout_de));
        }
    }

    private void afficherErreur(String message) {

        txtErreur.setText(message);

        txtErreur.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {

        outState.putString("dateSQLite", dateSQLite);

        super.onSaveInstanceState(outState);
    }
}

