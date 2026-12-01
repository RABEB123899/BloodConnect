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
public class AccueilActivity extends AppCompatActivity {

    // Animation d'apparition : durée, décalage entre les blocs, glissement vertical
    private static final long DUREE_MS = 520;
    private static final long DECALAGE_MS = 90;
    private static final float GLISSEMENT_DP = 18;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        // Tout premier lancement : choisir la langue avant la page de bienvenue
        if (!com.example.bloodconnect.ui.Langue.estChoisie(this)) {
            startActivity(new Intent(this, LangueActivity.class));
            finish();
            return;
        }

        // Français par défaut / restauration du dernier choix si nécessaire
        com.example.bloodconnect.ui.Langue.initialiser(this);

        setContentView(R.layout.activity_accueil);

        appliquerMargesSysteme();

        mettreEnValeurTitre();

        // Bouton de langue : abréviation de la langue courante, choix en un toucher
        TextView btnLangue = findViewById(R.id.btnLangueAccueil);
        btnLangue.setText(com.example.bloodconnect.ui.Langue.abreviation(this));
        btnLangue.setOnClickListener(v ->
                com.example.bloodconnect.ui.Langue.afficherChoix(this));

        findViewById(R.id.btnAccueilConnexion).setOnClickListener(v ->
                startActivity(new Intent(this, CentreLoginActivity.class)));

        // La connexion est placée sous la création de compte (comme avant) :
        // après « compte créé » ou « Déjà un compte ? », CreerCompteActivity se
        // ferme et l'utilisateur arrive sur l'écran de connexion.
        findViewById(R.id.btnAccueilCreerCompte).setOnClickListener(v ->
                startActivities(new Intent[]{
                        new Intent(this, CentreLoginActivity.class),
                        new Intent(this, CreerCompteActivity.class)
                }));

        // Animation uniquement à la première ouverture (pas après une rotation)
        if (savedInstanceState == null) {
            animerApparition();
        }
    }

    // Affichage bord à bord (Android 15+) : le contenu évite la barre d'état
    // et la barre de navigation ; icônes de la barre d'état sombres sur fond blanc.
    private void appliquerMargesSysteme() {

        View racine = findViewById(R.id.accueilRacine);

        // Le bandeau rouge passe sous la barre d'état : icônes claires
        View bandeau = findViewById(R.id.heroAccueil);
        int hautBandeau = bandeau.getPaddingTop();

        WindowCompat.getInsetsController(getWindow(), racine)
                .setAppearanceLightStatusBars(false);
        WindowCompat.getInsetsController(getWindow(), racine)
                .setAppearanceLightNavigationBars(true);

        ViewCompat.setOnApplyWindowInsetsListener(racine, (v, fenetre) -> {
            Insets barres = fenetre.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(barres.left, 0, barres.right, barres.bottom);
            bandeau.setPadding(bandeau.getPaddingLeft(), hautBandeau + barres.top,
                    bandeau.getPaddingRight(), bandeau.getPaddingBottom());
            return WindowInsetsCompat.CONSUMED;
        });
    }

    // « une nouvelle vie » en rouge dans le titre
    private void mettreEnValeurTitre() {

        TextView titre = findViewById(R.id.txtTitreAccueil);

        String texte = getString(R.string.accueil_titre);
        String accent = getString(R.string.accueil_titre_accent);
        int debut = texte.indexOf(accent);

        if (debut < 0) {
            return;
        }

        SpannableString s = new SpannableString(texte);
        s.setSpan(new ForegroundColorSpan(ContextCompat.getColor(this, R.color.accueil_rouge)),
                debut, debut + accent.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        titre.setText(s);
    }

    // Apparition en cascade : fondu + léger glissement vers le haut
    private void animerApparition() {

        int[] blocs = {
                R.id.blocEnteteAccueil,
                R.id.imgIllustrationAccueil,
                R.id.txtTitreAccueil,
                R.id.txtDescriptionAccueil,
                R.id.blocCartesAccueil,
                R.id.blocBoutonsAccueil
        };

        float glissement = GLISSEMENT_DP * getResources().getDisplayMetrics().density;
        DecelerateInterpolator douceur = new DecelerateInterpolator(1.6f);

        for (int i = 0; i < blocs.length; i++) {

            View v = findViewById(blocs[i]);

            v.setAlpha(0f);
            v.setTranslationY(glissement);

            if (blocs[i] == R.id.imgIllustrationAccueil) {
                v.setScaleX(0.94f);
                v.setScaleY(0.94f);
            }

            v.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setStartDelay(80 + i * DECALAGE_MS)
                    .setDuration(DUREE_MS)
                    .setInterpolator(douceur)
                    .start();
        }
    }
}
