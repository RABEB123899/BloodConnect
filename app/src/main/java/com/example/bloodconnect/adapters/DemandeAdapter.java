package com.example.bloodconnect.adapters;


import com.example.bloodconnect.ui.Badge;
import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import com.example.bloodconnect.Demande;
import com.example.bloodconnect.R;
import com.example.bloodconnect.activities.BaseActivity;

import java.util.ArrayList;

// Adaptateur des demandes de sang.
// listener == null : affichage en lecture seule (besoins en sang des donneurs)
public class DemandeAdapter extends BaseAdapter {

    private final Context context;
    private final ArrayList<Demande> demandes;
    private final OnDemandeAction listener;

    // Actions possibles sur une demande
    public interface OnDemandeAction {

        void onModifier(Demande demande);

        void onAnnuler(Demande demande);
    }

    public DemandeAdapter(Context context,
                          ArrayList<Demande> demandes,
                          OnDemandeAction listener) {

        this.context = context;
        this.demandes = demandes;
        this.listener = listener;
    }

    @Override
    public int getCount() {
        return demandes.size();
    }

    @Override
    public Object getItem(int position) {
        return demandes.get(position);
    }

    @Override
    public long getItemId(int position) {
        return demandes.get(position).getId();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {

        if (convertView == null) {
            convertView = LayoutInflater.from(context)
                    .inflate(R.layout.item_demande, parent, false);
        }

        Demande d = demandes.get(position);

        ((TextView) convertView.findViewById(R.id.itemGroupe))
                .setText(d.getGroupeSanguin());

        ((TextView) convertView.findViewById(R.id.itemQuantite))
                .setText(context.getString(R.string.demande_quantite_urgence,
                        d.getQuantite(), com.example.bloodconnect.ui.Traduction.libelle(context, d.getUrgence())));

        ((TextView) convertView.findViewById(R.id.itemEtablissement))
                .setText(d.getEtablissement());

        ((TextView) convertView.findViewById(R.id.itemDates))
                .setText(context.getString(R.string.demande_dates,
                        BaseActivity.versAffichage(d.getDateDemande()),
                        BaseActivity.versAffichage(d.getDateLimite())));

        // Nom du demandeur : seulement en lecture seule
        TextView demandeur = convertView.findViewById(R.id.itemDemandeur);

        if (listener == null && d.getNomDemandeur() != null) {
            demandeur.setVisibility(View.VISIBLE);
            demandeur.setText(d.getNomDemandeur());
        } else {
            demandeur.setVisibility(View.GONE);
        }

        // Statut coloré
        TextView statut = convertView.findViewById(R.id.itemStatutDemande);

        statut.setText(context.getString(R.string.gestion_statut, com.example.bloodconnect.ui.Traduction.libelle(context, d.getStatut())));
        Badge.appliquer(statut, couleurStatut(d.getStatut()));

        // Niveau d'urgence : badge coloré (Normale / Urgente / Critique)
        TextView urgence = convertView.findViewById(R.id.itemUrgenceDemande);
        urgence.setText(com.example.bloodconnect.ui.Traduction.libelle(context, d.getUrgence()));
        Badge.appliquer(urgence, couleurUrgence(d.getUrgence()));

        // Description
        TextView description =
                convertView.findViewById(R.id.itemDescriptionDemande);

        String desc = d.getDescription();

        description.setText(desc);
        description.setVisibility(desc == null || desc.isEmpty()
                ? View.GONE : View.VISIBLE);

        // Boutons Modifier / Annuler : demandes en attente uniquement
        View actions = convertView.findViewById(R.id.zoneActionsDemande);

        if (listener != null && d.estModifiable()) {

            actions.setVisibility(View.VISIBLE);

            convertView.findViewById(R.id.btnModifierItemDemande)
                    .setOnClickListener(v -> listener.onModifier(d));

            convertView.findViewById(R.id.btnAnnulerItemDemande)
                    .setOnClickListener(v -> listener.onAnnuler(d));

        } else {

            actions.setVisibility(View.GONE);
        }

        return convertView;
    }

    // Couleur associée à chaque niveau d'urgence (présentation)
    public static int couleurUrgence(String urgence) {

        if ("Critique".equals(urgence)) {
            return Color.parseColor("#B00020");
        }

        if ("Urgente".equals(urgence)) {
            return Color.parseColor("#D97706");
        }

        return Color.parseColor("#2563EB");
    }

    // Couleur associée à chaque statut (charte BloodConnect)
    public static int couleurStatut(String statut) {

        if (Demande.STATUT_ACCEPTEE.equals(statut)) {
            return Color.parseColor("#16935A");
        }

        if (Demande.STATUT_EN_ATTENTE.equals(statut)) {
            return Color.parseColor("#D97706");
        }

        if (Demande.STATUT_REFUSEE.equals(statut)) {
            return Color.parseColor("#D3122F");
        }

        return Color.parseColor("#6B7280");
    }
}
