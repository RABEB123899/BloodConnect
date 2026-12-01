package com.example.bloodconnect.activities;

import android.app.DatePickerDialog;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.bloodconnect.Campagne;
import com.example.bloodconnect.R;
import com.example.bloodconnect.adapters.CampagneAdapter;
import com.example.bloodconnect.database.CampagneDB;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

public class CampagneActivity extends BaseActivity {

    private EditText edtRecherche;
    private TextView txtNombreCampagnes;
    private TextView txtAucuneCampagne;
    private ListView listCampagnes;

    private CampagneDB campagneDB;
    private CampagneAdapter adapter;

    private final ArrayList<Campagne> listeComplete =
            new ArrayList<>();

    private final ArrayList<Campagne> listeAffichee =
            new ArrayList<>();

    private boolean interfacePrete = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        // Vérifier le rôle de l'utilisateur
        if (!allow("Agent")) {
            return;
        }

        setContentView(R.layout.activity_campagne);

        // Initialisation de la base de données
        campagneDB = new CampagneDB(helper);

        // Récupération des composants XML

        edtRecherche = findViewById(R.id.edtRecherche);

        txtNombreCampagnes =
                findViewById(R.id.txtNombreCampagnes);

        txtAucuneCampagne =
                findViewById(R.id.txtAucuneCampagne);

        listCampagnes = findViewById(R.id.listCampagnes);

        // Initialisation de l'adaptateur

        adapter = new CampagneAdapter(
                this,
                listeAffichee,

                new CampagneAdapter.OnCampagneAction() {

                    @Override
                    public void onModifier(Campagne campagne) {

                        modifierCampagne(campagne);
                    }

                    @Override
                    public void onSupprimer(Campagne campagne) {

                        confirmerSuppression(campagne);
                    }
                }
        );

        listCampagnes.setAdapter(adapter);

        listCampagnes.setEmptyView(txtAucuneCampagne);

        // Bouton Retour

        findViewById(R.id.btnRetourCampagnes)
                .setOnClickListener(v -> finish());

        // Bouton Ajouter en haut

        findViewById(R.id.btnAjouterHaut)
                .setOnClickListener(v ->
                        go(AjouterCampagneActivity.class));

        // Bouton Ajouter en bas

        findViewById(R.id.btnNouvelleCampagne)
                .setOnClickListener(v ->
                        go(AjouterCampagneActivity.class));

        // Recherche dynamique

        edtRecherche.addTextChangedListener(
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

                        rechercherCampagnes(s.toString());
                    }

