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
// Acteur : Administrateur.
public class AjouterUtilisateurActivity extends BaseActivity {   // héritage : session et méthodes communes

    static final String[] ROLES = {                     // les 4 rôles possibles
            User.ROLE_DONNEUR, User.ROLE_DEMANDEUR,
            User.ROLE_AGENT, User.ROLE_ADMIN
    };

    static final String[] STATUTS = {                   // les 2 statuts possibles
            User.STATUT_ACTIF, User.STATUT_DESACTIVE
    };

    protected EditText edtNom, edtEmail, edtTel, edtPassword, edtConfirm;   // protected : accessibles par la classe fille ModifierUtilisateurActivity
    protected Spinner spinnerRole, spinnerStatut;
    protected TextView txtErreur, txtInfo;

    protected UserDB userDB;                            // DAO de la table user

    // Appelée à l'ouverture : contrôle du rôle, formulaire et boutons
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);             // exécute le onCreate de BaseActivity

        // Réservé à l'administrateur
        if (!allow(User.ROLE_ADMIN)) {                  // contrôle du rôle : réservé à l'Administrateur
            return;
        }

        setContentView(layoutId());                     // affiche le XML (choisi par layoutId())

        userDB = new UserDB(helper);                    // crée le DAO

        edtNom = findViewById(R.id.edtNomUser);         // récupère chaque champ du formulaire
        edtEmail = findViewById(R.id.edtEmailUser);
        edtTel = findViewById(R.id.edtTelUser);
        edtPassword = findViewById(R.id.edtPasswordUser);
        edtConfirm = findViewById(R.id.edtConfirmUser);
        spinnerRole = findViewById(R.id.spinnerRoleUser);
        spinnerStatut = findViewById(R.id.spinnerStatutUser);
        txtErreur = findViewById(R.id.txtErreurUser);
        txtInfo = findViewById(R.id.txtInfoUser);

        remplir(spinnerRole, ROLES);                    // remplit le Spinner des rôles
        remplir(spinnerStatut, STATUTS);                // remplit le Spinner des statuts

        if (!preparer()) {                              // rien en ajout ; charge l'utilisateur en modification
            return;
        }

        findViewById(R.id.btnEnregistrerUser).setOnClickListener(v -> enregistrer());   // bouton Enregistrer
        findViewById(R.id.btnAnnulerUser).setOnClickListener(v -> finish());   // bouton Annuler
        findViewById(R.id.btnRetourUser).setOnClickListener(v -> finish());   // bouton Retour
    }

    // Layout de l'écran (redéfini par l'écran de modification)
    protected int layoutId() {
        return R.layout.activity_ajouter_utilisateur;
    }

    // Préparation spécifique (chargement de l'utilisateur en modification)
    protected boolean preparer() {
        return true;
    }

    // Remplit un Spinner avec un tableau de valeurs (textes traduits)
    private void remplir(Spinner spinner, String[] valeurs) {

        ArrayAdapter<String> adapter = new com.example.bloodconnect.ui.AdaptateurTraduit(this, valeurs);   // adapter = relie le tableau au Spinner

        adapter.setDropDownViewResource(
                com.example.bloodconnect.R.layout.bc_spinner_dropdown_item);

        spinner.setAdapter(adapter);                    // remplit le Spinner
    }

    // Sélectionne une valeur dans un Spinner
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

        if (nomStr.length() < 3) {                      // nom : au moins 3 caractères
            edtNom.setError(getString(R.string.msg_nom_obligatoire_3_caracteres_minimum));   // message sous le champ
            edtNom.requestFocus();
            return null;                                // null = formulaire invalide
        }

        if (!emailValide(emailStr)) {                   // format de l'email
            edtEmail.setError(getString(emailStr.isEmpty() ? R.string.msg_email_obligatoire : R.string.msg_email_invalide));
            edtEmail.requestFocus();
            return null;
        }

        if (!telephoneValide(telStr)) {                 // 8 à 15 chiffres
            edtTel.setError(getString(R.string.msg_telephone_invalide_8_a_15_chiffres));
            edtTel.requestFocus();
            return null;
        }

        if (motDePasseObligatoire || !pwd.isEmpty()) {   // vérifié en ajout, ou en modification s'il est saisi

            if (pwd.length() < 6) {                     // au moins 6 caractères
                edtPassword.setError(getString(R.string.msg_6_caracteres_minimum));
                edtPassword.requestFocus();
                return null;
            }

            if (!pwd.equals(conf)) {                    // confirmation identique
                edtConfirm.setError(getString(R.string.msg_les_mots_de_passe_ne_correspondent));
                edtConfirm.requestFocus();
                return null;
            }
        }

        // Unicité de l'email
        boolean existe = idExclu == -1                  // appel DAO : email déjà utilisé ?
                ? userDB.emailExiste(emailStr)
                : userDB.emailExistePourAutre(emailStr, idExclu);

        if (existe) {
            edtEmail.setError(getString(R.string.msg_cet_email_est_deja_utilise));
            edtEmail.requestFocus();
            return null;
        }

        User user = new User();                         // objet rempli avec le formulaire
        user.setNom(nomStr);
        user.setEmail(emailStr);
        user.setTelephone(telStr);
        user.setPassword(pwd.isEmpty() ? null : pwd);   // null = mot de passe inchangé
        user.setRole(spinnerRole.getSelectedItem().toString());
        user.setStatut(spinnerStatut.getSelectedItem().toString());

        return user;                                    // formulaire valide
    }

    // Enregistrer un nouvel utilisateur dans SQLite
    protected void enregistrer() {

        User user = lireFormulaire(true, -1);           // mot de passe obligatoire, pas d'id à exclure

        if (user == null) {
            return;
        }

        try {

            if (userDB.insertUser(user) == -1) {        // appel DAO : INSERT (-1 = erreur)
                afficherErreur(getString(R.string.msg_creation_impossible));
                return;
            }

        } catch (SQLiteException e) {                   // erreur de la base
            afficherErreur(getString(R.string.msg_erreur_sqlite_lors_de_la_creation));
            return;
        }

        msg(getString(R.string.msg_utilisateur_ajoute, com.example.bloodconnect.ui.Traduction.libelle(this, user.getRole())));   // Toast de succès

        finish();                                       // retour à la liste
    }

    // Vérifie le format de l'email (static : testable sans écran)
    static boolean emailValide(String email) {
        return email != null && Patterns.EMAIL_ADDRESS.matcher(email).matches();   // modèle d'email fourni par Android
    }

    // Même règle que l'inscription publique (CreerCompteActivity)
    static boolean telephoneValide(String tel) {
        return tel != null && tel.matches("\\+?[0-9 ]{8,15}");   // expression régulière : + facultatif puis 8 à 15 chiffres ou espaces
    }

    // Affiche un message d'erreur en bas du formulaire
    protected void afficherErreur(String message) {
        txtErreur.setText(message);
        txtErreur.setVisibility(View.VISIBLE);
    }

    // Affiche un message d'information (rôle verrouillé, etc.)
    protected void afficherInfo(String message) {
        txtInfo.setText(message);
        txtInfo.setVisibility(View.VISIBLE);
    }

    // Efface et cache le message d'erreur
    private void masquerErreur() {
        txtErreur.setText("");
        txtErreur.setVisibility(View.GONE);
    }
}
