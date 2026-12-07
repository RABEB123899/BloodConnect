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
// Utilisé par le Demandeur (DemandeActivity) et par le Donneur (BesoinsSangActivity, lecture seule).
public class DemandeAdapter extends BaseAdapter {       // hérite de BaseAdapter : classe Android de base pour les adapters de ListView

    private final Context context;                      // écran qui utilise l'adapter
    private final ArrayList<Demande> demandes;          // données à afficher
    private final OnDemandeAction listener;             // reçoit les clics (null = lecture seule)

    // Actions possibles sur une demande
    public interface OnDemandeAction {

        void onModifier(Demande demande);

        void onAnnuler(Demande demande);
    }

    // Constructeur : reçoit les données et le listener
    public DemandeAdapter(Context context,
                          ArrayList<Demande> demandes,
                          OnDemandeAction listener) {

        this.context = context;
        this.demandes = demandes;
        this.listener = listener;
    }

    // Nombre de lignes de la liste
    @Override
    public int getCount() {
        return demandes.size();
    }

    // Demande à une position
    @Override
    public Object getItem(int position) {
        return demandes.get(position);
    }

    // Identifiant d'une ligne
    @Override
    public long getItemId(int position) {
        return demandes.get(position).getId();
    }

    // Construit l'affichage d'une ligne (appelée pour chaque demande visible)
    @Override
    public View getView(int position, View convertView, ViewGroup parent) {

        if (convertView == null) {                      // pas de vue à réutiliser : on en crée une
            convertView = LayoutInflater.from(context)   // LayoutInflater transforme le XML item_demande en vue
                    .inflate(R.layout.item_demande, parent, false);
        }

        Demande d = demandes.get(position);             // demande de cette ligne

        ((TextView) convertView.findViewById(R.id.itemGroupe))   // groupe sanguin
                .setText(d.getGroupeSanguin());

        ((TextView) convertView.findViewById(R.id.itemQuantite))   // quantité et urgence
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

        if (listener == null && d.getNomDemandeur() != null) {   // nom visible seulement pour le donneur
            demandeur.setVisibility(View.VISIBLE);
            demandeur.setText(d.getNomDemandeur());
        } else {
            demandeur.setVisibility(View.GONE);
        }

        // Statut coloré
        TextView statut = convertView.findViewById(R.id.itemStatutDemande);

        statut.setText(context.getString(R.string.gestion_statut, com.example.bloodconnect.ui.Traduction.libelle(context, d.getStatut())));
        Badge.appliquer(statut, couleurStatut(d.getStatut()));   // badge coloré selon le statut

        // Niveau d'urgence : badge coloré (Normale / Urgente / Critique)
        TextView urgence = convertView.findViewById(R.id.itemUrgenceDemande);
        urgence.setText(com.example.bloodconnect.ui.Traduction.libelle(context, d.getUrgence()));
        Badge.appliquer(urgence, couleurUrgence(d.getUrgence()));   // badge coloré selon l'urgence

        // Description
        TextView description =
                convertView.findViewById(R.id.itemDescriptionDemande);

        String desc = d.getDescription();

        description.setText(desc);
        description.setVisibility(desc == null || desc.isEmpty()   // cache la description si elle est vide
                ? View.GONE : View.VISIBLE);

        // Boutons Modifier / Annuler : demandes en attente uniquement
        View actions = convertView.findViewById(R.id.zoneActionsDemande);

        if (listener != null && d.estModifiable()) {    // boutons seulement si En attente et pas en lecture seule

            actions.setVisibility(View.VISIBLE);

            convertView.findViewById(R.id.btnModifierItemDemande)   // clic Modifier : prévient l'écran
                    .setOnClickListener(v -> listener.onModifier(d));

            convertView.findViewById(R.id.btnAnnulerItemDemande)   // clic Annuler : prévient l'écran
                    .setOnClickListener(v -> listener.onAnnuler(d));

        } else {

            actions.setVisibility(View.GONE);
        }

        return convertView;                             // renvoie la ligne prête à afficher
    }

    // Couleur associée à chaque niveau d'urgence (présentation)
    public static int couleurUrgence(String urgence) {

        if ("Critique".equals(urgence)) {
            return Color.parseColor("#B00020");         // rouge foncé
        }

        if ("Urgente".equals(urgence)) {
            return Color.parseColor("#D97706");         // orange
        }

        return Color.parseColor("#2563EB");             // bleu : Normale
    }

    // Couleur associée à chaque statut (charte BloodConnect)
    public static int couleurStatut(String statut) {

        if (Demande.STATUT_ACCEPTEE.equals(statut)) {
            return Color.parseColor("#16935A");         // vert : Acceptée
        }

        if (Demande.STATUT_EN_ATTENTE.equals(statut)) {
            return Color.parseColor("#D97706");         // orange : En attente
        }

        if (Demande.STATUT_REFUSEE.equals(statut)) {
            return Color.parseColor("#D3122F");         // rouge : Refusée
        }

        return Color.parseColor("#6B7280");             // gris : Annulée
    }
}
