package com.example.bloodconnect.activities;

import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import com.example.bloodconnect.Demande;
import com.example.bloodconnect.R;
import com.example.bloodconnect.database.DemandeDB;

import java.util.Arrays;

// Ajouter une demande de sang, ou la modifier si l'extra
// « demande_id » est fourni (même formulaire, champs pré-remplis)
public class AjouterDemandeActivity extends BaseActivity {

    public static final String EXTRA_DEMANDE_ID = "demande_id";

    // Bornes de la quantité de poches demandées
    static final int QUANTITE_MIN = 1;
    static final int QUANTITE_MAX = 20;

    private Spinner spinnerGroupe, spinnerUrgence;
    private EditText edtQuantite, edtEtablissement,
            edtDateDemande, edtDateLimite, edtDescription;
    private TextView txtErreur;

    private DemandeDB demandeDB;

    // Demande en cours de modification (null en mode ajout)
    private Demande demandeModifiee;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        // Réservé aux demandeurs
        if (!allow("Demandeur")) {
            return;
        }

        setContentView(R.layout.activity_ajouter_demande);

        demandeDB = new DemandeDB(helper);

        spinnerGroupe = findViewById(R.id.spinnerGroupe);
        spinnerUrgence = findViewById(R.id.spinnerUrgence);
        edtQuantite = findViewById(R.id.edtQuantite);
        edtEtablissement = findViewById(R.id.edtEtablissement);
        edtDateDemande = findViewById(R.id.edtDateDemande);
        edtDateLimite = findViewById(R.id.edtDateLimite);
        edtDescription = findViewById(R.id.edtDescriptionDemande);
        txtErreur = findViewById(R.id.txtErreurDemande);

        remplirSpinner(spinnerGroupe, Demande.GROUPES_SANGUINS);
        remplirSpinner(spinnerUrgence, Demande.NIVEAUX_URGENCE);

        // Date de la demande : aujourd'hui (non modifiable)
        edtDateDemande.setText(versAffichage(aujourdhui()));

        // Date limite : pas de date passée
        edtDateLimite.setOnClickListener(v ->
                choisirDate(edtDateLimite, aujourdhui()));

        // Mode modification
        int demandeId = getIntent().getIntExtra(EXTRA_DEMANDE_ID, -1);

        if (demandeId != -1 && !chargerDemande(demandeId)) {
            return;
        }

        findViewById(R.id.btnEnregistrerDemande)
                .setOnClickListener(v -> enregistrer());

        findViewById(R.id.btnAnnulerDemandeForm)
                .setOnClickListener(v -> finish());

