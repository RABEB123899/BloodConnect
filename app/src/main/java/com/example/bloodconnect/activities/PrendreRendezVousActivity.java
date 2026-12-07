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

// Écran où le donneur choisit un centre, une date et une heure pour réserver un rendez-vous
// Acteur : Donneur. Ouvert depuis son accueil ou depuis la carte (centre déjà sélectionné).
public class PrendreRendezVousActivity extends BaseActivity {   // héritage : session et méthodes communes

    // Extra facultatif : identifiant du centre à présélectionner
    public static final String EXTRA_CENTRE_ID = "centre_id";

    private Spinner spinnerCentres;            // liste déroulante des centres
    private EditText edtDate;                  // champ date
    private EditText edtHeure;                 // champ heure
    private TextView txtErreur;                // zone du message d'erreur

    private RendezVousDB rendezVousDB;         // DAO de la table des rendez-vous

    private final ArrayList<User> centres = new ArrayList<>();   // centres lus dans la base

    // Valeurs enregistrées en base
    private String dateSQLite = null;   // yyyy-MM-dd
    private String heureSQLite = null;  // HH:mm

    // Appelée à l'ouverture de l'écran : contrôle du rôle, liaison du XML et des boutons
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);                // exécute le onCreate de BaseActivity

        // Réservé aux donneurs
        if (!allow("Donneur")) {                           // contrôle du rôle
            return;                                        // pas Donneur : l'écran est fermé
        }

        setContentView(R.layout.activity_prendre_rendez_vous);   // affiche le fichier XML de l'écran

        rendezVousDB = new RendezVousDB(helper);           // crée le DAO des rendez-vous

        spinnerCentres = findViewById(R.id.spinnerCentresRDV);   // récupère la liste des centres
        edtDate = findViewById(R.id.edtDateRDV);           // récupère le champ date
        edtHeure = findViewById(R.id.edtHeureRDV);         // récupère le champ heure
        txtErreur = findViewById(R.id.txtErreurRDV);       // récupère la zone d'erreur

        chargerCentres();                                  // remplit la liste des centres

        edtDate.setOnClickListener(v -> choisirDate());    // clic sur la date : ouvre le calendrier
        edtHeure.setOnClickListener(v -> choisirHeure());  // clic sur l'heure : ouvre l'horloge

        findViewById(R.id.btnReserverRDV).setOnClickListener(v -> reserver());          // bouton Réserver
        findViewById(R.id.btnAnnulerReservation).setOnClickListener(v -> finish());     // bouton Annuler : ferme l'écran
        findViewById(R.id.btnRetourPrendreRDV).setOnClickListener(v -> finish());       // bouton Retour
    }

    // Remplir la liste des centres

    private void chargerCentres() {

        centres.clear();
        centres.addAll(rendezVousDB.listerCentres());      // appel DAO : lit les centres dans SQLite

        ArrayList<String> noms = new ArrayList<>();

        for (User centre : centres) {
            noms.add(centre.getNom());                     // garde seulement les noms à afficher
        }

        ArrayAdapter<String> adapter = new com.example.bloodconnect.ui.AdaptateurTraduit(this, noms);   // adapter du Spinner

        adapter.setDropDownViewResource(
                com.example.bloodconnect.R.layout.bc_spinner_dropdown_item);   // XML de chaque ligne

        spinnerCentres.setAdapter(adapter);                // remplit le Spinner

        // Centre présélectionné (ouverture depuis la carte des centres)
        int centreId = getIntent().getIntExtra(EXTRA_CENTRE_ID, -1);   // id du centre envoyé par la carte (-1 si aucun)

        for (int i = 0; i < centres.size(); i++) {
            if (centres.get(i).getId() == centreId) {
                spinnerCentres.setSelection(i);            // sélectionne ce centre
            }
        }

        if (centres.isEmpty()) {
            afficherErreur(getString(R.string.prdv_aucun_centre));   // aucun centre dans la base
        }
    }

    // Sélection de la date (pas de date passée)

    private void choisirDate() {

        Calendar c = Calendar.getInstance();               // date d'aujourd'hui

        DatePickerDialog dialog = new DatePickerDialog(    // boîte calendrier
                this,
                (view, annee, mois, jour) -> {             // appelé quand la date est choisie

                    dateSQLite = String.format(Locale.ROOT,
                            "%04d-%02d-%02d", annee, mois + 1, jour);   // format pour la base

                    edtDate.setText(String.format(Locale.ROOT,
                            "%02d/%02d/%04d", jour, mois + 1, annee));  // format pour l'affichage

                    masquerErreur();
                },
                c.get(Calendar.YEAR),
                c.get(Calendar.MONTH),
                c.get(Calendar.DAY_OF_MONTH)
        );

        dialog.getDatePicker().setMinDate(c.getTimeInMillis() - 1000);   // interdit les dates passées

        dialog.show();                                     // affiche le calendrier
    }

    // Sélection de l'heure

    private void choisirHeure() {

        Calendar c = Calendar.getInstance();               // heure actuelle

        new TimePickerDialog(                              // boîte horloge
                this,
                (view, heure, minute) -> {                 // appelé quand l'heure est choisie

                    heureSQLite = String.format(Locale.ROOT,
                            "%02d:%02d", heure, minute);   // format HH:mm

                    edtHeure.setText(heureSQLite);

                    masquerErreur();
                },
                c.get(Calendar.HOUR_OF_DAY),
                c.get(Calendar.MINUTE),
                true                                       // format 24 heures
        ).show();
    }

    // Valider et enregistrer le rendez-vous

    private void reserver() {

        masquerErreur();

        int position = spinnerCentres.getSelectedItemPosition();   // centre choisi dans le Spinner

        if (centres.isEmpty() || position < 0 || position >= centres.size()) {
            afficherErreur(getString(R.string.prdv_choisir_centre));   // aucun centre choisi
            return;
        }

        if (dateSQLite == null) {
            afficherErreur(getString(R.string.prdv_choisir_date));     // date manquante
            return;
        }

        if (heureSQLite == null) {
            afficherErreur(getString(R.string.prdv_choisir_heure));    // heure manquante
            return;
        }

        if (!estDansLeFutur(dateSQLite, heureSQLite, new Date())) {
            afficherErreur(getString(R.string.prdv_date_passee));      // créneau déjà passé
            return;
        }

        int agentId = centres.get(position).getId();       // id du centre (agent) choisi

        try {

            if (rendezVousDB.creneauDejaPris(uid, dateSQLite, heureSQLite)) {   // appel DAO : j'ai déjà un RDV à ce créneau ?
                afficherErreur(getString(R.string.prdv_deja_pris));
                return;
            }

            long id = rendezVousDB.prendreRendezVous(
                    uid, agentId, dateSQLite, heureSQLite);   // appel DAO : insère le rendez-vous

            if (id == -1) {                                // -1 = l'insertion a échoué
                afficherErreur(getString(R.string.prdv_erreur));
                return;
            }

        } catch (SQLiteException e) {                      // erreur de la base

            afficherErreur(getString(R.string.prdv_erreur));
            return;
        }

        msg(getString(R.string.prdv_succes));              // Toast Rendez-vous enregistré

        finish();                                          // ferme l'écran
    }

    // Date (yyyy-MM-dd) et heure (HH:mm) strictement après "maintenant"

    static boolean estDansLeFutur(String date, String heure, Date maintenant) {

        if (date == null || heure == null) {
            return false;
        }

        SimpleDateFormat format =
                new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT);

        format.setLenient(false);                          // refuse les dates invalides (ex : 31/02)

        try {

            Date creneau = format.parse(date + " " + heure);   // transforme le texte en Date

            return creneau != null && creneau.after(maintenant);   // vrai si le créneau est après maintenant

        } catch (ParseException e) {

            return false;
        }
    }

    // Affiche un message d'erreur sur l'écran
    private void afficherErreur(String message) {

        txtErreur.setText(message);
        txtErreur.setVisibility(View.VISIBLE);             // rend la zone visible
    }

    // Efface et cache le message d'erreur
    private void masquerErreur() {

        txtErreur.setText("");
        txtErreur.setVisibility(View.GONE);                // cache la zone
    }
}
