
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

public class DonneurActivity extends BaseActivity {

    private EditText edtRecherche;
    private TextView txtNombre;
    private TextView txtAucune;
    private TextView txtStatCampagnes;
    private TextView txtStatInscriptions;
    private TextView txtStatDispo;
    private ListView liste;

    private CampagneDB campagneDB;
    private InscriptionDB inscriptionDB;
    private CampagneDonneurAdapter adapter;

    private final ArrayList<Campagne> listeComplete = new ArrayList<>();
    private final ArrayList<Campagne> listeAffichee = new ArrayList<>();
    private final Map<Integer, String> mesStatuts = new HashMap<>();

    private boolean interfacePrete = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        // Vérifier le rôle de l'utilisateur

        if (!allow("Donneur")) {
            return;
        }

        setContentView(R.layout.activity_donneur);

        campagneDB = new CampagneDB(helper);

        inscriptionDB = new InscriptionDB(helper);

        edtRecherche = findViewById(R.id.edtRechercheCampagne);

        liste = findViewById(R.id.listCampagnesDonneur);

        // En-tête défilant de la liste : statistiques, carte OSM, actions rapides
        View entete = getLayoutInflater()
                .inflate(R.layout.entete_donneur, liste, false);

        liste.addHeaderView(entete, null, false);

        txtNombre = entete.findViewById(R.id.txtNombreCampagnesOuvertes);

        txtAucune = entete.findViewById(R.id.txtAucuneCampagneOuverte);

        txtStatCampagnes = entete.findViewById(R.id.txtStatCampagnes);

        txtStatInscriptions = entete.findViewById(R.id.txtStatInscriptions);

        txtStatDispo = entete.findViewById(R.id.txtStatDispo);

        if (nom != null) {

            ((TextView) findViewById(R.id.txtNomDonneur))
                    .setText(nom);
        }

        adapter = new CampagneDonneurAdapter(
                this,
                listeAffichee,
                mesStatuts,

                new CampagneDonneurAdapter.OnCampagneDonneurAction() {

                    @Override
                    public void onInscrire(Campagne campagne) {

                        confirmerInscription(campagne);
                    }

                    @Override
                    public void onDesinscrire(Campagne campagne) {

                        confirmerDesinscription(campagne);
                    }
                }
        );

        liste.setAdapter(adapter);

        // Déconnexion

        // Menu : profil ou déconnexion

        findViewById(R.id.btnDeconnexion)
                .setOnClickListener(v -> afficherMenu());

        // Consulter les besoins en sang

        entete.findViewById(R.id.btnBesoinsSang)
                .setOnClickListener(v ->
                        go(BesoinsSangActivity.class));

        // Centres de don à proximité (carte OpenStreetMap)

        entete.findViewById(R.id.btnCentresProximite)
                .setOnClickListener(v ->
                        go(MapsActivity.class));

        // Prendre un rendez-vous

        entete.findViewById(R.id.btnPrendreRDV)
                .setOnClickListener(v ->
                        go(PrendreRendezVousActivity.class));

        // NOUVEAU : Gérer ma disponibilité

        entete.findViewById(R.id.btnDisponibilite)
                .setOnClickListener(v ->
                        go(DisponibiliteActivity.class));

        entete.findViewById(R.id.btnDisponibiliteTuile)
                .setOnClickListener(v ->
                        go(DisponibiliteActivity.class));

        // Barre de navigation inférieure

        findViewById(R.id.navAccueilDonneur)
                .setOnClickListener(v -> liste.smoothScrollToPosition(0));

        findViewById(R.id.navCarteDonneur)
                .setOnClickListener(v -> go(MapsActivity.class));

        findViewById(R.id.navRdvDonneur)
                .setOnClickListener(v -> go(PrendreRendezVousActivity.class));

        findViewById(R.id.navBesoinsDonneur)
                .setOnClickListener(v -> go(BesoinsSangActivity.class));

        findViewById(R.id.navProfilDonneur)
                .setOnClickListener(v -> afficherMenu());

        // Recherche des campagnes

