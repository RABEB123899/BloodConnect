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
public class UtilisateurActivity extends BaseActivity {

    public static final String EXTRA_FILTRE_ROLE = "filtre_role";
    public static final String EXTRA_FILTRE_STATUT = "filtre_statut";

    private static final String TOUS_ROLES = "Tous les rôles";
    private static final String TOUS_STATUTS = "Tous les statuts";

    private static final String[] FILTRES_ROLE = {
            TOUS_ROLES, User.ROLE_DONNEUR, User.ROLE_DEMANDEUR,
            User.ROLE_AGENT, User.ROLE_ADMIN
    };

    private static final String[] FILTRES_STATUT = {
            TOUS_STATUTS, User.STATUT_ACTIF, User.STATUT_DESACTIVE
    };

    private EditText edtRecherche;
    private Spinner spinnerRole, spinnerStatut;
    private TextView txtNombre, txtAucun;

    private UserDB userDB;
    private UtilisateurAdapter adapter;

    private final ArrayList<User> listeComplete = new ArrayList<>();
    private final ArrayList<User> listeAffichee = new ArrayList<>();

    private boolean interfacePrete = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        if (!allow(User.ROLE_ADMIN)) {
            return;
        }

        setContentView(R.layout.activity_utilisateur);

        userDB = new UserDB(helper);

        edtRecherche = findViewById(R.id.edtRechercheUtilisateur);
        spinnerRole = findViewById(R.id.spinnerFiltreRole);
        spinnerStatut = findViewById(R.id.spinnerFiltreStatut);
        txtNombre = findViewById(R.id.txtNombreUtilisateurs);
        txtAucun = findViewById(R.id.txtAucunUtilisateur);

        ListView liste = findViewById(R.id.listUtilisateurs);

        adapter = new UtilisateurAdapter(this, listeAffichee,
                new UtilisateurAdapter.OnUtilisateurAction() {

                    @Override
                    public void onModifier(User user) {
                        ouvrirModification(user);
                    }

                    @Override
                    public void onChangerStatut(User user) {
                        confirmerChangementStatut(user);
                    }
                });

        liste.setAdapter(adapter);
        liste.setEmptyView(txtAucun);

        liste.setOnItemClickListener((p, v, position, id) ->
                afficherDetails(listeAffichee.get(position)));

        remplirFiltre(spinnerRole, FILTRES_ROLE, this::filtrer);
        remplirFiltre(spinnerStatut, FILTRES_STATUT, this::filtrer);

        // Filtre initial transmis par le tableau de bord
        selectionnerFiltre(spinnerRole, FILTRES_ROLE,
                getIntent().getStringExtra(EXTRA_FILTRE_ROLE));
        selectionnerFiltre(spinnerStatut, FILTRES_STATUT,
                getIntent().getStringExtra(EXTRA_FILTRE_STATUT));

        surSaisie(edtRecherche, this::filtrer);

        findViewById(R.id.btnRetourUtilisateurs).setOnClickListener(v -> finish());
        findViewById(R.id.btnAjouterUtilisateurHaut)
                .setOnClickListener(v -> go(AjouterUtilisateurActivity.class));
        findViewById(R.id.btnNouvelUtilisateur)
                .setOnClickListener(v -> go(AjouterUtilisateurActivity.class));

        interfacePrete = true;
    }

    private void selectionnerFiltre(Spinner spinner, String[] valeurs, String valeur) {

        int index = valeur == null ? -1 : Arrays.asList(valeurs).indexOf(valeur);

        if (index > 0) {
            spinner.setSelection(index);
        }
    }

    private void chargerUtilisateurs() {

        listeComplete.clear();
        listeComplete.addAll(userDB.consulterUtilisateurs());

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

            boolean roleOk = TOUS_ROLES.equals(role) || role.equals(u.getRole());
            boolean statutOk = TOUS_STATUTS.equals(statut) || statut.equals(u.getStatut());

            if (roleOk && statutOk && contientMot(mot, u.getNom(), u.getEmail())) {
                listeAffichee.add(u);
            }
        }

        txtNombre.setText(getString(R.string.admin_nombre, listeAffichee.size()));

        txtAucun.setText(listeComplete.isEmpty()
                ? R.string.admin_aucun_utilisateur
                : R.string.admin_aucun_resultat);

        adapter.notifyDataSetChanged();
    }

    private void afficherDetails(User u) {

        new AlertDialog.Builder(this)
                .setTitle(u.getNom())
                .setMessage(getString(R.string.det_utilisateur,
                        u.getId(),
                        u.getEmail(),
                        texte(u.getTelephone()),
                        com.example.bloodconnect.ui.Traduction.libelle(this, u.getRole()),
                        com.example.bloodconnect.ui.Traduction.libelle(this, u.getStatut()),
                        getString(userDB.possedeHistorique(u.getId())
                                ? R.string.val_oui : R.string.val_aucun)))
                .setPositiveButton(R.string.msg_fermer, null)
                .setNeutralButton(R.string.msg_modifier, (d, w) -> ouvrirModification(u))
                .show();
    }

    private void ouvrirModification(User u) {

        Intent intent = intentVers(ModifierUtilisateurActivity.class);

        intent.putExtra(ModifierUtilisateurActivity.EXTRA_USER_ID, u.getId());

        startActivity(intent);
    }

    // Désactiver (sans supprimer l'historique) ou réactiver un compte
    private void confirmerChangementStatut(User u) {

        boolean desactiver = u.estActif();

        if (desactiver) {

            if (u.getId() == uid) {
                msg(getString(R.string.msg_vous_ne_pouvez_pas_desactiver_votre));
                return;
            }

            if (User.ROLE_ADMIN.equals(u.getRole())
                    && userDB.compterAdministrateursActifs() <= 1) {
                msg(getString(R.string.msg_impossible_de_desactiver_le_dernier_administrateur));
                return;
            }
        }

        String nouveauStatut = desactiver ? User.STATUT_DESACTIVE : User.STATUT_ACTIF;

        new AlertDialog.Builder(this)
                .setTitle(desactiver ? R.string.titre_desactiver_compte : R.string.titre_reactiver_compte)
                .setMessage(desactiver
                        ? getString(R.string.msg_desactiver_compte_de, u.getNom())
                        : getString(R.string.msg_reactiver_compte_de, u.getNom()))
                .setPositiveButton(desactiver ? R.string.admin_desactiver : R.string.admin_reactiver, (d, w) -> {

                    try {

                        if (userDB.changerStatut(u.getId(), nouveauStatut)) {
                            msg(getString(desactiver ? R.string.msg_compte_desactive : R.string.msg_compte_reactive));
                        } else {
                            msg(getString(R.string.msg_operation_impossible));
                        }

                    } catch (SQLiteException e) {
                        msg(getString(R.string.msg_erreur_sqlite));
                    }

                    chargerUtilisateurs();
                })
                .setNegativeButton(R.string.msg_annuler, null)
                .show();
    }

    @Override
    protected void onResume() {

        super.onResume();

        if (interfacePrete) {
            chargerUtilisateurs();
        }
    }
}
