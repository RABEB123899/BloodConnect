
package com.example.bloodconnect.activities;

import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.bloodconnect.R;
import com.example.bloodconnect.RendezVous;
import com.example.bloodconnect.adapters.RendezVousAdapter;
import com.example.bloodconnect.database.RendezVousDB;

import java.util.ArrayList;
import java.util.Locale;

public class RendezVousActivity extends BaseActivity {

    private TextView txtTotalRDV;
    private TextView txtRDVConfirmes;
    private TextView txtRDVAttente;
    private TextView txtRDVAnnules;
    private TextView txtNombreRDV;
    private TextView txtAucunRDV;

    private EditText edtRechercheRDV;
    private Spinner spinnerStatutRDV;
    private ListView listRDV;

    private RendezVousDB rendezVousDB;
    private RendezVousAdapter adapter;

    private final ArrayList<RendezVous> listeComplete =
            new ArrayList<>();

    private final ArrayList<RendezVous> listeAffichee =
            new ArrayList<>();

    private boolean interfacePrete = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        // Vérifier le rôle

        if (!allow("Agent")) {
            return;
        }

        setContentView(R.layout.activity_rendez_vous);

        rendezVousDB = new RendezVousDB(helper);

        // Récupérer les composants XML

        txtTotalRDV =
                findViewById(R.id.txtTotalRDV);

        txtRDVConfirmes =
                findViewById(R.id.txtRDVConfirmes);

        txtRDVAttente =
                findViewById(R.id.txtRDVAttente);

        txtRDVAnnules =
                findViewById(R.id.txtRDVAnnules);

        txtNombreRDV =
                findViewById(R.id.txtNombreRDV);

        txtAucunRDV =
                findViewById(R.id.txtAucunRDV);

        edtRechercheRDV =
                findViewById(R.id.edtRechercheRDV);

        spinnerStatutRDV =
                findViewById(R.id.spinnerStatutRDV);

        listRDV = findViewById(R.id.listRDV);

        // Initialiser l'adaptateur

        adapter = new RendezVousAdapter(
                this,
                listeAffichee,

                new RendezVousAdapter.OnRDVAction() {

                    @Override
                    public void onConfirmer(RendezVous rdv) {

                        confirmerRendezVous(rdv);
                    }

                    @Override
                    public void onAnnuler(RendezVous rdv) {

                        annulerRendezVous(rdv);
                    }
                }
        );

        listRDV.setAdapter(adapter);

        listRDV.setEmptyView(txtAucunRDV);

        // Initialiser le filtre

        String[] statuts = {
                "Tous les rendez-vous",
                "En attente",
                "Confirmé",
                "Annulé"
        };

        ArrayAdapter<String> spinnerAdapter =
                new com.example.bloodconnect.ui.AdaptateurTraduit(this, statuts);

        spinnerAdapter.setDropDownViewResource(
                com.example.bloodconnect.R.layout.bc_spinner_dropdown_item
        );

        spinnerStatutRDV.setAdapter(spinnerAdapter);

        spinnerStatutRDV.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

