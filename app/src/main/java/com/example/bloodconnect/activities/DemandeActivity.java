package com.example.bloodconnect.activities;

import android.content.Intent;
import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.bloodconnect.Demande;
import com.example.bloodconnect.R;
import com.example.bloodconnect.adapters.DemandeAdapter;
import com.example.bloodconnect.database.DemandeDB;

import java.util.ArrayList;
import java.util.Locale;

// Consulter, rechercher, filtrer, modifier et annuler ses demandes de sang
// Acteur : Demandeur. Il ne voit que ses propres demandes (filtre par son id dans la requête SQL).
public class DemandeActivity extends BaseActivity {     // héritage : session, filtres, recherche, msg viennent de BaseActivity

    private static final String TOUS = "Tous les statuts";   // choix du filtre qui affiche tout

    private static final String[] FILTRES = {           // choix du Spinner de statut
            TOUS,
            Demande.STATUT_EN_ATTENTE,
            Demande.STATUT_ACCEPTEE,
            Demande.STATUT_REFUSEE,
            Demande.STATUT_ANNULEE
    };

    private EditText edtRecherche;
    private Spinner spinnerFiltre;
    private TextView txtNombre, txtAucune;

    private DemandeDB demandeDB;                        // DAO de la table demande
    private DemandeAdapter adapter;                     // adapter de la liste

    private final ArrayList<Demande> listeComplete = new ArrayList<>();   // toutes ses demandes
    private final ArrayList<Demande> listeAffichee = new ArrayList<>();   // demandes après filtre et recherche

    private boolean interfacePrete = false;

