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
public class StatistiquesActivity extends BaseActivity {

    private AdministrateurDB adminDB;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        if (!allow(User.ROLE_ADMIN)) {
            return;
        }

        setContentView(R.layout.activity_statistiques);

        adminDB = new AdministrateurDB(helper);

        findViewById(R.id.btnRetourStatistiques).setOnClickListener(v -> finish());

        afficher();
    }

    private void afficher() {

        // 1. Vue d'ensemble
        Map<String, Long> ensemble = new LinkedHashMap<>();
        ensemble.put("Utilisateurs", adminDB.compter("user"));
        ensemble.put("Donneurs", adminDB.compterRole(User.ROLE_DONNEUR));
        ensemble.put("Donneurs disponibles", adminDB.compterDonneursDisponibles());
        ensemble.put("Demandeurs", adminDB.compterRole(User.ROLE_DEMANDEUR));
        ensemble.put("Agents (centres)", adminDB.compterRole(User.ROLE_AGENT));
        ensemble.put("Administrateurs", adminDB.compterRole(User.ROLE_ADMIN));
        ensemble.put("Campagnes", adminDB.compter("campagne"));
        ensemble.put("Demandes de sang", adminDB.compter("demande"));
        ensemble.put("Inscriptions", adminDB.compter("inscription"));
        ensemble.put("Rendez-vous", adminDB.compter("rendez_vous"));

        remplirTable(findViewById(R.id.tableVueEnsemble), ensemble);

        // 2. Sections détaillées
        LinearLayout conteneur = findViewById(R.id.conteneurStatistiques);

        Map<String, Long> comptes = new LinkedHashMap<>();
        comptes.put(User.STATUT_ACTIF, adminDB.compterStatutUtilisateur(User.STATUT_ACTIF));
        comptes.put(User.STATUT_DESACTIVE, adminDB.compterStatutUtilisateur(User.STATUT_DESACTIVE));

        ajouterSection(conteneur, getString(R.string.stat_comptes_statut), comptes);
        ajouterSection(conteneur, getString(R.string.stat_demandes_statut), adminDB.repartitionStatuts("demande"));
        ajouterSection(conteneur, getString(R.string.stat_poches_groupe),
                adminDB.pochesParGroupe());
        ajouterSection(conteneur, getString(R.string.stat_campagnes_statut), adminDB.repartitionStatuts("campagne"));
        ajouterSection(conteneur, getString(R.string.stat_inscriptions_statut), adminDB.repartitionStatuts("inscription"));
        ajouterSection(conteneur, getString(R.string.stat_rdv_statut), adminDB.repartitionStatuts("rendez_vous"));
    }

    // Carte arrondie contenant un titre et un TableLayout
    private void ajouterSection(LinearLayout conteneur, String titre, Map<String, Long> donnees) {

        LinearLayout carte = new LinearLayout(this);
        carte.setOrientation(LinearLayout.VERTICAL);
        carte.setBackgroundResource(R.drawable.bg_dashboard_card);
        carte.setPadding(dp(16), dp(16), dp(16), dp(16));
        carte.setElevation(dp(2));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(12);

        TextView txtTitre = new TextView(this);
        txtTitre.setText(titre);
        txtTitre.setTextColor(getColor(R.color.bc_texte));
        txtTitre.setTextSize(16);
        txtTitre.setPadding(0, 0, 0, dp(4));
        txtTitre.setTypeface(Typeface.DEFAULT_BOLD);
        carte.addView(txtTitre);

        TableLayout table = new TableLayout(this);
        table.setStretchAllColumns(false);
        table.setColumnStretchable(0, true);
        table.setPadding(0, dp(8), 0, 0);

        if (donnees.isEmpty()) {
            Map<String, Long> vide = new LinkedHashMap<>();
            vide.put("Aucune donnée", 0L);
            remplirTable(table, vide);
        } else {
            remplirTable(table, donnees);
        }

        carte.addView(table);

        conteneur.addView(carte, params);
    }

    // Une ligne (TableRow) par valeur : libellé | nombre
    private void remplirTable(TableLayout table, Map<String, Long> donnees) {

        boolean pair = false;

        for (Map.Entry<String, Long> e : donnees.entrySet()) {

            TableRow ligne = new TableRow(this);
            ligne.setPadding(dp(10), dp(8), dp(8), dp(8));
            ligne.setGravity(Gravity.CENTER_VERTICAL);

            if (pair) {
                ligne.setBackgroundColor(getColor(R.color.bc_fond));
            }

            pair = !pair;

            TextView libelle = new TextView(this);
            libelle.setText(com.example.bloodconnect.ui.Traduction.libelle(this, e.getKey()));
            libelle.setTextColor(getColor(R.color.bc_texte_secondaire));
            libelle.setTextSize(14);

            TextView valeur = new TextView(this);
            valeur.setText(String.valueOf(e.getValue()));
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

            table.addView(ligne);
        }
    }

    // Couleurs de la charte selon le statut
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

    private int dp(int valeur) {
        return Math.round(valeur * getResources().getDisplayMetrics().density);
    }
}
