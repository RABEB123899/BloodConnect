package com.example.bloodconnect.ui;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import com.example.bloodconnect.R;

import java.util.List;

// Adapter de Spinner : AFFICHE la traduction de chaque valeur, mais getItem()
// et getSelectedItem() renvoient toujours la valeur interne (française) utilisée
// par la logique métier et enregistrée dans SQLite.
// Utilisé par tous les écrans qui ont un Spinner (filtres, formulaires), pour les 4 acteurs.
public class AdaptateurTraduit extends ArrayAdapter<String> {   // héritage : réutilise l'ArrayAdapter d'Android

    // Constructeur avec un tableau de valeurs
    public AdaptateurTraduit(Context context, String[] valeurs) {
        super(context, R.layout.bc_spinner_item, valeurs);   // appelle le constructeur d'ArrayAdapter avec le XML d'une ligne
        setDropDownViewResource(R.layout.bc_spinner_dropdown_item);   // XML des lignes de la liste ouverte
    }

    // Constructeur avec une liste de valeurs
    public AdaptateurTraduit(Context context, List<String> valeurs) {
        super(context, R.layout.bc_spinner_item, valeurs);
        setDropDownViewResource(R.layout.bc_spinner_dropdown_item);
    }

    // Ligne affichée dans le Spinner fermé
    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        return traduire(super.getView(position, convertView, parent), position);
    }

    // Lignes affichées quand la liste est ouverte
    @Override
    public View getDropDownView(int position, View convertView, ViewGroup parent) {
        return traduire(super.getDropDownView(position, convertView, parent), position);
    }

    // Remplace le texte affiché par sa traduction
    private View traduire(View vue, int position) {
        if (vue instanceof TextView) {
            ((TextView) vue).setText(Traduction.libelle(getContext(), getItem(position)));   // texte traduit, la valeur interne ne change pas
        }
        return vue;
    }
}
