package com.example.bloodconnect;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.bloodconnect.database.CampagneDB;
import com.example.bloodconnect.database.DashboardDB;
import com.example.bloodconnect.database.InscriptionDB;
import com.example.bloodconnect.database.MyBaseSQLite;
import com.example.bloodconnect.database.RendezVousDB;
import com.example.bloodconnect.database.UserDB;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;
import java.util.Map;

/**
 * Tests de la couche SQLite sur une base en mémoire
 * (les données réelles de l'application ne sont pas touchées).
 */
@RunWith(AndroidJUnit4.class)
public class DatabaseTest {

    private static final String DATE_PASSEE = "2000-01-01";

    private MyBaseSQLite helper;
    private UserDB userDB;
    private CampagneDB campagneDB;
    private InscriptionDB inscriptionDB;
    private RendezVousDB rendezVousDB;
    private DashboardDB dashboardDB;

    private int agentId;
    private int autreAgentId;
    private int donneurId;

    @Before
    public void setUp() {

        Context context = InstrumentationRegistry
                .getInstrumentation().getTargetContext();

        helper = new MyBaseSQLite(context, null);

        userDB = new UserDB(helper);
        userDB.open();

        campagneDB = new CampagneDB(helper);
        inscriptionDB = new InscriptionDB(helper);
        rendezVousDB = new RendezVousDB(helper);
        dashboardDB = new DashboardDB(helper);

        // Compte agent créé par onCreate()
        User agent = userDB.checkUser("agent@demo.tn", "Demo1234");
        assertNotNull(agent);
        agentId = agent.getId();

        autreAgentId = (int) userDB.insertUser(new User(0, "Autre centre",
                "autre@centre.tn", "pwd", "11111111", "Agent"));

        donneurId = (int) userDB.insertUser(new User(0, "Ali Donneur",
                "ali@mail.tn", "secret", "22222222", "Donneur"));
    }

    @After
    public void tearDown() {

        userDB.close();
    }

    private static String dateFuture() {

        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_MONTH, 10);

