package com.example.bloodconnect.activities;

import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;

import com.example.bloodconnect.R;
import com.example.bloodconnect.User;
import com.example.bloodconnect.database.AdministrateurDB;
import com.example.bloodconnect.ui.Badge;

import java.util.LinkedHashMap;
import java.util.Map;

// Statistiques générales de l'application, présentées en TableLayout
// Acteur : Administrateur. Les tableaux sont construits en Java à partir des comptages SQL.
public class StatistiquesActivity extends BaseActivity {   // héritage : session et méthodes communes

    private AdministrateurDB adminDB;                   // DAO des statistiques

    // Appelée à l'ouverture : contrôle du rôle puis affichage des statistiques
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);             // exécute le onCreate de BaseActivity

        if (!allow(User.ROLE_ADMIN)) {                  // contrôle du rôle : réservé à l'Administrateur
            return;
        }

        setContentView(R.layout.activity_statistiques);   // affiche le fichier XML de l'écran

        adminDB = new AdministrateurDB(helper);         // crée le DAO

        findViewById(R.id.btnRetourStatistiques).setOnClickListener(v -> finish());   // bouton Retour

        afficher();                                     // remplit les tableaux
    }

    // Lit tous les chiffres dans SQLite et construit les tableaux
    private void afficher() {

        // 1. Vue d'ensemble
        Map<String, Long> ensemble = new LinkedHashMap<>();   // libellé -> nombre, dans l'ordre d'ajout
        ensemble.put("Utilisateurs", adminDB.compter("user"));   // appel DAO : COUNT
        ensemble.put("Donneurs", adminDB.compterRole(User.ROLE_DONNEUR));
        ensemble.put("Donneurs disponibles", adminDB.compterDonneursDisponibles());
        ensemble.put("Demandeurs", adminDB.compterRole(User.ROLE_DEMANDEUR));
        ensemble.put("Agents (centres)", adminDB.compterRole(User.ROLE_AGENT));
        ensemble.put("Administrateurs", adminDB.compterRole(User.ROLE_ADMIN));
        ensemble.put("Campagnes", adminDB.compter("campagne"));
        ensemble.put("Demandes de sang", adminDB.compter("demande"));
        ensemble.put("Inscriptions", adminDB.compter("inscription"));
        ensemble.put("Rendez-vous", adminDB.compter("rendez_vous"));

        remplirTable(findViewById(R.id.tableVueEnsemble), ensemble);   // remplit le TableLayout du XML

        // 2. Sections détaillées
        LinearLayout conteneur = findViewById(R.id.conteneurStatistiques);   // conteneur des sections détaillées

        Map<String, Long> comptes = new LinkedHashMap<>();
        comptes.put(User.STATUT_ACTIF, adminDB.compterStatutUtilisateur(User.STATUT_ACTIF));   // comptes actifs
        comptes.put(User.STATUT_DESACTIVE, adminDB.compterStatutUtilisateur(User.STATUT_DESACTIVE));

        ajouterSection(conteneur, getString(R.string.stat_comptes_statut), comptes);
        ajouterSection(conteneur, getString(R.string.stat_demandes_statut), adminDB.repartitionStatuts("demande"));   // GROUP BY statut
        ajouterSection(conteneur, getString(R.string.stat_poches_groupe),
                adminDB.pochesParGroupe());             // SUM des poches par groupe
        ajouterSection(conteneur, getString(R.string.stat_campagnes_statut), adminDB.repartitionStatuts("campagne"));
        ajouterSection(conteneur, getString(R.string.stat_inscriptions_statut), adminDB.repartitionStatuts("inscription"));
        ajouterSection(conteneur, getString(R.string.stat_rdv_statut), adminDB.repartitionStatuts("rendez_vous"));
    }

    // Carte arrondie contenant un titre et un TableLayout
    private void ajouterSection(LinearLayout conteneur, String titre, Map<String, Long> donnees) {

        LinearLayout carte = new LinearLayout(this);    // carte créée en Java
        carte.setOrientation(LinearLayout.VERTICAL);
        carte.setBackgroundResource(R.drawable.bg_dashboard_card);
        carte.setPadding(dp(16), dp(16), dp(16), dp(16));
        carte.setElevation(dp(2));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(12);

        TextView txtTitre = new TextView(this);         // titre de la section
        txtTitre.setText(titre);
        txtTitre.setTextColor(getColor(R.color.bc_texte));
        txtTitre.setTextSize(16);
        txtTitre.setPadding(0, 0, 0, dp(4));
        txtTitre.setTypeface(Typeface.DEFAULT_BOLD);
        carte.addView(txtTitre);                        // ajoute le titre à la carte

        TableLayout table = new TableLayout(this);      // tableau en lignes et colonnes
        table.setStretchAllColumns(false);
        table.setColumnStretchable(0, true);            // la 1re colonne prend la place libre
        table.setPadding(0, dp(8), 0, 0);

        if (donnees.isEmpty()) {
            Map<String, Long> vide = new LinkedHashMap<>();
            vide.put("Aucune donnée", 0L);
            remplirTable(table, vide);
        } else {
            remplirTable(table, donnees);
        }

        carte.addView(table);

        conteneur.addView(carte, params);               // ajoute la carte à l'écran
    }

    // Une ligne (TableRow) par valeur : libellé | nombre
    private void remplirTable(TableLayout table, Map<String, Long> donnees) {

        boolean pair = false;

        for (Map.Entry<String, Long> e : donnees.entrySet()) {   // une ligne par valeur

            TableRow ligne = new TableRow(this);        // une ligne du tableau
            ligne.setPadding(dp(10), dp(8), dp(8), dp(8));
            ligne.setGravity(Gravity.CENTER_VERTICAL);

            if (pair) {                                 // une ligne sur deux a un fond coloré
                ligne.setBackgroundColor(getColor(R.color.bc_fond));
            }

            pair = !pair;

            TextView libelle = new TextView(this);
            libelle.setText(com.example.bloodconnect.ui.Traduction.libelle(this, e.getKey()));   // libellé traduit
            libelle.setTextColor(getColor(R.color.bc_texte_secondaire));
            libelle.setTextSize(14);

            TextView valeur = new TextView(this);
            valeur.setText(String.valueOf(e.getValue()));   // nombre
            // Valeur présentée dans un badge coloré selon le statut
            Badge.appliquer(valeur, couleur(e.getKey()));
            valeur.setTextSize(15);
            valeur.setTypeface(Typeface.DEFAULT_BOLD);
            valeur.setGravity(Gravity.END);

            // Paramètres explicites : sans eux, un enfant de TableRow est en
            // MATCH_PARENT et la colonne des valeurs devient invisible
            ligne.addView(libelle, new TableRow.LayoutParams(
                    0, TableRow.LayoutParams.WRAP_CONTENT, 1f));

            ligne.addView(valeur, new TableRow.LayoutParams(
                    TableRow.LayoutParams.WRAP_CONTENT,
                    TableRow.LayoutParams.WRAP_CONTENT));

            table.addView(ligne);                       // ajoute la ligne au tableau
        }
    }

    // Couleurs de la charte selon le statut
    // Choisit la couleur du badge selon le libellé
    private int couleur(String libelle) {

        if (libelle.startsWith("Accept") || libelle.startsWith("Confirm")
                || libelle.equals("Active") || libelle.equals(User.STATUT_ACTIF)) {
            return getColor(R.color.bc_succes);
        }

        if (libelle.startsWith("En attente") || libelle.startsWith("Planifi")) {
            return getColor(R.color.bc_attente);
        }

        if (libelle.startsWith("Annul") || libelle.startsWith("Refus")
                || libelle.equals(User.STATUT_DESACTIVE)) {
            return getColor(R.color.bc_rouge);
        }

        return getColor(R.color.bc_bordeaux);
    }

    // Convertit des dp en pixels selon la densité de l'écran
    private int dp(int valeur) {
        return Math.round(valeur * getResources().getDisplayMetrics().density);
    }
}
