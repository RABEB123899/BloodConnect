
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

// Écran de gestion des rendez-vous du centre : compteurs, filtre, recherche, confirmation, annulation.
// Acteur : Agent (centre). Il ne voit que les rendez-vous pris dans son centre.
public class RendezVousActivity extends BaseActivity {   // héritage : session et méthodes communes

    private TextView txtTotalRDV;                       // compteurs en haut
    private TextView txtRDVConfirmes;
    private TextView txtRDVAttente;
    private TextView txtRDVAnnules;
    private TextView txtNombreRDV;
    private TextView txtAucunRDV;

    private EditText edtRechercheRDV;
    private Spinner spinnerStatutRDV;                   // filtre par statut
    private ListView listRDV;                           // liste des rendez-vous

    private RendezVousDB rendezVousDB;                  // DAO de la table rendez_vous
    private RendezVousAdapter adapter;                  // adapter de la liste

    private final ArrayList<RendezVous> listeComplete =   // rendez-vous lus dans la base
            new ArrayList<>();

    private final ArrayList<RendezVous> listeAffichee =   // rendez-vous après filtre et recherche
            new ArrayList<>();

    private boolean interfacePrete = false;

    // Appelée à l'ouverture : contrôle du rôle, liste, filtre et recherche
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);             // exécute le onCreate de BaseActivity

        // Vérifier le rôle

        if (!allow("Agent")) {                          // contrôle du rôle : réservé à l'Agent
            return;
        }

        setContentView(R.layout.activity_rendez_vous);   // affiche le fichier XML de l'écran

        rendezVousDB = new RendezVousDB(helper);        // crée le DAO

        // Récupérer les composants XML

        txtTotalRDV =                                   // récupère les composants du XML avec findViewById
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

        adapter = new RendezVousAdapter(                // crée l'adapter avec un listener pour les boutons
                this,
                listeAffichee,

                new RendezVousAdapter.OnRDVAction() {

                    @Override
                    public void onConfirmer(RendezVous rdv) {   // clic sur Confirmer dans une ligne

                        confirmerRendezVous(rdv);
                    }

                    @Override
                    public void onAnnuler(RendezVous rdv) {   // clic sur Annuler dans une ligne

                        annulerRendezVous(rdv);
                    }
                }
        );

        listRDV.setAdapter(adapter);                    // relie l'adapter à la ListView

        listRDV.setEmptyView(txtAucunRDV);              // message si la liste est vide

        // Initialiser le filtre

        String[] statuts = {                            // choix du filtre
                "Tous les rendez-vous",
                "En attente",
                "Confirmé",
                "Annulé"
        };

        ArrayAdapter<String> spinnerAdapter =           // adapter du Spinner (textes traduits)
                new com.example.bloodconnect.ui.AdaptateurTraduit(this, statuts);

        spinnerAdapter.setDropDownViewResource(
                com.example.bloodconnect.R.layout.bc_spinner_dropdown_item
        );

        spinnerStatutRDV.setAdapter(spinnerAdapter);    // remplit le Spinner

        spinnerStatutRDV.setOnItemSelectedListener(     // réagit au choix d'un statut
                new AdapterView.OnItemSelectedListener() {

                    // Appelée quand on choisit un élément du Spinner
                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

                        filtrerRDV();                   // applique le filtre
                    }

                    // Appelée si rien n'est sélectionné (inutile ici)
                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {
                    }
                }
        );

        // Recherche dynamique

        edtRechercheRDV.addTextChangedListener(         // écoute la saisie dans la recherche
                new TextWatcher() {

                    // Appelée avant la modification du texte (inutile ici)
                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after) {
                    }

                    // Appelée à chaque lettre tapée
                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int start,
                            int before,
                            int count) {

                        filtrerRDV();                   // filtre à chaque lettre
                    }

                    // Appelée après la modification du texte
                    @Override
                    public void afterTextChanged(
                            Editable s) {
                    }
                }
        );

        // Bouton Retour

        findViewById(R.id.btnRetourRDV)                 // bouton Retour
                .setOnClickListener(v -> finish());

        interfacePrete = true;
    }

    // Charger les rendez-vous depuis SQLite

    private void chargerRDV() {

        try {

            ArrayList<RendezVous> resultat =            // appel DAO : SELECT avec jointure sur user
                    rendezVousDB.consulterRendezVous(uid);

            listeComplete.clear();

            listeComplete.addAll(resultat);

            afficherStatistiques();                     // met à jour les compteurs

            filtrerRDV();                               // met à jour la liste

        } catch (SQLiteException e) {                   // erreur de la base

            msg(getString(R.string.msg_erreur_de_chargement_des_rendez_vous));
        }
    }

    // Afficher les compteurs

    private void afficherStatistiques() {

        int confirmes = 0;
        int attente = 0;
        int annules = 0;

        for (RendezVous rdv : listeComplete) {          // compte chaque statut

            if ("Confirmé".equals(rdv.getStatut())) {

                confirmes++;

            } else if ("En attente".equals(rdv.getStatut())) {

                attente++;

            } else if ("Annulé".equals(rdv.getStatut())) {

                annules++;
            }
        }

        txtTotalRDV.setText(                            // nombre total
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

            boolean bonStatut =                         // Tous ou même statut
                    statutSelectionne.equals(
                            "Tous les rendez-vous")
                            || statutSelectionne.equals(
                            rdv.getStatut());

            boolean bonneRecherche =                    // nom, email ou téléphone contient le mot
                    contient(rdv.getNomDonneur(), recherche)
                            || contient(rdv.getEmail(), recherche)
                            || contient(rdv.getTelephone(), recherche);

            if (bonStatut && bonneRecherche) {          // les deux conditions

                listeAffichee.add(rdv);                 // on garde le rendez-vous
            }
        }

        txtNombreRDV.setText(                           // nombre de résultats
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

        adapter.notifyDataSetChanged();                 // redessine la liste
    }

    // Vérifie si une valeur contient le mot recherché
    private boolean contient(String valeur, String recherche) {

        return valeur != null &&
                valeur.toLowerCase(Locale.ROOT)
                        .contains(recherche);
    }

    // Confirmation du rendez-vous

    private void confirmerRendezVous(RendezVous rdv) {

        new AlertDialog.Builder(this)                   // boîte de confirmation

                .setTitle(R.string.msg_confirmer_le_rendez_vous)

                .setMessage(getString(R.string.msg_confirmer_rdv_de, rdv.getNomDonneur()))

                .setPositiveButton(R.string.msg_confirmer,   // bouton Confirmer
                        (dialog, which) ->
                                modifierStatut(rdv, true))

                .setNegativeButton(R.string.msg_retour, null)   // bouton Retour

                .show();
    }

    // Annulation du rendez-vous

    private void annulerRendezVous(RendezVous rdv) {

        new AlertDialog.Builder(this)                   // boîte de confirmation

                .setTitle(R.string.msg_annuler_le_rendez_vous)

                .setMessage(getString(R.string.msg_annuler_rdv_de, rdv.getNomDonneur()))

                .setPositiveButton(R.string.msg_oui,    // Oui : annulation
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

            if (confirmer) {                            // true = confirmer, false = annuler

                resultat = rendezVousDB.confirmerRDV(   // appel DAO : UPDATE statut en Confirmé
                        rdv.getId(), uid);

            } else {

                resultat = rendezVousDB.annulerRDV(     // appel DAO : UPDATE statut en Annulé
                        rdv.getId(), uid);
            }

            if (resultat) {                             // une ligne modifiée

                msg(confirmer                           // Toast selon l'action
                        ? getString(R.string.msg_rdv_confirme)
                        : getString(R.string.msg_rdv_annule));

            } else {

                msg(getString(R.string.msg_modification_impossible));
            }

            chargerRDV();                               // recharge la liste

        } catch (SQLiteException e) {                   // erreur de la base

            msg(getString(R.string.msg_erreur_lors_de_la_modification));
        }
    }

    // Actualisation automatique

    @Override
    protected void onResume() {                         // appelée à chaque retour sur l'écran

        super.onResume();

        if (interfacePrete) {

            chargerRDV();                               // recharge les données à jour
        }
    }
}

