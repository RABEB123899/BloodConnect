package com.example.bloodconnect;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.bloodconnect.database.AdministrateurDB;
import com.example.bloodconnect.database.CampagneDB;
import com.example.bloodconnect.database.DemandeDB;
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
 * Tests des modules Demandeur et Administrateur sur une base en mémoire
 * (la base réelle bloodconnect.db n'est pas modifiée).
 */
@RunWith(AndroidJUnit4.class)
// Tests instrumentés (sur le téléphone) des demandes de sang, de l'administration et des règles du Donneur.
// Ils utilisent une base en mémoire (nom null) : la vraie base de l'application n'est pas touchée.
public class DemandeAdminDatabaseTest {

    private MyBaseSQLite helper;
    private UserDB userDB;
    private DemandeDB demandeDB;
    private AdministrateurDB adminDB;
    private CampagneDB campagneDB;
    private InscriptionDB inscriptionDB;

    private int demandeurId;
    private int autreDemandeurId;
    private int donneurId;
    private int agentId;

    // @Before : exécutée avant CHAQUE test, crée une base neuve et des comptes de test
    @Before
    public void setUp() {

        Context context = InstrumentationRegistry
                .getInstrumentation().getTargetContext();

        helper = new MyBaseSQLite(context, null);       // null = base en mémoire, effacée à la fin

        userDB = new UserDB(helper);
        userDB.open();

        demandeDB = new DemandeDB(helper);
        adminDB = new AdministrateurDB(helper);
        campagneDB = new CampagneDB(helper);
        inscriptionDB = new InscriptionDB(helper);

        agentId = userDB.checkUser("agent@demo.tn", "Demo1234").getId();

        demandeurId = (int) userDB.insertUser(new User(0, "Dem Un",
                "dem1@test.tn", "secret1", "22222222", User.ROLE_DEMANDEUR));

        autreDemandeurId = (int) userDB.insertUser(new User(0, "Dem Deux",
                "dem2@test.tn", "secret2", "33333333", User.ROLE_DEMANDEUR));

        donneurId = (int) userDB.insertUser(new User(0, "Don Un",
                "don1@test.tn", "secret3", "44444444", User.ROLE_DONNEUR));
    }

    // @After : exécutée après chaque test, ferme la base
    @After
    public void tearDown() {
        userDB.close();
    }

    // Date d'aujourd'hui décalée de quelques jours (AAAA-MM-JJ)
    private static String jour(int decalage) {

        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_MONTH, decalage);

        return new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(c.getTime());
    }

    // Ajoute une demande de test et renvoie son id
    private int creerDemande(int demandeur, String groupe, int quantite) {

        Demande d = new Demande();
        d.setDemandeurId(demandeur);
        d.setGroupeSanguin(groupe);
        d.setQuantite(quantite);
        d.setUrgence("Urgente");
        d.setEtablissement("Hôpital Test");
        d.setDateDemande(jour(0));
        d.setDateLimite(jour(7));
        d.setDescription("Test");

        long id = demandeDB.ajouterDemande(d);
        assertNotEquals(-1, id);

        return (int) id;
    }

    // ---------- Demandes ----------

    // Vérifie qu'une nouvelle demande est En attente
    @Test
    public void ajouterDemande_statutInitialEnAttente() {

        int id = creerDemande(demandeurId, "O+", 3);

        Demande d = demandeDB.trouverDemande(id, demandeurId);

        assertNotNull(d);
        assertEquals(Demande.STATUT_EN_ATTENTE, d.getStatut());
        assertEquals("O+", d.getGroupeSanguin());
        assertEquals(3, d.getQuantite());
    }

    // Vérifie que chaque demandeur ne voit que ses demandes
    @Test
    public void consulterDemandes_seulementCellesDuDemandeur() {

        creerDemande(demandeurId, "A+", 1);
        creerDemande(demandeurId, "B-", 2);
        creerDemande(autreDemandeurId, "AB+", 4);

        assertEquals(2, demandeDB.consulterDemandes(demandeurId).size());
        assertEquals(1, demandeDB.consulterDemandes(autreDemandeurId).size());
    }

    // Vérifie qu'un demandeur ne peut ni lire ni modifier la demande d'un autre
    @Test
    public void modifierDemande_interditPourUnAutreDemandeur() {

        int id = creerDemande(demandeurId, "A+", 1);

        Demande d = demandeDB.trouverDemande(id, demandeurId);
        d.setQuantite(5);

        // Tentative par un autre demandeur
        d.setDemandeurId(autreDemandeurId);
        assertFalse(demandeDB.modifierDemande(d));

        // Le demandeur lui-même
        d.setDemandeurId(demandeurId);
        assertTrue(demandeDB.modifierDemande(d));
        assertEquals(5, demandeDB.trouverDemande(id, demandeurId).getQuantite());

        // Un autre demandeur ne peut même pas la lire
        assertNull(demandeDB.trouverDemande(id, autreDemandeurId));
    }

    // Vérifie que l'annulation garde la ligne (historique) et ne peut pas être faite deux fois
    @Test
    public void annulerDemande_conserveHistoriqueEtInterditDoubleAnnulation() {

        int id = creerDemande(demandeurId, "O-", 2);

        assertFalse(demandeDB.annulerDemande(id, autreDemandeurId));
        assertTrue(demandeDB.annulerDemande(id, demandeurId));
        assertFalse(demandeDB.annulerDemande(id, demandeurId));

        Demande d = demandeDB.trouverDemande(id, demandeurId);
        assertNotNull("La demande annulée est conservée", d);
        assertEquals(Demande.STATUT_ANNULEE, d.getStatut());

        // Une demande annulée n'est plus modifiable
        d.setQuantite(9);
        assertFalse(demandeDB.modifierDemande(d));
    }

    // Vérifie les compteurs par statut du tableau de bord Demandeur
    @Test
    public void compteurs_demandeur() {

        int a = creerDemande(demandeurId, "A+", 1);
        int b = creerDemande(demandeurId, "B+", 1);
        creerDemande(demandeurId, "O+", 1);

        demandeDB.annulerDemande(a, demandeurId);

        // Statuts Acceptée / Refusée posés directement (aucun écran ne les gère)
        SQLiteDatabase db = helper.getWritableDatabase();
        db.execSQL("UPDATE demande SET statut = ? WHERE id = ?",
                new Object[]{Demande.STATUT_ACCEPTEE, b});

        assertEquals(3, demandeDB.compterDemandes(demandeurId));
        assertEquals(1, demandeDB.compterParStatut(demandeurId, Demande.STATUT_EN_ATTENTE));
        assertEquals(1, demandeDB.compterParStatut(demandeurId, Demande.STATUT_ACCEPTEE));
        assertEquals(0, demandeDB.compterParStatut(demandeurId, Demande.STATUT_REFUSEE));
        assertEquals(1, demandeDB.compterParStatut(demandeurId, Demande.STATUT_ANNULEE));
    }

    // Vérifie que les besoins en sang excluent les demandes annulées ou dont la date est passée
    @Test
    public void besoins_exclutAnnuleesEtPerimees() {

        int visible = creerDemande(demandeurId, "A+", 1);
        int annulee = creerDemande(demandeurId, "B+", 1);
        demandeDB.annulerDemande(annulee, demandeurId);

        // Demande dont la date limite est passée
        helper.getWritableDatabase().execSQL(
                "INSERT INTO demande (demandeur_id, groupe_sanguin, quantite, " +
                        "urgence, etablissement, date_demande, date_limite, statut) " +
                        "VALUES (?, 'O+', 1, 'Normale', 'H', '2000-01-01', '2000-01-02', 'En attente')",
                new Object[]{demandeurId});

        ArrayList<Demande> besoins = demandeDB.consulterBesoins();

        assertEquals(1, besoins.size());
        assertEquals(visible, besoins.get(0).getId());
        assertEquals("Dem Un", besoins.get(0).getNomDemandeur());
    }

    // Vérifie que la contrainte CHECK refuse une quantité nulle (exception attendue)
    @Test(expected = android.database.sqlite.SQLiteConstraintException.class)
    public void demande_quantiteNulleRefuseeParSQLite() {

        helper.getWritableDatabase().execSQL(
                "INSERT INTO demande (demandeur_id, groupe_sanguin, quantite, " +
                        "urgence, etablissement, date_demande, date_limite) " +
                        "VALUES (?, 'O+', 0, 'Normale', 'H', '2026-01-01', '2026-01-02')",
                new Object[]{demandeurId});
    }

    // Vérifie que la FOREIGN KEY refuse un demandeur inexistant (exception attendue)
    @Test(expected = android.database.sqlite.SQLiteConstraintException.class)
    public void demande_demandeurInexistantRefuse() {

        helper.getWritableDatabase().execSQL(
                "INSERT INTO demande (demandeur_id, groupe_sanguin, quantite, " +
                        "urgence, etablissement, date_demande, date_limite) " +
                        "VALUES (9999, 'O+', 1, 'Normale', 'H', '2026-01-01', '2026-01-02')");
    }

    // ---------- Administration ----------

    // Vérifie que le compte administrateur est créé par onCreate
    @Test
    public void compteAdmin_creeParOnCreate() {

        User admin = userDB.checkUser("admin@demo.tn", "Demo1234");

        assertNotNull(admin);
        assertEquals(User.ROLE_ADMIN, admin.getRole());
        assertTrue(admin.estActif());
        assertEquals(1, userDB.compterAdministrateursActifs());
    }

    // Vérifie qu'un compte désactivé ne peut plus se connecter mais garde son historique
    @Test
    public void desactiver_bloqueLaConnexionEtConserveHistorique() {

        int id = creerDemande(demandeurId, "A+", 1);

        assertTrue(userDB.changerStatut(demandeurId, User.STATUT_DESACTIVE));

        User u = userDB.checkUser("dem1@test.tn", "secret1");
        assertNotNull(u);
        assertFalse("Compte désactivé => connexion refusée", u.estActif());

        // L'historique est conservé
        assertNotNull(demandeDB.trouverDemande(id, demandeurId));
        assertTrue(userDB.possedeHistorique(demandeurId));

        // Réactivation
        assertTrue(userDB.changerStatut(demandeurId, User.STATUT_ACTIF));
        assertTrue(userDB.checkUser("dem1@test.tn", "secret1").estActif());
    }

    // Vérifie l'unicité de l'email et que le mot de passe vide ne change pas
    @Test
    public void modifierUtilisateur_emailUniqueEtMotDePasseInchange() {

        assertTrue(userDB.emailExistePourAutre("dem2@test.tn", demandeurId));
        assertFalse(userDB.emailExistePourAutre("dem1@test.tn", demandeurId));

        User u = userDB.findById(demandeurId);
        u.setNom("Dem Modifié");
        u.setTelephone("55555555");
        u.setPassword(null); // vide = inchangé

        assertTrue(userDB.modifierUtilisateur(u));

        User relu = userDB.checkUser("dem1@test.tn", "secret1");
        assertNotNull("Mot de passe conservé", relu);
        assertEquals("Dem Modifié", relu.getNom());
        assertEquals("55555555", relu.getTelephone());
    }

    // Vérifie les statistiques globales de l'Administrateur
    @Test
    public void statistiquesGlobales() {

        creerDemande(demandeurId, "A+", 2);
        creerDemande(autreDemandeurId, "A+", 3);

        int c = (int) campagneDB.ajouterCampagne(new Campagne(
                "C", "d", jour(5), "Tunis", "Active", agentId));
        inscriptionDB.inscrire(donneurId, c);
        new RendezVousDB(helper).prendreRendezVous(donneurId, agentId, jour(3), "10:00");

        // 1 agent + 1 admin (onCreate) + 2 demandeurs + 1 donneur
        assertEquals(5, adminDB.compter("user"));
        assertEquals(1, adminDB.compterRole(User.ROLE_DONNEUR));
        assertEquals(2, adminDB.compterRole(User.ROLE_DEMANDEUR));
        assertEquals(1, adminDB.compterRole(User.ROLE_AGENT));
        assertEquals(1, adminDB.compter("campagne"));
        assertEquals(2, adminDB.compter("demande"));
        assertEquals(1, adminDB.compter("inscription"));
        assertEquals(1, adminDB.compter("rendez_vous"));

        Map<String, Long> poches = adminDB.pochesParGroupe();
        assertEquals(Long.valueOf(5), poches.get("A+"));
    }

    // Vérifie que la liste blanche refuse une table inconnue (exception attendue)
    @Test(expected = IllegalArgumentException.class)
    public void statistiques_tableInconnueRefusee() {
        adminDB.compter("user; DROP TABLE user");
    }

    // ---------- Règles Donneur ----------

    // Vérifie qu'on ne peut pas s'inscrire à une campagne annulée, terminée ou passée
    @Test
    public void inscription_campagneAnnuleeOuTermineeRefusee() {

        int annulee = (int) campagneDB.ajouterCampagne(new Campagne(
                "A", "d", jour(5), "Tunis", "Annulée", agentId));
        int terminee = (int) campagneDB.ajouterCampagne(new Campagne(
                "T", "d", jour(5), "Tunis", "Terminée", agentId));
        int passee = (int) campagneDB.ajouterCampagne(new Campagne(
                "P", "d", "2000-01-01", "Tunis", "Active", agentId));

        assertEquals(InscriptionDB.CAMPAGNE_FERMEE, inscriptionDB.inscrire(donneurId, annulee));
        assertEquals(InscriptionDB.CAMPAGNE_FERMEE, inscriptionDB.inscrire(donneurId, terminee));
        assertEquals(InscriptionDB.CAMPAGNE_FERMEE, inscriptionDB.inscrire(donneurId, passee));
        assertTrue(inscriptionDB.statutsDonneur(donneurId).isEmpty());
    }

    // Vérifie qu'un centre désactivé n'apparaît plus pour les rendez-vous
    @Test
    public void centreDesactive_nePeutPlusRecevoirDeRendezVous() {

        assertEquals(1, new RendezVousDB(helper).listerCentres().size());

        userDB.changerStatut(agentId, User.STATUT_DESACTIVE);

        assertTrue(new RendezVousDB(helper).listerCentres().isEmpty());
    }

    // Vérifie que la disponibilité est enregistrée en 1 / 0 dans SQLite
    @Test
    public void disponibilite_enregistreeEn0Et1() {

        assertTrue(userDB.consulterDisponibilite(donneurId));
        assertTrue(userDB.modifierDisponibilite(donneurId, false));
        assertFalse(userDB.consulterDisponibilite(donneurId));

        long valeur = android.database.DatabaseUtils.longForQuery(
                helper.getReadableDatabase(),
                "SELECT disponibilite FROM user WHERE id = ?",
                new String[]{String.valueOf(donneurId)});
        assertEquals(0, valeur);
    }
}
