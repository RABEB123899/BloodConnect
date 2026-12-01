package com.example.bloodconnect.adapters;


import com.example.bloodconnect.ui.Badge;
import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import com.example.bloodconnect.Inscription;
import com.example.bloodconnect.R;
import com.example.bloodconnect.database.InscriptionDB;

import java.util.ArrayList;

public class InscriptionAdapter extends BaseAdapter {

    private final Context context;
    private final ArrayList<Inscription> inscriptions;
    private final OnInscriptionAction listener;

    // Interface pour les boutons Confirmer et Annuler

    public interface OnInscriptionAction {

        void onConfirmer(Inscription inscription);

        void onAnnuler(Inscription inscription);
    }

    public InscriptionAdapter(
            Context context,
            ArrayList<Inscription> inscriptions,
            OnInscriptionAction listener) {

        this.context = context;
        this.inscriptions = inscriptions;
        this.listener = listener;
    }

    @Override
    public int getCount() {

        return inscriptions.size();
    }

    @Override
    public Object getItem(int position) {

        return inscriptions.get(position);
    }

    @Override
    public long getItemId(int position) {

        return inscriptions.get(position).getId();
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
                            R.layout.item_inscription,
                            parent,
                            false
                    );
        }

        Inscription inscription = inscriptions.get(position);

        TextView nom = convertView.findViewById(
                R.id.itemNomDonneur);

        TextView contact = convertView.findViewById(
                R.id.itemContact);

        TextView campagne = convertView.findViewById(
                R.id.itemCampagne);

        TextView date = convertView.findViewById(
                R.id.itemDateInscription);

        TextView statut = convertView.findViewById(
                R.id.itemStatutInscription);

        nom.setText(inscription.getNomDonneur());

        contact.setText(formaterContact(inscription));

        campagne.setText(inscription.getTitreCampagne());

        date.setText(
                formaterDate(inscription.getDateInscription())
        );

        statut.setText(
                context.getString(
                        R.string.gestion_statut,
                        com.example.bloodconnect.ui.Traduction.libelle(context, inscription.getStatut()))
        );

        // Couleur et boutons selon le statut

        View btnConfirmer = convertView.findViewById(
                R.id.btnConfirmerInscription);

        View btnAnnuler = convertView.findViewById(
                R.id.btnAnnulerInscription);

        if (InscriptionDB.STATUT_CONFIRME.equals(
                inscription.getStatut())) {

            Badge.succes(statut);

        } else if (InscriptionDB.STATUT_ANNULE.equals(
                inscription.getStatut())) {

            Badge.danger(statut);

        } else {

            Badge.attente(statut);
        }

        btnConfirmer.setVisibility(
                InscriptionDB.STATUT_CONFIRME.equals(
                        inscription.getStatut())
                        ? View.GONE : View.VISIBLE);

        btnAnnuler.setVisibility(
                InscriptionDB.STATUT_ANNULE.equals(
                        inscription.getStatut())
                        ? View.GONE : View.VISIBLE);

        btnConfirmer.setOnClickListener(v ->
                listener.onConfirmer(inscription));

        btnAnnuler.setOnClickListener(v ->
                listener.onAnnuler(inscription));

        return convertView;
    }

    private String formaterContact(Inscription inscription) {

        String email = inscription.getEmailDonneur();

        String tel = inscription.getTelephoneDonneur();

        if (tel == null || tel.isEmpty()) {

            return email == null ? "" : email;
        }

        if (email == null || email.isEmpty()) {

            return tel;
        }

        return email + " · " + tel;
    }

    // Transformer yyyy-MM-dd en dd/MM/yyyy

    private String formaterDate(String date) {

        if (date == null) {

            return "";
        }

        // Garder seulement la partie date si une heure est présente
        String jour = date.length() >= 10
                ? date.substring(0, 10) : date;

        String[] parties = jour.split("-");

        if (parties.length == 3) {

            return parties[2] + "/" +
                    parties[1] + "/" +
                    parties[0];
        }

        return date;
    }
}
