package com.example.bloodconnect.activities;

import android.database.sqlite.SQLiteException;

import com.example.bloodconnect.R;
import com.example.bloodconnect.User;

// Modification d'un utilisateur par l'administrateur.
// Règles de gestion :
//  - l'email doit rester unique ;
//  - le mot de passe n'est changé que s'il est saisi ;
//  - le rôle est verrouillé pour son propre compte et pour un compte
//    possédant déjà un historique (campagnes, inscriptions, RDV, demandes) ;
//  - l'administrateur ne peut pas désactiver son propre compte ;
//  - le dernier administrateur actif ne peut être ni désactivé ni changer de rôle.
public class ModifierUtilisateurActivity extends AjouterUtilisateurActivity {

    public static final String EXTRA_USER_ID = "user_id";

    private User utilisateur;

    private boolean roleVerrouille;

    @Override
    protected int layoutId() {
        return R.layout.activity_modifier_utilisateur;
    }

    // Charger les anciennes informations
    @Override
    protected boolean preparer() {

        int userId = getIntent().getIntExtra(EXTRA_USER_ID, -1);

        utilisateur = userDB.findById(userId);

        if (utilisateur == null) {
            msg(getString(R.string.msg_utilisateur_introuvable));
            finish();
            return false;
        }

        edtNom.setText(utilisateur.getNom());
        edtEmail.setText(utilisateur.getEmail());
        edtTel.setText(utilisateur.getTelephone());
        edtPassword.setHint(R.string.admin_hint_password_inchange);

        selectionner(spinnerRole, ROLES, utilisateur.getRole());
        selectionner(spinnerStatut, STATUTS, utilisateur.getStatut());

        StringBuilder info = new StringBuilder();

        boolean estMoi = utilisateur.getId() == uid;

        if (estMoi) {
            roleVerrouille = true;
            spinnerStatut.setEnabled(false);
            info.append(getString(R.string.info_propre_compte));

        } else if (userDB.possedeHistorique(utilisateur.getId())) {
            roleVerrouille = true;
            info.append(getString(R.string.info_role_verrouille));
        }

        spinnerRole.setEnabled(!roleVerrouille);

        if (info.length() > 0) {
            afficherInfo(info.toString());
        }

        return true;
    }

    @Override
    protected void enregistrer() {

        User modifie = lireFormulaire(false, utilisateur.getId());

        if (modifie == null) {
            return;
        }

        modifie.setId(utilisateur.getId());

        // Rôle verrouillé : on conserve l'ancien
        if (roleVerrouille) {
            modifie.setRole(utilisateur.getRole());
        }

        // Son propre compte reste actif
        if (utilisateur.getId() == uid) {
            modifie.setStatut(utilisateur.getStatut());
        }

        // Protection du dernier administrateur actif
        boolean etaitAdminActif = User.ROLE_ADMIN.equals(utilisateur.getRole())
                && utilisateur.estActif();

        boolean resteAdminActif = User.ROLE_ADMIN.equals(modifie.getRole())
                && modifie.estActif();

        if (etaitAdminActif && !resteAdminActif
                && userDB.compterAdministrateursActifs() <= 1) {

            afficherErreur(getString(R.string.msg_impossible_c_est_le_dernier_administrateur));
            return;
        }

        try {

            if (!userDB.modifierUtilisateur(modifie)) {
                afficherErreur(getString(R.string.msg_modification_impossible));
                return;
            }

        } catch (SQLiteException e) {
            afficherErreur(getString(R.string.msg_erreur_sqlite_lors_de_la_modification));
            return;
        }

        msg(getString(R.string.msg_utilisateur_modifie));

        finish();
    }
}
