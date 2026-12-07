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
// Acteur : tout utilisateur, avant la connexion.
public class LangueActivity extends AppCompatActivity {   // pas BaseActivity : aucune session n'est encore ouverte

    private static final int[] CARTES = {R.id.carteFrancais, R.id.carteAnglais, R.id.carteArabe};   // ids des 3 cartes du XML (fr, en, ar)
    private static final int[] COCHES = {R.id.cocheFrancais, R.id.cocheAnglais, R.id.cocheArabe};   // ids des 3 coches correspondantes

    // Appelée à l'ouverture : affiche l'écran et prépare les clics sur les langues
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);             // exécute d'abord le code d'Android

        // Premier lancement : le français est la langue initiale
        Langue.initialiser(this);                       // applique le français si aucune langue n'est enregistrée

        setContentView(R.layout.activity_langue);       // affiche le fichier XML de l'écran

        appliquerMargesSysteme();                       // évite les barres système

        for (int i = 0; i < CARTES.length; i++) {       // une boucle pour les 3 cartes
            final String code = Langue.CODES[i];        // code de langue de cette carte (fr, en ou ar-TN)
            findViewById(CARTES[i]).setOnClickListener(v -> Langue.appliquer(this, code));   // clic sur une carte : la langue change tout de suite
        }

        findViewById(R.id.btnContinuerLangue).setOnClickListener(v -> {   // clic sur Continuer
            Langue.marquerChoisie(this);                // SharedPreferences : on retient que la langue est choisie
            ouvrirAccueil();                            // passe à la page de bienvenue
        });

        afficherSelection();                            // coche la langue actuelle
    }

    // Carte de la langue courante mise en évidence + coche
    private void afficherSelection() {

        String courante = Langue.courante();            // langue actuellement appliquée

        for (int i = 0; i < CARTES.length; i++) {
            boolean choisie = Langue.CODES[i].equals(courante);   // vrai pour la carte de la langue actuelle
            findViewById(CARTES[i]).setSelected(choisie);   // met la carte en évidence
            findViewById(COCHES[i]).setVisibility(choisie ? View.VISIBLE : View.INVISIBLE);   // coche visible ou invisible
        }
    }

    // Ouvre la page de bienvenue et ferme cet écran
    private void ouvrirAccueil() {

        startActivity(new Intent(this, AccueilActivity.class));   // Intent vers AccueilActivity
        finish();                                       // ferme l'écran de langue
    }

    // Ajoute des marges pour ne pas passer sous la barre d'état et la barre de navigation
    private void appliquerMargesSysteme() {

        View racine = findViewById(R.id.langueRacine);   // vue racine du XML

        WindowCompat.getInsetsController(getWindow(), racine)
                .setAppearanceLightStatusBars(true);

        ViewCompat.setOnApplyWindowInsetsListener(racine, (v, fenetre) -> {
            Insets barres = fenetre.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            v.setPadding(barres.left, barres.top, barres.right, barres.bottom);   // applique les marges
            return WindowInsetsCompat.CONSUMED;
        });
    }
}
