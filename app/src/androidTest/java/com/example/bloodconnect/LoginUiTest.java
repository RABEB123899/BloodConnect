package com.example.bloodconnect;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.hasErrorText;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.bloodconnect.activities.CentreLoginActivity;

import org.junit.Test;
import org.junit.runner.RunWith;

/** Tests de l'écran de connexion (compte démo agent@demo.tn). */
@RunWith(AndroidJUnit4.class)
// Tests d'interface (Espresso) de l'écran de connexion, lancés sur le téléphone.
public class LoginUiTest {

    // Tape l'email et le mot de passe puis clique sur Se connecter
    private void saisir(String email, String pwd) {

        onView(withId(R.id.email)).perform(replaceText(email));   // Espresso : trouve le champ par son id et remplace son texte
        onView(withId(R.id.password)).perform(replaceText(pwd), closeSoftKeyboard());
        onView(withId(R.id.login)).perform(click());    // clic sur le bouton
    }

    // Vérifie l'erreur quand l'email est vide
    @Test
    public void emailVide_afficheErreur() {

        try (ActivityScenario<CentreLoginActivity> s =
                     ActivityScenario.launch(CentreLoginActivity.class)) {

            saisir("", "Demo1234");

            onView(withId(R.id.email)).check(matches(hasErrorText("Email obligatoire")));
        }
    }

    // Vérifie l'erreur quand l'email est mal écrit
    @Test
    public void emailInvalide_afficheErreur() {

        try (ActivityScenario<CentreLoginActivity> s =
                     ActivityScenario.launch(CentreLoginActivity.class)) {

            saisir("pas-un-email", "Demo1234");

            onView(withId(R.id.email)).check(matches(hasErrorText("Email invalide")));
        }
    }

    // Vérifie l'erreur quand le mot de passe est vide
    @Test
    public void motDePasseVide_afficheErreur() {

        try (ActivityScenario<CentreLoginActivity> s =
                     ActivityScenario.launch(CentreLoginActivity.class)) {

            saisir("agent@demo.tn", "");

            onView(withId(R.id.password))
                    .check(matches(hasErrorText("Mot de passe obligatoire")));
        }
    }

    // Vérifie le message Identifiants incorrects
    @Test
    public void mauvaisIdentifiants_afficheMessage() {

        try (ActivityScenario<CentreLoginActivity> s =
                     ActivityScenario.launch(CentreLoginActivity.class)) {

            saisir("agent@demo.tn", "mauvais");

            onView(withId(R.id.error))
                    .check(matches(withText(R.string.login_identifiants_incorrects)));
        }
    }

    // Vérifie que le compte Agent de démonstration ouvre son tableau de bord
    @Test
    public void connexionAgent_ouvreTableauDeBord() {

        try (ActivityScenario<CentreLoginActivity> s =
                     ActivityScenario.launch(CentreLoginActivity.class)) {

            saisir("agent@demo.tn", "Demo1234");

            onView(withId(R.id.txtNomCentre)).check(matches(isDisplayed()));
            onView(withId(R.id.txtNbCampagnes)).check(matches(isDisplayed()));
        }
    }
}
