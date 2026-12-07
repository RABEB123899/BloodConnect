package com.example.bloodconnect.adapters;


import com.example.bloodconnect.ui.Badge;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import com.example.bloodconnect.R;
import com.example.bloodconnect.User;

import java.util.ArrayList;

// Adaptateur de la liste des utilisateurs (espace Administrateur)
// Une ligne par compte : nom, contact, rôle, statut, boutons Modifier et Désactiver / Réactiver.
// Utilisé par l'Administrateur dans UtilisateurActivity.
public class UtilisateurAdapter extends BaseAdapter {   // hérite de BaseAdapter : classe Android de base pour les adapters de ListView

    private final Context context;                      // écran qui utilise l'adapter
    private final ArrayList<User> utilisateurs;         // données à afficher
    private final OnUtilisateurAction listener;         // reçoit les clics (implémenté par UtilisateurActivity)

    // Interface : actions que l'écran doit écrire pour les boutons
    public interface OnUtilisateurAction {

        void onModifier(User user);

        // Désactiver un compte actif ou réactiver un compte désactivé
        void onChangerStatut(User user);
    }

    // Constructeur : reçoit les données et le listener
    public UtilisateurAdapter(Context context,
                              ArrayList<User> utilisateurs,
                              OnUtilisateurAction listener) {

        this.context = context;
        this.utilisateurs = utilisateurs;
        this.listener = listener;
    }

    // Nombre de lignes de la liste
    @Override
    public int getCount() {
        return utilisateurs.size();
    }

    // Utilisateur à une position
    @Override
    public Object getItem(int position) {
        return utilisateurs.get(position);
    }

    // Identifiant d'une ligne
    @Override
    public long getItemId(int position) {
        return utilisateurs.get(position).getId();
    }

    // Construit l'affichage d'une ligne (appelée pour chaque utilisateur visible)
    @Override
    public View getView(int position, View convertView, ViewGroup parent) {

        if (convertView == null) {                      // pas de vue à réutiliser : on en crée une
            convertView = LayoutInflater.from(context)   // LayoutInflater transforme le XML item_utilisateur en vue
                    .inflate(R.layout.item_utilisateur, parent, false);
        }

        User u = utilisateurs.get(position);            // utilisateur de cette ligne

        ((TextView) convertView.findViewById(R.id.itemNomUser)).setText(u.getNom());   // affiche le nom

        String tel = u.getTelephone() == null || u.getTelephone().isEmpty()   // tiret si pas de téléphone
                ? "-" : u.getTelephone();

        ((TextView) convertView.findViewById(R.id.itemEmailUser))
                .setText(context.getString(R.string.rdv_contact, u.getEmail(), tel));

        TextView role = convertView.findViewById(R.id.itemRoleUser);
        role.setText(com.example.bloodconnect.ui.Traduction.libelle(context, u.getRole()));   // rôle traduit

        // Badge du rôle (une couleur par acteur)
        Badge.appliquer(role, couleurRole(u.getRole()));

        // Icône selon le rôle
        ImageView icone = convertView.findViewById(R.id.itemIconeUser);
        icone.setImageResource(iconeRole(u.getRole()));

        // Statut et bouton Désactiver / Réactiver
        TextView statut = convertView.findViewById(R.id.itemStatutUser);
        TextView txtBouton = convertView.findViewById(R.id.txtBtnStatutUser);
        ImageView imgBouton = convertView.findViewById(R.id.imgStatutUser);

        statut.setText(context.getString(R.string.gestion_statut, com.example.bloodconnect.ui.Traduction.libelle(context, u.getStatut())));

        if (u.estActif()) {                             // compte actif : bouton Désactiver en rouge

            Badge.succes(statut);
            colorerIcone(icone, couleurRole(u.getRole()));
            txtBouton.setText(R.string.admin_desactiver);
            txtBouton.setTextColor(Color.parseColor("#D3122F"));
            imgBouton.setImageResource(R.drawable.ic_cancel);
            imgBouton.setImageTintList(ColorStateList.valueOf(Color.parseColor("#D3122F")));

        } else {                                        // compte désactivé : bouton Réactiver en vert

            Badge.neutre(statut);
            colorerIcone(icone, Color.parseColor("#A79DA1"));
            txtBouton.setText(R.string.admin_reactiver);
            txtBouton.setTextColor(Color.parseColor("#16935A"));
            imgBouton.setImageResource(R.drawable.ic_confirmed);
            imgBouton.setImageTintList(ColorStateList.valueOf(Color.parseColor("#16935A")));
        }

        convertView.findViewById(R.id.btnModifierUser)   // clic Modifier : prévient l'écran
                .setOnClickListener(v -> listener.onModifier(u));

        convertView.findViewById(R.id.btnStatutUser)    // clic Désactiver / Réactiver : prévient l'écran
                .setOnClickListener(v -> listener.onChangerStatut(u));

        return convertView;                             // renvoie la ligne prête à afficher
    }

    // Choisit l'icône selon le rôle
    private static int iconeRole(String role) {

        if (User.ROLE_AGENT.equals(role)) {
            return R.drawable.ic_centre;
        }

        if (User.ROLE_DEMANDEUR.equals(role)) {
            return R.drawable.ic_hopital;
        }

        if (User.ROLE_ADMIN.equals(role)) {
            return R.drawable.ic_shield;
        }

        return R.drawable.ic_goutte_pleine;             // Donneur : goutte de sang
    }

    // Pastille de l'icône : fond clair + icône de la couleur du rôle (présentation)
    private static void colorerIcone(ImageView icone, int couleur) {

        android.graphics.drawable.GradientDrawable fond =
                new android.graphics.drawable.GradientDrawable();
        fond.setCornerRadius(14 * icone.getResources().getDisplayMetrics().density);
        fond.setColor(Color.argb(30, Color.red(couleur), Color.green(couleur), Color.blue(couleur)));

        icone.setBackground(fond);
        icone.setImageTintList(ColorStateList.valueOf(couleur));
    }

    // Couleur du badge de rôle (présentation)
    private static int couleurRole(String role) {

        if (User.ROLE_AGENT.equals(role)) {
            return Color.parseColor("#16935A");
        }

        if (User.ROLE_DEMANDEUR.equals(role)) {
            return Color.parseColor("#2563EB");
        }

        if (User.ROLE_ADMIN.equals(role)) {
            return Color.parseColor("#7C3AED");
        }

        return Color.parseColor("#D3122F");
    }
}