    // Appelée à l'ouverture : contrôle du rôle, liste, filtre, recherche et boutons
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);             // exécute le onCreate de BaseActivity

        // Réservé aux demandeurs
        if (!allow("Demandeur")) {                      // contrôle du rôle
            return;
        }

        setContentView(R.layout.activity_demande);      // affiche le fichier XML de l'écran

        demandeDB = new DemandeDB(helper);              // crée le DAO

        edtRecherche = findViewById(R.id.edtRechercheDemande);   // récupère le champ de recherche
        spinnerFiltre = findViewById(R.id.spinnerFiltreDemande);   // récupère le filtre
        txtNombre = findViewById(R.id.txtNombreDemandes);
        txtAucune = findViewById(R.id.txtAucuneDemande);

        ListView liste = findViewById(R.id.listDemandes);   // récupère la ListView

        adapter = new DemandeAdapter(this, listeAffichee,   // adapter + listener des boutons de chaque ligne
                new DemandeAdapter.OnDemandeAction() {

                    @Override
                    public void onModifier(Demande demande) {   // clic sur Modifier dans une ligne
                        ouvrirModification(demande);
                    }

                    @Override
                    public void onAnnuler(Demande demande) {   // clic sur Annuler dans une ligne
                        confirmerAnnulation(demande);
                    }
                });

        liste.setAdapter(adapter);                      // relie l'adapter à la ListView
        liste.setEmptyView(txtAucune);                  // message affiché si la liste est vide

        // Afficher les détails d'une demande
        liste.setOnItemClickListener((parent, view, position, id) ->   // clic sur une ligne : détails
                afficherDetails(listeAffichee.get(position)));

        remplirFiltre(spinnerFiltre, FILTRES, this::filtrer);   // Spinner des statuts

        surSaisie(edtRecherche, this::filtrer);         // recherche à chaque lettre

        findViewById(R.id.btnRetourDemandes).setOnClickListener(v -> finish());   // bouton Retour

        findViewById(R.id.btnAjouterDemandeHaut)        // bouton + en haut : nouvelle demande
                .setOnClickListener(v -> go(AjouterDemandeActivity.class));

        findViewById(R.id.btnNouvelleDemande)
                .setOnClickListener(v -> go(AjouterDemandeActivity.class));

        interfacePrete = true;
    }

    // Charger uniquement les demandes du demandeur connecté
    private void chargerDemandes() {

        listeComplete.clear();
        listeComplete.addAll(demandeDB.consulterDemandes(uid));   // appel DAO : SELECT de ses demandes

        filtrer();                                      // applique filtre et recherche
    }

    // Recherche (texte) + filtrage (statut)
    private void filtrer() {

        if (adapter == null) {
            return;
        }

        String mot = edtRecherche.getText().toString()
                .trim().toLowerCase(Locale.ROOT);

        Object selection = spinnerFiltre.getSelectedItem();   // statut choisi
        String statut = selection == null ? TOUS : selection.toString();

        listeAffichee.clear();

        for (Demande d : listeComplete) {

            boolean statutOk = TOUS.equals(statut) || statut.equals(d.getStatut());   // Tous ou même statut

            if (statutOk && contientMot(mot,            // le mot est dans un des champs
                    d.getGroupeSanguin(), d.getEtablissement(),
                    d.getUrgence(), d.getDescription(), d.getStatut(),
                    versAffichage(d.getDateDemande()),
                    versAffichage(d.getDateLimite()))) {

                listeAffichee.add(d);                   // on garde la demande
            }
        }

        txtNombre.setText(getString(R.string.demande_nombre, listeAffichee.size()));   // nombre de résultats

        txtAucune.setText(listeComplete.isEmpty()
                ? R.string.demande_aucune
                : R.string.demande_aucun_resultat);

        adapter.notifyDataSetChanged();                 // redessine la liste
    }

    // Détails complets d'une demande
    private void afficherDetails(Demande d) {

        AlertDialog.Builder builder = new AlertDialog.Builder(this)   // boîte avec le détail
                .setTitle(getString(R.string.msg_demande_numero, d.getId()))
                .setMessage(details(this, d))
                .setPositiveButton(R.string.msg_fermer, null);   // bouton Fermer

        if (d.estModifiable()) {                        // seulement si En attente
            builder.setNeutralButton(R.string.msg_modifier, (dlg, w) -> ouvrirModification(d));   // bouton Modifier en plus
        }

        builder.show();                                 // affiche la boîte
    }

    // Texte des détails (aussi utilisé pour les besoins en sang)
    static String details(android.content.Context c, Demande d) {

        return c.getString(R.string.det_demande,        // texte formaté avec toutes les informations
                d.getGroupeSanguin(),
                d.getQuantite(),
                com.example.bloodconnect.ui.Traduction.libelle(c, d.getUrgence()),
                d.getEtablissement(),
                versAffichage(d.getDateDemande()),
                versAffichage(d.getDateLimite()),
                texte(d.getDescription()),
                com.example.bloodconnect.ui.Traduction.libelle(c, d.getStatut()));
    }

    // Ouvrir le formulaire en mode modification
    private void ouvrirModification(Demande d) {

        Intent intent = intentVers(AjouterDemandeActivity.class);   // Intent qui garde la session (id, nom, rôle)

        intent.putExtra(AjouterDemandeActivity.EXTRA_DEMANDE_ID, d.getId());   // ajoute l'id de la demande à modifier

        startActivity(intent);                          // ouvre le formulaire
    }

    // Annuler une demande après confirmation
    private void confirmerAnnulation(Demande d) {

        new AlertDialog.Builder(this)                   // boîte de confirmation
                .setTitle(R.string.msg_annuler_la_demande)
                .setMessage(getString(R.string.msg_annuler_demande_q, d.getQuantite(), d.getGroupeSanguin()))
                .setPositiveButton(R.string.msg_oui_annuler, (dlg, w) -> {   // bouton Oui, annuler

                    try {

                        if (demandeDB.annulerDemande(d.getId(), uid)) {   // appel DAO : UPDATE du statut en Annulée
                            msg(getString(R.string.msg_demande_annulee));   // Toast de succès
                        } else {
                            msg(getString(R.string.msg_annulation_impossible));
                        }

                    } catch (SQLiteException e) {
                        msg(getString(R.string.msg_erreur_lors_de_l_annulation));
                    }

                    chargerDemandes();                  // recharge la liste
                })
                .setNegativeButton(R.string.msg_non, null)   // bouton Non
                .show();
    }

    // Appelée à chaque retour sur l'écran : recharge la liste
    @Override
    protected void onResume() {

        super.onResume();

        if (interfacePrete) {
            chargerDemandes();                          // données à jour (après ajout ou modification)
        }
    }
}
