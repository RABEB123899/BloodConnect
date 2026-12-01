package com.example.bloodconnect;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.bloodconnect.carte.OsmNominatim;

import org.junit.Test;

import java.util.Arrays;

// Vérification des résultats Nominatim (réponses réelles d'OSM, novembre 2026)
public class OsmNominatimTest {

    @Test
    public void normaliser_supprimeAccentsEtPonctuation() {
        assertEquals("palais des congres sousse", OsmNominatim.normaliser("Palais des Congrès, Sousse"));
    }

    @Test
    public void motsSignificatifs_ignoreMotsVides() {
        assertEquals(Arrays.asList("centre", "transfusion", "tunis"),
                OsmNominatim.motsSignificatifs("Centre de Transfusion de Tunis"));
    }

    @Test
    public void correspond_accepteResultatCoherent() {
        assertTrue(OsmNominatim.correspond("ESPRIT Ariana",
                "Esprit, Rue de Newton, Zone Industrielle Chotrana II, Nkhilet, "
                        + "Délégation Raoued, Gouvernorat Ariana, 2088, Tunisie"));
        // « 2 » s'écrit « II » dans OSM : les nombres ne sont pas exigés
        assertTrue(OsmNominatim.correspond("Lac 2 Tunis",
                "Les Berges du Lac II, Taieb Mhiri, Délégation La Goulette, Tunis, "
                        + "Gouvernorat Tunis, 1053, Tunisie"));
    }

    // Réponse réelle de Nominatim pour « Sousse Palais des Congres » : le Palais
    // des congrès de TUNIS. « Sousse » n'y apparaît que dans le nom de l'autoroute.
    private static final String PALAIS_TUNIS = "Montplaisir, Palais des congrès, Lac du nord, "
            + "Autoroute Tunis - Sousse - Sfax, Habib Thameur, Délégation Bab Bhar, Tunis, "
            + "Gouvernorat Tunis, 1017, Tunisie";
    private static final String AUTOROUTE = "Autoroute Tunis - Sousse - Sfax";

    @Test
    public void correspond_rejetteMauvaiseVille() {
        String demande = "Sousse Palais des Congres";
        assertFalse(OsmNominatim.correspond(demande,
                OsmNominatim.sansVoie(demande, PALAIS_TUNIS, AUTOROUTE)));
    }

    @Test
    public void sansVoie_gardeLaVoieSiLaDemandeEnCiteUne() {
        String demande = "Autoroute Tunis Sousse";
        assertEquals(PALAIS_TUNIS, OsmNominatim.sansVoie(demande, PALAIS_TUNIS, AUTOROUTE));
    }

    @Test
    public void correspond_rejetteTexteVide() {
        assertFalse(OsmNominatim.correspond("de la", "Tunis"));
    }
}
