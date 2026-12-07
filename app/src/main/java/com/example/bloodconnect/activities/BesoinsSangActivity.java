package com.example.bloodconnect.activities;

import android.os.Bundle;
import android.view.View;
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

// Besoins en sang (lecture seule) pour les donneurs :
// demandes en attente ou acceptées dont la date limite n'est pas dépassée.
// Réutilise le layout activity_demande.xml.
// Acteur : Donneur.
public class BesoinsSangActivity extends BaseActivity {   // héritage : session, filtres et recherche viennent de BaseActivity

    private static final String TOUS = "Tous les groupes";   // valeur du filtre qui affiche tous les groupes

    private EditText edtRecherche;
    private Spinner spinnerGroupe;
    private TextView txtNombre, txtAucune;

    private DemandeAdapter adapter;                     // adapter qui dessine chaque demande

    private final ArrayList<Demande> listeComplete = new ArrayList<>();   // toutes les demandes lues dans la base
    private final ArrayList<Demande> listeAffichee = new ArrayList<>();   // demandes après filtre et recherche

    // Appelée à l'ouverture : contrôle du rôle, liste, filtre et recherche
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);             // exécute le onCreate de BaseActivity

        if (!allow("Donneur")) {                        // contrôle du rôle : réservé au Donneur
            return;
        }

        setContentView(R.layout.activity_demande);      // affiche le fichier XML (partagé avec l'écran du Demandeur)

        // Adapter le layout partagé : pas d'ajout côté donneur
        ((TextView) findViewById(R.id.txtTitreDemandes))   // récupère le titre
                .setText(R.string.besoins_titre);       // change le titre en Besoins en sang

        findViewById(R.id.btnAjouterDemandeHaut).setVisibility(View.GONE);   // cache le bouton d'ajout (le donneur ne crée pas de demande)
        findViewById(R.id.btnNouvelleDemande).setVisibility(View.GONE);

        edtRecherche = findViewById(R.id.edtRechercheDemande);   // récupère le champ de recherche
        edtRecherche.setHint(R.string.besoins_hint_recherche);

        spinnerGroupe = findViewById(R.id.spinnerFiltreDemande);   // récupère le filtre par groupe sanguin
        txtNombre = findViewById(R.id.txtNombreDemandes);
        txtAucune = findViewById(R.id.txtAucuneDemande);

        ListView liste = findViewById(R.id.listDemandes);   // récupère la ListView

        adapter = new DemandeAdapter(this, listeAffichee, null);   // listener null : lecture seule, pas de boutons Modifier / Annuler

        liste.setAdapter(adapter);                      // relie l'adapter à la liste
        liste.setEmptyView(txtAucune);                  // affiche le message si la liste est vide

        liste.setOnItemClickListener((p, v, position, id) -> {   // clic sur une ligne de la liste

            Demande d = listeAffichee.get(position);    // demande cliquée

            new AlertDialog.Builder(this)               // boîte de dialogue avec le détail
                    .setTitle(getString(R.string.msg_besoin_en_sang, d.getGroupeSanguin()))
                    .setMessage(DemandeActivity.details(this, d))
                    .setPositiveButton(R.string.msg_fermer, null)   // bouton Fermer
                    .show();
        });

        String[] groupes = new String[Demande.GROUPES_SANGUINS.length + 1];   // tableau des choix du filtre : Tous + 8 groupes
        groupes[0] = TOUS;
        System.arraycopy(Demande.GROUPES_SANGUINS, 0, groupes, 1,   // copie les 8 groupes après Tous
                Demande.GROUPES_SANGUINS.length);

        listeComplete.addAll(new DemandeDB(helper).consulterBesoins());   // appel DAO : lit les besoins dans SQLite

        remplirFiltre(spinnerGroupe, groupes, this::filtrer);   // remplit le Spinner, filtre à chaque choix

        surSaisie(edtRecherche, this::filtrer);         // filtre à chaque lettre tapée

        findViewById(R.id.btnRetourDemandes).setOnClickListener(v -> finish());   // bouton Retour : ferme l'écran

        filtrer();                                      // premier affichage
    }

    // Garde seulement les demandes du groupe choisi qui contiennent le mot recherché
    private void filtrer() {

        if (adapter == null) {
            return;
        }

        String mot = edtRecherche.getText().toString()
                .trim().toLowerCase(Locale.ROOT);

        Object sel = spinnerGroupe.getSelectedItem();   // groupe choisi dans le Spinner
        String groupe = sel == null ? TOUS : sel.toString();

        listeAffichee.clear();

        for (Demande d : listeComplete) {

            if ((TOUS.equals(groupe) || groupe.equals(d.getGroupeSanguin()))   // bon groupe (ou Tous)...
                    && contientMot(mot, d.getEtablissement(), d.getUrgence(),   // ...et mot trouvé dans un des champs
                    d.getDescription(), d.getNomDemandeur())) {

                listeAffichee.add(d);                   // on garde cette demande
            }
        }

        txtNombre.setText(getString(R.string.besoins_nombre, listeAffichee.size()));   // nombre de résultats

        txtAucune.setText(listeComplete.isEmpty()
                ? R.string.besoins_aucun
                : R.string.demande_aucun_resultat);

        adapter.notifyDataSetChanged();                 // redessine la liste
    }
}