                        filtrerRDV();
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {
                    }
                }
        );

        // Recherche dynamique

        edtRechercheRDV.addTextChangedListener(
                new TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after) {
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int start,
                            int before,
                            int count) {

                        filtrerRDV();
                    }

                    @Override
                    public void afterTextChanged(
                            Editable s) {
                    }
                }
        );

        // Bouton Retour

        findViewById(R.id.btnRetourRDV)
                .setOnClickListener(v -> finish());

        interfacePrete = true;
    }

    // Charger les rendez-vous depuis SQLite

    private void chargerRDV() {

        try {

            ArrayList<RendezVous> resultat =
                    rendezVousDB.consulterRendezVous(uid);

            listeComplete.clear();

            listeComplete.addAll(resultat);

            afficherStatistiques();

            filtrerRDV();

        } catch (SQLiteException e) {

            msg(getString(R.string.msg_erreur_de_chargement_des_rendez_vous));
        }
    }

    // Afficher les compteurs

    private void afficherStatistiques() {

        int confirmes = 0;
        int attente = 0;
        int annules = 0;

        for (RendezVous rdv : listeComplete) {

            if ("Confirmé".equals(rdv.getStatut())) {

                confirmes++;

            } else if ("En attente".equals(rdv.getStatut())) {

                attente++;

            } else if ("Annulé".equals(rdv.getStatut())) {

                annules++;
            }
        }

        txtTotalRDV.setText(
                String.valueOf(listeComplete.size()));

        txtRDVConfirmes.setText(
                String.valueOf(confirmes));

        txtRDVAttente.setText(
                String.valueOf(attente));

        txtRDVAnnules.setText(
                String.valueOf(annules));
    }

    // Recherche et filtrage

    private void filtrerRDV() {

        listeAffichee.clear();

        String recherche = edtRechercheRDV
                .getText()
                .toString()
                .trim()
                .toLowerCase(Locale.ROOT);

        Object selection =
                spinnerStatutRDV.getSelectedItem();

        String statutSelectionne = selection == null
                ? "Tous les rendez-vous"
                : selection.toString();

        for (RendezVous rdv : listeComplete) {

            boolean bonStatut =
                    statutSelectionne.equals(
                            "Tous les rendez-vous")
                            || statutSelectionne.equals(
                            rdv.getStatut());

            boolean bonneRecherche =
                    contient(rdv.getNomDonneur(), recherche)
                            || contient(rdv.getEmail(), recherche)
                            || contient(rdv.getTelephone(), recherche);

            if (bonStatut && bonneRecherche) {

                listeAffichee.add(rdv);
            }
        }

        txtNombreRDV.setText(
                getString(R.string.rdv_nombre,
                        listeAffichee.size())
        );

        if (recherche.isEmpty() &&
                statutSelectionne.equals(
                        "Tous les rendez-vous")) {

            txtAucunRDV.setText(R.string.rdv_aucun);

        } else {

            txtAucunRDV.setText(R.string.rdv_aucun_resultat);
        }

        adapter.notifyDataSetChanged();
    }

    private boolean contient(String valeur, String recherche) {

        return valeur != null &&
                valeur.toLowerCase(Locale.ROOT)
                        .contains(recherche);
    }

    // Confirmation du rendez-vous

    private void confirmerRendezVous(RendezVous rdv) {

        new AlertDialog.Builder(this)

                .setTitle(R.string.msg_confirmer_le_rendez_vous)

                .setMessage(getString(R.string.msg_confirmer_rdv_de, rdv.getNomDonneur()))

                .setPositiveButton(R.string.msg_confirmer,
                        (dialog, which) ->
                                modifierStatut(rdv, true))

                .setNegativeButton(R.string.msg_retour, null)

                .show();
    }

    // Annulation du rendez-vous

    private void annulerRendezVous(RendezVous rdv) {

        new AlertDialog.Builder(this)

                .setTitle(R.string.msg_annuler_le_rendez_vous)

                .setMessage(getString(R.string.msg_annuler_rdv_de, rdv.getNomDonneur()))

                .setPositiveButton(R.string.msg_oui,
                        (dialog, which) ->
                                modifierStatut(rdv, false))

                .setNegativeButton(R.string.msg_non, null)

                .show();
    }

    // Enregistrer le changement dans SQLite

    private void modifierStatut(
            RendezVous rdv,
            boolean confirmer) {

        try {

            boolean resultat;

            if (confirmer) {

                resultat = rendezVousDB.confirmerRDV(
                        rdv.getId(), uid);

            } else {

                resultat = rendezVousDB.annulerRDV(
                        rdv.getId(), uid);
            }

            if (resultat) {

                msg(confirmer
                        ? getString(R.string.msg_rdv_confirme)
                        : getString(R.string.msg_rdv_annule));

            } else {

                msg(getString(R.string.msg_modification_impossible));
            }

            chargerRDV();

        } catch (SQLiteException e) {

            msg(getString(R.string.msg_erreur_lors_de_la_modification));
        }
    }

    // Actualisation automatique

    @Override
    protected void onResume() {

        super.onResume();

        if (interfacePrete) {

            chargerRDV();
        }
    }
}

