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

// Classe mère de tous les écrans : elle regroupe le code commun (session, messages, navigation)
// Utilisée par les 4 acteurs : chaque écran fait extends BaseActivity et hérite de ces méthodes.
public class BaseActivity extends AppCompatActivity {   // hérite d'AppCompatActivity : c'est un écran Android

    protected int uid;                 // id de l'utilisateur connecté (-1 si personne)

    protected String nom;              // nom de l'utilisateur connecté

    protected String role;             // rôle : Agent, Donneur, Demandeur ou Administrateur

    protected MyBaseSQLite helper;     // accès à la base de données SQLite

    // Appelée à l'ouverture de l'écran : prépare la base et lit la session
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);                // appelle le onCreate d'Android

        helper = new MyBaseSQLite(this);                   // crée l'objet qui gère la base

        // Ouvrir (et créer si besoin) la base dès le démarrage :
        // elle reste ouverte tant que l'activité vit, ce qui permet
        // à App Inspection (Database Inspector) de l'afficher.
        helper.getWritableDatabase();                      // ouvre la base en lecture/écriture

        uid = getIntent().getIntExtra("id", -1);           // lit l'id envoyé par l'écran précédent

        nom = getIntent().getStringExtra("nom");           // lit le nom envoyé par l'écran précédent

        role = getIntent().getStringExtra("role");         // lit le rôle envoyé par l'écran précédent
    }

    // Affichage bord à bord (Android 15+) : l'en-tête rouge (id « entete »)
    // passe sous la barre d'état, la barre de navigation inférieure (id
    // « barreNav ») au-dessus de la barre système, et le clavier ne masque
    // jamais les champs. Présentation uniquement.
    @Override
    public void setContentView(int layoutResID) {

        super.setContentView(layoutResID);                 // affiche le fichier XML de l'écran

        appliquerBordABord();                              // ajuste les marges autour des barres système
    }

    // Ajuste les marges de l'écran pour ne pas passer sous les barres système ni sous le clavier
    protected void appliquerBordABord() {

        android.view.ViewGroup contenu = findViewById(android.R.id.content);   // conteneur racine de l'écran

        if (contenu == null || contenu.getChildCount() == 0) {
            return;                                        // rien à ajuster
        }

        View racine = contenu.getChildAt(0);               // première vue du XML
        View entete = findViewById(com.example.bloodconnect.R.id.entete);       // en-tête rouge (peut être absent)
        View barreNav = findViewById(com.example.bloodconnect.R.id.barreNav);   // barre du bas (peut être absente)

        // Icônes claires sur l'en-tête rouge, sombres sur les écrans blancs
        androidx.core.view.WindowCompat.getInsetsController(getWindow(), racine)
                .setAppearanceLightStatusBars(entete == null);
        androidx.core.view.WindowCompat.getInsetsController(getWindow(), racine)
                .setAppearanceLightNavigationBars(true);

        final int[] r = {racine.getPaddingLeft(), racine.getPaddingTop(),
                racine.getPaddingRight(), racine.getPaddingBottom()};          // marges d'origine
        final int enteteHaut = entete == null ? 0 : entete.getPaddingTop();
        final int navBas = barreNav == null ? 0 : barreNav.getPaddingBottom();

        // Appelé par Android quand la taille des barres système ou du clavier change
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(racine, (v, fenetre) -> {

            androidx.core.graphics.Insets barres = fenetre.getInsets(
                    androidx.core.view.WindowInsetsCompat.Type.systemBars()
                            | androidx.core.view.WindowInsetsCompat.Type.displayCutout());   // taille des barres système
            androidx.core.graphics.Insets clavier = fenetre.getInsets(
                    androidx.core.view.WindowInsetsCompat.Type.ime());                       // taille du clavier

            int haut = r[1];
            if (entete != null) {
                entete.setPadding(entete.getPaddingLeft(), enteteHaut + barres.top,
                        entete.getPaddingRight(), entete.getPaddingBottom());   // l'en-tête descend sous la barre d'état
            } else {
                haut += barres.top;
            }

            int bas = r[3];
            if (barreNav != null && clavier.bottom == 0) {
                barreNav.setPadding(barreNav.getPaddingLeft(), barreNav.getPaddingTop(),
                        barreNav.getPaddingRight(), navBas + barres.bottom);   // barre du bas au-dessus de la barre système
            } else {
                if (barreNav != null) {
                    barreNav.setPadding(barreNav.getPaddingLeft(), barreNav.getPaddingTop(),
                            barreNav.getPaddingRight(), navBas);
                }
                bas += Math.max(barres.bottom, clavier.bottom);   // laisse la place au clavier
            }

            v.setPadding(r[0] + barres.left, haut, r[2] + barres.right, bas);   // applique les nouvelles marges

            return androidx.core.view.WindowInsetsCompat.CONSUMED;
        });
    }

    // Changer la langue depuis le menu / profil de chaque acteur.
    // L'écran est recréé avec le même Intent : la session est conservée.
    protected void choisirLangue() {

        com.example.bloodconnect.ui.Langue.afficherChoix(this);   // ouvre la boîte de choix de langue
    }

    // Zone de message : visible uniquement lorsqu'elle contient du texte
    protected void masquerSiVide(android.widget.TextView zone) {

        zone.setVisibility(zone.getText().length() == 0 ? View.GONE : View.VISIBLE);   // cachée si vide

        zone.addTextChangedListener(new TextWatcher() {    // surveille les changements du texte

            // Appelée avant la modification du texte (inutile ici)
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            // Appelée à chaque lettre tapée
            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            // Appelée après la modification du texte
            @Override
            public void afterTextChanged(Editable s) {
                zone.setVisibility(s.length() == 0 ? View.GONE : View.VISIBLE);   // affiche ou cache la zone
            }
        });
    }

    // Récupérer le contenu d'un EditText
    protected String value(int id) {

        EditText editText = findViewById(id);              // récupère le champ par son id XML

        return editText.getText().toString().trim();       // renvoie le texte sans espaces autour
    }

    // Afficher un message
    protected void msg(String message) {

        Toast.makeText(                                    // Toast = petit message temporaire en bas de l'écran
                this,
                message,
                Toast.LENGTH_SHORT                         // durée courte
        ).show();                                          // affiche le message
    }

    // Navigation entre les activités
    protected void go(Class<?> activity) {

        startActivity(intentVers(activity));               // ouvre l'écran demandé avec la session
    }

    // Intent qui transmet la session (id, nom, rôle) à l'écran suivant
    protected Intent intentVers(Class<?> activity) {

        Intent intent = new Intent(this, activity);        // Intent = demande d'ouvrir un autre écran

        intent.putExtra("id", uid);                        // envoie l'id de l'utilisateur
        intent.putExtra("nom", nom);                       // envoie le nom
        intent.putExtra("role", role);                     // envoie le rôle

        return intent;
    }

    // Vérifier le rôle
    protected boolean allow(String... roles) {

        if (uid != -1 && role != null) {                   // un utilisateur est bien connecté

            for (String r : roles) {                       // parcourt les rôles autorisés

                if (r.equals(role)) {
                    return true;                           // rôle autorisé : l'écran s'ouvre
                }
            }
        }

        msg(getString(R.string.msg_acces_non_autorise));   // sinon : message accès refusé

        finish();                                          // et fermeture de l'écran

        return false;
    }

    // Déconnexion
    protected void logout() {

        Intent intent = new Intent(
                this,
                CentreLoginActivity.class                  // retour à l'écran de connexion
        );

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK    // vide l'historique : impossible de revenir en arrière
        );

        startActivity(intent);                             // ouvre l'écran de connexion

        finish();                                          // ferme l'écran actuel
    }

    // Afficher le profil de l'utilisateur connecté (lu depuis SQLite)
    protected void afficherProfil() {

        User user = new UserDB(helper).findById(uid);      // lit l'utilisateur dans la base grâce à son id

        // Fiche de profil (présentation) : mêmes données SQLite qu'auparavant
        View fiche = getLayoutInflater().inflate(
                com.example.bloodconnect.R.layout.dialogue_profil, null);   // transforme le XML de la fiche en vue

        android.widget.TextView txtNom = fiche.findViewById(com.example.bloodconnect.R.id.txtProfilNom);          // champ nom
        android.widget.TextView txtRole = fiche.findViewById(com.example.bloodconnect.R.id.txtProfilRole);        // champ rôle
        android.widget.TextView txtEmail = fiche.findViewById(com.example.bloodconnect.R.id.txtProfilEmail);      // champ email
        android.widget.TextView txtTel = fiche.findViewById(com.example.bloodconnect.R.id.txtProfilTelephone);    // champ téléphone
        android.widget.TextView txtStatut = fiche.findViewById(com.example.bloodconnect.R.id.txtProfilStatut);    // champ statut

        if (user == null) {                                // utilisateur introuvable : valeurs de la session

            txtNom.setText(texte(nom));
            txtRole.setText(com.example.bloodconnect.ui.Traduction.libelle(this, texte(role)));
            txtEmail.setText(R.string.msg_);
            txtTel.setText(R.string.msg_);
            txtStatut.setText(R.string.msg_);

        } else {                                           // sinon on affiche les données de la base

            txtNom.setText(user.getNom());
            txtRole.setText(com.example.bloodconnect.ui.Traduction.libelle(this, user.getRole()));
            txtEmail.setText(texte(user.getEmail()));
            txtTel.setText(texte(user.getTelephone()));
            txtStatut.setText(com.example.bloodconnect.ui.Traduction.libelle(this, user.getStatut()));
        }

        if (user != null && User.STATUT_ACTIF.equals(user.getStatut())) {
            com.example.bloodconnect.ui.Badge.succes(txtStatut);   // badge vert si le compte est actif
        } else {
            com.example.bloodconnect.ui.Badge.neutre(txtStatut);   // badge gris sinon
        }

        new AlertDialog.Builder(this)                      // AlertDialog = boîte de dialogue
                .setView(fiche)                            // contenu : la fiche de profil
                .setPositiveButton(R.string.msg_fermer, null)   // bouton Fermer
                .show();                                   // affiche la boîte
    }

    // Demander la confirmation avant la déconnexion
    protected void demanderDeconnexion() {

        new AlertDialog.Builder(this)                      // boîte de confirmation
                .setTitle(R.string.msg_deconnexion)        // titre
                .setMessage(R.string.msg_voulez_vous_vous_deconnecter)   // question posée
                .setPositiveButton(R.string.msg_oui, (d, w) -> logout())  // Oui : déconnexion
                .setNegativeButton(R.string.msg_non, null)                // Non : on ferme la boîte
                .show();
    }

    // Exécuter une action à chaque modification du texte (recherche dynamique)
    protected void surSaisie(EditText champ, Runnable action) {

        champ.addTextChangedListener(new TextWatcher() {   // écoute la saisie dans le champ

            // Appelée avant la modification du texte (inutile ici)
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            // Appelée à chaque lettre tapée
            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
                action.run();                              // relance la recherche à chaque lettre
            }

            // Appelée après la modification du texte
            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    // Remplir un Spinner avec une liste de valeurs et réagir à la sélection
    protected void remplirFiltre(Spinner spinner, String[] valeurs, Runnable action) {

        ArrayAdapter<String> adapter = new com.example.bloodconnect.ui.AdaptateurTraduit(this, valeurs);   // adapter = relie la liste au Spinner

        adapter.setDropDownViewResource(
                com.example.bloodconnect.R.layout.bc_spinner_dropdown_item);   // XML de chaque ligne de la liste

        spinner.setAdapter(adapter);                       // remplit le Spinner

        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {   // réagit au choix

            // Appelée quand on choisit un élément du Spinner
            @Override
            public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                action.run();                              // applique le filtre choisi
            }

            // Appelée si rien n'est sélectionné (inutile ici)
            @Override
            public void onNothingSelected(AdapterView<?> p) {
            }
        });
    }

    // Recherche insensible à la casse dans plusieurs champs
    protected static boolean contientMot(String mot, String... valeurs) {

        if (mot == null || mot.isEmpty()) {
            return true;                                   // recherche vide : tout correspond
        }

        for (String v : valeurs) {
            if (v != null && v.toLowerCase(Locale.ROOT).contains(mot)) {
                return true;                               // le mot est trouvé dans un champ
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

        String[] p = date.split("-");                      // découpe année, mois, jour

        return p.length == 3 ? p[2] + "/" + p[1] + "/" + p[0] : date;
    }

    // Convertir JJ/MM/AAAA (affichage) en AAAA-MM-JJ (SQLite)
    public static String versSQLite(String date) {

        if (date == null) {
            return "";
        }

        String[] p = date.split("/");                      // découpe jour, mois, année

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

        Calendar c = Calendar.getInstance();               // date d'aujourd'hui par défaut

        String[] p = champ.getText().toString().split("/");

        if (p.length == 3) {                               // si le champ contient déjà une date, on la reprend
            try {
                c.set(Integer.parseInt(p[2]),
                        Integer.parseInt(p[1]) - 1,
                        Integer.parseInt(p[0]));
            } catch (NumberFormatException e) {
                c = Calendar.getInstance();
            }
        }

        DatePickerDialog dialog = new DatePickerDialog(    // calendrier pour choisir une date
                this,
                (view, annee, mois, jour) -> {             // appelé quand l'utilisateur choisit une date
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
                    dialog.getDatePicker().setMinDate(min.getTime());   // interdit les dates trop anciennes
                }
            } catch (ParseException ignored) {
                // pas de date minimale
            }
        }

        dialog.show();                                     // affiche le calendrier
    }

    // Appelée à la fermeture de l'écran : ferme la base
    @Override
    protected void onDestroy() {

        helper.close();                                    // ferme la connexion SQLite

        super.onDestroy();
    }
}
