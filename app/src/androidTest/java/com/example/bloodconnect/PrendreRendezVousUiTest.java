package com.example.bloodconnect;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertEquals;

import android.content.Context;
import android.content.Intent;

import androidx.lifecycle.Lifecycle;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.bloodconnect.activities.PrendreRendezVousActivity;

import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Écran « Prendre un rendez-vous » : validation du formulaire
 * (aucun rendez-vous n'est enregistré par ces tests).
 */
@RunWith(AndroidJUnit4.class)
// Tests d'interface (Espresso) de la prise de rendez-vous du Donneur, lancés sur le téléphone.
public class PrendreRendezVousUiTest {

    // Intent de test avec une session (id, nom, rôle) comme après une connexion
    private static Intent intent(String role) {

        Context ctx = InstrumentationRegistry.getInstrumentation().getTargetContext();

        Intent i = new Intent(ctx, PrendreRendezVousActivity.class);
        i.putExtra("id", 999);                          // session simulée
        i.putExtra("nom", "Donneur test");
        i.putExtra("role", role);

        return i;
    }

    // Vérifie que l'écran s'affiche avec la liste des centres
    @Test
    public void ecranAffiche_avecListeDesCentres() {

        try (ActivityScenario<PrendreRendezVousActivity> s =
                     ActivityScenario.launch(intent("Donneur"))) {

            onView(withId(R.id.spinnerCentresRDV)).check(matches(isDisplayed()));

            // Le compte démo est un centre : il apparaît dans la liste
            // (pas forcément en première position si d'autres centres existent)
            s.onActivity(a -> {
                android.widget.Spinner sp = a.findViewById(R.id.spinnerCentresRDV);
                boolean trouve = false;
                for (int i = 0; i < sp.getAdapter().getCount(); i++) {
                    if ("Centre de Transfusion de Tunis".equals(sp.getAdapter().getItem(i))) {
                        trouve = true;
                    }
                }
                org.junit.Assert.assertTrue(trouve);
            });
        }
    }

    // Vérifie l'erreur quand on réserve sans choisir de date
    @Test
    public void reserverSansDate_afficheErreur() {

        try (ActivityScenario<PrendreRendezVousActivity> s =
                     ActivityScenario.launch(intent("Donneur"))) {

            onView(withId(R.id.btnReserverRDV)).perform(scrollTo(), click());

            onView(withId(R.id.txtErreurRDV))
                    .check(matches(withText(R.string.prdv_choisir_date)));
        }
    }

    // Vérifie que l'écran est refusé si le rôle n'est pas Donneur
    @Test
    public void accesRefuse_siPasDonneur() {

        ActivityScenario<PrendreRendezVousActivity> s =
                ActivityScenario.launch(intent("Agent"));

        assertEquals(Lifecycle.State.DESTROYED, s.getState());

        s.close();
    }
}
