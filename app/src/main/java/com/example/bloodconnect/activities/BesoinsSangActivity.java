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
public class BesoinsSangActivity extends BaseActivity {

    private static final String TOUS = "Tous les groupes";

    private EditText edtRecherche;
    private Spinner spinnerGroupe;
    private TextView txtNombre, txtAucune;

    private DemandeAdapter adapter;

    private final ArrayList<Demande> listeComplete = new ArrayList<>();
    private final ArrayList<Demande> listeAffichee = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        if (!allow("Donneur")) {
            return;
        }

        setContentView(R.layout.activity_demande);

        // Adapter le layout partagé : pas d'ajout côté donneur
        ((TextView) findViewById(R.id.txtTitreDemandes))
                .setText(R.string.besoins_titre);

        findViewById(R.id.btnAjouterDemandeHaut).setVisibility(View.GONE);
        findViewById(R.id.btnNouvelleDemande).setVisibility(View.GONE);

        edtRecherche = findViewById(R.id.edtRechercheDemande);
        edtRecherche.setHint(R.string.besoins_hint_recherche);

        spinnerGroupe = findViewById(R.id.spinnerFiltreDemande);
        txtNombre = findViewById(R.id.txtNombreDemandes);
        txtAucune = findViewById(R.id.txtAucuneDemande);

        ListView liste = findViewById(R.id.listDemandes);

        adapter = new DemandeAdapter(this, listeAffichee, null);

        liste.setAdapter(adapter);
        liste.setEmptyView(txtAucune);

        liste.setOnItemClickListener((p, v, position, id) -> {

            Demande d = listeAffichee.get(position);

            new AlertDialog.Builder(this)
                    .setTitle(getString(R.string.msg_besoin_en_sang, d.getGroupeSanguin()))
                    .setMessage(DemandeActivity.details(this, d))
                    .setPositiveButton(R.string.msg_fermer, null)
                    .show();
        });

        String[] groupes = new String[Demande.GROUPES_SANGUINS.length + 1];
        groupes[0] = TOUS;
        System.arraycopy(Demande.GROUPES_SANGUINS, 0, groupes, 1,
                Demande.GROUPES_SANGUINS.length);

        listeComplete.addAll(new DemandeDB(helper).consulterBesoins());

        remplirFiltre(spinnerGroupe, groupes, this::filtrer);

        surSaisie(edtRecherche, this::filtrer);

        findViewById(R.id.btnRetourDemandes).setOnClickListener(v -> finish());

        filtrer();
    }

    private void filtrer() {

        if (adapter == null) {
            return;
        }

        String mot = edtRecherche.getText().toString()
                .trim().toLowerCase(Locale.ROOT);

        Object sel = spinnerGroupe.getSelectedItem();
        String groupe = sel == null ? TOUS : sel.toString();

        listeAffichee.clear();

        for (Demande d : listeComplete) {

            if ((TOUS.equals(groupe) || groupe.equals(d.getGroupeSanguin()))
                    && contientMot(mot, d.getEtablissement(), d.getUrgence(),
                    d.getDescription(), d.getNomDemandeur())) {

                listeAffichee.add(d);
            }
        }

        txtNombre.setText(getString(R.string.besoins_nombre, listeAffichee.size()));

        txtAucune.setText(listeComplete.isEmpty()
                ? R.string.besoins_aucun
                : R.string.demande_aucun_resultat);

        adapter.notifyDataSetChanged();
    }
}
