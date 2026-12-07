package com.example.bloodconnect.activities;

import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.bloodconnect.Campagne;
import com.example.bloodconnect.Inscription;
import com.example.bloodconnect.R;
import com.example.bloodconnect.adapters.InscriptionAdapter;
import com.example.bloodconnect.database.CampagneDB;
import com.example.bloodconnect.database.InscriptionDB;

import java.util.ArrayList;
import java.util.Locale;

// Écran des inscriptions des donneurs aux campagnes du centre : filtre, recherche, confirmation, annulation.
// Acteur : Agent (centre). Il ne voit que les inscriptions à ses propres campagnes.
public class InscriptionActivity extends BaseActivity {   // héritage : session et méthodes communes

    private TextView txtTotalInscrits;                  // compteurs en haut
    private TextView txtTotalConfirmes;
    private TextView txtNombreInscriptions;
    private TextView txtAucuneInscription;
    private Spinner spinnerCampagnes;                   // filtre par campagne
    private EditText edtRechercheDonneur;

    private CampagneDB campagneDB;                      // DAO des campagnes
    private InscriptionDB inscriptionDB;                // DAO des inscriptions
    private InscriptionAdapter adapter;                 // adapter de la liste

    // Identifiants des campagnes du spinner (-1 = toutes)
    private final ArrayList<Integer> idsCampagnes = new ArrayList<>();

    private final ArrayList<Inscription> listeComplete =   // inscriptions lues dans la base
            new ArrayList<>();

    private final ArrayList<Inscription> listeAffichee =   // inscriptions après la recherche
            new ArrayList<>();

    private int campagneSelectionnee = -1;              // -1 = toutes les campagnes

    private boolean interfacePrete = false;

