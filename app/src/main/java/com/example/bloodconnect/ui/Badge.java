package com.example.bloodconnect.ui;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.bloodconnect.R;

// Présentation uniquement : transforme un TextView de statut en badge coloré
// (fond clair arrondi + texte de la couleur du statut). Aucune logique métier.
public final class Badge {

    private Badge() {
    }

    public static void succes(TextView vue) {
        appliquer(vue, ContextCompat.getColor(vue.getContext(), R.color.bc_succes));
    }

    public static void attente(TextView vue) {
        appliquer(vue, ContextCompat.getColor(vue.getContext(), R.color.bc_attente));
    }

    public static void danger(TextView vue) {
        appliquer(vue, ContextCompat.getColor(vue.getContext(), R.color.bc_rouge));
    }

    public static void neutre(TextView vue) {
        appliquer(vue, ContextCompat.getColor(vue.getContext(), R.color.bc_neutre));
    }

    public static void info(TextView vue) {
        appliquer(vue, ContextCompat.getColor(vue.getContext(), R.color.bc_info));
    }

    // Badge d'une couleur quelconque
    public static void appliquer(TextView vue, int couleur) {

        float densite = vue.getResources().getDisplayMetrics().density;

        GradientDrawable fond = new GradientDrawable();
        fond.setCornerRadius(50 * densite);
        fond.setColor(Color.argb(30, Color.red(couleur), Color.green(couleur), Color.blue(couleur)));

        vue.setBackground(fond);
        vue.setTextColor(couleur);
        androidx.core.widget.TextViewCompat.setCompoundDrawableTintList(
                vue, android.content.res.ColorStateList.valueOf(couleur));

        int h = Math.round(10 * densite);
        int v = Math.round(4 * densite);
        vue.setPadding(h, v, h, v);
    }
}
