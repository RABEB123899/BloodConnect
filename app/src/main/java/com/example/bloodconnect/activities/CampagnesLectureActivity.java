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
public class CampagnesLectureActivity extends BaseActivity {

    private EditText edtRecherche;
    private TextView txtNombre, txtAucune;

    private CampagneDonneurAdapter adapter;

    private final ArrayList<Campagne> listeComplete = new ArrayList<>();
    private final ArrayList<Campagne> listeAffichee = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        if (!allow("Demandeur")) {
            return;
        }

        setContentView(R.layout.activity_campagnes_lecture);

        edtRecherche = findViewById(R.id.edtRechercheLecture);
        txtNombre = findViewById(R.id.txtNombreLecture);
        txtAucune = findViewById(R.id.txtAucuneLecture);

        ListView liste = findViewById(R.id.listCampagnesLecture);

        // listener null : pas de bouton d'inscription
        adapter = new CampagneDonneurAdapter(this, listeAffichee,
                new HashMap<>(), null);

        liste.setAdapter(adapter);
        liste.setEmptyView(txtAucune);

        liste.setOnItemClickListener((p, v, position, id) ->
                afficherDetails(listeAffichee.get(position)));

        surSaisie(edtRecherche, this::rechercher);

        findViewById(R.id.btnRetourCampagnesLecture)
                .setOnClickListener(v -> finish());

        listeComplete.addAll(new CampagneDB(helper).consulterCampagnesOuvertes());

        rechercher();
    }

    private void rechercher() {

        String mot = edtRecherche.getText().toString()
                .trim().toLowerCase(Locale.ROOT);

        listeAffichee.clear();

        for (Campagne c : listeComplete) {
            if (contientMot(mot, c.getTitre(), c.getLieu(),
                    c.getNomCentre(), c.getDescription())) {
                listeAffichee.add(c);
            }
        }

        txtNombre.setText(getString(R.string.donneur_nombre_campagnes,
                listeAffichee.size()));

        txtAucune.setText(mot.isEmpty()
                ? R.string.donneur_aucune_campagne
                : R.string.gestion_aucun_resultat);

        adapter.notifyDataSetChanged();
    }

    private void afficherDetails(Campagne c) {

        new AlertDialog.Builder(this)
                .setTitle(c.getTitre())
                .setMessage(getString(R.string.det_campagne,
                        texte(c.getNomCentre()),
                        versAffichage(c.getDate()),
                        c.getLieu(),
                        com.example.bloodconnect.ui.Traduction.libelle(this, c.getStatut()),
                        texte(c.getDescription())))
                .setPositiveButton(R.string.msg_fermer, null)
                .show();
    }
}
