package com.example.bloodconnect.activities;

import android.content.Intent;
import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.bloodconnect.Demande;
import com.example.bloodconnect.R;
import com.example.bloodconnect.adapters.DemandeAdapter;
import com.example.bloodconnect.database.DemandeDB;

import java.util.ArrayList;
import java.util.Locale;

// Consulter, rechercher, filtrer, modifier et annuler ses demandes de sang
public class DemandeActivity extends BaseActivity {

    private static final String TOUS = "Tous les statuts";

    private static final String[] FILTRES = {
            TOUS,
            Demande.STATUT_EN_ATTENTE,
            Demande.STATUT_ACCEPTEE,
            Demande.STATUT_REFUSEE,
            Demande.STATUT_ANNULEE
    };

    private EditText edtRecherche;
    private Spinner spinnerFiltre;
    private TextView txtNombre, txtAucune;

    private DemandeDB demandeDB;
    private DemandeAdapter adapter;

    private final ArrayList<Demande> listeComplete = new ArrayList<>();
    private final ArrayList<Demande> listeAffichee = new ArrayList<>();

    private boolean interfacePrete = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        // Réservé aux demandeurs
        if (!allow("Demandeur")) {
            return;
        }

        setContentView(R.layout.activity_demande);

        demandeDB = new DemandeDB(helper);

        edtRecherche = findViewById(R.id.edtRechercheDemande);
        spinnerFiltre = findViewById(R.id.spinnerFiltreDemande);
        txtNombre = findViewById(R.id.txtNombreDemandes);
        txtAucune = findViewById(R.id.txtAucuneDemande);

        ListView liste = findViewById(R.id.listDemandes);

        adapter = new DemandeAdapter(this, listeAffichee,
                new DemandeAdapter.OnDemandeAction() {

                    @Override
                    public void onModifier(Demande demande) {
                        ouvrirModification(demande);
                    }

                    @Override
                    public void onAnnuler(Demande demande) {
                        confirmerAnnulation(demande);
                    }
                });

        liste.setAdapter(adapter);
        liste.setEmptyView(txtAucune);

        // Afficher les détails d'une demande
        liste.setOnItemClickListener((parent, view, position, id) ->
                afficherDetails(listeAffichee.get(position)));

        remplirFiltre(spinnerFiltre, FILTRES, this::filtrer);

        surSaisie(edtRecherche, this::filtrer);

        findViewById(R.id.btnRetourDemandes).setOnClickListener(v -> finish());

        findViewById(R.id.btnAjouterDemandeHaut)
                .setOnClickListener(v -> go(AjouterDemandeActivity.class));

        findViewById(R.id.btnNouvelleDemande)
                .setOnClickListener(v -> go(AjouterDemandeActivity.class));

        interfacePrete = true;
    }

    // Charger uniquement les demandes du demandeur connecté
    private void chargerDemandes() {

        listeComplete.clear();
        listeComplete.addAll(demandeDB.consulterDemandes(uid));

        filtrer();
    }

    // Recherche (texte) + filtrage (statut)
    private void filtrer() {

        if (adapter == null) {
            return;
        }

        String mot = edtRecherche.getText().toString()
                .trim().toLowerCase(Locale.ROOT);

        Object selection = spinnerFiltre.getSelectedItem();
        String statut = selection == null ? TOUS : selection.toString();

        listeAffichee.clear();

        for (Demande d : listeComplete) {

            boolean statutOk = TOUS.equals(statut) || statut.equals(d.getStatut());

            if (statutOk && contientMot(mot,
                    d.getGroupeSanguin(), d.getEtablissement(),
                    d.getUrgence(), d.getDescription(), d.getStatut(),
                    versAffichage(d.getDateDemande()),
                    versAffichage(d.getDateLimite()))) {

                listeAffichee.add(d);
            }
        }

        txtNombre.setText(getString(R.string.demande_nombre, listeAffichee.size()));

        txtAucune.setText(listeComplete.isEmpty()
                ? R.string.demande_aucune
                : R.string.demande_aucun_resultat);

        adapter.notifyDataSetChanged();
    }

    // Détails complets d'une demande
    private void afficherDetails(Demande d) {

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(getString(R.string.msg_demande_numero, d.getId()))
                .setMessage(details(this, d))
                .setPositiveButton(R.string.msg_fermer, null);

        if (d.estModifiable()) {
            builder.setNeutralButton(R.string.msg_modifier, (dlg, w) -> ouvrirModification(d));
        }

        builder.show();
    }

    // Texte des détails (aussi utilisé pour les besoins en sang)
    static String details(android.content.Context c, Demande d) {

        return c.getString(R.string.det_demande,
                d.getGroupeSanguin(),
                d.getQuantite(),
                com.example.bloodconnect.ui.Traduction.libelle(c, d.getUrgence()),
                d.getEtablissement(),
                versAffichage(d.getDateDemande()),
                versAffichage(d.getDateLimite()),
                texte(d.getDescription()),
                com.example.bloodconnect.ui.Traduction.libelle(c, d.getStatut()));
    }

    // Ouvrir le formulaire en mode modification
    private void ouvrirModification(Demande d) {

        Intent intent = intentVers(AjouterDemandeActivity.class);

        intent.putExtra(AjouterDemandeActivity.EXTRA_DEMANDE_ID, d.getId());

        startActivity(intent);
    }

    // Annuler une demande après confirmation
    private void confirmerAnnulation(Demande d) {

        new AlertDialog.Builder(this)
                .setTitle(R.string.msg_annuler_la_demande)
                .setMessage(getString(R.string.msg_annuler_demande_q, d.getQuantite(), d.getGroupeSanguin()))
                .setPositiveButton(R.string.msg_oui_annuler, (dlg, w) -> {

                    try {

                        if (demandeDB.annulerDemande(d.getId(), uid)) {
                            msg(getString(R.string.msg_demande_annulee));
                        } else {
                            msg(getString(R.string.msg_annulation_impossible));
                        }

                    } catch (SQLiteException e) {
                        msg(getString(R.string.msg_erreur_lors_de_l_annulation));
                    }

                    chargerDemandes();
                })
                .setNegativeButton(R.string.msg_non, null)
                .show();
    }

    @Override
    protected void onResume() {

        super.onResume();

        if (interfacePrete) {
            chargerDemandes();
        }
    }
}
