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
// Acteur : Demandeur.
public class AjouterDemandeActivity extends BaseActivity {   // héritage : session, choisirDate, value, msg viennent de BaseActivity

    public static final String EXTRA_DEMANDE_ID = "demande_id";   // clé de l'extra envoyé par l'Intent en mode modification

    // Bornes de la quantité de poches demandées
    static final int QUANTITE_MIN = 1;
    static final int QUANTITE_MAX = 20;

    private Spinner spinnerGroupe, spinnerUrgence;      // listes déroulantes
    private EditText edtQuantite, edtEtablissement,
            edtDateDemande, edtDateLimite, edtDescription;
    private TextView txtErreur;

    private DemandeDB demandeDB;                        // DAO de la table demande

    // Demande en cours de modification (null en mode ajout)
    private Demande demandeModifiee;

    // Appelée à l'ouverture : contrôle du rôle, formulaire, mode ajout ou modification
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);             // exécute le onCreate de BaseActivity

        // Réservé aux demandeurs
        if (!allow("Demandeur")) {                      // contrôle du rôle
            return;
        }

        setContentView(R.layout.activity_ajouter_demande);   // affiche le fichier XML du formulaire

        demandeDB = new DemandeDB(helper);              // crée le DAO

        spinnerGroupe = findViewById(R.id.spinnerGroupe);   // récupère chaque champ du formulaire
        spinnerUrgence = findViewById(R.id.spinnerUrgence);
        edtQuantite = findViewById(R.id.edtQuantite);
        edtEtablissement = findViewById(R.id.edtEtablissement);
        edtDateDemande = findViewById(R.id.edtDateDemande);
        edtDateLimite = findViewById(R.id.edtDateLimite);
        edtDescription = findViewById(R.id.edtDescriptionDemande);
        txtErreur = findViewById(R.id.txtErreurDemande);

        remplirSpinner(spinnerGroupe, Demande.GROUPES_SANGUINS);   // 8 groupes sanguins
        remplirSpinner(spinnerUrgence, Demande.NIVEAUX_URGENCE);   // 3 niveaux d'urgence

        // Date de la demande : aujourd'hui (non modifiable)
        edtDateDemande.setText(versAffichage(aujourdhui()));   // date du jour au format JJ/MM/AAAA

        // Date limite : pas de date passée
        edtDateLimite.setOnClickListener(v ->           // clic : ouvre le DatePicker
                choisirDate(edtDateLimite, aujourdhui()));   // date minimale : aujourd'hui

        // Mode modification
        int demandeId = getIntent().getIntExtra(EXTRA_DEMANDE_ID, -1);   // lit l'id envoyé par l'Intent (-1 = nouvelle demande)

        if (demandeId != -1 && !chargerDemande(demandeId)) {   // mode modification : pré-remplit le formulaire
            return;
        }

        findViewById(R.id.btnEnregistrerDemande)        // bouton Enregistrer
                .setOnClickListener(v -> enregistrer());

        findViewById(R.id.btnAnnulerDemandeForm)        // bouton Annuler : ferme l'écran
                .setOnClickListener(v -> finish());

        findViewById(R.id.btnRetourDemande)             // bouton Retour
                .setOnClickListener(v -> finish());
    }

    // Remplit un Spinner avec un tableau de valeurs (affichées traduites)
    private void remplirSpinner(Spinner spinner, String[] valeurs) {

        ArrayAdapter<String> adapter = new com.example.bloodconnect.ui.AdaptateurTraduit(this, valeurs);   // adapter = relie le tableau au Spinner

        adapter.setDropDownViewResource(
                com.example.bloodconnect.R.layout.bc_spinner_dropdown_item);

        spinner.setAdapter(adapter);                    // remplit le Spinner
    }

    // Charger les anciennes informations de la demande.
    // La demande doit appartenir au demandeur connecté et être en attente.
    private boolean chargerDemande(int demandeId) {

        demandeModifiee = demandeDB.trouverDemande(demandeId, uid);   // appel DAO : seulement si la demande est à lui

        if (demandeModifiee == null) {
            msg(getString(R.string.msg_demande_introuvable_ou_non_autorisee));   // Toast d'erreur
            finish();
            return false;
        }

        if (!demandeModifiee.estModifiable()) {         // seulement une demande En attente
            msg(getString(R.string.msg_seule_une_demande_en_attente_peut));
            finish();
            return false;
        }

        ((TextView) findViewById(R.id.txtTitreEcranDemande))   // change les titres en mode modification
                .setText(R.string.demande_titre_modif);

        ((TextView) findViewById(R.id.txtSousTitreDemande))
                .setText(R.string.demande_modifier);

        ((Button) findViewById(R.id.btnEnregistrerDemande))
                .setText(R.string.demande_bouton_modifier);

        ((TextView) findViewById(R.id.txtStatutDemandeForm))
                .setText(getString(R.string.demande_statut,
                        demandeModifiee.getStatut()));

        spinnerGroupe.setSelection(Math.max(0, Arrays.asList(   // sélectionne l'ancien groupe dans le Spinner
                Demande.GROUPES_SANGUINS).indexOf(
                demandeModifiee.getGroupeSanguin())));

        spinnerUrgence.setSelection(Math.max(0, Arrays.asList(
                Demande.NIVEAUX_URGENCE).indexOf(
                demandeModifiee.getUrgence())));

        edtQuantite.setText(String.valueOf(demandeModifiee.getQuantite()));   // pré-remplit les champs
        edtEtablissement.setText(demandeModifiee.getEtablissement());
        edtDateDemande.setText(versAffichage(demandeModifiee.getDateDemande()));
        edtDateLimite.setText(versAffichage(demandeModifiee.getDateLimite()));
        edtDescription.setText(demandeModifiee.getDescription());

        return true;
    }

    // Valider les champs puis enregistrer dans SQLite
    private void enregistrer() {

        masquerErreur();

        String groupe = spinnerGroupe.getSelectedItem().toString();   // valeur choisie dans le Spinner
        String urgence = spinnerUrgence.getSelectedItem().toString();
        String quantiteStr = value(R.id.edtQuantite);   // texte du champ (méthode de BaseActivity)
        String etablissement = value(R.id.edtEtablissement);
        String dateLimite = versSQLite(value(R.id.edtDateLimite));   // JJ/MM/AAAA devient AAAA-MM-JJ
        String description = value(R.id.edtDescriptionDemande);

        String dateDemande = demandeModifiee != null    // on garde la date d'origine en modification
                ? demandeModifiee.getDateDemande() : aujourdhui();

        // Groupe sanguin
        if (!Demande.groupeValide(groupe)) {            // le groupe doit être dans la liste autorisée
            afficherErreur(getString(R.string.msg_groupe_sanguin_invalide));
            return;
        }

        // Quantité
        Integer quantite = lireQuantite(quantiteStr);   // null si ce n'est pas un nombre entre 1 et 20

        if (quantite == null) {
            edtQuantite.setError(getString(R.string.msg_entre_poches, QUANTITE_MIN, QUANTITE_MAX));   // message d'erreur sous le champ
            edtQuantite.requestFocus();                 // place le curseur dans le champ
            return;
        }

        // Établissement
        if (etablissement.length() < 3) {
            edtEtablissement.setError(getString(R.string.msg_etablissement_obligatoire));
            edtEtablissement.requestFocus();
            return;
        }

        // Date limite : obligatoire, ni passée, ni avant la date de demande
        String erreurDate = verifierDateLimite(dateLimite, dateDemande, aujourdhui());   // null si la date est valide

        // Message traduit dans la langue choisie (la vérification reste inchangée)
        erreurDate = traduireErreurDate(erreurDate);

        if (erreurDate != null) {
            edtDateLimite.setError(erreurDate);
            afficherErreur(erreurDate);
            return;
        }

        Demande demande = new Demande();                // objet rempli avec le formulaire
        demande.setDemandeurId(uid);                    // la demande appartient au demandeur connecté
        demande.setGroupeSanguin(groupe);
        demande.setQuantite(quantite);
        demande.setUrgence(urgence);
        demande.setEtablissement(etablissement);
        demande.setDateDemande(dateDemande);
        demande.setDateLimite(dateLimite);
        demande.setDescription(description);

        try {

            if (demandeModifiee == null) {              // mode ajout

                if (demandeDB.ajouterDemande(demande) == -1) {   // appel DAO : INSERT (-1 = erreur)
                    afficherErreur(getString(R.string.msg_erreur_lors_de_l_enregistrement));
                    return;
                }

                msg(getString(R.string.msg_demande_enregistree_en_attente));   // Toast de succès

            } else {

                demande.setId(demandeModifiee.getId());   // mode modification : même id

                if (!demandeDB.modifierDemande(demande)) {   // appel DAO : UPDATE
                    afficherErreur(getString(R.string.msg_modification_impossible));
                    return;
                }

                msg(getString(R.string.msg_demande_modifiee_avec_succes));
            }

        } catch (SQLiteException e) {                   // erreur de la base

            afficherErreur(getString(R.string.msg_erreur_sqlite_enregistrement_impossible));
            return;
        }

        finish();                                       // ferme le formulaire et revient à la liste
    }

    // Quantité entière comprise entre les bornes, sinon null
    static Integer lireQuantite(String valeur) {

        try {
            int q = Integer.parseInt(valeur.trim());    // convertit le texte en nombre
            return q >= QUANTITE_MIN && q <= QUANTITE_MAX ? q : null;   // entre 1 et 20, sinon null
        } catch (NumberFormatException e) {             // ce n'est pas un nombre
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

    // Vérifie la date limite (static : testée dans DemandeValidationTest)
    static String verifierDateLimite(String dateLimite,
                                     String dateDemande,
                                     String aujourdhui) {

        if (dateLimite == null || !dateLimite.matches("\\d{4}-\\d{2}-\\d{2}")) {   // format AAAA-MM-JJ obligatoire
            return "Date limite obligatoire";
        }

        if (dateLimite.compareTo(aujourdhui) < 0) {     // date avant aujourd'hui
            return "La date limite ne peut pas être dans le passé";
        }

        if (dateDemande != null && dateLimite.compareTo(dateDemande) < 0) {   // date avant la date de la demande
            return "La date limite doit suivre la date de la demande";
        }

        return null;                                    // date valide
    }

    // Affiche le message d'erreur sous le formulaire
    private void afficherErreur(String message) {
        txtErreur.setText(message);
        txtErreur.setVisibility(View.VISIBLE);          // rend la zone visible
    }

    // Efface et cache le message d'erreur
    private void masquerErreur() {
        txtErreur.setText("");
        txtErreur.setVisibility(View.GONE);
    }
}
