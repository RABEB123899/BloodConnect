package com.example.bloodconnect.activities;

import android.app.DatePickerDialog;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.bloodconnect.Campagne;
import com.example.bloodconnect.R;
import com.example.bloodconnect.adapters.CampagneAdapter;
import com.example.bloodconnect.database.CampagneDB;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

// Écran de gestion des campagnes du centre : liste, recherche, modification et suppression.
// Acteur : Agent (centre). Il ne voit et ne modifie que ses propres campagnes.
public class CampagneActivity extends BaseActivity {    // héritage : session, msg, go viennent de BaseActivity

    private EditText edtRecherche;
    private TextView txtNombreCampagnes;
    private TextView txtAucuneCampagne;
    private ListView listCampagnes;                     // liste des campagnes

    private CampagneDB campagneDB;                      // DAO de la table campagne
    private CampagneAdapter adapter;                    // adapter qui dessine chaque campagne

    private final ArrayList<Campagne> listeComplete =   // toutes les campagnes du centre
            new ArrayList<>();

    private final ArrayList<Campagne> listeAffichee =   // campagnes après la recherche
            new ArrayList<>();

    private boolean interfacePrete = false;

    // Appelée à l'ouverture : contrôle du rôle, liste, boutons et recherche
    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);             // exécute le onCreate de BaseActivity

        // Vérifier le rôle de l'utilisateur
        if (!allow("Agent")) {                          // contrôle du rôle : réservé à l'Agent
            return;
        }

        setContentView(R.layout.activity_campagne);     // affiche le fichier XML de l'écran

        // Initialisation de la base de données
        campagneDB = new CampagneDB(helper);            // crée le DAO avec le helper de BaseActivity

        // Récupération des composants XML

        edtRecherche = findViewById(R.id.edtRecherche);   // récupère le champ de recherche

        txtNombreCampagnes =
                findViewById(R.id.txtNombreCampagnes);

        txtAucuneCampagne =
                findViewById(R.id.txtAucuneCampagne);

        listCampagnes = findViewById(R.id.listCampagnes);   // récupère la ListView

        // Initialisation de l'adaptateur

        adapter = new CampagneAdapter(                  // crée l'adapter avec un listener pour les boutons
                this,
                listeAffichee,

                new CampagneAdapter.OnCampagneAction() {

                    @Override
                    public void onModifier(Campagne campagne) {   // clic sur Modifier dans une ligne

                        modifierCampagne(campagne);
                    }

                    @Override
                    public void onSupprimer(Campagne campagne) {   // clic sur Supprimer dans une ligne

                        confirmerSuppression(campagne);
                    }
                }
        );

        listCampagnes.setAdapter(adapter);              // relie l'adapter à la ListView

        listCampagnes.setEmptyView(txtAucuneCampagne);   // message si la liste est vide

        // Bouton Retour

        findViewById(R.id.btnRetourCampagnes)           // bouton Retour
                .setOnClickListener(v -> finish());

        // Bouton Ajouter en haut

        findViewById(R.id.btnAjouterHaut)               // ouvre le formulaire d'ajout
                .setOnClickListener(v ->
                        go(AjouterCampagneActivity.class));

        // Bouton Ajouter en bas

        findViewById(R.id.btnNouvelleCampagne)
                .setOnClickListener(v ->
                        go(AjouterCampagneActivity.class));

        // Recherche dynamique

        edtRecherche.addTextChangedListener(            // écoute la saisie dans la recherche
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

                        rechercherCampagnes(s.toString());   // filtre à chaque lettre
                    }

                    // Appelée après la modification du texte
                    @Override
                    public void afterTextChanged(
                            Editable s) {
                    }
                }
        );

        interfacePrete = true;
    }

    // Consulter les campagnes depuis SQLite

    private void chargerCampagnes() {

        listeComplete.clear();

        listeComplete.addAll(                           // appel DAO : SELECT des campagnes du centre
                campagneDB.consulterCampagnes(uid)
        );

        rechercherCampagnes(                            // applique la recherche en cours
                edtRecherche.getText().toString()
        );
    }

    // Rechercher une campagne

    private void rechercherCampagnes(String recherche) {

        listeAffichee.clear();

        String mot = recherche.trim()
                .toLowerCase(Locale.ROOT);

        for (Campagne campagne : listeComplete) {

            if (contient(campagne.getTitre(), mot)      // titre, lieu, statut, description ou date contient le mot
                    || contient(campagne.getLieu(), mot)
                    || contient(campagne.getStatut(), mot)
                    || contient(campagne.getDescription(), mot)
                    || contient(campagne.getDate(), mot)) {

                listeAffichee.add(campagne);            // on garde la campagne
            }
        }

        txtNombreCampagnes.setText(                     // nombre de résultats
                getString(
                        R.string.gestion_nombre_campagnes,
                        listeAffichee.size())
        );

        if (mot.isEmpty()) {

            txtAucuneCampagne.setText(
                    R.string.gestion_aucune_campagne);

        } else {

            txtAucuneCampagne.setText(
                    R.string.gestion_aucun_resultat);
        }

        adapter.notifyDataSetChanged();                 // redessine la liste
    }

    // Vérifie si une valeur contient le mot recherché
    private boolean contient(String valeur, String mot) {

        return valeur != null &&
                valeur.toLowerCase(Locale.ROOT)
                        .contains(mot);
    }

    // Confirmation de suppression

    private void confirmerSuppression(Campagne campagne) {

        new AlertDialog.Builder(this)                   // boîte de confirmation

                .setTitle(R.string.msg_supprimer_la_campagne)

                .setMessage(getString(R.string.msg_supprimer_q, campagne.getTitre()))

                .setPositiveButton(R.string.msg_supprimer,   // bouton Supprimer
                        (dialog, which) ->
                                supprimerCampagne(campagne)
                )

                .setNegativeButton(R.string.msg_annuler, null)   // bouton Annuler

                .show();
    }

    // Supprimer une campagne dans SQLite

    private void supprimerCampagne(Campagne campagne) {

        try {

            boolean resultat =                          // appel DAO : DELETE de la campagne
                    campagneDB.supprimerCampagne(
                            campagne.getId(),
                            uid
                    );

            if (resultat) {                             // suppression réussie

                msg(getString(R.string.msg_campagne_supprimee_avec_succes));   // Toast de succès

                chargerCampagnes();                     // recharge la liste

            } else {

                msg(getString(R.string.msg_impossible_de_supprimer_la_campagne));
            }

        } catch (SQLiteConstraintException e) {         // refus de la clé étrangère : des inscriptions utilisent cette campagne

            msg(getString(R.string.msg_cette_campagne_possede_des_inscriptions));

        } catch (SQLiteException e) {                   // autre erreur de la base

            msg(getString(R.string.msg_erreur_lors_de_la_suppression));
        }
    }

    // Modifier une campagne

    private void modifierCampagne(Campagne campagne) {   // formulaire construit en Java (sans fichier XML)

        ScrollView scrollView = new ScrollView(this);   // zone qui défile

        LinearLayout layout = new LinearLayout(this);   // conteneur vertical des champs

        layout.setOrientation(LinearLayout.VERTICAL);

        layout.setPadding(
                dp(20), dp(10), dp(20), dp(15));

        scrollView.addView(layout);

        // Champ Titre

        EditText titre = ajouterChamp(                  // champ titre pré-rempli
                layout,
                getString(R.string.champ_titre),
                campagne.getTitre()
        );

        // Champ Description

        EditText description = ajouterChamp(
                layout,
                getString(R.string.champ_description),
                campagne.getDescription()
        );

        description.setSingleLine(false);

        // Champ Date

        EditText date = ajouterChamp(                   // champ date pré-rempli (JJ/MM/AAAA)
                layout,
                getString(R.string.champ_date),
                dateAffichage(campagne.getDate())
        );

        date.setFocusable(false);                       // pas de clavier : on choisit dans le calendrier

        date.setClickable(true);

        date.setOnClickListener(v ->                    // clic : ouvre le DatePicker
                choisirDate(date));

        // Champ Lieu

        EditText lieu = ajouterChamp(
                layout,
                getString(R.string.champ_lieu),
                campagne.getLieu()
        );

        // Champ Statut

        TextView labelStatut = new TextView(this);

        labelStatut.setText(R.string.gestion_label_statut);

        layout.addView(labelStatut);

        Spinner spinner = new Spinner(this);            // liste déroulante des statuts

        String[] statuts = {
                "Active",
                "Planifiée",
                "Terminée",
                "Annulée"
        };

        ArrayAdapter<String> statutAdapter =            // adapter du Spinner
                new com.example.bloodconnect.ui.AdaptateurTraduit(this, statuts);

        statutAdapter.setDropDownViewResource(
                com.example.bloodconnect.R.layout.bc_spinner_dropdown_item
        );

        spinner.setAdapter(statutAdapter);              // remplit le Spinner

        // Présentation : même liste déroulante arrondie que dans les formulaires
        spinner.setBackgroundResource(R.drawable.bg_spinner);
        spinner.setMinimumHeight(Math.round(52 * getResources().getDisplayMetrics().density));
        spinner.setPopupBackgroundResource(R.drawable.bg_popup);

        layout.addView(spinner);                        // ajoute le Spinner au formulaire

        // Sélectionner le statut actuel

        for (int i = 0; i < statuts.length; i++) {

            if (statuts[i].equals(campagne.getStatut())) {   // statut actuel de la campagne

                spinner.setSelection(i);                // le sélectionne

                break;
            }
        }

        // Boîte de dialogue de modification

        AlertDialog dialog =                            // boîte de dialogue qui contient le formulaire
                new AlertDialog.Builder(this)

                        .setTitle(R.string.msg_modifier_la_campagne)

                        .setView(scrollView)            // contenu : notre formulaire

                        .setPositiveButton(R.string.msg_enregistrer, null)   // null : on gère le clic nous-mêmes pour garder la boîte ouverte en cas d'erreur

                        .setNegativeButton(R.string.msg_annuler, null)

                        .create();                      // crée la boîte sans l'afficher

        dialog.show();                                  // affiche la boîte

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setTextColor(0xFFD3122F);

        // Enregistrer les modifications

        dialog.getButton(AlertDialog.BUTTON_POSITIVE)   // bouton Enregistrer
                .setOnClickListener(v -> {              // clic sur Enregistrer

                    String nouveauTitre =
                            titre.getText()
                                    .toString().trim();

                    String nouveauLieu =
                            lieu.getText()
                                    .toString().trim();

                    // JJ/MM/AAAA à l'écran -> AAAA-MM-JJ dans SQLite
                    String nouvelleDate = dateSQLite(
                            date.getText()
                                    .toString().trim());

                    // Validation du titre

                    if (nouveauTitre.isEmpty()) {       // titre obligatoire

                        titre.setError(getString(R.string.msg_titre_obligatoire));   // message sous le champ

                        return;
                    }

                    // Validation de la date

                    if (nouvelleDate.isEmpty()) {

                        date.setError(getString(R.string.msg_date_obligatoire));

                        return;
                    }

                    // Validation du lieu

                    if (nouveauLieu.isEmpty()) {

                        lieu.setError(getString(R.string.msg_lieu_obligatoire));

                        return;
                    }

                    // Créer un objet Campagne modifié

                    Campagne modifiee = new Campagne(   // objet avec les nouvelles valeurs
                            nouveauTitre,
                            description.getText()
                                    .toString().trim(),
                            nouvelleDate,
                            nouveauLieu,
                            spinner.getSelectedItem()
                                    .toString(),
                            uid                         // id du centre connecté
                    );

                    modifiee.setId(campagne.getId());   // même id que la campagne d'origine

                    // Modifier dans SQLite

                    try {

                        boolean resultat =              // appel DAO : UPDATE de la campagne
                                campagneDB.modifierCampagne(
                                        modifiee);

                        if (resultat) {

                            msg(getString(R.string.msg_campagne_modifiee_avec_succes));   // Toast de succès

                            dialog.dismiss();           // ferme la boîte

                            chargerCampagnes();         // recharge la liste

                        } else {

                            msg(getString(R.string.msg_modification_impossible));
                        }

                    } catch (SQLiteException e) {

                        msg(getString(R.string.msg_erreur_lors_de_la_modification));
                    }
                });
    }

    // Créer les champs du formulaire de modification

    private EditText ajouterChamp(
            LinearLayout layout,
            String label,
            String valeur) {

        TextView textView = new TextView(this);         // libellé du champ

        textView.setText(label);

        textView.setTextSize(14);

        layout.addView(textView);

        EditText editText = new EditText(this);         // champ de saisie

        editText.setText(valeur);                       // valeur actuelle

        editText.setTextSize(14);

        editText.setSingleLine(true);

        editText.setBackgroundResource(
                R.drawable.inputstyle);

        editText.setPadding(
                dp(12), dp(10), dp(12), dp(10));

        LinearLayout.LayoutParams params =              // largeur totale, hauteur selon le contenu
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        params.setMargins(
                0, dp(5), 0, dp(12));

        layout.addView(editText, params);               // ajoute le champ au formulaire

        return editText;                                // renvoie le champ pour lire sa valeur plus tard
    }

    // Convertir dp en pixels

    private int dp(int valeur) {

        return Math.round(                              // arrondi de valeur x densité de l écran
                valeur * getResources()
                        .getDisplayMetrics().density
        );
    }

    // Sélectionner une nouvelle date

    private void choisirDate(EditText champDate) {

        Calendar calendar = Calendar.getInstance();     // date d'aujourd'hui par défaut

        // Le champ contient JJ/MM/AAAA
        String[] parties = champDate.getText()
                .toString().split("/");

        if (parties.length == 3) {                      // si le champ contient déjà une date, on la reprend

            try {

                calendar.set(
                        Integer.parseInt(parties[2]),
                        Integer.parseInt(parties[1]) - 1,
                        Integer.parseInt(parties[0])
                );

            } catch (NumberFormatException e) {

                calendar = Calendar.getInstance();
            }
        }

        DatePickerDialog dialog =                       // boîte calendrier
                new DatePickerDialog(
                        this,

                        (view, year, month, day) -> {   // appelée quand la date est choisie

                            String nouvelleDate =
                                    String.format(
                                            Locale.FRANCE,
                                            "%02d/%02d/%04d",
                                            day,
                                            month + 1,
                                            year
                                    );

                            champDate.setText(nouvelleDate);   // écrit la date JJ/MM/AAAA

                            champDate.setError(null);
                        },

                        calendar.get(Calendar.YEAR),
                        calendar.get(Calendar.MONTH),
                        calendar.get(Calendar.DAY_OF_MONTH)
                );

        dialog.show();                                  // affiche le calendrier
    }

    // Convertir AAAA-MM-JJ (SQLite) en JJ/MM/AAAA (affichage)

    private String dateAffichage(String date) {

        if (date == null) {

            return "";
        }

        String[] parties = date.split("-");             // découpe année, mois, jour

        if (parties.length == 3) {

            return parties[2] + "/" +
                    parties[1] + "/" +
                    parties[0];
        }

        return date;
    }

    // Convertir JJ/MM/AAAA (affichage) en AAAA-MM-JJ (SQLite)

    private String dateSQLite(String date) {

        String[] parties = date.split("/");             // découpe jour, mois, année

        if (parties.length == 3) {

            return parties[2] + "-" +
                    parties[1] + "-" +
                    parties[0];
        }

        return date;
    }

    // Actualiser automatiquement les campagnes

    @Override
    protected void onResume() {                         // appelée à chaque retour sur l'écran

        super.onResume();

        if (interfacePrete) {

            chargerCampagnes();                         // recharge les données à jour
        }
    }
}

