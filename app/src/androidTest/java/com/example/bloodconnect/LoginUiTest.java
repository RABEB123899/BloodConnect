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
public class LoginUiTest {

    private void saisir(String email, String pwd) {

        onView(withId(R.id.email)).perform(replaceText(email));
        onView(withId(R.id.password)).perform(replaceText(pwd), closeSoftKeyboard());
        onView(withId(R.id.login)).perform(click());
    }

    @Test
    public void emailVide_afficheErreur() {

        try (ActivityScenario<CentreLoginActivity> s =
                     ActivityScenario.launch(CentreLoginActivity.class)) {

            saisir("", "Demo1234");

            onView(withId(R.id.email)).check(matches(hasErrorText("Email obligatoire")));
        }
    }

    @Test
    public void emailInvalide_afficheErreur() {

        try (ActivityScenario<CentreLoginActivity> s =
                     ActivityScenario.launch(CentreLoginActivity.class)) {

            saisir("pas-un-email", "Demo1234");

            onView(withId(R.id.email)).check(matches(hasErrorText("Email invalide")));
        }
    }

    @Test
    public void motDePasseVide_afficheErreur() {

        try (ActivityScenario<CentreLoginActivity> s =
                     ActivityScenario.launch(CentreLoginActivity.class)) {

            saisir("agent@demo.tn", "");

            onView(withId(R.id.password))
                    .check(matches(hasErrorText("Mot de passe obligatoire")));
        }
    }

    @Test
    public void mauvaisIdentifiants_afficheMessage() {

        try (ActivityScenario<CentreLoginActivity> s =
                     ActivityScenario.launch(CentreLoginActivity.class)) {

            saisir("agent@demo.tn", "mauvais");

            onView(withId(R.id.error))
                    .check(matches(withText(R.string.login_identifiants_incorrects)));
        }
    }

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
