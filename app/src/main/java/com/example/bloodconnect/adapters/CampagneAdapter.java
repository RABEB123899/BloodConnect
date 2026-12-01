
package com.example.bloodconnect.adapters;


import com.example.bloodconnect.ui.Badge;
import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import com.example.bloodconnect.Campagne;
import com.example.bloodconnect.R;

import java.util.ArrayList;

public class CampagneAdapter extends BaseAdapter {

    private final Context context;
    private final ArrayList<Campagne> campagnes;
    private final OnCampagneAction listener;

    // Interface pour les boutons Modifier et Supprimer

    public interface OnCampagneAction {

        void onModifier(Campagne campagne);

        void onSupprimer(Campagne campagne);
    }

    // Constructeur

    public CampagneAdapter(
            Context context,
            ArrayList<Campagne> campagnes,
            OnCampagneAction listener) {

        this.context = context;
        this.campagnes = campagnes;
        this.listener = listener;
    }

    // Nombre de campagnes

    @Override
    public int getCount() {

        return campagnes.size();
    }

    // Récupérer une campagne

    @Override
    public Object getItem(int position) {

        return campagnes.get(position);
    }

    // Récupérer l'identifiant

    @Override
    public long getItemId(int position) {

        return campagnes.get(position).getId();
    }

    // Afficher chaque campagne

    @Override
    public View getView(
            int position,
            View convertView,
            ViewGroup parent) {

        if (convertView == null) {

            convertView = LayoutInflater
                    .from(context)
                    .inflate(
                            R.layout.item_campagne,
                            parent,
                            false
                    );
        }

        Campagne campagne = campagnes.get(position);

        // Récupérer les composants XML

        TextView titre = convertView.findViewById(
                R.id.itemTitre);

        TextView date = convertView.findViewById(
                R.id.itemDate);

        TextView lieu = convertView.findViewById(
                R.id.itemLieu);

        TextView statut = convertView.findViewById(
                R.id.itemStatut);

        TextView description = convertView.findViewById(
                R.id.itemDescription);

        // Afficher les informations de SQLite

        titre.setText(campagne.getTitre());

        date.setText(
                formaterDate(campagne.getDate())
        );

        lieu.setText(campagne.getLieu());

        description.setText(campagne.getDescription());

        statut.setText(
                context.getString(
                        R.string.gestion_statut,
                        com.example.bloodconnect.ui.Traduction.libelle(context, campagne.getStatut()))
        );

        // Modifier la couleur selon le statut

        if ("Active".equals(campagne.getStatut())) {

            Badge.succes(statut);

        } else if ("Planifiée".equals(
                campagne.getStatut())) {

            Badge.attente(statut);

        } else if ("Annulée".equals(
                campagne.getStatut())) {

            Badge.danger(statut);

        } else {

            Badge.neutre(statut);
        }

        // Bouton Modifier

        convertView.findViewById(
                        R.id.btnModifierCampagne)
                .setOnClickListener(v ->
                        listener.onModifier(campagne)
                );

        // Bouton Supprimer

        convertView.findViewById(
                        R.id.btnSupprimerCampagne)
                .setOnClickListener(v ->
                        listener.onSupprimer(campagne)
                );

        return convertView;
    }

    // Transformer yyyy-MM-dd en dd/MM/yyyy

    private String formaterDate(String date) {

        if (date == null) {

            return "";
        }

        String[] parties = date.split("-");

        if (parties.length == 3) {

            return parties[2] + "/" +
                    parties[1] + "/" +
                    parties[0];
        }

        return date;
    }
}
