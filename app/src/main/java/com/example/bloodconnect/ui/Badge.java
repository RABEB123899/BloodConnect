package com.example.bloodconnect.ui;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.bloodconnect.R;

// Présentation uniquement : transforme un TextView de statut en badge coloré
// (fond clair arrondi + texte de la couleur du statut). Aucune logique métier.
// Utilisée par les adapters et les écrans de tous les acteurs (statuts, rôles, urgences).
public final class Badge {

    // Constructeur privé : classe utilitaire
    private Badge() {
    }

    // Badge vert (Actif, Confirmé, Acceptée...)
    public static void succes(TextView vue) {
        appliquer(vue, ContextCompat.getColor(vue.getContext(), R.color.bc_succes));
    }

    // Badge orange (En attente, Planifiée)
    public static void attente(TextView vue) {
        appliquer(vue, ContextCompat.getColor(vue.getContext(), R.color.bc_attente));
    }

    // Badge rouge (Annulé, Refusée)
    public static void danger(TextView vue) {
        appliquer(vue, ContextCompat.getColor(vue.getContext(), R.color.bc_rouge));
    }

    // Badge gris
    public static void neutre(TextView vue) {
        appliquer(vue, ContextCompat.getColor(vue.getContext(), R.color.bc_neutre));
    }

    // Badge bleu (information)
    public static void info(TextView vue) {
        appliquer(vue, ContextCompat.getColor(vue.getContext(), R.color.bc_info));
    }

    // Badge d'une couleur quelconque
    public static void appliquer(TextView vue, int couleur) {

        float densite = vue.getResources().getDisplayMetrics().density;   // densité de l'écran

        GradientDrawable fond = new GradientDrawable();   // fond dessiné en Java
        fond.setCornerRadius(50 * densite);             // coins très arrondis
        fond.setColor(Color.argb(30, Color.red(couleur), Color.green(couleur), Color.blue(couleur)));   // même couleur, très transparente

        vue.setBackground(fond);                        // applique le fond
        vue.setTextColor(couleur);                      // texte de la couleur du statut
        androidx.core.widget.TextViewCompat.setCompoundDrawableTintList(
                vue, android.content.res.ColorStateList.valueOf(couleur));

        int h = Math.round(10 * densite);
        int v = Math.round(4 * densite);
        vue.setPadding(h, v, h, v);                     // marges intérieures
    }
}
