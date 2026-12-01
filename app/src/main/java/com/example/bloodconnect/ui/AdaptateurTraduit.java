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
public class AdaptateurTraduit extends ArrayAdapter<String> {

    public AdaptateurTraduit(Context context, String[] valeurs) {
        super(context, R.layout.bc_spinner_item, valeurs);
        setDropDownViewResource(R.layout.bc_spinner_dropdown_item);
    }

    public AdaptateurTraduit(Context context, List<String> valeurs) {
        super(context, R.layout.bc_spinner_item, valeurs);
        setDropDownViewResource(R.layout.bc_spinner_dropdown_item);
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        return traduire(super.getView(position, convertView, parent), position);
    }

    @Override
    public View getDropDownView(int position, View convertView, ViewGroup parent) {
        return traduire(super.getDropDownView(position, convertView, parent), position);
    }

    private View traduire(View vue, int position) {
        if (vue instanceof TextView) {
            ((TextView) vue).setText(Traduction.libelle(getContext(), getItem(position)));
        }
        return vue;
    }
}
