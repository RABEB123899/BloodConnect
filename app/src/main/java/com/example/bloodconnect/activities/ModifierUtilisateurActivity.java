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
// Acteur : Administrateur.
public class ModifierUtilisateurActivity extends AjouterUtilisateurActivity {   // héritage : réutilise le formulaire et la validation de l'écran d'ajout

    public static final String EXTRA_USER_ID = "user_id";   // clé de l'extra qui contient l'id

    private User utilisateur;                           // utilisateur tel qu'il est dans la base

    private boolean roleVerrouille;                     // vrai si le rôle ne peut pas changer

    // Redéfinit le layout : même formulaire, XML de modification
    @Override
    protected int layoutId() {
        return R.layout.activity_modifier_utilisateur;
    }

    // Charger les anciennes informations
    @Override
    protected boolean preparer() {

        int userId = getIntent().getIntExtra(EXTRA_USER_ID, -1);   // lit l'id envoyé par l'Intent

        utilisateur = userDB.findById(userId);          // appel DAO : SELECT de l'utilisateur

        if (utilisateur == null) {                      // introuvable : on ferme l'écran
            msg(getString(R.string.msg_utilisateur_introuvable));
            finish();
            return false;
        }

        edtNom.setText(utilisateur.getNom());           // pré-remplit les champs
        edtEmail.setText(utilisateur.getEmail());
        edtTel.setText(utilisateur.getTelephone());
        edtPassword.setHint(R.string.admin_hint_password_inchange);   // indique que vide = mot de passe inchangé

        selectionner(spinnerRole, ROLES, utilisateur.getRole());   // sélectionne l'ancien rôle
        selectionner(spinnerStatut, STATUTS, utilisateur.getStatut());

        StringBuilder info = new StringBuilder();

        boolean estMoi = utilisateur.getId() == uid;    // l'admin modifie son propre compte ?

        if (estMoi) {
            roleVerrouille = true;
            spinnerStatut.setEnabled(false);            // statut bloqué pour son propre compte
            info.append(getString(R.string.info_propre_compte));

        } else if (userDB.possedeHistorique(utilisateur.getId())) {   // appel DAO : historique existant ?
            roleVerrouille = true;
            info.append(getString(R.string.info_role_verrouille));
        }

        spinnerRole.setEnabled(!roleVerrouille);        // Spinner rôle actif ou non

        if (info.length() > 0) {
            afficherInfo(info.toString());
        }

        return true;
    }

    // Redéfinit l'enregistrement : UPDATE au lieu d'INSERT
    @Override
    protected void enregistrer() {

        User modifie = lireFormulaire(false, utilisateur.getId());   // mot de passe facultatif, email unique sauf pour lui-même

        if (modifie == null) {
            return;
        }

        modifie.setId(utilisateur.getId());             // même id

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

        if (etaitAdminActif && !resteAdminActif         // il perdrait le dernier admin actif ?
                && userDB.compterAdministrateursActifs() <= 1) {

            afficherErreur(getString(R.string.msg_impossible_c_est_le_dernier_administrateur));
            return;
        }

        try {

            if (!userDB.modifierUtilisateur(modifie)) {   // appel DAO : UPDATE
                afficherErreur(getString(R.string.msg_modification_impossible));
                return;
            }

        } catch (SQLiteException e) {                   // erreur de la base
            afficherErreur(getString(R.string.msg_erreur_sqlite_lors_de_la_modification));
            return;
        }

        msg(getString(R.string.msg_utilisateur_modifie));   // Toast de succès

        finish();                                       // retour à la liste
    }
}
