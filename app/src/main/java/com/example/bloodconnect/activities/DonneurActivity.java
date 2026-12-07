
package com.example.bloodconnect.activities;

import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.bloodconnect.Campagne;
import com.example.bloodconnect.R;
import com.example.bloodconnect.adapters.CampagneDonneurAdapter;
import com.example.bloodconnect.database.CampagneDB;
import com.example.bloodconnect.database.InscriptionDB;
import com.example.bloodconnect.database.UserDB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

// Écran d'accueil du donneur : liste des campagnes ouvertes, inscription et raccourcis
// Acteur : Donneur (ouvert après la connexion). Les autres rôles sont refusés par allow().
public class DonneurActivity extends BaseActivity {     // héritage : session, menu, profil, déconnexion viennent de BaseActivity

    private EditText edtRecherche;             // champ de recherche
    private TextView txtNombre;                // nombre de campagnes affichées
    private TextView txtAucune;                // message Aucune campagne
    private TextView txtStatCampagnes;         // statistique : campagnes ouvertes
    private TextView txtStatInscriptions;      // statistique : mes inscriptions
    private TextView txtStatDispo;             // statistique : ma disponibilité
    private ListView liste;                    // liste des campagnes

    private CampagneDB campagneDB;             // DAO de la table des campagnes
    private InscriptionDB inscriptionDB;       // DAO de la table des inscriptions
    private CampagneDonneurAdapter adapter;    // adapter qui dessine chaque campagne dans la liste

    private final ArrayList<Campagne> listeComplete = new ArrayList<>();   // toutes les campagnes lues dans la base
    private final ArrayList<Campagne> listeAffichee = new ArrayList<>();   // campagnes après la recherche
    private final Map<Integer, String> mesStatuts = new HashMap<>();       // id campagne -> statut de mon inscription

    private boolean interfacePrete = false;    // vrai quand l'écran est prêt

