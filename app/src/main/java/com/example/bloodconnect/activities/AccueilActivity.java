package com.example.bloodconnect.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.bloodconnect.R;

// Page de bienvenue : premier écran de l'application, avant l'authentification.
// « Se connecter » -> CentreLoginActivity ; « Créer un compte » -> CreerCompteActivity.
// Cette page reste dans la pile : le bouton Retour depuis la connexion y revient
// (depuis la création de compte : connexion, puis accueil) ; Retour depuis
// l'accueil quitte l'application.
// Acteur : tout utilisateur. C'est l'écran de lancement (LAUNCHER dans AndroidManifest.xml).
public class AccueilActivity extends AppCompatActivity {   // pas BaseActivity : personne n'est encore connecté

    // Animation d'apparition : durée, décalage entre les blocs, glissement vertical
    private static final long DUREE_MS = 520;           // durée de l'animation en millisecondes
    private static final long DECALAGE_MS = 90;
    private static final float GLISSEMENT_DP = 18;

    // Appelée au lancement : choix de la langue si besoin, puis affichage de l'accueil
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);             // exécute d'abord le code d'Android

        // Tout premier lancement : choisir la langue avant la page de bienvenue
        if (!com.example.bloodconnect.ui.Langue.estChoisie(this)) {   // lit les SharedPreferences : langue déjà choisie ?
            startActivity(new Intent(this, LangueActivity.class));   // sinon on ouvre l'écran de choix de langue
            finish();                                   // et on ferme l'accueil
            return;
        }

        // Français par défaut / restauration du dernier choix si nécessaire
        com.example.bloodconnect.ui.Langue.initialiser(this);

        setContentView(R.layout.activity_accueil);      // affiche le fichier XML de l'écran

        appliquerMargesSysteme();

        mettreEnValeurTitre();

        // Bouton de langue : abréviation de la langue courante, choix en un toucher
        TextView btnLangue = findViewById(R.id.btnLangueAccueil);   // récupère le bouton de langue
        btnLangue.setText(com.example.bloodconnect.ui.Langue.abreviation(this));   // affiche FR, EN ou ع
        btnLangue.setOnClickListener(v ->               // clic : boîte de choix de la langue
                com.example.bloodconnect.ui.Langue.afficherChoix(this));

        findViewById(R.id.btnAccueilConnexion).setOnClickListener(v ->   // bouton Se connecter
                startActivity(new Intent(this, CentreLoginActivity.class)));   // ouvre l'écran de connexion

        // La connexion est placée sous la création de compte (comme avant) :
        // après « compte créé » ou « Déjà un compte ? », CreerCompteActivity se
        // ferme et l'utilisateur arrive sur l'écran de connexion.
        findViewById(R.id.btnAccueilCreerCompte).setOnClickListener(v ->   // bouton Créer un compte
                startActivities(new Intent[]{           // ouvre deux écrans d'un coup : connexion puis création de compte par-dessus
                        new Intent(this, CentreLoginActivity.class),
                        new Intent(this, CreerCompteActivity.class)
                }));

        // Animation uniquement à la première ouverture (pas après une rotation)
        if (savedInstanceState == null) {               // null = vraie première ouverture
            animerApparition();                         // lance l'animation
        }
    }

    // Affichage bord à bord (Android 15+) : le contenu évite la barre d'état
    // et la barre de navigation ; icônes de la barre d'état sombres sur fond blanc.
    private void appliquerMargesSysteme() {

        View racine = findViewById(R.id.accueilRacine);   // vue racine du XML

        // Le bandeau rouge passe sous la barre d'état : icônes claires
        View bandeau = findViewById(R.id.heroAccueil);   // bandeau rouge du haut
        int hautBandeau = bandeau.getPaddingTop();

        WindowCompat.getInsetsController(getWindow(), racine)
                .setAppearanceLightStatusBars(false);
        WindowCompat.getInsetsController(getWindow(), racine)
                .setAppearanceLightNavigationBars(true);

        ViewCompat.setOnApplyWindowInsetsListener(racine, (v, fenetre) -> {   // appelé quand Android donne la taille des barres système
            Insets barres = fenetre.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(barres.left, 0, barres.right, barres.bottom);   // marges gauche, droite et bas
            bandeau.setPadding(bandeau.getPaddingLeft(), hautBandeau + barres.top,   // le bandeau descend sous la barre d'état
                    bandeau.getPaddingRight(), bandeau.getPaddingBottom());
            return WindowInsetsCompat.CONSUMED;
        });
    }

    // « une nouvelle vie » en rouge dans le titre
    private void mettreEnValeurTitre() {

        TextView titre = findViewById(R.id.txtTitreAccueil);

        String texte = getString(R.string.accueil_titre);   // texte du titre (dans la langue choisie)
        String accent = getString(R.string.accueil_titre_accent);   // partie à colorer en rouge
        int debut = texte.indexOf(accent);              // position de cette partie dans le titre

        if (debut < 0) {
            return;
        }

        SpannableString s = new SpannableString(texte);   // texte qui peut avoir plusieurs styles
        s.setSpan(new ForegroundColorSpan(ContextCompat.getColor(this, R.color.accueil_rouge)),   // colore seulement la partie choisie
                debut, debut + accent.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        titre.setText(s);                               // affiche le titre
    }

    // Apparition en cascade : fondu + léger glissement vers le haut
    private void animerApparition() {

        int[] blocs = {                                 // blocs du XML à animer, dans l'ordre
                R.id.blocEnteteAccueil,
                R.id.imgIllustrationAccueil,
                R.id.txtTitreAccueil,
                R.id.txtDescriptionAccueil,
                R.id.blocCartesAccueil,
                R.id.blocBoutonsAccueil
        };

        float glissement = GLISSEMENT_DP * getResources().getDisplayMetrics().density;   // convertit les dp en pixels
        DecelerateInterpolator douceur = new DecelerateInterpolator(1.6f);

        for (int i = 0; i < blocs.length; i++) {

            View v = findViewById(blocs[i]);            // bloc à animer

            v.setAlpha(0f);                             // départ : invisible
            v.setTranslationY(glissement);              // départ : un peu plus bas

            if (blocs[i] == R.id.imgIllustrationAccueil) {
                v.setScaleX(0.94f);
                v.setScaleY(0.94f);
            }

            v.animate()                                 // lance l'animation vers l'état normal
                    .alpha(1f)
                    .translationY(0f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setStartDelay(80 + i * DECALAGE_MS)   // chaque bloc démarre un peu après le précédent
                    .setDuration(DUREE_MS)
                    .setInterpolator(douceur)
                    .start();
        }
    }
}
