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

import com.example.bloodconnect.Campagne;
import com.example.bloodconnect.Inscription;
import com.example.bloodconnect.R;
import com.example.bloodconnect.adapters.InscriptionAdapter;
import com.example.bloodconnect.database.CampagneDB;
import com.example.bloodconnect.database.InscriptionDB;

import java.util.ArrayList;
import java.util.Locale;

public class InscriptionActivity extends BaseActivity {

    private TextView txtTotalInscrits;
    private TextView txtTotalConfirmes;
    private TextView txtNombreInscriptions;
    private TextView txtAucuneInscription;
    private Spinner spinnerCampagnes;
    private EditText edtRechercheDonneur;

    private CampagneDB campagneDB;
    private InscriptionDB inscriptionDB;
    private InscriptionAdapter adapter;

    // Identifiants des campagnes du spinner (-1 = toutes)
    private final ArrayList<Integer> idsCampagnes = new ArrayList<>();

    private final ArrayList<Inscription> listeComplete =
            new ArrayList<>();

    private final ArrayList<Inscription> listeAffichee =
            new ArrayList<>();

    private int campagneSelectionnee = -1;

    private boolean interfacePrete = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        // Vérifier le rôle de l'utilisateur
        if (!allow("Agent")) {
            return;
        }

        setContentView(R.layout.activity_inscription);

        campagneDB = new CampagneDB(helper);

        inscriptionDB = new InscriptionDB(helper);

        // Récupération des composants XML

        txtTotalInscrits = findViewById(R.id.txtTotalInscrits);

        txtTotalConfirmes = findViewById(R.id.txtTotalConfirmes);

        txtNombreInscriptions =
                findViewById(R.id.txtNombreInscriptions);

        txtAucuneInscription =
                findViewById(R.id.txtAucuneInscription);

        spinnerCampagnes = findViewById(R.id.spinnerCampagnes);

        edtRechercheDonneur =
                findViewById(R.id.edtRechercheDonneur);

        ListView listInscriptions =
                findViewById(R.id.listInscriptions);

        // Adaptateur de la liste

        adapter = new InscriptionAdapter(
                this,
                listeAffichee,

                new InscriptionAdapter.OnInscriptionAction() {

                    @Override
                    public void onConfirmer(Inscription inscription) {

                        changerStatut(
                                inscription,
                                InscriptionDB.STATUT_CONFIRME,
                                getString(R.string.msg_inscription_confirmee));
                    }

                    @Override
                    public void onAnnuler(Inscription inscription) {

                        confirmerAnnulation(inscription);
                    }
                }
        );

        listInscriptions.setAdapter(adapter);

        listInscriptions.setEmptyView(txtAucuneInscription);

        // Bouton Retour

        findViewById(R.id.btnRetourInscriptions)
                .setOnClickListener(v -> finish());

        // Choix de la campagne

        spinnerCampagnes.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

                        campagneSelectionnee =
                                idsCampagnes.get(position);

                        chargerInscriptions();
                    }

                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {
                    }
                }
        );

        // Recherche dynamique

        edtRechercheDonneur.addTextChangedListener(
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

                        rechercherInscriptions(s.toString());
                    }

                    @Override
                    public void afterTextChanged(Editable s) {
                    }
                }
        );

        interfacePrete = true;
    }

    // Remplir le spinner avec les campagnes du centre

    private void chargerCampagnes() {

        ArrayList<String> titres = new ArrayList<>();

        idsCampagnes.clear();

        titres.add(getString(R.string.inscription_toutes_campagnes));

        idsCampagnes.add(-1);

        for (Campagne campagne :
                campagneDB.consulterCampagnes(uid)) {

            titres.add(campagne.getTitre());

            idsCampagnes.add(campagne.getId());
        }

        ArrayAdapter<String> spinnerAdapter =
                new com.example.bloodconnect.ui.AdaptateurTraduit(this, titres);

        spinnerAdapter.setDropDownViewResource(
                com.example.bloodconnect.R.layout.bc_spinner_dropdown_item
        );

        spinnerCampagnes.setAdapter(spinnerAdapter);

        // Garder la campagne sélectionnée si elle existe encore

        int position = idsCampagnes.indexOf(campagneSelectionnee);

        if (position < 0) {

            position = 0;

            campagneSelectionnee = -1;
        }

        spinnerCampagnes.setSelection(position);

        chargerInscriptions();
    }

    // Consulter les inscriptions depuis SQLite

    private void chargerInscriptions() {

        listeComplete.clear();

        listeComplete.addAll(
                inscriptionDB.consulterInscriptions(
                        uid,
                        campagneSelectionnee)
        );

        // Statistiques de la sélection

        int confirmes = 0;

        for (Inscription inscription : listeComplete) {

            if (InscriptionDB.STATUT_CONFIRME.equals(
                    inscription.getStatut())) {

                confirmes++;
            }
        }

        txtTotalInscrits.setText(
                String.valueOf(listeComplete.size()));

        txtTotalConfirmes.setText(
                String.valueOf(confirmes));

        rechercherInscriptions(
                edtRechercheDonneur.getText().toString());
    }

    // Rechercher un donneur

    private void rechercherInscriptions(String recherche) {

        listeAffichee.clear();

        String mot = recherche.trim().toLowerCase(Locale.ROOT);

        for (Inscription inscription : listeComplete) {

            if (contient(inscription.getNomDonneur(), mot)
                    || contient(inscription.getEmailDonneur(), mot)
                    || contient(inscription.getTelephoneDonneur(), mot)
                    || contient(inscription.getStatut(), mot)) {

                listeAffichee.add(inscription);
            }
        }

        txtNombreInscriptions.setText(
                getString(
                        R.string.inscription_nombre,
                        listeAffichee.size())
        );

        if (mot.isEmpty()) {

            txtAucuneInscription.setText(
                    R.string.inscription_aucune);

        } else {

            txtAucuneInscription.setText(
                    R.string.inscription_aucun_resultat);
        }

        adapter.notifyDataSetChanged();
    }

    private boolean contient(String valeur, String mot) {

        return valeur != null &&
                valeur.toLowerCase(Locale.ROOT).contains(mot);
    }

    // Confirmation avant l'annulation

    private void confirmerAnnulation(Inscription inscription) {

        new AlertDialog.Builder(this)
                .setTitle(R.string.msg_annuler_l_inscription)
                .setMessage(getString(R.string.msg_annuler_inscription_de, inscription.getNomDonneur()))
                .setPositiveButton(R.string.msg_oui, (dialog, which) ->
                        changerStatut(
                                inscription,
                                InscriptionDB.STATUT_ANNULE,
                                getString(R.string.msg_inscription_annulee)))
                .setNegativeButton(R.string.msg_non, null)
                .show();
    }

    // Modifier le statut dans SQLite

    private void changerStatut(
            Inscription inscription,
            String statut,
            String messageSucces) {

        try {

            boolean resultat = inscriptionDB.modifierStatut(
                    inscription.getId(),
                    uid,
                    statut);

            if (resultat) {

                msg(messageSucces);

                chargerInscriptions();

            } else {

                msg(getString(R.string.msg_modification_impossible));
            }

        } catch (SQLiteException e) {

            msg(getString(R.string.msg_erreur_lors_de_la_modification));
        }
    }

    // Actualiser automatiquement

    @Override
    protected void onResume() {

        super.onResume();

        if (interfacePrete) {

            chargerCampagnes();
        }
    }
}
