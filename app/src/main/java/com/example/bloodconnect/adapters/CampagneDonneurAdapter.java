package com.example.bloodconnect.adapters;


import com.example.bloodconnect.ui.Badge;
import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.TextView;

import com.example.bloodconnect.Campagne;
import com.example.bloodconnect.R;
import com.example.bloodconnect.database.InscriptionDB;

import java.util.ArrayList;
import java.util.Map;

public class CampagneDonneurAdapter extends BaseAdapter {

    private final Context context;
    private final ArrayList<Campagne> campagnes;

    // campagne_id -> statut de l'inscription du donneur
    private final Map<Integer, String> mesStatuts;

    private final OnCampagneDonneurAction listener;

    public interface OnCampagneDonneurAction {

        void onInscrire(Campagne campagne);

        void onDesinscrire(Campagne campagne);
    }

    public CampagneDonneurAdapter(
            Context context,
            ArrayList<Campagne> campagnes,
            Map<Integer, String> mesStatuts,
            OnCampagneDonneurAction listener) {

        this.context = context;
        this.campagnes = campagnes;
        this.mesStatuts = mesStatuts;
        this.listener = listener;
    }

    @Override
    public int getCount() {

        return campagnes.size();
    }

    @Override
    public Object getItem(int position) {

        return campagnes.get(position);
    }

    @Override
    public long getItemId(int position) {

        return campagnes.get(position).getId();
    }

    @Override
    public View getView(
            int position,
            View convertView,
            ViewGroup parent) {

        if (convertView == null) {

            convertView = LayoutInflater
                    .from(context)
                    .inflate(
                            R.layout.item_campagne_donneur,
                            parent,
                            false
                    );
        }

        Campagne campagne = campagnes.get(position);

        ((TextView) convertView.findViewById(R.id.itemTitreDonneur))
                .setText(campagne.getTitre());

        ((TextView) convertView.findViewById(R.id.itemCentreDonneur))
                .setText(campagne.getNomCentre());

        ((TextView) convertView.findViewById(R.id.itemDateDonneur))
                .setText(formaterDate(campagne.getDate()));

        ((TextView) convertView.findViewById(R.id.itemLieuDonneur))
                .setText(campagne.getLieu());

        TextView description =
                convertView.findViewById(R.id.itemDescriptionDonneur);

        String desc = campagne.getDescription();

        description.setText(desc);

        description.setVisibility(
                desc == null || desc.isEmpty()
                        ? View.GONE : View.VISIBLE);

        TextView monStatut =
                convertView.findViewById(R.id.itemMonStatut);

        Button bouton =
                convertView.findViewById(R.id.btnInscrireCampagne);

        // Lecture seule (espace Demandeur) : ni statut ni bouton
        if (listener == null) {

            monStatut.setVisibility(View.GONE);

            bouton.setVisibility(View.GONE);

            return convertView;
        }

        String statut = mesStatuts.get(campagne.getId());

        if (statut == null) {

            // Pas encore inscrit

            monStatut.setVisibility(View.GONE);

            bouton.setVisibility(View.VISIBLE);

            bouton.setText(R.string.donneur_inscrire);

            bouton.setBackgroundResource(R.drawable.btnstyle);

            bouton.setTextColor(Color.WHITE);

            bouton.setOnClickListener(v ->
                    listener.onInscrire(campagne));

        } else {

            monStatut.setVisibility(View.VISIBLE);

            monStatut.setText(
                    context.getString(
                            R.string.donneur_mon_statut, com.example.bloodconnect.ui.Traduction.libelle(context, statut)));

            if (InscriptionDB.STATUT_CONFIRME.equals(statut)) {

                Badge.succes(monStatut);

            } else if (InscriptionDB.STATUT_ANNULE.equals(statut)) {

                Badge.danger(monStatut);

            } else {

                Badge.attente(monStatut);
            }

            if (InscriptionDB.STATUT_ANNULE.equals(statut)) {

                // Inscription annulée par le centre
                bouton.setVisibility(View.GONE);

            } else {

                bouton.setVisibility(View.VISIBLE);

                bouton.setText(R.string.donneur_desinscrire);

                bouton.setBackgroundResource(R.drawable.bg_cancel);

                bouton.setTextColor(Color.parseColor("#D3122F"));

                bouton.setOnClickListener(v ->
                        listener.onDesinscrire(campagne));
            }
        }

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