                    @Override
                    public void afterTextChanged(
                            Editable s) {
                    }
                }
        );

        interfacePrete = true;
    }

    // Consulter les campagnes depuis SQLite

    private void chargerCampagnes() {

        listeComplete.clear();

        listeComplete.addAll(
                campagneDB.consulterCampagnes(uid)
        );

        rechercherCampagnes(
                edtRecherche.getText().toString()
        );
    }

    // Rechercher une campagne

    private void rechercherCampagnes(String recherche) {

        listeAffichee.clear();

        String mot = recherche.trim()
                .toLowerCase(Locale.ROOT);

        for (Campagne campagne : listeComplete) {

            if (contient(campagne.getTitre(), mot)
                    || contient(campagne.getLieu(), mot)
                    || contient(campagne.getStatut(), mot)
                    || contient(campagne.getDescription(), mot)
                    || contient(campagne.getDate(), mot)) {

                listeAffichee.add(campagne);
            }
        }

        txtNombreCampagnes.setText(
                getString(
                        R.string.gestion_nombre_campagnes,
                        listeAffichee.size())
        );

        if (mot.isEmpty()) {

            txtAucuneCampagne.setText(
                    R.string.gestion_aucune_campagne);

        } else {

            txtAucuneCampagne.setText(
                    R.string.gestion_aucun_resultat);
        }

        adapter.notifyDataSetChanged();
    }

    private boolean contient(String valeur, String mot) {

        return valeur != null &&
                valeur.toLowerCase(Locale.ROOT)
                        .contains(mot);
    }

    // Confirmation de suppression

    private void confirmerSuppression(Campagne campagne) {

        new AlertDialog.Builder(this)

                .setTitle(R.string.msg_supprimer_la_campagne)

                .setMessage(getString(R.string.msg_supprimer_q, campagne.getTitre()))

                .setPositiveButton(R.string.msg_supprimer,
                        (dialog, which) ->
                                supprimerCampagne(campagne)
                )

                .setNegativeButton(R.string.msg_annuler, null)

                .show();
    }

    // Supprimer une campagne dans SQLite

    private void supprimerCampagne(Campagne campagne) {

        try {

            boolean resultat =
                    campagneDB.supprimerCampagne(
                            campagne.getId(),
                            uid
                    );

            if (resultat) {

                msg(getString(R.string.msg_campagne_supprimee_avec_succes));

                chargerCampagnes();

            } else {

                msg(getString(R.string.msg_impossible_de_supprimer_la_campagne));
            }

        } catch (SQLiteConstraintException e) {

            msg(getString(R.string.msg_cette_campagne_possede_des_inscriptions));

        } catch (SQLiteException e) {

            msg(getString(R.string.msg_erreur_lors_de_la_suppression));
        }
    }

    // Modifier une campagne

    private void modifierCampagne(Campagne campagne) {

        ScrollView scrollView = new ScrollView(this);

        LinearLayout layout = new LinearLayout(this);

        layout.setOrientation(LinearLayout.VERTICAL);

        layout.setPadding(
                dp(20), dp(10), dp(20), dp(15));

        scrollView.addView(layout);

        // Champ Titre

        EditText titre = ajouterChamp(
                layout,
                getString(R.string.champ_titre),
                campagne.getTitre()
        );

        // Champ Description

        EditText description = ajouterChamp(
                layout,
                getString(R.string.champ_description),
                campagne.getDescription()
        );

        description.setSingleLine(false);

        // Champ Date

        EditText date = ajouterChamp(
                layout,
                getString(R.string.champ_date),
                dateAffichage(campagne.getDate())
        );

        date.setFocusable(false);

        date.setClickable(true);

        date.setOnClickListener(v ->
                choisirDate(date));

        // Champ Lieu

        EditText lieu = ajouterChamp(
                layout,
                getString(R.string.champ_lieu),
                campagne.getLieu()
        );

        // Champ Statut

        TextView labelStatut = new TextView(this);

        labelStatut.setText(R.string.gestion_label_statut);

        layout.addView(labelStatut);

        Spinner spinner = new Spinner(this);

        String[] statuts = {
                "Active",
                "Planifiée",
                "Terminée",
                "Annulée"
        };

        ArrayAdapter<String> statutAdapter =
                new com.example.bloodconnect.ui.AdaptateurTraduit(this, statuts);

        statutAdapter.setDropDownViewResource(
                com.example.bloodconnect.R.layout.bc_spinner_dropdown_item
        );

        spinner.setAdapter(statutAdapter);

        // Présentation : même liste déroulante arrondie que dans les formulaires
        spinner.setBackgroundResource(R.drawable.bg_spinner);
        spinner.setMinimumHeight(Math.round(52 * getResources().getDisplayMetrics().density));
        spinner.setPopupBackgroundResource(R.drawable.bg_popup);

        layout.addView(spinner);

        // Sélectionner le statut actuel

        for (int i = 0; i < statuts.length; i++) {

            if (statuts[i].equals(campagne.getStatut())) {

                spinner.setSelection(i);

                break;
            }
        }

        // Boîte de dialogue de modification

        AlertDialog dialog =
                new AlertDialog.Builder(this)

                        .setTitle(R.string.msg_modifier_la_campagne)

                        .setView(scrollView)

                        .setPositiveButton(R.string.msg_enregistrer, null)

                        .setNegativeButton(R.string.msg_annuler, null)

                        .create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setTextColor(0xFFD3122F);

        // Enregistrer les modifications

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {

                    String nouveauTitre =
                            titre.getText()
                                    .toString().trim();

                    String nouveauLieu =
                            lieu.getText()
                                    .toString().trim();

                    // JJ/MM/AAAA à l'écran -> AAAA-MM-JJ dans SQLite
                    String nouvelleDate = dateSQLite(
                            date.getText()
                                    .toString().trim());

                    // Validation du titre

                    if (nouveauTitre.isEmpty()) {

                        titre.setError(getString(R.string.msg_titre_obligatoire));

                        return;
                    }

                    // Validation de la date

                    if (nouvelleDate.isEmpty()) {

                        date.setError(getString(R.string.msg_date_obligatoire));

                        return;
                    }

                    // Validation du lieu

                    if (nouveauLieu.isEmpty()) {

                        lieu.setError(getString(R.string.msg_lieu_obligatoire));

                        return;
                    }

                    // Créer un objet Campagne modifié

                    Campagne modifiee = new Campagne(
                            nouveauTitre,
                            description.getText()
                                    .toString().trim(),
                            nouvelleDate,
                            nouveauLieu,
                            spinner.getSelectedItem()
                                    .toString(),
                            uid
                    );

                    modifiee.setId(campagne.getId());

                    // Modifier dans SQLite

                    try {

                        boolean resultat =
                                campagneDB.modifierCampagne(
                                        modifiee);

                        if (resultat) {

                            msg(getString(R.string.msg_campagne_modifiee_avec_succes));

                            dialog.dismiss();

                            chargerCampagnes();

                        } else {

                            msg(getString(R.string.msg_modification_impossible));
                        }

                    } catch (SQLiteException e) {

                        msg(getString(R.string.msg_erreur_lors_de_la_modification));
                    }
                });
    }

    // Créer les champs du formulaire de modification

    private EditText ajouterChamp(
            LinearLayout layout,
            String label,
            String valeur) {

        TextView textView = new TextView(this);

        textView.setText(label);

        textView.setTextSize(14);

        layout.addView(textView);

        EditText editText = new EditText(this);

        editText.setText(valeur);

        editText.setTextSize(14);

        editText.setSingleLine(true);

        editText.setBackgroundResource(
                R.drawable.inputstyle);

        editText.setPadding(
                dp(12), dp(10), dp(12), dp(10));

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(
                0, dp(5), 0, dp(12));

        layout.addView(editText, params);

        return editText;
    }

    // Convertir dp en pixels

    private int dp(int valeur) {

        return Math.round(
                valeur * getResources()
                        .getDisplayMetrics().density
        );
    }

    // Sélectionner une nouvelle date

    private void choisirDate(EditText champDate) {

        Calendar calendar = Calendar.getInstance();

        // Le champ contient JJ/MM/AAAA
        String[] parties = champDate.getText()
                .toString().split("/");

        if (parties.length == 3) {

            try {

                calendar.set(
                        Integer.parseInt(parties[2]),
                        Integer.parseInt(parties[1]) - 1,
                        Integer.parseInt(parties[0])
                );

            } catch (NumberFormatException e) {

                calendar = Calendar.getInstance();
            }
        }

        DatePickerDialog dialog =
                new DatePickerDialog(
                        this,

                        (view, year, month, day) -> {

                            String nouvelleDate =
                                    String.format(
                                            Locale.FRANCE,
                                            "%02d/%02d/%04d",
                                            day,
                                            month + 1,
                                            year
                                    );

                            champDate.setText(nouvelleDate);

                            champDate.setError(null);
                        },

                        calendar.get(Calendar.YEAR),
                        calendar.get(Calendar.MONTH),
                        calendar.get(Calendar.DAY_OF_MONTH)
                );

        dialog.show();
    }

    // Convertir AAAA-MM-JJ (SQLite) en JJ/MM/AAAA (affichage)

    private String dateAffichage(String date) {

        if (date == null) {

            return "";
        }

        String[] parties = date.split("-");

        if (parties.length == 3) {

            return parties[2] + "/" +
                    parties[1] + "/" +
                    parties[0];
        }

        return date;
    }

    // Convertir JJ/MM/AAAA (affichage) en AAAA-MM-JJ (SQLite)

    private String dateSQLite(String date) {

        String[] parties = date.split("/");

        if (parties.length == 3) {

            return parties[2] + "-" +
                    parties[1] + "-" +
                    parties[0];
        }

        return date;
    }

    // Actualiser automatiquement les campagnes

    @Override
    protected void onResume() {

        super.onResume();

        if (interfacePrete) {

            chargerCampagnes();
        }
    }
}