    // Appelée à l'ouverture : contrôle du rôle, liste, filtre et recherche
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);             // exécute le onCreate de BaseActivity

        // Vérifier le rôle de l'utilisateur
        if (!allow("Agent")) {                          // contrôle du rôle : réservé à l'Agent
            return;
        }

        setContentView(R.layout.activity_inscription);   // affiche le fichier XML de l'écran

        campagneDB = new CampagneDB(helper);            // crée les DAO

        inscriptionDB = new InscriptionDB(helper);

        // Récupération des composants XML

        txtTotalInscrits = findViewById(R.id.txtTotalInscrits);   // récupère les composants du XML

        txtTotalConfirmes = findViewById(R.id.txtTotalConfirmes);

        txtNombreInscriptions =
                findViewById(R.id.txtNombreInscriptions);

        txtAucuneInscription =
                findViewById(R.id.txtAucuneInscription);

        spinnerCampagnes = findViewById(R.id.spinnerCampagnes);

        edtRechercheDonneur =
                findViewById(R.id.edtRechercheDonneur);

        ListView listInscriptions =
                findViewById(R.id.listInscriptions);

        // Adaptateur de la liste

        adapter = new InscriptionAdapter(               // crée l'adapter avec un listener pour les boutons
                this,
                listeAffichee,

                new InscriptionAdapter.OnInscriptionAction() {

                    @Override
                    public void onConfirmer(Inscription inscription) {   // clic sur Confirmer dans une ligne

                        changerStatut(
                                inscription,
                                InscriptionDB.STATUT_CONFIRME,
                                getString(R.string.msg_inscription_confirmee));
                    }

                    @Override
                    public void onAnnuler(Inscription inscription) {   // clic sur Annuler dans une ligne

                        confirmerAnnulation(inscription);
                    }
                }
        );

        listInscriptions.setAdapter(adapter);           // relie l'adapter à la ListView

        listInscriptions.setEmptyView(txtAucuneInscription);   // message si la liste est vide

        // Bouton Retour

        findViewById(R.id.btnRetourInscriptions)        // bouton Retour
                .setOnClickListener(v -> finish());

        // Choix de la campagne

        spinnerCampagnes.setOnItemSelectedListener(     // réagit au choix d'une campagne
                new AdapterView.OnItemSelectedListener() {

                    // Appelée quand on choisit un élément du Spinner
                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {

                        campagneSelectionnee =          // id de la campagne choisie
                                idsCampagnes.get(position);

                        chargerInscriptions();          // recharge la liste
                    }

                    // Appelée si rien n'est sélectionné (inutile ici)
                    @Override
                    public void onNothingSelected(
                            AdapterView<?> parent) {
                    }
                }
        );

        // Recherche dynamique

        edtRechercheDonneur.addTextChangedListener(     // écoute la saisie dans la recherche
                new TextWatcher() {

                    // Appelée avant la modification du texte (inutile ici)
                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after) {
                    }

                    // Appelée à chaque lettre tapée
                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int start,
                            int before,
                            int count) {

                        rechercherInscriptions(s.toString());   // filtre à chaque lettre
                    }

                    // Appelée après la modification du texte
                    @Override
                    public void afterTextChanged(Editable s) {
                    }
                }
        );

        interfacePrete = true;
    }

    // Remplir le spinner avec les campagnes du centre

    private void chargerCampagnes() {

        ArrayList<String> titres = new ArrayList<>();

        idsCampagnes.clear();

        titres.add(getString(R.string.inscription_toutes_campagnes));   // premier choix : Toutes les campagnes

        idsCampagnes.add(-1);                           // id -1 pour Toutes

        for (Campagne campagne :                        // appel DAO : campagnes de ce centre
                campagneDB.consulterCampagnes(uid)) {

            titres.add(campagne.getTitre());

            idsCampagnes.add(campagne.getId());
        }

        ArrayAdapter<String> spinnerAdapter =           // adapter du Spinner
                new com.example.bloodconnect.ui.AdaptateurTraduit(this, titres);

        spinnerAdapter.setDropDownViewResource(
                com.example.bloodconnect.R.layout.bc_spinner_dropdown_item
        );

        spinnerCampagnes.setAdapter(spinnerAdapter);    // remplit le Spinner

        // Garder la campagne sélectionnée si elle existe encore

        int position = idsCampagnes.indexOf(campagneSelectionnee);   // position de l'ancienne sélection

        if (position < 0) {

            position = 0;

            campagneSelectionnee = -1;
        }

        spinnerCampagnes.setSelection(position);        // sélectionne la campagne

        chargerInscriptions();
    }

    // Consulter les inscriptions depuis SQLite

    private void chargerInscriptions() {

        listeComplete.clear();

        listeComplete.addAll(                           // appel DAO : SELECT avec jointures
                inscriptionDB.consulterInscriptions(
                        uid,
                        campagneSelectionnee)
        );

        // Statistiques de la sélection

        int confirmes = 0;

        for (Inscription inscription : listeComplete) {

            if (InscriptionDB.STATUT_CONFIRME.equals(   // compte les inscriptions confirmées
                    inscription.getStatut())) {

                confirmes++;
            }
        }

        txtTotalInscrits.setText(                       // nombre total d'inscrits
                String.valueOf(listeComplete.size()));

        txtTotalConfirmes.setText(                      // nombre de confirmés
                String.valueOf(confirmes));

        rechercherInscriptions(
                edtRechercheDonneur.getText().toString());
    }

    // Rechercher un donneur

    private void rechercherInscriptions(String recherche) {

        listeAffichee.clear();

        String mot = recherche.trim().toLowerCase(Locale.ROOT);

        for (Inscription inscription : listeComplete) {

            if (contient(inscription.getNomDonneur(), mot)   // nom, email, téléphone ou statut contient le mot
                    || contient(inscription.getEmailDonneur(), mot)
                    || contient(inscription.getTelephoneDonneur(), mot)
                    || contient(inscription.getStatut(), mot)) {

                listeAffichee.add(inscription);         // on garde l'inscription
            }
        }

        txtNombreInscriptions.setText(                  // nombre de résultats
                getString(
                        R.string.inscription_nombre,
                        listeAffichee.size())
        );

        if (mot.isEmpty()) {

            txtAucuneInscription.setText(
                    R.string.inscription_aucune);

        } else {

            txtAucuneInscription.setText(
                    R.string.inscription_aucun_resultat);
        }

        adapter.notifyDataSetChanged();                 // redessine la liste
    }

    // Vérifie si une valeur contient le mot recherché
    private boolean contient(String valeur, String mot) {

        return valeur != null &&
                valeur.toLowerCase(Locale.ROOT).contains(mot);
    }

    // Confirmation avant l'annulation

    private void confirmerAnnulation(Inscription inscription) {

        new AlertDialog.Builder(this)                   // boîte de confirmation
                .setTitle(R.string.msg_annuler_l_inscription)
                .setMessage(getString(R.string.msg_annuler_inscription_de, inscription.getNomDonneur()))
                .setPositiveButton(R.string.msg_oui, (dialog, which) ->   // Oui : statut Annulé
                        changerStatut(
                                inscription,
                                InscriptionDB.STATUT_ANNULE,
                                getString(R.string.msg_inscription_annulee)))
                .setNegativeButton(R.string.msg_non, null)   // Non : rien ne change
                .show();
    }

    // Modifier le statut dans SQLite

    private void changerStatut(
            Inscription inscription,
            String statut,
            String messageSucces) {

        try {

            boolean resultat = inscriptionDB.modifierStatut(   // appel DAO : UPDATE du statut
                    inscription.getId(),
                    uid,
                    statut);

            if (resultat) {                             // une ligne modifiée

                msg(messageSucces);                     // Toast de succès

                chargerInscriptions();                  // recharge la liste

            } else {

                msg(getString(R.string.msg_modification_impossible));
            }

        } catch (SQLiteException e) {                   // erreur de la base

            msg(getString(R.string.msg_erreur_lors_de_la_modification));
        }
    }

    // Actualiser automatiquement

    @Override
    protected void onResume() {                         // appelée à chaque retour sur l'écran

        super.onResume();

        if (interfacePrete) {

            chargerCampagnes();                         // recharge le filtre et la liste
        }
    }
}
