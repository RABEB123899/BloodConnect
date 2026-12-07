package com.example.bloodconnect.activities;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.bloodconnect.Demande;

import org.junit.Test;

/** Tests unitaires (JVM) des règles de validation d'une demande de sang. */
// Tests unitaires des règles de validation d'une demande de sang (Demandeur), sans téléphone.
public class DemandeValidationTest {

    // Vérifie que la quantité doit être un nombre entre 1 et 20
    @Test
    public void quantite_bornes() {
        assertNull(AjouterDemandeActivity.lireQuantite(""));   // assertNull : la méthode doit renvoyer null (valeur refusée)
        assertNull(AjouterDemandeActivity.lireQuantite("abc"));
        assertNull(AjouterDemandeActivity.lireQuantite("0"));
        assertNull(AjouterDemandeActivity.lireQuantite("21"));
        assertNull(AjouterDemandeActivity.lireQuantite("-3"));
        assertEquals(Integer.valueOf(1), AjouterDemandeActivity.lireQuantite("1"));
        assertEquals(Integer.valueOf(20), AjouterDemandeActivity.lireQuantite(" 20 "));
    }

    // Vérifie les règles de la date limite : format, pas dans le passé, pas avant la date de demande
    @Test
    public void dateLimite_regles() {
        String auj = "2026-11-27";

        assertNotNull(AjouterDemandeActivity.verifierDateLimite("", auj, auj));
        assertNotNull(AjouterDemandeActivity.verifierDateLimite("27/11/2026", auj, auj));
        assertNotNull(AjouterDemandeActivity.verifierDateLimite("2026-11-26", auj, auj));
        assertNull(AjouterDemandeActivity.verifierDateLimite("2026-11-27", auj, auj));
        assertNull(AjouterDemandeActivity.verifierDateLimite("2026-12-05", auj, auj));
        // avant la date de demande (cas d'une modification)
        assertNotNull(AjouterDemandeActivity.verifierDateLimite(
                "2026-11-28", "2026-11-30", auj));
    }

    // Vérifie la liste des 8 groupes sanguins et le refus d'un groupe inconnu
    @Test
    public void groupesSanguins() {
        assertEquals(8, Demande.GROUPES_SANGUINS.length);
        assertTrue(Demande.groupeValide("AB-"));
        assertFalse(Demande.groupeValide("C+"));
        assertFalse(Demande.groupeValide(null));
    }

    // Vérifie la conversion des dates entre affichage (JJ/MM/AAAA) et SQLite (AAAA-MM-JJ)
    @Test
    public void conversionDates() {
        assertEquals("05/12/2026", BaseActivity.versAffichage("2026-12-05"));
        assertEquals("2026-12-05", BaseActivity.versSQLite("05/12/2026"));
        assertEquals("", BaseActivity.versAffichage(null));
    }

    // Vérifie le format du téléphone (8 à 15 chiffres, + facultatif)
    @Test
    public void telephone() {
        assertTrue(AjouterUtilisateurActivity.telephoneValide("+216 22 333 444"));
        assertTrue(AjouterUtilisateurActivity.telephoneValide("22333444"));
        assertFalse(AjouterUtilisateurActivity.telephoneValide("1234"));
        assertFalse(AjouterUtilisateurActivity.telephoneValide("abcdefgh"));
    }
}
