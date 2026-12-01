package com.example.bloodconnect.activities;

import com.example.bloodconnect.R;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import android.app.DatePickerDialog;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.example.bloodconnect.User;
import com.example.bloodconnect.database.MyBaseSQLite;
import com.example.bloodconnect.database.UserDB;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class BaseActivity extends AppCompatActivity {

    protected int uid;

    protected String nom;

    protected String role;

    protected MyBaseSQLite helper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        helper = new MyBaseSQLite(this);

        // Ouvrir (et créer si besoin) la base dès le démarrage :
        // elle reste ouverte tant que l'activité vit, ce qui permet
        // à App Inspection (Database Inspector) de l'afficher.
        helper.getWritableDatabase();

        uid = getIntent().getIntExtra("id", -1);

        nom = getIntent().getStringExtra("nom");

        role = getIntent().getStringExtra("role");
    }

    // Affichage bord à bord (Android 15+) : l'en-tête rouge (id « entete »)
    // passe sous la barre d'état, la barre de navigation inférieure (id
    // « barreNav ») au-dessus de la barre système, et le clavier ne masque
    // jamais les champs. Présentation uniquement.
    @Override
    public void setContentView(int layoutResID) {

        super.setContentView(layoutResID);

        appliquerBordABord();
    }

    protected void appliquerBordABord() {

        android.view.ViewGroup contenu = findViewById(android.R.id.content);

        if (contenu == null || contenu.getChildCount() == 0) {
            return;
        }

        View racine = contenu.getChildAt(0);
        View entete = findViewById(com.example.bloodconnect.R.id.entete);
        View barreNav = findViewById(com.example.bloodconnect.R.id.barreNav);

        // Icônes claires sur l'en-tête rouge, sombres sur les écrans blancs
        androidx.core.view.WindowCompat.getInsetsController(getWindow(), racine)
                .setAppearanceLightStatusBars(entete == null);
        androidx.core.view.WindowCompat.getInsetsController(getWindow(), racine)
                .setAppearanceLightNavigationBars(true);

        final int[] r = {racine.getPaddingLeft(), racine.getPaddingTop(),
                racine.getPaddingRight(), racine.getPaddingBottom()};
        final int enteteHaut = entete == null ? 0 : entete.getPaddingTop();
        final int navBas = barreNav == null ? 0 : barreNav.getPaddingBottom();

        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(racine, (v, fenetre) -> {

            androidx.core.graphics.Insets barres = fenetre.getInsets(
                    androidx.core.view.WindowInsetsCompat.Type.systemBars()
                            | androidx.core.view.WindowInsetsCompat.Type.displayCutout());
            androidx.core.graphics.Insets clavier = fenetre.getInsets(
                    androidx.core.view.WindowInsetsCompat.Type.ime());

            int haut = r[1];
            if (entete != null) {
                entete.setPadding(entete.getPaddingLeft(), enteteHaut + barres.top,
                        entete.getPaddingRight(), entete.getPaddingBottom());
            } else {
                haut += barres.top;
            }

            int bas = r[3];
            if (barreNav != null && clavier.bottom == 0) {
                barreNav.setPadding(barreNav.getPaddingLeft(), barreNav.getPaddingTop(),
                        barreNav.getPaddingRight(), navBas + barres.bottom);
            } else {
                if (barreNav != null) {
                    barreNav.setPadding(barreNav.getPaddingLeft(), barreNav.getPaddingTop(),
                            barreNav.getPaddingRight(), navBas);
                }
                bas += Math.max(barres.bottom, clavier.bottom);
            }

            v.setPadding(r[0] + barres.left, haut, r[2] + barres.right, bas);

            return androidx.core.view.WindowInsetsCompat.CONSUMED;
        });
    }

    // Changer la langue depuis le menu / profil de chaque acteur.
    // L'écran est recréé avec le même Intent : la session est conservée.
    protected void choisirLangue() {

        com.example.bloodconnect.ui.Langue.afficherChoix(this);
    }

    // Zone de message : visible uniquement lorsqu'elle contient du texte
    protected void masquerSiVide(android.widget.TextView zone) {

        zone.setVisibility(zone.getText().length() == 0 ? View.GONE : View.VISIBLE);

        zone.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                zone.setVisibility(s.length() == 0 ? View.GONE : View.VISIBLE);
            }
        });
    }

    // Récupérer le contenu d'un EditText
    protected String value(int id) {

        EditText editText = findViewById(id);

        return editText.getText().toString().trim();
    }

    // Afficher un message
    protected void msg(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }

    // Navigation entre les activités
    protected void go(Class<?> activity) {

        startActivity(intentVers(activity));
    }

    // Intent qui transmet la session (id, nom, rôle) à l'écran suivant
    protected Intent intentVers(Class<?> activity) {

        Intent intent = new Intent(this, activity);

        intent.putExtra("id", uid);
        intent.putExtra("nom", nom);
        intent.putExtra("role", role);

        return intent;
    }

    // Vérifier le rôle
    protected boolean allow(String... roles) {

        if (uid != -1 && role != null) {

            for (String r : roles) {

                if (r.equals(role)) {
                    return true;
                }
            }
        }

        msg(getString(R.string.msg_acces_non_autorise));

        finish();

        return false;
    }

    // Déconnexion
    protected void logout() {

        Intent intent = new Intent(
                this,
                CentreLoginActivity.class
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);

        finish();
    }

    // Afficher le profil de l'utilisateur connecté (lu depuis SQLite)
    protected void afficherProfil() {

        User user = new UserDB(helper).findById(uid);

        // Fiche de profil (présentation) : mêmes données SQLite qu'auparavant
        View fiche = getLayoutInflater().inflate(
                com.example.bloodconnect.R.layout.dialogue_profil, null);

        android.widget.TextView txtNom = fiche.findViewById(com.example.bloodconnect.R.id.txtProfilNom);
        android.widget.TextView txtRole = fiche.findViewById(com.example.bloodconnect.R.id.txtProfilRole);
        android.widget.TextView txtEmail = fiche.findViewById(com.example.bloodconnect.R.id.txtProfilEmail);
        android.widget.TextView txtTel = fiche.findViewById(com.example.bloodconnect.R.id.txtProfilTelephone);
        android.widget.TextView txtStatut = fiche.findViewById(com.example.bloodconnect.R.id.txtProfilStatut);

        if (user == null) {

            txtNom.setText(texte(nom));
            txtRole.setText(com.example.bloodconnect.ui.Traduction.libelle(this, texte(role)));
            txtEmail.setText(R.string.msg_);
            txtTel.setText(R.string.msg_);
            txtStatut.setText(R.string.msg_);

        } else {

            txtNom.setText(user.getNom());
            txtRole.setText(com.example.bloodconnect.ui.Traduction.libelle(this, user.getRole()));
            txtEmail.setText(texte(user.getEmail()));
            txtTel.setText(texte(user.getTelephone()));
            txtStatut.setText(com.example.bloodconnect.ui.Traduction.libelle(this, user.getStatut()));
        }

        if (user != null && User.STATUT_ACTIF.equals(user.getStatut())) {
            com.example.bloodconnect.ui.Badge.succes(txtStatut);
        } else {
            com.example.bloodconnect.ui.Badge.neutre(txtStatut);
        }

        new AlertDialog.Builder(this)
                .setView(fiche)
                .setPositiveButton(R.string.msg_fermer, null)
                .show();
    }

    // Demander la confirmation avant la déconnexion
    protected void demanderDeconnexion() {

        new AlertDialog.Builder(this)
                .setTitle(R.string.msg_deconnexion)
                .setMessage(R.string.msg_voulez_vous_vous_deconnecter)
                .setPositiveButton(R.string.msg_oui, (d, w) -> logout())
                .setNegativeButton(R.string.msg_non, null)
                .show();
    }

    // Exécuter une action à chaque modification du texte (recherche dynamique)
    protected void surSaisie(EditText champ, Runnable action) {

        champ.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                action.run();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    // Remplir un Spinner avec une liste de valeurs et réagir à la sélection
    protected void remplirFiltre(Spinner spinner, String[] valeurs, Runnable action) {

        ArrayAdapter<String> adapter = new com.example.bloodconnect.ui.AdaptateurTraduit(this, valeurs);

        adapter.setDropDownViewResource(
                com.example.bloodconnect.R.layout.bc_spinner_dropdown_item);

        spinner.setAdapter(adapter);

        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {

            @Override
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                action.run();
            }

            @Override
            public void onNothingSelected(AdapterView<?> p) {
            }
        });
    }

    // Recherche insensible à la casse dans plusieurs champs
    protected static boolean contientMot(String mot, String... valeurs) {

        if (mot == null || mot.isEmpty()) {
            return true;
        }

        for (String v : valeurs) {
            if (v != null && v.toLowerCase(Locale.ROOT).contains(mot)) {
                return true;
            }
        }

        return false;
    }

    // Remplacer une valeur vide par un tiret
    protected static String texte(String valeur) {

        return valeur == null || valeur.trim().isEmpty() ? "-" : valeur;
    }

    // Convertir AAAA-MM-JJ (SQLite) en JJ/MM/AAAA (affichage)
    public static String versAffichage(String date) {

        if (date == null) {
            return "";
        }

        String[] p = date.split("-");

        return p.length == 3 ? p[2] + "/" + p[1] + "/" + p[0] : date;
    }

    // Convertir JJ/MM/AAAA (affichage) en AAAA-MM-JJ (SQLite)
    public static String versSQLite(String date) {

        if (date == null) {
            return "";
        }

        String[] p = date.split("/");

        return p.length == 3 ? p[2] + "-" + p[1] + "-" + p[0] : date;
    }

    // Date du jour au format SQLite (AAAA-MM-JJ)
    public static String aujourdhui() {

        return new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
                .format(new Date());
    }

    // Ouvrir un DatePicker et écrire JJ/MM/AAAA dans le champ.
    // dateMin : date minimale sélectionnable (AAAA-MM-JJ) ou null
    protected void choisirDate(EditText champ, String dateMin) {

        Calendar c = Calendar.getInstance();

        String[] p = champ.getText().toString().split("/");

        if (p.length == 3) {
            try {
                c.set(Integer.parseInt(p[2]),
                        Integer.parseInt(p[1]) - 1,
                        Integer.parseInt(p[0]));
            } catch (NumberFormatException e) {
                c = Calendar.getInstance();
            }
        }

        DatePickerDialog dialog = new DatePickerDialog(
                this,
                (view, annee, mois, jour) -> {
                    champ.setText(String.format(Locale.ROOT,
                            "%02d/%02d/%04d", jour, mois + 1, annee));
                    champ.setError(null);
                },
                c.get(Calendar.YEAR),
                c.get(Calendar.MONTH),
                c.get(Calendar.DAY_OF_MONTH));

        if (dateMin != null) {
            try {
                Date min = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
                        .parse(dateMin);
                if (min != null) {
                    dialog.getDatePicker().setMinDate(min.getTime());
                }
            } catch (ParseException ignored) {
                // pas de date minimale
            }
        }

        dialog.show();
    }

    @Override
    protected void onDestroy() {

        helper.close();

        super.onDestroy();
    }
}
