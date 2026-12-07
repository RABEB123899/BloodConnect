package com.example.bloodconnect.activities;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Validation « date et heure dans le futur » (test JVM, sans émulateur). */
// Tests unitaires de la règle : un rendez-vous doit être dans le futur (Donneur), sans téléphone.
public class PrendreRendezVousValidationTest {

    // Date fixe utilisée comme maintenant, pour que le test donne toujours le même résultat
    private static Date maintenant() throws Exception {

        return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT)
                .parse("2026-11-26 14:00");
    }

    // Vérifie qu'un créneau après maintenant est accepté
    @Test
    public void creneauFutur_accepte() throws Exception {

        assertTrue(PrendreRendezVousActivity.estDansLeFutur("2026-11-27", "08:00", maintenant()));
        assertTrue(PrendreRendezVousActivity.estDansLeFutur("2026-11-26", "14:01", maintenant()));
    }

    // Vérifie qu'un créneau passé, ou exactement maintenant, est refusé
    @Test
    public void creneauPasseOuActuel_refuse() throws Exception {

        assertFalse(PrendreRendezVousActivity.estDansLeFutur("2026-11-26", "14:00", maintenant()));
        assertFalse(PrendreRendezVousActivity.estDansLeFutur("2026-11-26", "09:00", maintenant()));
        assertFalse(PrendreRendezVousActivity.estDansLeFutur("2025-01-01", "10:00", maintenant()));
    }

    // Vérifie que des valeurs nulles ou impossibles (mois 13, 25 h) sont refusées
    @Test
    public void valeursInvalides_refusees() throws Exception {

        assertFalse(PrendreRendezVousActivity.estDansLeFutur(null, "10:00", maintenant()));
        assertFalse(PrendreRendezVousActivity.estDansLeFutur("2026-11-27", null, maintenant()));
        assertFalse(PrendreRendezVousActivity.estDansLeFutur("2026-13-40", "10:00", maintenant()));
        assertFalse(PrendreRendezVousActivity.estDansLeFutur("2026-11-27", "25:00", maintenant()));
    }
}
