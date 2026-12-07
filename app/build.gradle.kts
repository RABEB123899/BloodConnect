// Fichier de construction Gradle du module app : version d'Android, réglages et bibliothèques utilisées.
// La commande ./gradlew assembleDebug lit ce fichier pour fabriquer l'APK.
plugins {
    alias(libs.plugins.android.application)             // plugin Android : ce module est une application
}

android {
    namespace = "com.example.bloodconnect"              // paquet Java de la classe R
    compileSdk {
        version = release(37)                           // version d'Android utilisée pour compiler
    }

    defaultConfig {
        applicationId = "com.example.bloodconnect"      // identifiant unique de l'application sur le téléphone
        minSdk = 24                                     // Android 7.0 minimum
        targetSdk = 37                                  // version d'Android visée
        versionCode = 1                                 // numéro de version interne
        versionName = "1.0"                             // version affichée

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"   // lance les tests sur le téléphone (androidTest)

        // Bibliothèque native MapLibre : uniquement ARM 64 bits (téléphones
        // récents) pour réduire la taille de l'APK (~61 Mo -> ~20 Mo)
        ndk {
            abiFilters += "arm64-v8a"
        }
    }

    buildTypes {
        release {                                       // version finale
            optimization {
                enable = false                          // pas de réduction ni d'obfuscation du code
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11    // code Java compilé en Java 11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

// Bibliothèques externes (versions définies dans gradle/libs.versions.toml)
dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)                      // AppCompatActivity, AlertDialog, AppCompatDelegate (langues)
    implementation(libs.constraintlayout)               // ConstraintLayout dans les XML
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.material)                       // composants Material (boutons, cartes)
    implementation(libs.credentials)                    // Credential Manager : connexion Google
    implementation(libs.credentials.play.services.auth)
    implementation(libs.googleid)                       // identifiant Google (GoogleIdTokenCredential)
    implementation(libs.maplibre.android)               // MapLibre : affichage de la carte OpenStreetMap
    implementation(libs.okhttp)                         // OkHttp : requêtes HTTP (tuiles, Nominatim)
    implementation(libs.play.services.location)         // position GPS (FusedLocationProviderClient)
    testImplementation(libs.junit)                      // tests unitaires (app/src/test)
    androidTestImplementation(libs.espresso.core)       // tests d'interface sur le téléphone (app/src/androidTest)
    androidTestImplementation(libs.ext.junit)
}