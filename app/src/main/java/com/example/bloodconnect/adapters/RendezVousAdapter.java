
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

// Adapter de la liste des rendez-vous : donneur, contact, date, heure, statut et boutons.
// Utilisé par l'Agent dans RendezVousActivity.
public class RendezVousAdapter extends BaseAdapter {    // hérite de BaseAdapter : classe Android de base pour les adapters de ListView

    private final Context context;                      // écran qui utilise l'adapter
    private final ArrayList<RendezVous> liste;          // données à afficher
    private final OnRDVAction listener;                 // reçoit les clics (implémenté par RendezVousActivity)

    // Interface : actions que l'écran doit écrire pour les boutons
    public interface OnRDVAction {

        void onConfirmer(RendezVous rdv);

        void onAnnuler(RendezVous rdv);
    }

    // Constructeur : reçoit les données et le listener
    public RendezVousAdapter(
            Context context,
            ArrayList<RendezVous> liste,
            OnRDVAction listener) {

        this.context = context;
        this.liste = liste;
        this.listener = listener;
    }

    // Nombre de lignes de la liste
    @Override
    public int getCount() {

        return liste.size();
    }

    // Rendez-vous à une position
    @Override
    public Object getItem(int position) {

        return liste.get(position);
    }

    // Identifiant d'une ligne
    @Override
    public long getItemId(int position) {

        return liste.get(position).getId();
    }

    // Construit l'affichage d'une ligne (appelée pour chaque rendez-vous visible)
    @Override
    public View getView(
            int position,
            View convertView,
            ViewGroup parent) {

        if (convertView == null) {                      // pas de vue à réutiliser : on en crée une

            convertView = LayoutInflater                // LayoutInflater transforme le XML en vue
                    .from(context)
                    .inflate(
                            R.layout.item_rendez_vous,   // XML d'une ligne
                            parent,
                            false
                    );
        }

        RendezVous rdv = liste.get(position);           // rendez-vous de cette ligne

        TextView nom = convertView.findViewById(        // récupère les textes et boutons de la ligne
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

        contact.setText(telephone.isEmpty()             // email seul, ou email et téléphone
                ? email
                : context.getString(R.string.rdv_contact,
                        email, telephone));

        date.setText(formaterDate(rdv.getDate()));

        heure.setText(rdv.getHeure());

        statut.setText(context.getString(
                R.string.gestion_statut, com.example.bloodconnect.ui.Traduction.libelle(context, rdv.getStatut())));

        // Couleur et visibilité des boutons

        if ("Confirmé".equals(rdv.getStatut())) {       // confirmé : seul Annuler reste

            Badge.succes(statut);

            btnConfirmer.setVisibility(View.GONE);

            btnAnnuler.setVisibility(View.VISIBLE);

        } else if ("Annulé".equals(rdv.getStatut())) {   // annulé : aucun bouton

            Badge.danger(statut);

            btnConfirmer.setVisibility(View.GONE);

            btnAnnuler.setVisibility(View.GONE);

        } else if ("En attente".equals(rdv.getStatut())) {   // en attente : les deux boutons

            Badge.attente(statut);

            btnConfirmer.setVisibility(View.VISIBLE);

            btnAnnuler.setVisibility(View.VISIBLE);

        } else {

            Badge.neutre(statut);

            btnConfirmer.setVisibility(View.GONE);

            btnAnnuler.setVisibility(View.GONE);
        }

        // Événements des boutons

        btnConfirmer.setOnClickListener(v ->            // clic : prévient RendezVousActivity via le listener
                listener.onConfirmer(rdv));

        btnAnnuler.setOnClickListener(v ->
                listener.onAnnuler(rdv));

        return convertView;                             // renvoie la ligne prête à afficher
    }

    // Transforme AAAA-MM-JJ en JJ/MM/AAAA
    private String formaterDate(String date) {

        if (date == null) {

            return "";
        }

        String[] parties = date.split("-");             // découpe année, mois, jour

        if (parties.length == 3) {

            return parties[2] + "/" +
                    parties[1] + "/" +
                    parties[0];
        }

        return date;
    }
}

