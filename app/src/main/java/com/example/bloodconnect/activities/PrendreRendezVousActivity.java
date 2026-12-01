package com.example.bloodconnect.activities;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import com.example.bloodconnect.R;
import com.example.bloodconnect.User;
import com.example.bloodconnect.database.RendezVousDB;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class PrendreRendezVousActivity extends BaseActivity {

    // Extra facultatif : identifiant du centre à présélectionner
    public static final String EXTRA_CENTRE_ID = "centre_id";

    private Spinner spinnerCentres;
    private EditText edtDate;
    private EditText edtHeure;
    private TextView txtErreur;

    private RendezVousDB rendezVousDB;

    private final ArrayList<User> centres = new ArrayList<>();

    // Valeurs enregistrées en base
    private String dateSQLite = null;   // yyyy-MM-dd
    private String heureSQLite = null;  // HH:mm

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        // Réservé aux donneurs
        if (!allow("Donneur")) {
            return;
        }

        setContentView(R.layout.activity_prendre_rendez_vous);

        rendezVousDB = new RendezVousDB(helper);

        spinnerCentres = findViewById(R.id.spinnerCentresRDV);
        edtDate = findViewById(R.id.edtDateRDV);
        edtHeure = findViewById(R.id.edtHeureRDV);
        txtErreur = findViewById(R.id.txtErreurRDV);

        chargerCentres();

        edtDate.setOnClickListener(v -> choisirDate());
        edtHeure.setOnClickListener(v -> choisirHeure());

        findViewById(R.id.btnReserverRDV).setOnClickListener(v -> reserver());
        findViewById(R.id.btnAnnulerReservation).setOnClickListener(v -> finish());
        findViewById(R.id.btnRetourPrendreRDV).setOnClickListener(v -> finish());
    }

    // Remplir la liste des centres

    private void chargerCentres() {

        centres.clear();
        centres.addAll(rendezVousDB.listerCentres());

        ArrayList<String> noms = new ArrayList<>();

        for (User centre : centres) {
            noms.add(centre.getNom());
        }

        ArrayAdapter<String> adapter = new com.example.bloodconnect.ui.AdaptateurTraduit(this, noms);

        adapter.setDropDownViewResource(
                com.example.bloodconnect.R.layout.bc_spinner_dropdown_item);

        spinnerCentres.setAdapter(adapter);

        // Centre présélectionné (ouverture depuis la carte des centres)
        int centreId = getIntent().getIntExtra(EXTRA_CENTRE_ID, -1);

        for (int i = 0; i < centres.size(); i++) {
            if (centres.get(i).getId() == centreId) {
                spinnerCentres.setSelection(i);
            }
        }

        if (centres.isEmpty()) {
            afficherErreur(getString(R.string.prdv_aucun_centre));
        }
    }

    // Sélection de la date (pas de date passée)

    private void choisirDate() {

        Calendar c = Calendar.getInstance();

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, annee, mois, jour) -> {

                    dateSQLite = String.format(Locale.ROOT,
                            "%04d-%02d-%02d", annee, mois + 1, jour);

                    edtDate.setText(String.format(Locale.ROOT,
                            "%02d/%02d/%04d", jour, mois + 1, annee));

                    masquerErreur();
                },
                c.get(Calendar.YEAR),
                c.get(Calendar.MONTH),
                c.get(Calendar.DAY_OF_MONTH)
        );

        dialog.getDatePicker().setMinDate(c.getTimeInMillis() - 1000);

        dialog.show();
    }

    // Sélection de l'heure

    private void choisirHeure() {

        Calendar c = Calendar.getInstance();

        new TimePickerDialog(
                this,
                (view, heure, minute) -> {

                    heureSQLite = String.format(Locale.ROOT,
                            "%02d:%02d", heure, minute);

                    edtHeure.setText(heureSQLite);

                    masquerErreur();
                },
                c.get(Calendar.HOUR_OF_DAY),
                c.get(Calendar.MINUTE),
                true
        ).show();
    }

    // Valider et enregistrer le rendez-vous

    private void reserver() {

        masquerErreur();

        int position = spinnerCentres.getSelectedItemPosition();

        if (centres.isEmpty() || position < 0 || position >= centres.size()) {
            afficherErreur(getString(R.string.prdv_choisir_centre));
            return;
        }

        if (dateSQLite == null) {
            afficherErreur(getString(R.string.prdv_choisir_date));
            return;
        }

        if (heureSQLite == null) {
            afficherErreur(getString(R.string.prdv_choisir_heure));
            return;
        }

        if (!estDansLeFutur(dateSQLite, heureSQLite, new Date())) {
            afficherErreur(getString(R.string.prdv_date_passee));
            return;
        }

        int agentId = centres.get(position).getId();

        try {

            if (rendezVousDB.creneauDejaPris(uid, dateSQLite, heureSQLite)) {
                afficherErreur(getString(R.string.prdv_deja_pris));
                return;
            }

            long id = rendezVousDB.prendreRendezVous(
                    uid, agentId, dateSQLite, heureSQLite);

            if (id == -1) {
                afficherErreur(getString(R.string.prdv_erreur));
                return;
            }

        } catch (SQLiteException e) {

            afficherErreur(getString(R.string.prdv_erreur));
            return;
        }

        msg(getString(R.string.prdv_succes));

        finish();
    }

    // Date (yyyy-MM-dd) et heure (HH:mm) strictement après "maintenant"

    static boolean estDansLeFutur(String date, String heure, Date maintenant) {

        if (date == null || heure == null) {
            return false;
        }

        SimpleDateFormat format =
                new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT);

        format.setLenient(false);

        try {

            Date creneau = format.parse(date + " " + heure);

            return creneau != null && creneau.after(maintenant);

        } catch (ParseException e) {

            return false;
        }
    }

    private void afficherErreur(String message) {

        txtErreur.setText(message);
        txtErreur.setVisibility(View.VISIBLE);
    }

    private void masquerErreur() {

        txtErreur.setText("");
        txtErreur.setVisibility(View.GONE);
    }
}
