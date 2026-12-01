package com.example.bloodconnect.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.bloodconnect.R;
import com.example.bloodconnect.ui.Langue;

// Ouvert par AccueilActivity au tout premier lancement : choix de la langue (français par défaut,
// anglais ou arabe), avant la page de bienvenue. Toucher une carte applique la langue
// immédiatement (l'écran se redessine dans cette langue) ; « Continuer » enregistre
// le choix et ouvre la page de bienvenue. Aux lancements suivants, cet écran est sauté.
public class LangueActivity extends AppCompatActivity {

    private static final int[] CARTES = {R.id.carteFrancais, R.id.carteAnglais, R.id.carteArabe};
    private static final int[] COCHES = {R.id.cocheFrancais, R.id.cocheAnglais, R.id.cocheArabe};

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        // Premier lancement : le français est la langue initiale
        Langue.initialiser(this);

        setContentView(R.layout.activity_langue);

        appliquerMargesSysteme();

        for (int i = 0; i < CARTES.length; i++) {
            final String code = Langue.CODES[i];
            findViewById(CARTES[i]).setOnClickListener(v -> Langue.appliquer(this, code));
        }

        findViewById(R.id.btnContinuerLangue).setOnClickListener(v -> {
            Langue.marquerChoisie(this);
            ouvrirAccueil();
        });

        afficherSelection();
    }

    // Carte de la langue courante mise en évidence + coche
    private void afficherSelection() {

        String courante = Langue.courante();

        for (int i = 0; i < CARTES.length; i++) {
            boolean choisie = Langue.CODES[i].equals(courante);
            findViewById(CARTES[i]).setSelected(choisie);
            findViewById(COCHES[i]).setVisibility(choisie ? View.VISIBLE : View.INVISIBLE);
        }
    }

    private void ouvrirAccueil() {

        startActivity(new Intent(this, AccueilActivity.class));
        finish();
    }

    private void appliquerMargesSysteme() {

        View racine = findViewById(R.id.langueRacine);

        WindowCompat.getInsetsController(getWindow(), racine)
                .setAppearanceLightStatusBars(true);

        ViewCompat.setOnApplyWindowInsetsListener(racine, (v, fenetre) -> {
            Insets barres = fenetre.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(barres.left, barres.top, barres.right, barres.bottom);
            return WindowInsetsCompat.CONSUMED;
        });
    }
}
