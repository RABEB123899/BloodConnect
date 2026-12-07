
package com.example.bloodconnect.activities;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.widget.SwitchCompat;

import com.example.bloodconnect.R;
import com.example.bloodconnect.database.UserDB;

// Écran où le Donneur indique s'il est disponible pour donner son sang (interrupteur).
// Acteur : Donneur. La valeur est enregistrée dans la colonne disponibilite de la table user.
public class DisponibiliteActivity extends BaseActivity {   // héritage : session et méthodes communes

    private SwitchCompat switchDisponibilite;           // interrupteur Disponible / Indisponible

    private ImageView imgStatut;

    private TextView txtStatut;
    private TextView txtDescription;
    private TextView txtMessage;

    private UserDB userDB;                              // DAO de la table user

    private boolean disponibiliteInitiale;              // valeur lue dans la base

    // Appelée à l'ouverture : contrôle du rôle, lecture de la disponibilité, boutons
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);             // exécute le onCreate de BaseActivity

        // Vérifier le rôle du donneur

        if (!allow("Donneur")) {                        // contrôle du rôle : seul un Donneur peut ouvrir cet écran
            return;                                     // sinon l'écran est déjà fermé
        }

        setContentView(R.layout.activity_disponibilite);   // affiche le fichier XML de l'écran

        // Initialiser la base de données

        userDB = new UserDB(helper);                    // crée le DAO avec le helper de BaseActivity

        // Récupérer les composants XML

        switchDisponibilite = findViewById(             // récupère l'interrupteur
                R.id.switchDisponibilite);

        imgStatut = findViewById(                       // récupère l'icône
                R.id.imgStatutDisponibilite);

        txtStatut = findViewById(                       // récupère le texte du statut
                R.id.txtStatutDisponibilite);

        txtDescription = findViewById(                  // récupère la description
                R.id.txtDescriptionDisponibilite);

        txtMessage = findViewById(                      // récupère la zone de message
                R.id.txtMessageDisponibilite);

        // Récupérer la disponibilité depuis SQLite

        try {

            disponibiliteInitiale =                     // appel DAO : SELECT disponibilite
                    userDB.consulterDisponibilite(uid);

        } catch (RuntimeException e) {                  // donneur introuvable

            msg(getString(R.string.msg_impossible_de_charger_la_disponibilite));   // Toast d'erreur

            finish();                                   // ferme l'écran

            return;
        }

        switchDisponibilite.setChecked(                 // place l'interrupteur selon la base
                disponibiliteInitiale);

        afficherStatut(disponibiliteInitiale);          // met à jour textes et couleurs

        // Changement du Switch

        switchDisponibilite.setOnCheckedChangeListener(   // appelé à chaque changement de l'interrupteur
                (buttonView, isChecked) -> {

                    afficherStatut(isChecked);          // met à jour l'affichage

                    txtMessage.setVisibility(View.GONE);   // cache l'ancien message
                }
        );

        // Bouton Enregistrer

        findViewById(R.id.btnEnregistrerDisponibilite)   // bouton Enregistrer
                .setOnClickListener(v ->
                        enregistrerDisponibilite());

        // Bouton Annuler

        findViewById(R.id.btnAnnulerDisponibilite)      // bouton Annuler : ferme sans enregistrer
                .setOnClickListener(v -> finish());

        // Bouton Retour

        findViewById(R.id.btnRetourDisponibilite)       // bouton Retour
                .setOnClickListener(v -> finish());
    }

    // Afficher le statut du donneur

    private void afficherStatut(boolean disponible) {

        if (disponible) {

            txtStatut.setText(R.string.msg_disponible);   // texte Disponible

            txtStatut.setTextColor(
                    Color.parseColor("#16935A"));       // vert

            txtDescription.setText(R.string.msg_je_suis_disponible_pour_donner_mon);

            imgStatut.setImageResource(
                    R.drawable.ic_confirmed);           // icône validée

            imgStatut.setImageTintList(
                    ColorStateList.valueOf(
                            Color.parseColor("#16935A")));

            switchDisponibilite.setTrackTintList(
                    ColorStateList.valueOf(
                            Color.parseColor("#16935A")));

        } else {

            txtStatut.setText(R.string.msg_indisponible);

            txtStatut.setTextColor(
                    Color.parseColor("#6B7280"));       // gris

            txtDescription.setText(R.string.msg_je_ne_suis_pas_disponible_actuellement);

            imgStatut.setImageResource(
                    R.drawable.ic_cancel);              // icône annulée

            imgStatut.setImageTintList(
                    ColorStateList.valueOf(
                            Color.parseColor("#6B7280")));

            switchDisponibilite.setTrackTintList(
                    ColorStateList.valueOf(
                            Color.parseColor("#DCD2D5")));
        }
    }

    // Enregistrer la disponibilité dans SQLite

    private void enregistrerDisponibilite() {

        boolean disponible =                            // position de l'interrupteur
                switchDisponibilite.isChecked();

        try {

            boolean resultat =                          // appel DAO : UPDATE de la colonne disponibilite
                    userDB.modifierDisponibilite(
                            uid,
                            disponible
                    );

            if (resultat) {                             // enregistrement réussi

                disponibiliteInitiale = disponible;     // nouvelle valeur de référence

                txtMessage.setText(R.string.msg_disponibilite_enregistree_avec_succes);

                txtMessage.setTextColor(
                        Color.parseColor("#16935A"));

                txtMessage.setVisibility(View.VISIBLE);   // affiche le message de succès

                msg(getString(R.string.msg_disponibilite_enregistree));   // Toast de confirmation

            } else {

                afficherErreur(getString(R.string.msg_impossible_de_modifier_la_disponibilite));   // aucune ligne modifiée
            }

        } catch (RuntimeException e) {

            afficherErreur(getString(R.string.msg_erreur_lors_de_l_enregistrement));   // erreur de la base
        }
    }

    // Afficher une erreur

    private void afficherErreur(String message) {

        txtMessage.setText(message);

        txtMessage.setTextColor(
                Color.parseColor("#D3122F"));           // rouge

        txtMessage.setVisibility(View.VISIBLE);
    }
}

