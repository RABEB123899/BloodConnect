package com.example.bloodconnect;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.bloodconnect.activities.CentreLoginActivity;

// Écran de redirection (déclaré dans AndroidManifest.xml ; l'écran de lancement est AccueilActivity).
// Il ne s'affiche pas : il redirige tout de suite vers l'écran de connexion.
public class MainActivity extends AppCompatActivity {   // hérite d'AppCompatActivity : c'est un écran Android

    // Appelée au lancement : ouvre l'écran de connexion puis se ferme
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);             // exécute d'abord le code d'Android

        Intent intent = new Intent(                     // Intent = demande d'ouvrir un autre écran
                MainActivity.this,                      // écran de départ
                CentreLoginActivity.class               // écran d'arrivée : la connexion
        );

        startActivity(intent);                          // ouvre l'écran de connexion

        finish();                                       // ferme MainActivity : le bouton Retour ne revient pas ici
    }
}