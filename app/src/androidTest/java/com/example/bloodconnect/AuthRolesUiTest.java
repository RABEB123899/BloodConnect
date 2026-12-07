package com.example.bloodconnect;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.hasErrorText;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static org.junit.Assert.assertEquals;

import android.content.Intent;

import androidx.lifecycle.Lifecycle;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.bloodconnect.activities.AdministrateurActivity;
import com.example.bloodconnect.activities.AjouterDemandeActivity;
import com.example.bloodconnect.activities.CreerCompteActivity;
import com.example.bloodconnect.activities.DemandeurActivity;
import com.example.bloodconnect.activities.UtilisateurActivity;

import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Validation de l'inscription publique et restriction des accès par rôle.
 * Aucun compte n'est créé (tous les cas testés sont refusés).
 */
@RunWith(AndroidJUnit4.class)
// Tests d'interface (Espresso) lancés sur le téléphone : création de compte et contrôle des rôles par allow().
public class AuthRolesUiTest {

    // Remplit le formulaire de création de compte puis clique sur le bouton
    private void remplir(String nom, String email, String tel, String pwd, String conf) {

        onView(withId(R.id.edtNom)).perform(replaceText(nom));   // Espresso : trouve la vue par son id et tape le texte
        onView(withId(R.id.edtEmail)).perform(replaceText(email));
        onView(withId(R.id.edtTelephone)).perform(replaceText(tel));
        onView(withId(R.id.edtPassword)).perform(replaceText(pwd));
        onView(withId(R.id.edtConfirmation)).perform(replaceText(conf), closeSoftKeyboard());
        onView(withId(R.id.btnCreerCompte)).perform(scrollTo(), click());
    }

    // Vérifie les messages d'erreur du formulaire de création de compte (champs invalides, email déjà utilisé)
    @Test
    public void creerCompte_validations() {

        try (ActivityScenario<CreerCompteActivity> s =
                     ActivityScenario.launch(CreerCompteActivity.class)) {

            remplir("", "a@b.tn", "22333444", "secret1", "secret1");
            onView(withId(R.id.edtNom)).check(matches(hasErrorText("Nom obligatoire")));

            remplir("Test", "pas-un-email", "22333444", "secret1", "secret1");
            onView(withId(R.id.edtEmail)).check(matches(hasErrorText("Email invalide")));

            remplir("Test", "test.ui@demo.tn", "12", "secret1", "secret1");
            onView(withId(R.id.edtTelephone)).check(matches(hasErrorText("Téléphone invalide")));

            remplir("Test", "test.ui@demo.tn", "22333444", "abc", "abc");
            onView(withId(R.id.edtPassword)).check(matches(hasErrorText("6 caractères minimum")));

            remplir("Test", "test.ui@demo.tn", "22333444", "secret1", "secret2");
            onView(withId(R.id.edtConfirmation)).check(matches(
                    hasErrorText("Les mots de passe ne correspondent pas")));

            // Email déjà présent dans la base (compte de démonstration)
            remplir("Test", "admin@demo.tn", "22333444", "secret1", "secret1");
            onView(withId(R.id.edtEmail)).check(matches(hasErrorText("Cet email est déjà utilisé")));
        }
    }

    // Lance un écran avec un rôle donné et retourne l'état final de l'activité
    private Lifecycle.State lancer(Class<?> ecran, String role) {

        Intent i = new Intent(ApplicationProvider.getApplicationContext(), ecran);
        i.putExtra("id", 1);
        i.putExtra("nom", "Test");
        i.putExtra("role", role);

        try (ActivityScenario<?> s = ActivityScenario.launch(i)) {   // ouvre l'écran comme le ferait un Intent
            return s.getState();                        // DESTROYED = l'écran a été fermé par allow()
        }
    }

    // Vérifie que les écrans Administrateur sont refusés aux autres rôles
    @Test
    public void ecransAdmin_refusesAuxAutresRoles() {

        assertEquals(Lifecycle.State.DESTROYED, lancer(AdministrateurActivity.class, "Donneur"));
        assertEquals(Lifecycle.State.DESTROYED, lancer(UtilisateurActivity.class, "Agent"));
        assertEquals(Lifecycle.State.DESTROYED, lancer(AdministrateurActivity.class, "Demandeur"));
    }

    // Vérifie que les écrans Demandeur sont refusés aux autres rôles
    @Test
    public void ecransDemandeur_refusesAuxAutresRoles() {

        assertEquals(Lifecycle.State.DESTROYED, lancer(DemandeurActivity.class, "Donneur"));
        assertEquals(Lifecycle.State.DESTROYED, lancer(AjouterDemandeActivity.class, "Administrateur"));
    }

    // Vérifie qu'un écran ouvert sans session (pas d'id ni de rôle) est refusé
    @Test
    public void sansSession_accesRefuse() {

        Intent i = new Intent(ApplicationProvider.getApplicationContext(),
                DemandeurActivity.class);

        try (ActivityScenario<?> s = ActivityScenario.launch(i)) {
            assertEquals(Lifecycle.State.DESTROYED, s.getState());
        }
    }
}