        findViewById(R.id.btnRetourDemande)
                .setOnClickListener(v -> finish());
    }

    private void remplirSpinner(Spinner spinner, String[] valeurs) {

        ArrayAdapter<String> adapter = new com.example.bloodconnect.ui.AdaptateurTraduit(this, valeurs);

        adapter.setDropDownViewResource(
                com.example.bloodconnect.R.layout.bc_spinner_dropdown_item);

        spinner.setAdapter(adapter);
    }

    // Charger les anciennes informations de la demande.
    // La demande doit appartenir au demandeur connecté et être en attente.
    private boolean chargerDemande(int demandeId) {

        demandeModifiee = demandeDB.trouverDemande(demandeId, uid);

        if (demandeModifiee == null) {
            msg(getString(R.string.msg_demande_introuvable_ou_non_autorisee));
            finish();
            return false;
        }

        if (!demandeModifiee.estModifiable()) {
            msg(getString(R.string.msg_seule_une_demande_en_attente_peut));
            finish();
            return false;
        }

        ((TextView) findViewById(R.id.txtTitreEcranDemande))
                .setText(R.string.demande_titre_modif);

        ((TextView) findViewById(R.id.txtSousTitreDemande))
                .setText(R.string.demande_modifier);

        ((Button) findViewById(R.id.btnEnregistrerDemande))
                .setText(R.string.demande_bouton_modifier);

        ((TextView) findViewById(R.id.txtStatutDemandeForm))
                .setText(getString(R.string.demande_statut,
                        demandeModifiee.getStatut()));

        spinnerGroupe.setSelection(Math.max(0, Arrays.asList(
                Demande.GROUPES_SANGUINS).indexOf(
                demandeModifiee.getGroupeSanguin())));

        spinnerUrgence.setSelection(Math.max(0, Arrays.asList(
                Demande.NIVEAUX_URGENCE).indexOf(
                demandeModifiee.getUrgence())));

        edtQuantite.setText(String.valueOf(demandeModifiee.getQuantite()));
        edtEtablissement.setText(demandeModifiee.getEtablissement());
        edtDateDemande.setText(versAffichage(demandeModifiee.getDateDemande()));
        edtDateLimite.setText(versAffichage(demandeModifiee.getDateLimite()));
        edtDescription.setText(demandeModifiee.getDescription());

        return true;
    }

    // Valider les champs puis enregistrer dans SQLite
    private void enregistrer() {

        masquerErreur();

        String groupe = spinnerGroupe.getSelectedItem().toString();
        String urgence = spinnerUrgence.getSelectedItem().toString();
        String quantiteStr = value(R.id.edtQuantite);
        String etablissement = value(R.id.edtEtablissement);
        String dateLimite = versSQLite(value(R.id.edtDateLimite));
        String description = value(R.id.edtDescriptionDemande);

        String dateDemande = demandeModifiee != null
                ? demandeModifiee.getDateDemande() : aujourdhui();

        // Groupe sanguin
        if (!Demande.groupeValide(groupe)) {
            afficherErreur(getString(R.string.msg_groupe_sanguin_invalide));
            return;
        }

        // Quantité
        Integer quantite = lireQuantite(quantiteStr);

        if (quantite == null) {
            edtQuantite.setError(getString(R.string.msg_entre_poches, QUANTITE_MIN, QUANTITE_MAX));
            edtQuantite.requestFocus();
            return;
        }

        // Établissement
        if (etablissement.length() < 3) {
            edtEtablissement.setError(getString(R.string.msg_etablissement_obligatoire));
            edtEtablissement.requestFocus();
            return;
        }

        // Date limite : obligatoire, ni passée, ni avant la date de demande
        String erreurDate = verifierDateLimite(dateLimite, dateDemande, aujourdhui());

        // Message traduit dans la langue choisie (la vérification reste inchangée)
        erreurDate = traduireErreurDate(erreurDate);

        if (erreurDate != null) {
            edtDateLimite.setError(erreurDate);
            afficherErreur(erreurDate);
            return;
        }

        Demande demande = new Demande();
        demande.setDemandeurId(uid);
        demande.setGroupeSanguin(groupe);
        demande.setQuantite(quantite);
        demande.setUrgence(urgence);
        demande.setEtablissement(etablissement);
        demande.setDateDemande(dateDemande);
        demande.setDateLimite(dateLimite);
        demande.setDescription(description);

        try {

            if (demandeModifiee == null) {

                if (demandeDB.ajouterDemande(demande) == -1) {
                    afficherErreur(getString(R.string.msg_erreur_lors_de_l_enregistrement));
                    return;
                }

                msg(getString(R.string.msg_demande_enregistree_en_attente));

            } else {

                demande.setId(demandeModifiee.getId());

                if (!demandeDB.modifierDemande(demande)) {
                    afficherErreur(getString(R.string.msg_modification_impossible));
                    return;
                }

                msg(getString(R.string.msg_demande_modifiee_avec_succes));
            }

        } catch (SQLiteException e) {

            afficherErreur(getString(R.string.msg_erreur_sqlite_enregistrement_impossible));
            return;
        }

        finish();
    }

    // Quantité entière comprise entre les bornes, sinon null
    static Integer lireQuantite(String valeur) {

        try {
            int q = Integer.parseInt(valeur.trim());
            return q >= QUANTITE_MIN && q <= QUANTITE_MAX ? q : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // Retourne un message d'erreur, ou null si la date limite est valide.
    // Les dates sont au format AAAA-MM-JJ (comparaison lexicographique).
    // Traduction d'affichage des messages renvoyés par verifierDateLimite()
    private String traduireErreurDate(String erreur) {

        if ("Date limite obligatoire".equals(erreur)) {
            return getString(R.string.err_date_limite_obligatoire);
        }

        if ("La date limite ne peut pas être dans le passé".equals(erreur)) {
            return getString(R.string.err_date_limite_passee);
        }

        if ("La date limite doit suivre la date de la demande".equals(erreur)) {
            return getString(R.string.err_date_limite_ordre);
        }

        return erreur;
    }

    static String verifierDateLimite(String dateLimite,
                                     String dateDemande,
                                     String aujourdhui) {

        if (dateLimite == null || !dateLimite.matches("\\d{4}-\\d{2}-\\d{2}")) {
            return "Date limite obligatoire";
        }

        if (dateLimite.compareTo(aujourdhui) < 0) {
            return "La date limite ne peut pas être dans le passé";
        }

        if (dateDemande != null && dateLimite.compareTo(dateDemande) < 0) {
            return "La date limite doit suivre la date de la demande";
        }

        return null;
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