        edtRecherche.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start, int before, int count) {

                rechercher(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        interfacePrete = true;
    }

    // Charger les campagnes ouvertes et mes inscriptions

    private void chargerCampagnes() {

        listeComplete.clear();

        listeComplete.addAll(
                campagneDB.consulterCampagnesOuvertes());

        mesStatuts.clear();

        mesStatuts.putAll(
                inscriptionDB.statutsDonneur(uid));

        rechercher(edtRecherche.getText().toString());

        afficherStatistiques();
    }

    // Cartes de statistiques personnelles (affichage uniquement)

    private void afficherStatistiques() {

        txtStatCampagnes.setText(String.valueOf(listeComplete.size()));

        int actives = 0;

        for (String statut : mesStatuts.values()) {

            if (!InscriptionDB.STATUT_ANNULE.equals(statut)) {
                actives++;
            }
        }

        txtStatInscriptions.setText(String.valueOf(actives));

        boolean disponible;

        try {

            disponible = new UserDB(helper).consulterDisponibilite(uid);

        } catch (RuntimeException e) {

            disponible = false;
        }

        txtStatDispo.setText(disponible
                ? R.string.bc_donneur_disponible
                : R.string.bc_donneur_indisponible);

        txtStatDispo.setTextColor(getColor(disponible
                ? R.color.bc_succes
                : R.color.bc_neutre));
    }

    // Rechercher une campagne

    private void rechercher(String recherche) {

        listeAffichee.clear();

        String mot = recherche.trim().toLowerCase(Locale.ROOT);

        for (Campagne campagne : listeComplete) {

            if (contient(campagne.getTitre(), mot)
                    || contient(campagne.getLieu(), mot)
                    || contient(campagne.getNomCentre(), mot)
                    || contient(campagne.getDescription(), mot)) {

                listeAffichee.add(campagne);
            }
        }

        txtNombre.setText(
                getString(R.string.donneur_nombre_campagnes,
                        listeAffichee.size()));

        txtAucune.setText(mot.isEmpty()
                ? R.string.donneur_aucune_campagne
                : R.string.gestion_aucun_resultat);

        txtAucune.setVisibility(listeAffichee.isEmpty() ? View.VISIBLE : View.GONE);

        adapter.notifyDataSetChanged();
    }

    private boolean contient(String valeur, String mot) {

        return valeur != null &&
                valeur.toLowerCase(Locale.ROOT).contains(mot);
    }

    // S'inscrire à une campagne

    private void confirmerInscription(Campagne campagne) {

        new AlertDialog.Builder(this)
                .setTitle(R.string.msg_inscription)
                .setMessage(getString(R.string.msg_inscrire_a, campagne.getTitre()))

                .setPositiveButton(R.string.msg_s_inscrire, (d, w) -> {

                    try {

                        long resultat = inscriptionDB.inscrire(
                                uid, campagne.getId());

                        if (resultat == InscriptionDB.CAMPAGNE_FERMEE) {

                            msg(getString(R.string.msg_cette_campagne_n_est_plus_ouverte));

                        } else if (resultat != -1) {

                            msg(getString(R.string.msg_inscription_envoyee_au_centre));

                        } else {

                            msg(getString(R.string.msg_vous_etes_deja_inscrit));
                        }

                    } catch (SQLiteException e) {

                        msg(getString(R.string.msg_erreur_lors_de_l_inscription));
                    }

                    chargerCampagnes();
                })

                .setNegativeButton(R.string.msg_annuler, null)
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
                                uid, campagne.getId())) {

                            msg(getString(R.string.msg_desinscription_effectuee));

                        } else {

                            msg(getString(R.string.msg_desinscription_impossible));
                        }

                    } catch (SQLiteException e) {

                        msg(getString(R.string.msg_erreur_lors_de_la_desinscription));
                    }

                    chargerCampagnes();
                })

                .setNegativeButton(R.string.msg_non, null)
                .show();
    }

    // Déconnexion

    private void afficherMenu() {

        String[] options = {
                getString(R.string.menu_mon_profil),
                getString(R.string.menu_langue),
                getString(R.string.menu_deconnexion)
        };

        new AlertDialog.Builder(this)
                .setTitle(R.string.msg_bloodconnect)
                .setItems(options, (d, choix) -> {
                    if (choix == 0) {
                        afficherProfil();
                    } else if (choix == 1) {
                        choisirLangue();
                    } else {
                        confirmerDeconnexion();
                    }
                })
                .show();
    }

    private void confirmerDeconnexion() {

        new AlertDialog.Builder(this)
                .setTitle(R.string.msg_deconnexion)
                .setMessage(R.string.msg_voulez_vous_vous_deconnecter)
                .setPositiveButton(R.string.msg_oui, (d, w) -> logout())
                .setNegativeButton(R.string.msg_non, null)
                .show();
    }

    // Actualisation des campagnes

    @Override
    protected void onResume() {

        super.onResume();

        if (interfacePrete) {

            chargerCampagnes();
        }
    }
}

