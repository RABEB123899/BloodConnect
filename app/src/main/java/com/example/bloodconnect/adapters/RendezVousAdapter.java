
package com.example.bloodconnect.adapters;


import com.example.bloodconnect.ui.Badge;
import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import com.example.bloodconnect.R;
import com.example.bloodconnect.RendezVous;

import java.util.ArrayList;

public class RendezVousAdapter extends BaseAdapter {

    private final Context context;
    private final ArrayList<RendezVous> liste;
    private final OnRDVAction listener;

    public interface OnRDVAction {

        void onConfirmer(RendezVous rdv);

        void onAnnuler(RendezVous rdv);
    }

    public RendezVousAdapter(
            Context context,
            ArrayList<RendezVous> liste,
            OnRDVAction listener) {

        this.context = context;
        this.liste = liste;
        this.listener = listener;
    }

    @Override
    public int getCount() {

        return liste.size();
    }

    @Override
    public Object getItem(int position) {

        return liste.get(position);
    }

    @Override
    public long getItemId(int position) {

        return liste.get(position).getId();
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
                            R.layout.item_rendez_vous,
                            parent,
                            false
                    );
        }

        RendezVous rdv = liste.get(position);

        TextView nom = convertView.findViewById(
                R.id.itemNomRDV);

        TextView contact = convertView.findViewById(
                R.id.itemContactRDV);

        TextView date = convertView.findViewById(
                R.id.itemDateRDV);

        TextView heure = convertView.findViewById(
                R.id.itemHeureRDV);

        TextView statut = convertView.findViewById(
                R.id.itemStatutRDV);

        View btnConfirmer = convertView.findViewById(
                R.id.btnConfirmerRDV);

        View btnAnnuler = convertView.findViewById(
                R.id.btnAnnulerRDV);

        // Afficher les informations

        nom.setText(rdv.getNomDonneur());

        String email = rdv.getEmail() == null
                ? "" : rdv.getEmail();

        String telephone = rdv.getTelephone() == null
                ? "" : rdv.getTelephone();

        contact.setText(telephone.isEmpty()
                ? email
                : context.getString(R.string.rdv_contact,
                        email, telephone));

        date.setText(formaterDate(rdv.getDate()));

        heure.setText(rdv.getHeure());

        statut.setText(context.getString(
                R.string.gestion_statut, com.example.bloodconnect.ui.Traduction.libelle(context, rdv.getStatut())));

        // Couleur et visibilité des boutons

        if ("Confirmé".equals(rdv.getStatut())) {

            Badge.succes(statut);

            btnConfirmer.setVisibility(View.GONE);

            btnAnnuler.setVisibility(View.VISIBLE);

        } else if ("Annulé".equals(rdv.getStatut())) {

            Badge.danger(statut);

            btnConfirmer.setVisibility(View.GONE);

            btnAnnuler.setVisibility(View.GONE);

        } else if ("En attente".equals(rdv.getStatut())) {

            Badge.attente(statut);

            btnConfirmer.setVisibility(View.VISIBLE);

            btnAnnuler.setVisibility(View.VISIBLE);

        } else {

            Badge.neutre(statut);

            btnConfirmer.setVisibility(View.GONE);

            btnAnnuler.setVisibility(View.GONE);
        }

        // Événements des boutons

        btnConfirmer.setOnClickListener(v ->
                listener.onConfirmer(rdv));

        btnAnnuler.setOnClickListener(v ->
                listener.onAnnuler(rdv));

        return convertView;
    }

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

