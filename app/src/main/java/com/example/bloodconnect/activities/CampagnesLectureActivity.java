package com.example.bloodconnect.activities;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.bloodconnect.Campagne;
import com.example.bloodconnect.R;
import com.example.bloodconnect.adapters.CampagneDonneurAdapter;
import com.example.bloodconnect.database.CampagneDB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;

// Consultation des campagnes ouvertes en lecture seule (espace Demandeur)
// Acteur : Demandeur. Il voit les campagnes mais ne peut pas s'y inscrire.
public class CampagnesLectureActivity extends BaseActivity {   // héritage : session, recherche, msg viennent de BaseActivity

    private EditText edtRecherche;
    private TextView txtNombre, txtAucune;

    private CampagneDonneurAdapter adapter;             // même adapter que le Donneur

    private final ArrayList<Campagne> listeComplete = new ArrayList<>();   // toutes les campagnes ouvertes
    private final ArrayList<Campagne> listeAffichee = new ArrayList<>();   // campagnes après la recherche

    // Appelée à l'ouverture : contrôle du rôle, liste et recherche
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);             // exécute le onCreate de BaseActivity

        if (!allow("Demandeur")) {                      // contrôle du rôle : réservé au Demandeur
            return;
        }

        setContentView(R.layout.activity_campagnes_lecture);   // affiche le fichier XML de l'écran

        edtRecherche = findViewById(R.id.edtRechercheLecture);   // récupère le champ de recherche
        txtNombre = findViewById(R.id.txtNombreLecture);
        txtAucune = findViewById(R.id.txtAucuneLecture);

        ListView liste = findViewById(R.id.listCampagnesLecture);   // récupère la ListView

        // listener null : pas de bouton d'inscription
        adapter = new CampagneDonneurAdapter(this, listeAffichee,   // crée l'adapter
                new HashMap<>(), null);

        liste.setAdapter(adapter);                      // relie l'adapter à la ListView
        liste.setEmptyView(txtAucune);                  // message si la liste est vide

        liste.setOnItemClickListener((p, v, position, id) ->   // clic sur une ligne : détails
                afficherDetails(listeAffichee.get(position)));

        surSaisie(edtRecherche, this::rechercher);      // recherche à chaque lettre

        findViewById(R.id.btnRetourCampagnesLecture)    // bouton Retour
                .setOnClickListener(v -> finish());

        listeComplete.addAll(new CampagneDB(helper).consulterCampagnesOuvertes());   // appel DAO : campagnes ouvertes dans SQLite

        rechercher();                                   // premier affichage
    }

    // Garde seulement les campagnes qui contiennent le mot recherché
    private void rechercher() {

        String mot = edtRecherche.getText().toString()
                .trim().toLowerCase(Locale.ROOT);

        listeAffichee.clear();

        for (Campagne c : listeComplete) {
            if (contientMot(mot, c.getTitre(), c.getLieu(),   // mot trouvé dans titre, lieu, centre ou description
                    c.getNomCentre(), c.getDescription())) {
                listeAffichee.add(c);                   // on garde la campagne
            }
        }

        txtNombre.setText(getString(R.string.donneur_nombre_campagnes,   // nombre de résultats
                listeAffichee.size()));

        txtAucune.setText(mot.isEmpty()
                ? R.string.donneur_aucune_campagne
                : R.string.gestion_aucun_resultat);

        adapter.notifyDataSetChanged();                 // redessine la liste
    }

    // Affiche le détail d'une campagne dans une boîte de dialogue
    private void afficherDetails(Campagne c) {

        new AlertDialog.Builder(this)                   // boîte de dialogue
                .setTitle(c.getTitre())
                .setMessage(getString(R.string.det_campagne,
                        texte(c.getNomCentre()),
                        versAffichage(c.getDate()),
                        c.getLieu(),
                        com.example.bloodconnect.ui.Traduction.libelle(this, c.getStatut()),
                        texte(c.getDescription())))
                .setPositiveButton(R.string.msg_fermer, null)   // bouton Fermer
                .show();
    }
}
