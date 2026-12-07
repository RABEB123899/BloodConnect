
package com.example.bloodconnect.activities;

import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.EditText;
import android.widget.RadioGroup;

import com.example.bloodconnect.R;
import com.example.bloodconnect.User;
import com.example.bloodconnect.database.UserDB;

// Écran d'inscription : un nouveau Donneur ou Demandeur crée son compte
// Ouvert depuis l'accueil ou la connexion, avant toute session (pas de contrôle de rôle ici).
public class CreerCompteActivity extends BaseActivity {   // héritage : méthodes communes (value, msg...)

    private EditText edtNom, edtEmail, edtTelephone,
            edtPassword, edtConfirmation;              // champs du formulaire

    // NOUVEAU : Choix du rôle
    private RadioGroup radioGroupRole;                 // groupe de boutons radio Donneur / Demandeur

    // Appelée à l'ouverture de l'écran : relie le XML au code et prépare les boutons
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);                // exécute le onCreate de BaseActivity

        setContentView(R.layout.activity_creer_compte);    // affiche le fichier XML de l'écran

        edtNom = findViewById(R.id.edtNom);                // récupère le champ nom

        edtEmail = findViewById(R.id.edtEmail);            // récupère le champ email

        edtTelephone = findViewById(R.id.edtTelephone);    // récupère le champ téléphone

        edtPassword = findViewById(R.id.edtPassword);      // récupère le champ mot de passe

        edtConfirmation = findViewById(R.id.edtConfirmation);   // récupère le champ confirmation

        // NOUVEAU : Initialisation du RadioGroup

        radioGroupRole = findViewById(R.id.radioGroupRole);   // récupère le choix du rôle

        // Bouton Créer un compte

        findViewById(R.id.btnCreerCompte)
                .setOnClickListener(v -> creerCompte());   // clic : lance la création du compte

        // Retour à l'écran de connexion

        findViewById(R.id.lienConnexion)
                .setOnClickListener(v -> finish());        // clic : ferme l'écran et revient à la connexion
    }

    // Vérifie le formulaire puis enregistre le nouvel utilisateur dans SQLite
    private void creerCompte() {

        String nomStr = value(R.id.edtNom);                // lit le nom saisi

        String emailStr = value(R.id.edtEmail);            // lit l'email saisi

        String telStr = value(R.id.edtTelephone);          // lit le téléphone saisi

        String pwdStr = edtPassword.getText().toString();  // lit le mot de passe

        String confStr = edtConfirmation.getText().toString();   // lit la confirmation

        // Validation du nom

        if (nomStr.isEmpty()) {

            edtNom.setError(getString(R.string.msg_nom_obligatoire));   // erreur affichée sous le champ

            return;                                        // on arrête ici
        }

        // Validation de l'email

        if (!Patterns.EMAIL_ADDRESS
                .matcher(emailStr).matches()) {            // vérifie le format de l'email

            edtEmail.setError(getString(R.string.msg_email_invalide));

            return;
        }

        // Validation du téléphone

        if (!telStr.matches("\\+?[0-9 ]{8,15}")) {         // 8 à 15 chiffres, + facultatif au début

            edtTelephone.setError(getString(R.string.msg_telephone_invalide));

            return;
        }

        // Validation du mot de passe

        if (pwdStr.length() < 6) {                         // au moins 6 caractères

            edtPassword.setError(getString(R.string.msg_6_caracteres_minimum));

            return;
        }

        // Confirmation du mot de passe

        if (!pwdStr.equals(confStr)) {                     // les deux mots de passe doivent être identiques

            edtConfirmation.setError(getString(R.string.msg_les_mots_de_passe_ne_correspondent));

            return;
        }

        // NOUVEAU : Récupérer le rôle sélectionné

        int selectedId =
                radioGroupRole.getCheckedRadioButtonId();  // id du bouton radio coché

        String roleChoisi;

        if (selectedId == R.id.radioDemandeur) {

            roleChoisi = "Demandeur";

        } else if (selectedId == R.id.radioDonneur) {

            roleChoisi = "Donneur";

        } else {                                           // aucun rôle choisi

            msg(getString(R.string.msg_veuillez_selectionner_un_type_de_compte));   // Toast d'avertissement

            return;
        }

        // Enregistrement dans SQLite

        UserDB userDB = new UserDB(this);                  // objet DAO de la table des utilisateurs

        userDB.open();                                     // ouvre la base

        try {

            // Vérifier si l'email existe déjà

            if (userDB.emailExiste(emailStr)) {            // requête SQL : cet email est-il déjà pris ?

                edtEmail.setError(getString(R.string.msg_cet_email_est_deja_utilise));

                return;
            }

            // Créer un utilisateur avec le rôle sélectionné

            User user = new User(
                    0,                                     // id 0 : SQLite donnera l'id automatiquement
                    nomStr,
                    emailStr,
                    pwdStr,
                    telStr,
                    roleChoisi
            );

            // Insérer l'utilisateur dans SQLite

            if (userDB.insertUser(user) != -1) {           // insert renvoie -1 en cas d'échec

                msg(getString(R.string.msg_compte_cree, com.example.bloodconnect.ui.Traduction.libelle(this, roleChoisi)));   // Toast Compte créé

                finish();                                  // retour à l'écran de connexion

            } else {

                msg(getString(R.string.msg_creation_du_compte_impossible));
            }

        } catch (SQLiteException e) {                      // erreur de la base de données

            msg(getString(R.string.msg_erreur_lors_de_la_creation_du));

        } finally {

            userDB.close();                                // ferme la base dans tous les cas
        }
    }
}