        return new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
                .format(c.getTime());
    }

    private int creerCampagne(String titre, String date,
                              String statut, int agent) {

        long id = campagneDB.ajouterCampagne(new Campagne(
                titre, "desc", date, "Tunis", statut, agent));

        assertNotEquals(-1, id);

        return (int) id;
    }

    private int creerRendezVous(int agent, String statut) {

        SQLiteDatabase db = helper.getWritableDatabase();

        ContentValues v = new ContentValues();
        v.put("donneur_id", donneurId);
        v.put("agent_id", agent);
        v.put("date", dateFuture());
        v.put("heure", "10:00");
        v.put("statut", statut);

        return (int) db.insert("rendez_vous", null, v);
    }

    // ---------- Utilisateurs ----------

    @Test
    public void compteDemo_existeAvecRoleAgent() {

        User agent = userDB.checkUser("agent@demo.tn", "Demo1234");

        assertEquals("Agent", agent.getRole());
        assertEquals("Centre de Transfusion de Tunis", agent.getNom());
    }

    @Test
    public void checkUser_mauvaisMotDePasse_retourneNull() {

        assertNull(userDB.checkUser("agent@demo.tn", "faux"));
        assertNull(userDB.checkUser("inconnu@demo.tn", "Demo1234"));
    }

    @Test
    public void insertUser_puisConnexion() {

        User u = userDB.checkUser("ali@mail.tn", "secret");

        assertNotNull(u);
        assertEquals(donneurId, u.getId());
        assertEquals("Donneur", u.getRole());
        assertEquals("22222222", u.getTelephone());
    }

    @Test
    public void emailExiste_etDoublonRefuse() {

        assertTrue(userDB.emailExiste("ali@mail.tn"));
        assertFalse(userDB.emailExiste("personne@mail.tn"));

        long doublon = userDB.insertUser(new User(0, "Copie",
                "ali@mail.tn", "x", "0", "Donneur"));

        assertEquals(-1, doublon);
    }

    // ---------- Campagnes ----------

    @Test
    public void ajouterEtConsulterCampagnes_parCentre() {

        creerCampagne("B", "2030-02-01", "Active", agentId);
        creerCampagne("A", "2030-01-01", "Active", agentId);
        creerCampagne("Autre", "2030-01-15", "Active", autreAgentId);

        ArrayList<Campagne> liste = campagneDB.consulterCampagnes(agentId);

        assertEquals(2, liste.size());
        // Triées par date croissante
        assertEquals("A", liste.get(0).getTitre());
        assertEquals("B", liste.get(1).getTitre());
    }

    @Test
    public void campagnesOuvertes_filtreStatutEtDate() {

        creerCampagne("Active future", dateFuture(), "Active", agentId);
        creerCampagne("Planifiee future", dateFuture(), "Planifiée", autreAgentId);
        creerCampagne("Active passee", DATE_PASSEE, "Active", agentId);
        creerCampagne("Terminee future", dateFuture(), "Terminée", agentId);

        ArrayList<Campagne> ouvertes = campagneDB.consulterCampagnesOuvertes();

        assertEquals(2, ouvertes.size());

        for (Campagne c : ouvertes) {
            assertTrue(c.getTitre().endsWith("future"));
            assertNotNull(c.getNomCentre());
        }
    }

    @Test
    public void modifierCampagne_seulementParSonCentre() {

        int id = creerCampagne("Titre", dateFuture(), "Active", agentId);

        Campagne c = campagneDB.consulterCampagnes(agentId).get(0);
        c.setTitre("Nouveau titre");

        // Un autre centre ne peut pas la modifier
        c.setAgentId(autreAgentId);
        assertFalse(campagneDB.modifierCampagne(c));

        c.setAgentId(agentId);
        assertTrue(campagneDB.modifierCampagne(c));

        Campagne apres = campagneDB.consulterCampagnes(agentId).get(0);
        assertEquals(id, apres.getId());
        assertEquals("Nouveau titre", apres.getTitre());
    }

    @Test
    public void supprimerCampagne_seulementParSonCentre() {

        int id = creerCampagne("Titre", dateFuture(), "Active", agentId);

        assertFalse(campagneDB.supprimerCampagne(id, autreAgentId));
        assertEquals(1, campagneDB.consulterCampagnes(agentId).size());

        assertTrue(campagneDB.supprimerCampagne(id, agentId));
        assertTrue(campagneDB.consulterCampagnes(agentId).isEmpty());
    }

    // ---------- Inscriptions ----------

    @Test
    public void inscrire_puisDoublonRefuse() {

        int campagne = creerCampagne("C", dateFuture(), "Active", agentId);

        assertNotEquals(-1, inscriptionDB.inscrire(donneurId, campagne));
        assertEquals(-1, inscriptionDB.inscrire(donneurId, campagne));

        Map<Integer, String> statuts = inscriptionDB.statutsDonneur(donneurId);
        assertEquals(InscriptionDB.STATUT_EN_ATTENTE, statuts.get(campagne));
    }

    @Test
    public void consulterInscriptions_filtreParCampagne() {

        int c1 = creerCampagne("C1", dateFuture(), "Active", agentId);
        int c2 = creerCampagne("C2", dateFuture(), "Active", agentId);

        inscriptionDB.inscrire(donneurId, c1);
        inscriptionDB.inscrire(donneurId, c2);

        assertEquals(2, inscriptionDB.consulterInscriptions(agentId, -1).size());

        ArrayList<Inscription> l = inscriptionDB.consulterInscriptions(agentId, c1);
        assertEquals(1, l.size());
        assertEquals("C1", l.get(0).getTitreCampagne());
        assertEquals("Ali Donneur", l.get(0).getNomDonneur());

        // Un autre centre ne voit pas ces inscriptions
        assertTrue(inscriptionDB.consulterInscriptions(autreAgentId, -1).isEmpty());
    }

    @Test
    public void modifierStatutInscription_seulementParSonCentre() {

        int c = creerCampagne("C", dateFuture(), "Active", agentId);
        inscriptionDB.inscrire(donneurId, c);

        int inscriptionId = inscriptionDB
                .consulterInscriptions(agentId, c).get(0).getId();

        assertFalse(inscriptionDB.modifierStatut(inscriptionId,
                autreAgentId, InscriptionDB.STATUT_CONFIRME));

        assertTrue(inscriptionDB.modifierStatut(inscriptionId,
                agentId, InscriptionDB.STATUT_CONFIRME));

        assertEquals(InscriptionDB.STATUT_CONFIRME,
                inscriptionDB.statutsDonneur(donneurId).get(c));
    }

    @Test
    public void desinscrire() {

        int c = creerCampagne("C", dateFuture(), "Active", agentId);
        inscriptionDB.inscrire(donneurId, c);

        assertTrue(inscriptionDB.desinscrire(donneurId, c));
        assertFalse(inscriptionDB.desinscrire(donneurId, c));
        assertTrue(inscriptionDB.statutsDonneur(donneurId).isEmpty());
    }

    // ---------- Rendez-vous ----------

    @Test
    public void consulterRendezVous_parCentre() {

        creerRendezVous(agentId, "En attente");
        creerRendezVous(autreAgentId, "En attente");

        ArrayList<RendezVous> l = rendezVousDB.consulterRendezVous(agentId);

        assertEquals(1, l.size());
        assertEquals("Ali Donneur", l.get(0).getNomDonneur());
        assertEquals("10:00", l.get(0).getHeure());
    }

    @Test
    public void confirmerRDV_uniquementEnAttente() {

        int rdv = creerRendezVous(agentId, "En attente");

        assertFalse(rendezVousDB.confirmerRDV(rdv, autreAgentId));
        assertTrue(rendezVousDB.confirmerRDV(rdv, agentId));
        // Déjà confirmé : ne peut pas être reconfirmé
        assertFalse(rendezVousDB.confirmerRDV(rdv, agentId));

        assertEquals("Confirmé",
                rendezVousDB.consulterRendezVous(agentId).get(0).getStatut());
    }

    @Test
    public void annulerRDV_puisPlusModifiable() {

        int rdv = creerRendezVous(agentId, "Confirmé");

        assertTrue(rendezVousDB.annulerRDV(rdv, agentId));
        assertFalse(rendezVousDB.annulerRDV(rdv, agentId));
        assertFalse(rendezVousDB.confirmerRDV(rdv, agentId));

        assertEquals("Annulé",
                rendezVousDB.consulterRendezVous(agentId).get(0).getStatut());
    }

    // ---------- Prendre un rendez-vous (donneur) ----------

    @Test
    public void listerCentres_seulementLesAgents() {

        ArrayList<User> centres = rendezVousDB.listerCentres();

        assertEquals(2, centres.size());

        for (User c : centres) {
            assertNotEquals(donneurId, c.getId());
        }
    }

    @Test
    public void prendreRendezVous_enAttenteEtVisibleParLeCentre() {

        String date = dateFuture();

        long id = rendezVousDB.prendreRendezVous(donneurId, agentId, date, "09:30");

        assertNotEquals(-1, id);

        ArrayList<RendezVous> l = rendezVousDB.consulterRendezVous(agentId);
        assertEquals(1, l.size());
        assertEquals("En attente", l.get(0).getStatut());
        assertEquals(date, l.get(0).getDate());
        assertEquals("09:30", l.get(0).getHeure());
        assertEquals("Ali Donneur", l.get(0).getNomDonneur());

        // Pas visible par un autre centre
        assertTrue(rendezVousDB.consulterRendezVous(autreAgentId).isEmpty());

        // Le centre peut le confirmer
        assertTrue(rendezVousDB.confirmerRDV((int) id, agentId));
        assertEquals(1, dashboardDB.countConfirmes(agentId));
    }

    @Test
    public void prendreRendezVous_creneauDejaPrisRefuse() {

        String date = dateFuture();

        long id = rendezVousDB.prendreRendezVous(donneurId, agentId, date, "10:00");
        assertNotEquals(-1, id);

        assertTrue(rendezVousDB.creneauDejaPris(donneurId, date, "10:00"));

        // Même créneau, même chez un autre centre : refusé
        assertEquals(-1, rendezVousDB.prendreRendezVous(donneurId, autreAgentId, date, "10:00"));

        // Autre heure : accepté
        assertNotEquals(-1, rendezVousDB.prendreRendezVous(donneurId, agentId, date, "11:00"));

        // Après annulation, le créneau est libéré
        assertTrue(rendezVousDB.annulerRDV((int) id, agentId));
        assertFalse(rendezVousDB.creneauDejaPris(donneurId, date, "10:00"));
        assertNotEquals(-1, rendezVousDB.prendreRendezVous(donneurId, agentId, date, "10:00"));
    }

    // ---------- Tableau de bord ----------

    @Test
    public void dashboard_compteurs() {

        int c1 = creerCampagne("C1", dateFuture(), "Active", agentId);
        creerCampagne("C2", dateFuture(), "Active", agentId);
        creerCampagne("Autre", dateFuture(), "Active", autreAgentId);

        inscriptionDB.inscrire(donneurId, c1);

        creerRendezVous(agentId, "En attente");
        creerRendezVous(agentId, "Confirmé");
        creerRendezVous(autreAgentId, "Confirmé");

        assertEquals(2, dashboardDB.countCampagnes(agentId));
        assertEquals(1, dashboardDB.countInscriptions(agentId));
        assertEquals(2, dashboardDB.countRendezVous(agentId));
        assertEquals(1, dashboardDB.countConfirmes(agentId));
    }
}
