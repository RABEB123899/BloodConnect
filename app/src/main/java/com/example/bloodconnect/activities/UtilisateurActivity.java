package com.example.bloodconnect.activities;

import android.content.Intent;
import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.bloodconnect.R;
import com.example.bloodconnect.User;
import com.example.bloodconnect.adapters.UtilisateurAdapter;
import com.example.bloodconnect.database.UserDB;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;

// Consulter, rechercher, filtrer, modifier, désactiver et réactiver
// les utilisateurs (espace Administrateur)
// Acteur : Administrateur.
public class UtilisateurActivity extends BaseActivity {   // héritage : session, filtres, recherche, msg viennent de BaseActivity

    public static final String EXTRA_FILTRE_ROLE = "filtre_role";   // clés des extras envoyés par l'Intent
    public static final String EXTRA_FILTRE_STATUT = "filtre_statut";

    private static final String TOUS_ROLES = "Tous les rôles";
    private static final String TOUS_STATUTS = "Tous les statuts";

    private static final String[] FILTRES_ROLE = {      // choix du Spinner des rôles
            TOUS_ROLES, User.ROLE_DONNEUR, User.ROLE_DEMANDEUR,
            User.ROLE_AGENT, User.ROLE_ADMIN
    };

    private static final String[] FILTRES_STATUT = {    // choix du Spinner des statuts
            TOUS_STATUTS, User.STATUT_ACTIF, User.STATUT_DESACTIVE
    };

    private EditText edtRecherche;
    private Spinner spinnerRole, spinnerStatut;
    private TextView txtNombre, txtAucun;

    private UserDB userDB;                              // DAO de la table user
    private UtilisateurAdapter adapter;                 // adapter de la liste

    private final ArrayList<User> listeComplete = new ArrayList<>();   // tous les utilisateurs
    private final ArrayList<User> listeAffichee = new ArrayList<>();   // utilisateurs après filtres et recherche

    private boolean interfacePrete = false;

