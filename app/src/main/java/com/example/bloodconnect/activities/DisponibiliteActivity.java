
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

public class DisponibiliteActivity extends BaseActivity {

    private SwitchCompat switchDisponibilite;

    private ImageView imgStatut;

    private TextView txtStatut;
    private TextView txtDescription;
    private TextView txtMessage;

    private UserDB userDB;

    private boolean disponibiliteInitiale;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        // Vérifier le rôle du donneur

        if (!allow("Donneur")) {
            return;
        }

        setContentView(R.layout.activity_disponibilite);

        // Initialiser la base de données

        userDB = new UserDB(helper);

        // Récupérer les composants XML

        switchDisponibilite = findViewById(
                R.id.switchDisponibilite);

        imgStatut = findViewById(
                R.id.imgStatutDisponibilite);

        txtStatut = findViewById(
                R.id.txtStatutDisponibilite);

        txtDescription = findViewById(
                R.id.txtDescriptionDisponibilite);

        txtMessage = findViewById(
                R.id.txtMessageDisponibilite);

        // Récupérer la disponibilité depuis SQLite

        try {

            disponibiliteInitiale =
                    userDB.consulterDisponibilite(uid);

        } catch (RuntimeException e) {

            msg(getString(R.string.msg_impossible_de_charger_la_disponibilite));

            finish();

            return;
        }

        switchDisponibilite.setChecked(
                disponibiliteInitiale);

        afficherStatut(disponibiliteInitiale);

        // Changement du Switch

        switchDisponibilite.setOnCheckedChangeListener(
                (buttonView, isChecked) -> {

                    afficherStatut(isChecked);

                    txtMessage.setVisibility(View.GONE);
                }
        );

        // Bouton Enregistrer

        findViewById(R.id.btnEnregistrerDisponibilite)
                .setOnClickListener(v ->
                        enregistrerDisponibilite());

        // Bouton Annuler

        findViewById(R.id.btnAnnulerDisponibilite)
                .setOnClickListener(v -> finish());

        // Bouton Retour

        findViewById(R.id.btnRetourDisponibilite)
                .setOnClickListener(v -> finish());
    }

    // Afficher le statut du donneur

    private void afficherStatut(boolean disponible) {

        if (disponible) {

            txtStatut.setText(R.string.msg_disponible);

            txtStatut.setTextColor(
                    Color.parseColor("#16935A"));

            txtDescription.setText(R.string.msg_je_suis_disponible_pour_donner_mon);

            imgStatut.setImageResource(
                    R.drawable.ic_confirmed);

            imgStatut.setImageTintList(
                    ColorStateList.valueOf(
                            Color.parseColor("#16935A")));

            switchDisponibilite.setTrackTintList(
                    ColorStateList.valueOf(
                            Color.parseColor("#16935A")));

        } else {

            txtStatut.setText(R.string.msg_indisponible);

            txtStatut.setTextColor(
                    Color.parseColor("#6B7280"));

            txtDescription.setText(R.string.msg_je_ne_suis_pas_disponible_actuellement);

            imgStatut.setImageResource(
                    R.drawable.ic_cancel);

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

        boolean disponible =
                switchDisponibilite.isChecked();

        try {

            boolean resultat =
                    userDB.modifierDisponibilite(
                            uid,
                            disponible
                    );

            if (resultat) {

                disponibiliteInitiale = disponible;

                txtMessage.setText(R.string.msg_disponibilite_enregistree_avec_succes);

                txtMessage.setTextColor(
                        Color.parseColor("#16935A"));

                txtMessage.setVisibility(View.VISIBLE);

                msg(getString(R.string.msg_disponibilite_enregistree));

            } else {

                afficherErreur(getString(R.string.msg_impossible_de_modifier_la_disponibilite));
            }

        } catch (RuntimeException e) {

            afficherErreur(getString(R.string.msg_erreur_lors_de_l_enregistrement));
        }
    }

    // Afficher une erreur

    private void afficherErreur(String message) {

        txtMessage.setText(message);

        txtMessage.setTextColor(
                Color.parseColor("#D3122F"));

        txtMessage.setVisibility(View.VISIBLE);
    }
}

