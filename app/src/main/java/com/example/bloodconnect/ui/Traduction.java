package com.example.bloodconnect.ui;

import android.content.Context;

import com.example.bloodconnect.R;

import java.util.HashMap;
import java.util.Map;

// Traduction de l'AFFICHAGE des valeurs internes (rôles, statuts, urgences, filtres).
// Les valeurs enregistrées dans SQLite restent en français et ne sont jamais modifiées :
// seule leur présentation à l'écran change selon la langue choisie.
// Utilisée par tous les écrans et adapters, pour les 4 acteurs.
public final class Traduction {

    private static final Map<String, Integer> LIBELLES = new HashMap<>();   // valeur interne -> id du texte traduit (strings.xml)

    static {                                            // bloc static : exécuté une seule fois au chargement de la classe
        // Rôles
        LIBELLES.put("Donneur", R.string.val_donneur);   // R.string... : texte dans values, values-en ou values-ar
        LIBELLES.put("Demandeur", R.string.val_demandeur);
        LIBELLES.put("Agent", R.string.val_agent);
        LIBELLES.put("Administrateur", R.string.val_administrateur);

        // Statuts des comptes
        LIBELLES.put("Actif", R.string.val_actif);
        LIBELLES.put("Désactivé", R.string.val_desactive);

        // Statuts des inscriptions, rendez-vous et demandes
        LIBELLES.put("En attente", R.string.val_en_attente);
        LIBELLES.put("Confirmé", R.string.val_confirme);
        LIBELLES.put("Annulé", R.string.val_annule);
        LIBELLES.put("Acceptée", R.string.val_acceptee);
        LIBELLES.put("Refusée", R.string.val_refusee);
        LIBELLES.put("Annulée", R.string.val_annulee);

        // Statuts des campagnes
        LIBELLES.put("Active", R.string.val_active);
        LIBELLES.put("Planifiée", R.string.val_planifiee);
        LIBELLES.put("Terminée", R.string.val_terminee);

        // Niveaux d'urgence
        LIBELLES.put("Normale", R.string.val_normale);
        LIBELLES.put("Urgente", R.string.val_urgente);
        LIBELLES.put("Critique", R.string.val_critique);

        // Valeurs des filtres
        LIBELLES.put("Tous les rôles", R.string.val_tous_roles);
        LIBELLES.put("Tous les statuts", R.string.val_tous_statuts);
        LIBELLES.put("Tous les groupes", R.string.val_tous_groupes);
        LIBELLES.put("Tous les rendez-vous", R.string.val_tous_rdv);
        LIBELLES.put("Toutes les distances", R.string.val_toutes_distances);
        LIBELLES.put("Toutes les campagnes", R.string.inscription_toutes_campagnes);

        // Libellés des statistiques (clés internes de StatistiquesActivity)
        LIBELLES.put("Utilisateurs", R.string.val_stat_utilisateurs);
        LIBELLES.put("Donneurs", R.string.val_stat_donneurs);
        LIBELLES.put("Donneurs disponibles", R.string.val_stat_donneurs_disponibles);
        LIBELLES.put("Demandeurs", R.string.val_stat_demandeurs);
        LIBELLES.put("Agents (centres)", R.string.val_stat_agents);
        LIBELLES.put("Administrateurs", R.string.val_stat_admins);
        LIBELLES.put("Campagnes", R.string.val_stat_campagnes);
        LIBELLES.put("Demandes de sang", R.string.val_stat_demandes);
        LIBELLES.put("Inscriptions", R.string.val_stat_inscriptions);
        LIBELLES.put("Rendez-vous", R.string.val_stat_rdv);
        LIBELLES.put("Aucune donnée", R.string.val_aucune_donnee);
    }

    // Constructeur privé : classe utilitaire, pas d'objet à créer
    private Traduction() {
    }

    // Libellé traduit d'une valeur interne ; une valeur inconnue (donnée saisie
    // par un utilisateur, groupe sanguin…) est affichée telle quelle.
    public static String libelle(Context context, String valeur) {

        if (valeur == null) {
            return "";
        }

        Integer id = LIBELLES.get(valeur);              // id du texte traduit (null si inconnu)

        return id == null ? valeur : context.getString(id);   // Android choisit le texte dans la langue active
    }
}
