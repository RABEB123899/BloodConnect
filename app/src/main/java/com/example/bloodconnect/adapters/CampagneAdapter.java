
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

// Adapter de la liste des campagnes du centre : une ligne par campagne avec boutons Modifier et Supprimer.
// Utilisé par l'Agent dans CampagneActivity.
public class CampagneAdapter extends BaseAdapter {      // hérite de BaseAdapter : classe Android de base pour les adapters de ListView

    private final Context context;                      // écran qui utilise l'adapter
    private final ArrayList<Campagne> campagnes;        // données à afficher
    private final OnCampagneAction listener;            // reçoit les clics (implémenté par CampagneActivity)

    // Interface pour les boutons Modifier et Supprimer

    public interface OnCampagneAction {                 // interface : l'écran doit écrire ces deux méthodes

        void onModifier(Campagne campagne);

        void onSupprimer(Campagne campagne);
    }

    // Constructeur

    public CampagneAdapter(                             // reçoit les données et le listener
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

        if (convertView == null) {                      // pas de vue à réutiliser : on en crée une

            convertView = LayoutInflater                // LayoutInflater transforme un fichier XML en vue
                    .from(context)
                    .inflate(
                            R.layout.item_campagne,     // XML d'une ligne
                            parent,
                            false
                    );
        }

        Campagne campagne = campagnes.get(position);    // campagne de cette ligne

        // Récupérer les composants XML

        TextView titre = convertView.findViewById(      // récupère les textes de la ligne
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

        titre.setText(campagne.getTitre());             // affiche les données lues dans SQLite

        date.setText(
                formaterDate(campagne.getDate())
        );

        lieu.setText(campagne.getLieu());

        description.setText(campagne.getDescription());

        statut.setText(                                 // statut traduit
                context.getString(
                        R.string.gestion_statut,
                        com.example.bloodconnect.ui.Traduction.libelle(context, campagne.getStatut()))
        );

        // Modifier la couleur selon le statut

        if ("Active".equals(campagne.getStatut())) {    // badge vert

            Badge.succes(statut);

        } else if ("Planifiée".equals(
                campagne.getStatut())) {

            Badge.attente(statut);                      // badge orange : Planifiée

        } else if ("Annulée".equals(
                campagne.getStatut())) {

            Badge.danger(statut);                       // badge rouge : Annulée

        } else {

            Badge.neutre(statut);                       // badge gris : Terminée
        }

        // Bouton Modifier

        convertView.findViewById(                       // bouton Modifier de la ligne
                        R.id.btnModifierCampagne)
                .setOnClickListener(v ->                // clic : prévient CampagneActivity via le listener
                        listener.onModifier(campagne)
                );

        // Bouton Supprimer

        convertView.findViewById(                       // bouton Supprimer de la ligne
                        R.id.btnSupprimerCampagne)
                .setOnClickListener(v ->
                        listener.onSupprimer(campagne)
                );

        return convertView;                             // renvoie la ligne prête à afficher
    }

    // Transformer yyyy-MM-dd en dd/MM/yyyy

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
