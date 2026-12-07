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

// Adapter de la liste des inscriptions : nom du donneur, contact, campagne, date, statut et boutons.
// Utilisé par l'Agent dans InscriptionActivity.
public class InscriptionAdapter extends BaseAdapter {   // hérite de BaseAdapter : classe Android de base pour les adapters de ListView

    private final Context context;                      // écran qui utilise l'adapter
    private final ArrayList<Inscription> inscriptions;   // données à afficher
    private final OnInscriptionAction listener;         // reçoit les clics (implémenté par InscriptionActivity)

    // Interface pour les boutons Confirmer et Annuler

    public interface OnInscriptionAction {

        void onConfirmer(Inscription inscription);

        void onAnnuler(Inscription inscription);
    }

    // Constructeur : reçoit les données et le listener
    public InscriptionAdapter(
            Context context,
            ArrayList<Inscription> inscriptions,
            OnInscriptionAction listener) {

        this.context = context;
        this.inscriptions = inscriptions;
        this.listener = listener;
    }

    // Nombre de lignes de la liste
    @Override
    public int getCount() {

        return inscriptions.size();
    }

    // Inscription à une position
    @Override
    public Object getItem(int position) {

        return inscriptions.get(position);
    }

    // Identifiant d'une ligne
    @Override
    public long getItemId(int position) {

        return inscriptions.get(position).getId();
    }

    // Construit l'affichage d'une ligne (appelée pour chaque inscription visible)
    @Override
    public View getView(
            int position,
            View convertView,
            ViewGroup parent) {

        if (convertView == null) {                      // pas de vue à réutiliser : on en crée une

            convertView = LayoutInflater                // LayoutInflater transforme le XML en vue
                    .from(context)
                    .inflate(
                            R.layout.item_inscription,   // XML d'une ligne
                            parent,
                            false
                    );
        }

        Inscription inscription = inscriptions.get(position);   // inscription de cette ligne

        TextView nom = convertView.findViewById(        // récupère les textes de la ligne
                R.id.itemNomDonneur);

        TextView contact = convertView.findViewById(
                R.id.itemContact);

        TextView campagne = convertView.findViewById(
                R.id.itemCampagne);

        TextView date = convertView.findViewById(
                R.id.itemDateInscription);

        TextView statut = convertView.findViewById(
                R.id.itemStatutInscription);

        nom.setText(inscription.getNomDonneur());       // affiche les données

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

        if (InscriptionDB.STATUT_CONFIRME.equals(       // badge vert : Confirmé
                inscription.getStatut())) {

            Badge.succes(statut);

        } else if (InscriptionDB.STATUT_ANNULE.equals(   // badge rouge : Annulé
                inscription.getStatut())) {

            Badge.danger(statut);

        } else {

            Badge.attente(statut);                      // badge orange : En attente
        }

        btnConfirmer.setVisibility(                     // bouton Confirmer caché si déjà confirmé
                InscriptionDB.STATUT_CONFIRME.equals(
                        inscription.getStatut())
                        ? View.GONE : View.VISIBLE);

        btnAnnuler.setVisibility(                       // bouton Annuler caché si déjà annulé
                InscriptionDB.STATUT_ANNULE.equals(
                        inscription.getStatut())
                        ? View.GONE : View.VISIBLE);

        btnConfirmer.setOnClickListener(v ->            // clic : prévient InscriptionActivity via le listener
                listener.onConfirmer(inscription));

        btnAnnuler.setOnClickListener(v ->
                listener.onAnnuler(inscription));

        return convertView;                             // renvoie la ligne prête à afficher
    }

    // Construit le texte du contact : email et/ou téléphone
    private String formaterContact(Inscription inscription) {

        String email = inscription.getEmailDonneur();

        String tel = inscription.getTelephoneDonneur();

        if (tel == null || tel.isEmpty()) {

            return email == null ? "" : email;
        }

        if (email == null || email.isEmpty()) {

            return tel;
        }

        return email + " · " + tel;                     // les deux, séparés par un point
    }

    // Transformer yyyy-MM-dd en dd/MM/yyyy

    private String formaterDate(String date) {

        if (date == null) {

            return "";
        }

        // Garder seulement la partie date si une heure est présente
        String jour = date.length() >= 10               // 10 premiers caractères = AAAA-MM-JJ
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
