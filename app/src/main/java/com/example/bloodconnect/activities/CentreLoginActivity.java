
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

// Écran de connexion : vérifie l'email et le mot de passe puis ouvre l'écran du bon rôle
// Utilisé par les 4 acteurs (Donneur, Demandeur, Agent, Administrateur) ; connexion classique ou Google.
public class CentreLoginActivity extends BaseActivity {   // héritage : récupère les méthodes communes de BaseActivity (msg, go, allow...)

    private EditText email, password;  // champs de saisie
    private Button login;              // bouton Se connecter
    private TextView error;            // zone du message d'erreur

    // Appelée à l'ouverture de l'écran : relie le XML au code et prépare les boutons
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);                // exécute le onCreate de BaseActivity

        setContentView(R.layout.activity_centre_login);// affiche le fichier XML

        email = findViewById(R.id.email); // récupère le champ email
        password = findViewById(R.id.password);            // récupère le champ mot de passe
        login = findViewById(R.id.login);                  // récupère le bouton de connexion
        error = findViewById(R.id.error);                  // récupère la zone d'erreur

        // Message d'erreur affiché dans un encadré, masqué lorsqu'il est vide
        masquerSiVide(error);

        login.setOnClickListener(new View.OnClickListener() {   // action quand on clique sur le bouton

            // Appelée au clic sur le bouton
            @Override
            public void onClick(View v) {

                connexion();                               // lance la vérification de connexion
            }
        });

        // Connexion avec Google

        findViewById(R.id.loginGoogle)
                .setOnClickListener(v -> connexionGoogle());   // clic : connexion Google

        // Créer un compte

        findViewById(R.id.lienCreerCompte)
                .setOnClickListener(v ->
                        go(CreerCompteActivity.class));    // clic : ouvre l'écran de création de compte
    }

    // Vérifie les champs puis cherche l'utilisateur dans SQLite
    private void connexion() {

        String emailStr = email.getText()
                .toString().trim();                        // texte saisi dans le champ email

        String pwdStr = password.getText()
                .toString();                               // texte saisi dans le champ mot de passe

        error.setText("");                                 // efface l'ancienne erreur

        // Vérification de l'email

        if (emailStr.isEmpty()) {

            email.setError(getString(R.string.msg_email_obligatoire));   // affiche l'erreur sous le champ

            return;                                        // on arrête ici
        }

        if (!Patterns.EMAIL_ADDRESS
                .matcher(emailStr).matches()) {            // vérifie le format de l'email

            email.setError(getString(R.string.msg_email_invalide));

            return;
        }

        // Vérification du mot de passe

        if (pwdStr.isEmpty()) {

            password.setError(getString(R.string.msg_mot_de_passe_obligatoire));

            return;
        }

        // Connexion à SQLite

        UserDB userDB = new UserDB(this);                  // objet DAO qui gère la table des utilisateurs

        userDB.open();                                     // ouvre la base

        User user;

        try {

            user = userDB.checkUser(emailStr, pwdStr);     // cherche un utilisateur avec cet email et ce mot de passe

        } finally {

            userDB.close();                                // ferme la base dans tous les cas
        }

        if (!ouvrirSession(user)) {                        // si la connexion échoue

            error.setText(
                    R.string.login_identifiants_incorrects);   // affiche Identifiants incorrects
        }
    }

    // Connexion via le compte Google (Credential Manager)
    private void connexionGoogle() {

        error.setText("");

        String clientId = getString(R.string.google_web_client_id);   // identifiant Google du projet

        if (clientId.startsWith("REMPLACER")) {            // identifiant pas encore configuré

            error.setText(R.string.login_google_non_configure);

            return;
        }

        GetSignInWithGoogleOption option =
                new GetSignInWithGoogleOption.Builder(clientId)
                        .build();                          // option Se connecter avec Google

        GetCredentialRequest request =
                new GetCredentialRequest.Builder()
                        .addCredentialOption(option)
                        .build();                          // demande d'identification

        CredentialManager.create(this).getCredentialAsync( // affiche la fenêtre Google
                this,
                request,
                null,
                ContextCompat.getMainExecutor(this),
                new CredentialManagerCallback<
                        GetCredentialResponse,
                        GetCredentialException>() {

                    // Appelée si l'utilisateur a choisi un compte Google
                    @Override
                    public void onResult(GetCredentialResponse result) {

                        traiterCredentialGoogle(result.getCredential());
                    }

                    // Appelée en cas d'erreur ou d'annulation
                    @Override
                    public void onError(GetCredentialException e) {

                        if (e instanceof GetCredentialCancellationException) {
                            return; // l'utilisateur a annulé
                        }

                        Log.e("CentreLogin", "Connexion Google", e);   // écrit l'erreur dans Logcat

                        error.setText(R.string.login_google_echec);
                    }
                });
    }

    // Lit le compte Google reçu puis trouve ou crée l'utilisateur dans SQLite
    private void traiterCredentialGoogle(Credential credential) {

        if (!(credential instanceof CustomCredential)
                || !GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                .equals(credential.getType())) {           // ce n'est pas un compte Google valide

            error.setText(R.string.login_google_echec);

            return;
        }

        GoogleIdTokenCredential google =
                GoogleIdTokenCredential.createFrom(
                        credential.getData());             // informations du compte Google

        UserDB userDB = new UserDB(this);

        userDB.open();

        User user;

        try {

            user = userDB.findOrCreateGoogleUser(
                    google.getId(),
                    google.getDisplayName());              // trouve l'utilisateur ou le crée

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

            uid = user.getId();                            // garde l'id dans la session

            nom = user.getNom();                           // garde le nom dans la session

            role = user.getRole();                         // garde le rôle dans la session

            msg(getString(R.string.msg_connexion_reussie));   // Toast Connexion réussie

            // Redirection selon le rôle

            if (estAgent) {

                go(AgentActivity.class);                   // écran de l'agent

            } else if (estDonneur) {

                go(DonneurActivity.class);                 // écran du donneur

            } else if (estDemandeur) {

                go(DemandeurActivity.class);               // écran du demandeur

            } else {

                go(AdministrateurActivity.class);          // écran de l'administrateur
            }

            finish();                                      // ferme l'écran de connexion

            return true;
        }

        return false;
    }
}
