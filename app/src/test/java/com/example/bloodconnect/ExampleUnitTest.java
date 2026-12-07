package com.example.bloodconnect;

import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * @see <a href="http://d.android.com/tools/testing">Testing documentation</a>
 */
// Test unitaire d'exemple créé par Android Studio (lancé sur l'ordinateur, sans téléphone).
public class ExampleUnitTest {
    // Vérifie que 2 + 2 = 4 : sert seulement à vérifier que JUnit fonctionne
    @Test
    public void addition_isCorrect() {
        assertEquals(4, 2 + 2);                         // assertEquals(attendu, obtenu) : le test échoue si les deux sont différents
    }
}