    // Appelée à l'ouverture : contrôle du rôle, liste, filtres, recherche et boutons
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);             // exécute le onCreate de BaseActivity

        if (!allow(User.ROLE_ADMIN)) {                  // contrôle du rôle : réservé à l'Administrateur
            return;
        }

        setContentView(R.layout.activity_utilisateur);   // affiche le fichier XML de l'écran

        userDB = new UserDB(helper);                    // crée le DAO

        edtRecherche = findViewById(R.id.edtRechercheUtilisateur);   // récupère les composants du XML
        spinnerRole = findViewById(R.id.spinnerFiltreRole);
        spinnerStatut = findViewById(R.id.spinnerFiltreStatut);
        txtNombre = findViewById(R.id.txtNombreUtilisateurs);
        txtAucun = findViewById(R.id.txtAucunUtilisateur);

        ListView liste = findViewById(R.id.listUtilisateurs);   // récupère la ListView

        adapter = new UtilisateurAdapter(this, listeAffichee,   // adapter + listener des boutons de chaque ligne
                new UtilisateurAdapter.OnUtilisateurAction() {

                    @Override
                    public void onModifier(User user) {   // clic sur Modifier
                        ouvrirModification(user);
                    }

                    @Override
                    public void onChangerStatut(User user) {   // clic sur Désactiver / Réactiver
                        confirmerChangementStatut(user);
                    }
                });

        liste.setAdapter(adapter);                      // relie l'adapter à la ListView
        liste.setEmptyView(txtAucun);                   // message si la liste est vide

        liste.setOnItemClickListener((p, v, position, id) ->   // clic sur une ligne : détails
                afficherDetails(listeAffichee.get(position)));

        remplirFiltre(spinnerRole, FILTRES_ROLE, this::filtrer);   // Spinner des rôles
        remplirFiltre(spinnerStatut, FILTRES_STATUT, this::filtrer);   // Spinner des statuts

        // Filtre initial transmis par le tableau de bord
        selectionnerFiltre(spinnerRole, FILTRES_ROLE,
                getIntent().getStringExtra(EXTRA_FILTRE_ROLE));   // lit le filtre envoyé par l'Intent
        selectionnerFiltre(spinnerStatut, FILTRES_STATUT,
                getIntent().getStringExtra(EXTRA_FILTRE_STATUT));

        surSaisie(edtRecherche, this::filtrer);         // recherche à chaque lettre

        findViewById(R.id.btnRetourUtilisateurs).setOnClickListener(v -> finish());   // bouton Retour
        findViewById(R.id.btnAjouterUtilisateurHaut)    // bouton + : ajouter un utilisateur
                .setOnClickListener(v -> go(AjouterUtilisateurActivity.class));
        findViewById(R.id.btnNouvelUtilisateur)
                .setOnClickListener(v -> go(AjouterUtilisateurActivity.class));

        interfacePrete = true;
    }

    // Sélectionne dans un Spinner la valeur reçue par l'Intent
    private void selectionnerFiltre(Spinner spinner, String[] valeurs, String valeur) {

        int index = valeur == null ? -1 : Arrays.asList(valeurs).indexOf(valeur);   // position de la valeur (-1 si absente)

        if (index > 0) {
            spinner.setSelection(index);
        }
    }

    // Relit tous les utilisateurs dans SQLite puis applique les filtres
    private void chargerUtilisateurs() {

        listeComplete.clear();
        listeComplete.addAll(userDB.consulterUtilisateurs());   // appel DAO : SELECT de tous les utilisateurs

        filtrer();
    }

    // Recherche par nom ou email + filtres rôle et statut
    private void filtrer() {

        if (adapter == null) {
            return;
        }

        String mot = edtRecherche.getText().toString()
                .trim().toLowerCase(Locale.ROOT);

        String role = String.valueOf(spinnerRole.getSelectedItem());
        String statut = String.valueOf(spinnerStatut.getSelectedItem());

        listeAffichee.clear();

        for (User u : listeComplete) {

            boolean roleOk = TOUS_ROLES.equals(role) || role.equals(u.getRole());   // Tous ou même rôle
            boolean statutOk = TOUS_STATUTS.equals(statut) || statut.equals(u.getStatut());   // Tous ou même statut

            if (roleOk && statutOk && contientMot(mot, u.getNom(), u.getEmail())) {   // les 3 conditions
                listeAffichee.add(u);                   // on garde l'utilisateur
            }
        }

        txtNombre.setText(getString(R.string.admin_nombre, listeAffichee.size()));   // nombre de résultats

        txtAucun.setText(listeComplete.isEmpty()
                ? R.string.admin_aucun_utilisateur
                : R.string.admin_aucun_resultat);

        adapter.notifyDataSetChanged();                 // redessine la liste
    }

    // Affiche la fiche d'un utilisateur dans une boîte de dialogue
    private void afficherDetails(User u) {

        new AlertDialog.Builder(this)                   // boîte de dialogue
                .setTitle(u.getNom())
                .setMessage(getString(R.string.det_utilisateur,
                        u.getId(),
                        u.getEmail(),
                        texte(u.getTelephone()),
                        com.example.bloodconnect.ui.Traduction.libelle(this, u.getRole()),
                        com.example.bloodconnect.ui.Traduction.libelle(this, u.getStatut()),
                        getString(userDB.possedeHistorique(u.getId())   // appel DAO : a-t-il un historique ?
                                ? R.string.val_oui : R.string.val_aucun)))
                .setPositiveButton(R.string.msg_fermer, null)
                .setNeutralButton(R.string.msg_modifier, (d, w) -> ouvrirModification(u))   // bouton Modifier
                .show();
    }

    // Ouvre l'écran de modification avec l'id de l'utilisateur
    private void ouvrirModification(User u) {

        Intent intent = intentVers(ModifierUtilisateurActivity.class);   // Intent qui garde la session

        intent.putExtra(ModifierUtilisateurActivity.EXTRA_USER_ID, u.getId());   // ajoute l'id de l'utilisateur à modifier

        startActivity(intent);                          // ouvre l'écran
    }

    // Désactiver (sans supprimer l'historique) ou réactiver un compte
    private void confirmerChangementStatut(User u) {

        boolean desactiver = u.estActif();              // actif : on va désactiver ; désactivé : on va réactiver

        if (desactiver) {

            if (u.getId() == uid) {                     // l'admin ne peut pas se désactiver lui-même
                msg(getString(R.string.msg_vous_ne_pouvez_pas_desactiver_votre));
                return;
            }

            if (User.ROLE_ADMIN.equals(u.getRole())     // il doit rester au moins un admin actif
                    && userDB.compterAdministrateursActifs() <= 1) {
                msg(getString(R.string.msg_impossible_de_desactiver_le_dernier_administrateur));
                return;
            }
        }

        String nouveauStatut = desactiver ? User.STATUT_DESACTIVE : User.STATUT_ACTIF;

        new AlertDialog.Builder(this)                   // boîte de confirmation
                .setTitle(desactiver ? R.string.titre_desactiver_compte : R.string.titre_reactiver_compte)
                .setMessage(desactiver
                        ? getString(R.string.msg_desactiver_compte_de, u.getNom())
                        : getString(R.string.msg_reactiver_compte_de, u.getNom()))
                .setPositiveButton(desactiver ? R.string.admin_desactiver : R.string.admin_reactiver, (d, w) -> {

                    try {

                        if (userDB.changerStatut(u.getId(), nouveauStatut)) {   // appel DAO : UPDATE du statut
                            msg(getString(desactiver ? R.string.msg_compte_desactive : R.string.msg_compte_reactive));
                        } else {
                            msg(getString(R.string.msg_operation_impossible));
                        }

                    } catch (SQLiteException e) {       // erreur de la base
                        msg(getString(R.string.msg_erreur_sqlite));
                    }

                    chargerUtilisateurs();              // recharge la liste
                })
                .setNegativeButton(R.string.msg_annuler, null)
                .show();
    }

    // Appelée à chaque retour sur l'écran : recharge la liste
    @Override
    protected void onResume() {

        super.onResume();

        if (interfacePrete) {
            chargerUtilisateurs();
        }
    }
}
