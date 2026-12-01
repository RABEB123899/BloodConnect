
package com.example.bloodconnect.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.util.Patterns;

import android.util.Log;

import androidx.core.content.ContextCompat;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;

import com.example.bloodconnect.R;
import com.example.bloodconnect.User;
import com.example.bloodconnect.database.UserDB;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;

public class CentreLoginActivity extends BaseActivity {

    private EditText email, password;
    private Button login;
    private TextView error;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_centre_login);

        email = findViewById(R.id.email);
        password = findViewById(R.id.password);
        login = findViewById(R.id.login);
        error = findViewById(R.id.error);

        // Message d'erreur affiché dans un encadré, masqué lorsqu'il est vide
        masquerSiVide(error);

        login.setOnClickListener(new View.OnClickListener() {

            @Override
            public void onClick(View v) {

                connexion();
            }
        });

        // Connexion avec Google

        findViewById(R.id.loginGoogle)
                .setOnClickListener(v -> connexionGoogle());

        // Créer un compte

        findViewById(R.id.lienCreerCompte)
                .setOnClickListener(v ->
                        go(CreerCompteActivity.class));
    }

    private void connexion() {

        String emailStr = email.getText()
                .toString().trim();

        String pwdStr = password.getText()
                .toString();

        error.setText("");

        // Vérification de l'email

        if (emailStr.isEmpty()) {

            email.setError(getString(R.string.msg_email_obligatoire));

            return;
        }

        if (!Patterns.EMAIL_ADDRESS
                .matcher(emailStr).matches()) {

            email.setError(getString(R.string.msg_email_invalide));

            return;
        }

        // Vérification du mot de passe

        if (pwdStr.isEmpty()) {

            password.setError(getString(R.string.msg_mot_de_passe_obligatoire));

            return;
        }

        // Connexion à SQLite

        UserDB userDB = new UserDB(this);

        userDB.open();

        User user;

        try {

            user = userDB.checkUser(emailStr, pwdStr);

        } finally {

            userDB.close();
        }

        if (!ouvrirSession(user)) {

            error.setText(
                    R.string.login_identifiants_incorrects);
        }
    }

    // Connexion via le compte Google (Credential Manager)
    private void connexionGoogle() {

        error.setText("");

        String clientId = getString(R.string.google_web_client_id);

        if (clientId.startsWith("REMPLACER")) {

            error.setText(R.string.login_google_non_configure);

            return;
        }

        GetSignInWithGoogleOption option =
                new GetSignInWithGoogleOption.Builder(clientId)
                        .build();

        GetCredentialRequest request =
                new GetCredentialRequest.Builder()
                        .addCredentialOption(option)
                        .build();

        CredentialManager.create(this).getCredentialAsync(
                this,
                request,
                null,
                ContextCompat.getMainExecutor(this),
                new CredentialManagerCallback<
                        GetCredentialResponse,
                        GetCredentialException>() {

                    @Override
                    public void onResult(GetCredentialResponse result) {

                        traiterCredentialGoogle(result.getCredential());
                    }

                    @Override
                    public void onError(GetCredentialException e) {

                        if (e instanceof GetCredentialCancellationException) {
                            return; // l'utilisateur a annulé
                        }

                        Log.e("CentreLogin", "Connexion Google", e);

                        error.setText(R.string.login_google_echec);
                    }
                });
    }

    private void traiterCredentialGoogle(Credential credential) {

        if (!(credential instanceof CustomCredential)
                || !GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                .equals(credential.getType())) {

            error.setText(R.string.login_google_echec);

            return;
        }

        GoogleIdTokenCredential google =
                GoogleIdTokenCredential.createFrom(
                        credential.getData());

        UserDB userDB = new UserDB(this);

        userDB.open();

        User user;

        try {

            user = userDB.findOrCreateGoogleUser(
                    google.getId(),
                    google.getDisplayName());

        } finally {

            userDB.close();
        }

        if (!ouvrirSession(user)) {

            error.setText(R.string.login_google_echec);
        }
    }

    // Ouvrir la session et rediriger selon le rôle.
    // Retourne false si l'utilisateur est absent ou le rôle inconnu.
    private boolean ouvrirSession(User user) {

        // Un compte désactivé ne peut pas se connecter
        // (le message est affiché ici, on retourne true pour ne pas
        // le remplacer par « Identifiants incorrects »)

        if (user != null && !user.estActif()) {

            error.setText(R.string.login_compte_desactive);

            return true;
        }

        // Vérification du rôle

        boolean estAgent = user != null
                && User.ROLE_AGENT.equals(user.getRole());

        boolean estDonneur = user != null
                && User.ROLE_DONNEUR.equals(user.getRole());

        boolean estDemandeur = user != null
                && User.ROLE_DEMANDEUR.equals(user.getRole());

        boolean estAdmin = user != null
                && User.ROLE_ADMIN.equals(user.getRole());

        // Autoriser les quatre acteurs

        if (estAgent || estDonneur || estDemandeur || estAdmin) {

            uid = user.getId();

            nom = user.getNom();

            role = user.getRole();

            msg(getString(R.string.msg_connexion_reussie));

            // Redirection selon le rôle

            if (estAgent) {

                go(AgentActivity.class);

            } else if (estDonneur) {

                go(DonneurActivity.class);

            } else if (estDemandeur) {

                go(DemandeurActivity.class);

            } else {

                go(AdministrateurActivity.class);
            }

            finish();

            return true;
        }

        return false;
    }
}
