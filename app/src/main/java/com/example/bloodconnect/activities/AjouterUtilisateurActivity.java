package com.example.bloodconnect.activities;

import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import com.example.bloodconnect.R;
import com.example.bloodconnect.User;
import com.example.bloodconnect.database.UserDB;

import java.util.Arrays;

// Ajout d'un utilisateur par l'administrateur (tous les rôles).
// ModifierUtilisateurActivity hérite de cette classe et réutilise
// les champs, la validation et le formulaire (form_utilisateur.xml).
public class AjouterUtilisateurActivity extends BaseActivity {

    static final String[] ROLES = {
            User.ROLE_DONNEUR, User.ROLE_DEMANDEUR,
            User.ROLE_AGENT, User.ROLE_ADMIN
    };

    static final String[] STATUTS = {
            User.STATUT_ACTIF, User.STATUT_DESACTIVE
    };

    protected EditText edtNom, edtEmail, edtTel, edtPassword, edtConfirm;
    protected Spinner spinnerRole, spinnerStatut;
    protected TextView txtErreur, txtInfo;

    protected UserDB userDB;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        // Réservé à l'administrateur
        if (!allow(User.ROLE_ADMIN)) {
            return;
        }

        setContentView(layoutId());

        userDB = new UserDB(helper);

        edtNom = findViewById(R.id.edtNomUser);
        edtEmail = findViewById(R.id.edtEmailUser);
        edtTel = findViewById(R.id.edtTelUser);
        edtPassword = findViewById(R.id.edtPasswordUser);
        edtConfirm = findViewById(R.id.edtConfirmUser);
        spinnerRole = findViewById(R.id.spinnerRoleUser);
        spinnerStatut = findViewById(R.id.spinnerStatutUser);
        txtErreur = findViewById(R.id.txtErreurUser);
        txtInfo = findViewById(R.id.txtInfoUser);

        remplir(spinnerRole, ROLES);
        remplir(spinnerStatut, STATUTS);

        if (!preparer()) {
            return;
        }

        findViewById(R.id.btnEnregistrerUser).setOnClickListener(v -> enregistrer());
        findViewById(R.id.btnAnnulerUser).setOnClickListener(v -> finish());
        findViewById(R.id.btnRetourUser).setOnClickListener(v -> finish());
    }

    // Layout de l'écran (redéfini par l'écran de modification)
    protected int layoutId() {
        return R.layout.activity_ajouter_utilisateur;
    }

    // Préparation spécifique (chargement de l'utilisateur en modification)
    protected boolean preparer() {
        return true;
    }

    private void remplir(Spinner spinner, String[] valeurs) {

        ArrayAdapter<String> adapter = new com.example.bloodconnect.ui.AdaptateurTraduit(this, valeurs);

        adapter.setDropDownViewResource(
                com.example.bloodconnect.R.layout.bc_spinner_dropdown_item);

        spinner.setAdapter(adapter);
    }

    protected void selectionner(Spinner spinner, String[] valeurs, String valeur) {
        spinner.setSelection(Math.max(0, Arrays.asList(valeurs).indexOf(valeur)));
    }

    // Lire et valider le formulaire.
    // motDePasseObligatoire = false en modification (vide = inchangé).
    // idExclu : utilisateur à ignorer pour l'unicité de l'email (-1 en ajout)
    protected User lireFormulaire(boolean motDePasseObligatoire, int idExclu) {

        masquerErreur();

        String nomStr = edtNom.getText().toString().trim();
        String emailStr = edtEmail.getText().toString().trim();
        String telStr = edtTel.getText().toString().trim();
        String pwd = edtPassword.getText().toString();
        String conf = edtConfirm.getText().toString();

        if (nomStr.length() < 3) {
            edtNom.setError(getString(R.string.msg_nom_obligatoire_3_caracteres_minimum));
            edtNom.requestFocus();
            return null;
        }

        if (!emailValide(emailStr)) {
            edtEmail.setError(getString(emailStr.isEmpty() ? R.string.msg_email_obligatoire : R.string.msg_email_invalide));
            edtEmail.requestFocus();
            return null;
        }

        if (!telephoneValide(telStr)) {
            edtTel.setError(getString(R.string.msg_telephone_invalide_8_a_15_chiffres));
            edtTel.requestFocus();
            return null;
        }

        if (motDePasseObligatoire || !pwd.isEmpty()) {

            if (pwd.length() < 6) {
                edtPassword.setError(getString(R.string.msg_6_caracteres_minimum));
                edtPassword.requestFocus();
                return null;
            }

            if (!pwd.equals(conf)) {
                edtConfirm.setError(getString(R.string.msg_les_mots_de_passe_ne_correspondent));
                edtConfirm.requestFocus();
                return null;
            }
        }

        // Unicité de l'email
        boolean existe = idExclu == -1
                ? userDB.emailExiste(emailStr)
                : userDB.emailExistePourAutre(emailStr, idExclu);

        if (existe) {
            edtEmail.setError(getString(R.string.msg_cet_email_est_deja_utilise));
            edtEmail.requestFocus();
            return null;
        }

        User user = new User();
        user.setNom(nomStr);
        user.setEmail(emailStr);
        user.setTelephone(telStr);
        user.setPassword(pwd.isEmpty() ? null : pwd);
        user.setRole(spinnerRole.getSelectedItem().toString());
        user.setStatut(spinnerStatut.getSelectedItem().toString());

        return user;
    }

    // Enregistrer un nouvel utilisateur dans SQLite
    protected void enregistrer() {

        User user = lireFormulaire(true, -1);

        if (user == null) {
            return;
        }

        try {

            if (userDB.insertUser(user) == -1) {
                afficherErreur(getString(R.string.msg_creation_impossible));
                return;
            }

        } catch (SQLiteException e) {
            afficherErreur(getString(R.string.msg_erreur_sqlite_lors_de_la_creation));
            return;
        }

        msg(getString(R.string.msg_utilisateur_ajoute, com.example.bloodconnect.ui.Traduction.libelle(this, user.getRole())));

        finish();
    }

    static boolean emailValide(String email) {
        return email != null && Patterns.EMAIL_ADDRESS.matcher(email).matches();
    }

    // Même règle que l'inscription publique (CreerCompteActivity)
    static boolean telephoneValide(String tel) {
        return tel != null && tel.matches("\\+?[0-9 ]{8,15}");
    }

    protected void afficherErreur(String message) {
        txtErreur.setText(message);
        txtErreur.setVisibility(View.VISIBLE);
    }

    protected void afficherInfo(String message) {
        txtInfo.setText(message);
        txtInfo.setVisibility(View.VISIBLE);
    }

    private void masquerErreur() {
        txtErreur.setText("");
        txtErreur.setVisibility(View.GONE);
    }
}
