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

// Adapter : fait le lien entre la liste des campagnes (données) et la ListView (affichage)
// Utilisé par le Donneur (DonneurActivity, avec boutons) et le Demandeur (CampagnesLectureActivity, lecture seule).
public class CampagneDonneurAdapter extends BaseAdapter {   // hérite de BaseAdapter : classe Android de base pour les adapters de ListView

    private final Context context;                 // écran qui utilise l'adapter
    private final ArrayList<Campagne> campagnes;   // données à afficher

    // campagne_id -> statut de l'inscription du donneur
    private final Map<Integer, String> mesStatuts;

    private final OnCampagneDonneurAction listener;   // reçoit les clics des boutons (null = lecture seule)

    // Interface : actions que l'écran doit exécuter quand on clique sur un bouton
    public interface OnCampagneDonneurAction {

        void onInscrire(Campagne campagne);        // clic sur S'inscrire

        void onDesinscrire(Campagne campagne);     // clic sur Se désinscrire
    }

    // Constructeur : reçoit les données et le listener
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

    // Nombre de lignes à afficher dans la liste
    @Override
    public int getCount() {

        return campagnes.size();
    }

    // Campagne affichée à une position donnée
    @Override
    public Object getItem(int position) {

        return campagnes.get(position);
    }

    // Identifiant de la ligne (id de la campagne)
    @Override
    public long getItemId(int position) {

        return campagnes.get(position).getId();
    }

    // Construit l'affichage d'une ligne de la liste (appelée pour chaque campagne visible)
    @Override
    public View getView(
            int position,                          // numéro de la ligne
            View convertView,                      // ancienne vue réutilisable (ou null)
            ViewGroup parent) {                    // la ListView

        if (convertView == null) {                 // pas de vue à réutiliser : on en crée une

            convertView = LayoutInflater           // LayoutInflater transforme un fichier XML en vue
                    .from(context)
                    .inflate(
                            R.layout.item_campagne_donneur,   // XML d'une ligne
                            parent,
                            false
                    );
        }

        Campagne campagne = campagnes.get(position);   // campagne de cette ligne

        ((TextView) convertView.findViewById(R.id.itemTitreDonneur))
                .setText(campagne.getTitre());     // affiche le titre

        ((TextView) convertView.findViewById(R.id.itemCentreDonneur))
                .setText(campagne.getNomCentre()); // affiche le centre

        ((TextView) convertView.findViewById(R.id.itemDateDonneur))
                .setText(formaterDate(campagne.getDate()));   // affiche la date au format JJ/MM/AAAA

        ((TextView) convertView.findViewById(R.id.itemLieuDonneur))
                .setText(campagne.getLieu());      // affiche le lieu

        TextView description =
                convertView.findViewById(R.id.itemDescriptionDonneur);

        String desc = campagne.getDescription();

        description.setText(desc);

        description.setVisibility(
                desc == null || desc.isEmpty()
                        ? View.GONE : View.VISIBLE);   // cache la description si elle est vide

        TextView monStatut =
                convertView.findViewById(R.id.itemMonStatut);   // badge de mon statut

        Button bouton =
                convertView.findViewById(R.id.btnInscrireCampagne);   // bouton S'inscrire / Se désinscrire

        // Lecture seule (espace Demandeur) : ni statut ni bouton
        if (listener == null) {

            monStatut.setVisibility(View.GONE);

            bouton.setVisibility(View.GONE);

            return convertView;
        }

        String statut = mesStatuts.get(campagne.getId());   // mon statut pour cette campagne (null si pas inscrit)

        if (statut == null) {

            // Pas encore inscrit

            monStatut.setVisibility(View.GONE);

            bouton.setVisibility(View.VISIBLE);

            bouton.setText(R.string.donneur_inscrire);   // texte S'inscrire

            bouton.setBackgroundResource(R.drawable.btnstyle);   // fond rouge

            bouton.setTextColor(Color.WHITE);

            bouton.setOnClickListener(v ->
                    listener.onInscrire(campagne));   // clic : prévient l'écran DonneurActivity

        } else {

            monStatut.setVisibility(View.VISIBLE);

            monStatut.setText(
                    context.getString(
                            R.string.donneur_mon_statut, com.example.bloodconnect.ui.Traduction.libelle(context, statut)));   // statut traduit

            if (InscriptionDB.STATUT_CONFIRME.equals(statut)) {

                Badge.succes(monStatut);           // badge vert : confirmé

            } else if (InscriptionDB.STATUT_ANNULE.equals(statut)) {

                Badge.danger(monStatut);           // badge rouge : annulé

            } else {

                Badge.attente(monStatut);          // badge orange : en attente
            }

            if (InscriptionDB.STATUT_ANNULE.equals(statut)) {

                // Inscription annulée par le centre
                bouton.setVisibility(View.GONE);

            } else {

                bouton.setVisibility(View.VISIBLE);

                bouton.setText(R.string.donneur_desinscrire);   // texte Se désinscrire

                bouton.setBackgroundResource(R.drawable.bg_cancel);

                bouton.setTextColor(Color.parseColor("#D3122F"));   // texte rouge

                bouton.setOnClickListener(v ->
                        listener.onDesinscrire(campagne));   // clic : prévient l'écran DonneurActivity
            }
        }

        return convertView;                        // renvoie la ligne prête à afficher
    }

    // Transformer yyyy-MM-dd en dd/MM/yyyy

    private String formaterDate(String date) {

        if (date == null) {

            return "";
        }

        String[] parties = date.split("-");        // découpe année, mois, jour

        if (parties.length == 3) {

            return parties[2] + "/" +
                    parties[1] + "/" +
                    parties[0];
        }

        return date;
    }
}
