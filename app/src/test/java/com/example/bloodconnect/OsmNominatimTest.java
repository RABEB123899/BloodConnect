package com.example.bloodconnect;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.bloodconnect.carte.OsmNominatim;

import org.junit.Test;

import java.util.Arrays;

// Vérification des résultats Nominatim (réponses réelles d'OSM, novembre 2026)
// Tests unitaires (sur l'ordinateur, sans réseau) de la vérification des résultats de géocodage.
public class OsmNominatimTest {

    // Vérifie que normaliser enlève les accents, la ponctuation et met en minuscules
    @Test
    public void normaliser_supprimeAccentsEtPonctuation() {
        assertEquals("palais des congres sousse", OsmNominatim.normaliser("Palais des Congrès, Sousse"));
    }

    // Vérifie que les petits mots (de, des, la...) sont ignorés
    @Test
    public void motsSignificatifs_ignoreMotsVides() {
        assertEquals(Arrays.asList("centre", "transfusion", "tunis"),
                OsmNominatim.motsSignificatifs("Centre de Transfusion de Tunis"));
    }

    // Vérifie qu'un bon résultat est accepté (et que les nombres ne sont pas exigés)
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

    // Vérifie qu'un résultat dans une autre ville (Tunis au lieu de Sousse) est refusé
    @Test
    public void correspond_rejetteMauvaiseVille() {
        String demande = "Sousse Palais des Congres";
        assertFalse(OsmNominatim.correspond(demande,
                OsmNominatim.sansVoie(demande, PALAIS_TUNIS, AUTOROUTE)));
    }

    // Vérifie que le nom de la voie est gardé quand la demande cite elle-même une voie
    @Test
    public void sansVoie_gardeLaVoieSiLaDemandeEnCiteUne() {
        String demande = "Autoroute Tunis Sousse";
        assertEquals(PALAIS_TUNIS, OsmNominatim.sansVoie(demande, PALAIS_TUNIS, AUTOROUTE));
    }

    // Vérifie qu'une demande sans mot significatif ne correspond à rien
    @Test
    public void correspond_rejetteTexteVide() {
        assertFalse(OsmNominatim.correspond("de la", "Tunis"));
    }
}