    // Appelée à l'ouverture de l'écran : contrôle du rôle, liaison du XML et des boutons
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);                // exécute le onCreate de BaseActivity

        // Vérifier le rôle de l'utilisateur

        if (!allow("Donneur")) {                           // seul un Donneur peut ouvrir cet écran
            return;                                        // sinon l'écran est fermé
        }

        setContentView(R.layout.activity_donneur);         // affiche le fichier XML de l'écran

        campagneDB = new CampagneDB(helper);               // crée le DAO des campagnes

        inscriptionDB = new InscriptionDB(helper);         // crée le DAO des inscriptions

        edtRecherche = findViewById(R.id.edtRechercheCampagne);   // récupère le champ de recherche

        liste = findViewById(R.id.listCampagnesDonneur);   // récupère la ListView

        // En-tête défilant de la liste : statistiques, carte OSM, actions rapides
        View entete = getLayoutInflater()
                .inflate(R.layout.entete_donneur, liste, false);   // LayoutInflater : transforme le XML en vue

        liste.addHeaderView(entete, null, false);          // place l'en-tête en haut de la liste

        txtNombre = entete.findViewById(R.id.txtNombreCampagnesOuvertes);   // champs de l'en-tête

        txtAucune = entete.findViewById(R.id.txtAucuneCampagneOuverte);

        txtStatCampagnes = entete.findViewById(R.id.txtStatCampagnes);

        txtStatInscriptions = entete.findViewById(R.id.txtStatInscriptions);

        txtStatDispo = entete.findViewById(R.id.txtStatDispo);

        if (nom != null) {

            ((TextView) findViewById(R.id.txtNomDonneur))
                    .setText(nom);                         // affiche le nom du donneur connecté
        }

        adapter = new CampagneDonneurAdapter(              // crée l'adapter de la liste
                this,
                listeAffichee,                             // données à afficher
                mesStatuts,                                // statuts de mes inscriptions

                new CampagneDonneurAdapter.OnCampagneDonneurAction() {   // actions des boutons de chaque ligne

                    // Clic sur S'inscrire dans une ligne
                    @Override
                    public void onInscrire(Campagne campagne) {

                        confirmerInscription(campagne);
                    }

                    // Clic sur Se désinscrire dans une ligne
                    @Override
                    public void onDesinscrire(Campagne campagne) {

                        confirmerDesinscription(campagne);
                    }
                }
        );

        liste.setAdapter(adapter);                         // relie l'adapter à la ListView

        // Déconnexion

        // Menu : profil ou déconnexion

        findViewById(R.id.btnDeconnexion)
                .setOnClickListener(v -> afficherMenu());  // clic : ouvre le menu

        // Consulter les besoins en sang

        entete.findViewById(R.id.btnBesoinsSang)
                .setOnClickListener(v ->
                        go(BesoinsSangActivity.class));    // ouvre l'écran des besoins en sang

        // Centres de don à proximité (carte OpenStreetMap)

        entete.findViewById(R.id.btnCentresProximite)
                .setOnClickListener(v ->
                        go(MapsActivity.class));           // ouvre la carte

        // Prendre un rendez-vous

        entete.findViewById(R.id.btnPrendreRDV)
                .setOnClickListener(v ->
                        go(PrendreRendezVousActivity.class));   // ouvre la prise de rendez-vous

        // NOUVEAU : Gérer ma disponibilité

        entete.findViewById(R.id.btnDisponibilite)
                .setOnClickListener(v ->
                        go(DisponibiliteActivity.class));  // ouvre l'écran de disponibilité

        entete.findViewById(R.id.btnDisponibiliteTuile)
                .setOnClickListener(v ->
                        go(DisponibiliteActivity.class));

        // Barre de navigation inférieure

        findViewById(R.id.navAccueilDonneur)
                .setOnClickListener(v -> liste.smoothScrollToPosition(0));   // remonte en haut de la liste

        findViewById(R.id.navCarteDonneur)
                .setOnClickListener(v -> go(MapsActivity.class));

        findViewById(R.id.navRdvDonneur)
                .setOnClickListener(v -> go(PrendreRendezVousActivity.class));

        findViewById(R.id.navBesoinsDonneur)
                .setOnClickListener(v -> go(BesoinsSangActivity.class));

        findViewById(R.id.navProfilDonneur)
                .setOnClickListener(v -> afficherMenu());

        // Recherche des campagnes

        edtRecherche.addTextChangedListener(new TextWatcher() {   // écoute la saisie dans la recherche

            // Appelée avant la modification du texte (inutile ici)
            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            // Appelée à chaque lettre tapée
            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {

                rechercher(s.toString());                  // filtre la liste à chaque lettre
            }

            // Appelée après la modification du texte
            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        interfacePrete = true;                             // l'écran est prêt
    }

    // Charger les campagnes ouvertes et mes inscriptions

    private void chargerCampagnes() {

        listeComplete.clear();                             // vide l'ancienne liste

        listeComplete.addAll(
                campagneDB.consulterCampagnesOuvertes());  // appel DAO : lit les campagnes ouvertes dans SQLite

        mesStatuts.clear();

        mesStatuts.putAll(
                inscriptionDB.statutsDonneur(uid));        // appel DAO : lit mes inscriptions

        rechercher(edtRecherche.getText().toString());     // applique la recherche en cours

        afficherStatistiques();                            // met à jour les chiffres
    }

    // Cartes de statistiques personnelles (affichage uniquement)

    private void afficherStatistiques() {

        txtStatCampagnes.setText(String.valueOf(listeComplete.size()));   // nombre de campagnes ouvertes

        int actives = 0;

        for (String statut : mesStatuts.values()) {        // compte les inscriptions non annulées

            if (!InscriptionDB.STATUT_ANNULE.equals(statut)) {
                actives++;
            }
        }

        txtStatInscriptions.setText(String.valueOf(actives));

        boolean disponible;

        try {

            disponible = new UserDB(helper).consulterDisponibilite(uid);   // appel DAO : suis-je disponible ?

        } catch (RuntimeException e) {

            disponible = false;
        }

        txtStatDispo.setText(disponible
                ? R.string.bc_donneur_disponible
                : R.string.bc_donneur_indisponible);       // texte Disponible ou Indisponible

        txtStatDispo.setTextColor(getColor(disponible
                ? R.color.bc_succes
                : R.color.bc_neutre));                     // vert ou gris
    }

    // Rechercher une campagne

    private void rechercher(String recherche) {

        listeAffichee.clear();

        String mot = recherche.trim().toLowerCase(Locale.ROOT);   // mot recherché en minuscules

        for (Campagne campagne : listeComplete) {

            if (contient(campagne.getTitre(), mot)
                    || contient(campagne.getLieu(), mot)
                    || contient(campagne.getNomCentre(), mot)
                    || contient(campagne.getDescription(), mot)) {   // le mot est dans titre, lieu, centre ou description

                listeAffichee.add(campagne);               // on garde la campagne
            }
        }

        txtNombre.setText(
                getString(R.string.donneur_nombre_campagnes,
                        listeAffichee.size()));            // affiche le nombre de résultats

        txtAucune.setText(mot.isEmpty()
                ? R.string.donneur_aucune_campagne
                : R.string.gestion_aucun_resultat);

        txtAucune.setVisibility(listeAffichee.isEmpty() ? View.VISIBLE : View.GONE);   // message visible si liste vide

        adapter.notifyDataSetChanged();                    // demande à l'adapter de redessiner la liste
    }

    // Vérifie si une valeur contient le mot recherché
    private boolean contient(String valeur, String mot) {

        return valeur != null &&
                valeur.toLowerCase(Locale.ROOT).contains(mot);
    }

    // S'inscrire à une campagne

    private void confirmerInscription(Campagne campagne) {

        new AlertDialog.Builder(this)                      // boîte de confirmation
                .setTitle(R.string.msg_inscription)
                .setMessage(getString(R.string.msg_inscrire_a, campagne.getTitre()))

                .setPositiveButton(R.string.msg_s_inscrire, (d, w) -> {   // bouton S'inscrire

                    try {

                        long resultat = inscriptionDB.inscrire(
                                uid, campagne.getId());    // appel DAO : insère l'inscription

                        if (resultat == InscriptionDB.CAMPAGNE_FERMEE) {

                            msg(getString(R.string.msg_cette_campagne_n_est_plus_ouverte));   // campagne fermée

                        } else if (resultat != -1) {

                            msg(getString(R.string.msg_inscription_envoyee_au_centre));      // succès

                        } else {

                            msg(getString(R.string.msg_vous_etes_deja_inscrit));             // déjà inscrit
                        }

                    } catch (SQLiteException e) {

                        msg(getString(R.string.msg_erreur_lors_de_l_inscription));
                    }

                    chargerCampagnes();                    // recharge la liste
                })

                .setNegativeButton(R.string.msg_annuler, null)   // bouton Annuler
                .show();
    }

    // Se désinscrire d'une campagne

    private void confirmerDesinscription(Campagne campagne) {

        new AlertDialog.Builder(this)
                .setTitle(R.string.msg_desinscription)
                .setMessage(getString(R.string.msg_desinscrire_a, campagne.getTitre()))

                .setPositiveButton(R.string.msg_oui, (d, w) -> {

                    try {

                        if (inscriptionDB.desinscrire(
                                uid, campagne.getId())) {  // appel DAO : annule l'inscription

                            msg(getString(R.string.msg_desinscription_effectuee));

                        } else {

                            msg(getString(R.string.msg_desinscription_impossible));
                        }

                    } catch (SQLiteException e) {

                        msg(getString(R.string.msg_erreur_lors_de_la_desinscription));
                    }

                    chargerCampagnes();                    // recharge la liste
                })

                .setNegativeButton(R.string.msg_non, null)
                .show();
    }

    // Déconnexion

    private void afficherMenu() {

        String[] options = {                               // choix du menu
                getString(R.string.menu_mon_profil),
                getString(R.string.menu_langue),
                getString(R.string.menu_deconnexion)
        };

        new AlertDialog.Builder(this)
                .setTitle(R.string.msg_bloodconnect)
                .setItems(options, (d, choix) -> {         // choix = position cliquée
                    if (choix == 0) {
                        afficherProfil();                  // Mon profil
                    } else if (choix == 1) {
                        choisirLangue();                   // Langue
                    } else {
                        confirmerDeconnexion();            // Déconnexion
                    }
                })
                .show();
    }

    // Demande confirmation avant de se déconnecter
    private void confirmerDeconnexion() {

        new AlertDialog.Builder(this)
                .setTitle(R.string.msg_deconnexion)
                .setMessage(R.string.msg_voulez_vous_vous_deconnecter)
                .setPositiveButton(R.string.msg_oui, (d, w) -> logout())   // Oui : déconnexion
                .setNegativeButton(R.string.msg_non, null)
                .show();
    }

    // Actualisation des campagnes

    @Override
    protected void onResume() {                            // appelée à chaque retour sur l'écran

        super.onResume();

        if (interfacePrete) {

            chargerCampagnes();                            // recharge les données à jour
        }
    }
}

