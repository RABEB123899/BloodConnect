
package com.example.bloodconnect.activities;

import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.EditText;
import android.widget.RadioGroup;

import com.example.bloodconnect.R;
import com.example.bloodconnect.User;
import com.example.bloodconnect.database.UserDB;

public class CreerCompteActivity extends BaseActivity {

    private EditText edtNom, edtEmail, edtTelephone,
            edtPassword, edtConfirmation;

    // NOUVEAU : Choix du rôle
    private RadioGroup radioGroupRole;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_creer_compte);

        edtNom = findViewById(R.id.edtNom);

        edtEmail = findViewById(R.id.edtEmail);

        edtTelephone = findViewById(R.id.edtTelephone);

        edtPassword = findViewById(R.id.edtPassword);

        edtConfirmation = findViewById(R.id.edtConfirmation);

        // NOUVEAU : Initialisation du RadioGroup

        radioGroupRole = findViewById(R.id.radioGroupRole);

        // Bouton Créer un compte

        findViewById(R.id.btnCreerCompte)
                .setOnClickListener(v -> creerCompte());

        // Retour à l'écran de connexion

        findViewById(R.id.lienConnexion)
                .setOnClickListener(v -> finish());
    }

    private void creerCompte() {

        String nomStr = value(R.id.edtNom);

        String emailStr = value(R.id.edtEmail);

        String telStr = value(R.id.edtTelephone);

        String pwdStr = edtPassword.getText().toString();

        String confStr = edtConfirmation.getText().toString();

        // Validation du nom

        if (nomStr.isEmpty()) {

            edtNom.setError(getString(R.string.msg_nom_obligatoire));

            return;
        }

        // Validation de l'email

        if (!Patterns.EMAIL_ADDRESS
                .matcher(emailStr).matches()) {

            edtEmail.setError(getString(R.string.msg_email_invalide));

            return;
        }

        // Validation du téléphone

        if (!telStr.matches("\\+?[0-9 ]{8,15}")) {

            edtTelephone.setError(getString(R.string.msg_telephone_invalide));

            return;
        }

        // Validation du mot de passe

        if (pwdStr.length() < 6) {

            edtPassword.setError(getString(R.string.msg_6_caracteres_minimum));

            return;
        }

        // Confirmation du mot de passe

        if (!pwdStr.equals(confStr)) {

            edtConfirmation.setError(getString(R.string.msg_les_mots_de_passe_ne_correspondent));

            return;
        }

        // NOUVEAU : Récupérer le rôle sélectionné

        int selectedId =
                radioGroupRole.getCheckedRadioButtonId();

        String roleChoisi;

        if (selectedId == R.id.radioDemandeur) {

            roleChoisi = "Demandeur";

        } else if (selectedId == R.id.radioDonneur) {

            roleChoisi = "Donneur";

        } else {

            msg(getString(R.string.msg_veuillez_selectionner_un_type_de_compte));

            return;
        }

        // Enregistrement dans SQLite

        UserDB userDB = new UserDB(this);

        userDB.open();

        try {

            // Vérifier si l'email existe déjà

            if (userDB.emailExiste(emailStr)) {

                edtEmail.setError(getString(R.string.msg_cet_email_est_deja_utilise));

                return;
            }

            // Créer un utilisateur avec le rôle sélectionné

            User user = new User(
                    0,
                    nomStr,
                    emailStr,
                    pwdStr,
                    telStr,
                    roleChoisi
            );

            // Insérer l'utilisateur dans SQLite

            if (userDB.insertUser(user) != -1) {

                msg(getString(R.string.msg_compte_cree, com.example.bloodconnect.ui.Traduction.libelle(this, roleChoisi)));

                finish();

            } else {

                msg(getString(R.string.msg_creation_du_compte_impossible));
            }

        } catch (SQLiteException e) {

            msg(getString(R.string.msg_erreur_lors_de_la_creation_du));

        } finally {

            userDB.close();
        }
    }
}
