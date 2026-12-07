# Diagramme de classes — implémentation réelle de BloodConnect

Diagramme établi à partir du code livré (package `com.example.bloodconnect`).
Format Mermaid : il s'affiche directement sur GitHub / GitLab, dans VS Code (extension Mermaid)
ou sur https://mermaid.live pour l'exporter en PNG/SVG.

## 1. Modèle métier (classes modèles + tables SQLite)

```mermaid
classDiagram
    direction LR

    class User {
        -int id
        -String nom
        -String email
        -String password
        -String telephone
        -String role
        -String statut
        +estActif() boolean
        ROLE_DONNEUR / ROLE_DEMANDEUR / ROLE_AGENT / ROLE_ADMIN
        STATUT_ACTIF / STATUT_DESACTIVE
    }
    note for User "Table user : + colonne disponibilite INTEGER (0/1)\nrôle Agent = centre de transfusion"

    class Campagne {
        -int id
        -String titre
        -String description
        -String date
        -String lieu
        -String statut
        -int agentId
        -String nomCentre
    }

    class Inscription {
        -int id
        -int donneurId
        -int campagneId
        -String dateInscription
        -String statut
        -String nomDonneur (jointure)
        -String emailDonneur (jointure)
        -String telephoneDonneur (jointure)
        -String titreCampagne (jointure)
    }

    class RendezVous {
        -int id
        -int donneurId
        -String nomDonneur (jointure)
        -String email (jointure)
        -String telephone (jointure)
        -String date
        -String heure
        -String statut
    }

    class Demande {
        -int id
        -int demandeurId
        -String groupeSanguin
        -int quantite
        -String urgence
        -String etablissement
        -String dateDemande
        -String dateLimite
        -String description
        -String statut
        +estModifiable() boolean
        +groupeValide(String) boolean
    }

    User "1 Agent" --> "0..*" Campagne : organise
    User "1 Donneur" --> "0..*" Inscription : s'inscrit
    Campagne "1" --> "0..*" Inscription : reçoit
    User "1 Donneur" --> "0..*" RendezVous : prend
    User "1 Agent" --> "0..*" RendezVous : reçoit
    User "1 Demandeur" --> "0..*" Demande : formule
```

Statuts utilisés :

| Entité | Valeurs |
|---|---|
| User.statut | Actif, Désactivé |
| Campagne.statut | Active, Planifiée, Terminée, Annulée |
| Inscription.statut | En attente, Confirmé, Annulé |
| RendezVous.statut | En attente, Confirmé, Annulé |
| Demande.statut | En attente, Acceptée, Refusée, Annulée |
| Demande.urgence | Normale, Urgente, Critique |

## 2. Couche d'accès aux données (DAO)

```mermaid
classDiagram
    direction TB
    class SQLiteOpenHelper
    class MyBaseSQLite {
        DB_NAME = "bloodconnect.db"
        DB_VERSION = 3
        +onConfigure(db) clés étrangères
        +onCreate(db)
        +onUpgrade(db, old, new) migration non destructive
    }
    SQLiteOpenHelper <|-- MyBaseSQLite

    class UserDB {
        +checkUser(email, pwd) User
        +insertUser(User) long
        +emailExiste(email) boolean
        +emailExistePourAutre(email, id) boolean
        +consulterUtilisateurs() List~User~
        +findById(id) User
        +modifierUtilisateur(User) boolean
        +changerStatut(id, statut) boolean
        +compterAdministrateursActifs() long
        +possedeHistorique(id) boolean
        +consulterDisponibilite(id) boolean
        +modifierDisponibilite(id, bool) boolean
    }
    class CampagneDB {
        +ajouterCampagne(Campagne) long
        +consulterCampagnes(agentId) List
        +consulterCampagnesOuvertes() List
        +modifierCampagne(Campagne) boolean
        +supprimerCampagne(id, agentId) boolean
    }
    class InscriptionDB {
        +inscrire(donneurId, campagneId) long
        +desinscrire(donneurId, campagneId) boolean
        +statutsDonneur(donneurId) Map
        +consulterInscriptions(agentId, campagneId) List
        +modifierStatut(id, agentId, statut) boolean
    }
    class RendezVousDB {
        +prendreRendezVous(donneur, agent, date, heure) long
        +creneauDejaPris(donneur, date, heure) boolean
        +listerCentres() List~User~
        +consulterRendezVous(agentId) List
        +confirmerRDV(id, agentId) boolean
        +annulerRDV(id, agentId) boolean
    }
    class DemandeDB {
        +ajouterDemande(Demande) long
        +consulterDemandes(demandeurId) List
        +consulterBesoins() List
        +trouverDemande(id, demandeurId) Demande
        +modifierDemande(Demande) boolean
        +annulerDemande(id, demandeurId) boolean
        +compterDemandes(demandeurId) long
        +compterParStatut(demandeurId, statut) long
    }
    class DashboardDB {
        +countCampagnes(agentId) long
        +countInscriptions(agentId) long
        +countRendezVous(agentId) long
        +countConfirmes(agentId) long
    }
    class AdministrateurDB {
        +compter(table) long
        +compterRole(role) long
        +compterStatutUtilisateur(statut) long
        +compterDonneursDisponibles() long
        +repartitionStatuts(table) Map
        +pochesParGroupe() Map
    }
    MyBaseSQLite <-- UserDB
    MyBaseSQLite <-- CampagneDB
    MyBaseSQLite <-- InscriptionDB
    MyBaseSQLite <-- RendezVousDB
    MyBaseSQLite <-- DemandeDB
    MyBaseSQLite <-- DashboardDB
    MyBaseSQLite <-- AdministrateurDB
```

## 3. Activités (héritage de BaseActivity)

```mermaid
classDiagram
    direction TB
    class AppCompatActivity
    class BaseActivity {
        #int uid
        #String nom
        #String role
        #MyBaseSQLite helper
        #allow(roles) boolean
        #go(Class) void
        #intentVers(Class) Intent
        #logout() void
        #afficherProfil() void
        #demanderDeconnexion() void
        #choisirDate(EditText, String) void
        #surSaisie(EditText, Runnable) void
        #remplirFiltre(Spinner, String[], Runnable) void
        +versAffichage(String) String
        +versSQLite(String) String
    }
    AppCompatActivity <|-- BaseActivity

    BaseActivity <|-- CentreLoginActivity
    BaseActivity <|-- CreerCompteActivity
    BaseActivity <|-- DonneurActivity
    BaseActivity <|-- PrendreRendezVousActivity
    BaseActivity <|-- DisponibiliteActivity
    BaseActivity <|-- BesoinsSangActivity
    BaseActivity <|-- DemandeurActivity
    BaseActivity <|-- AjouterDemandeActivity
    BaseActivity <|-- DemandeActivity
    BaseActivity <|-- CampagnesLectureActivity
    BaseActivity <|-- AgentActivity
    BaseActivity <|-- CampagneActivity
    BaseActivity <|-- AjouterCampagneActivity
    BaseActivity <|-- InscriptionActivity
    BaseActivity <|-- RendezVousActivity
    BaseActivity <|-- AdministrateurActivity
    BaseActivity <|-- UtilisateurActivity
    BaseActivity <|-- AjouterUtilisateurActivity
    AjouterUtilisateurActivity <|-- ModifierUtilisateurActivity
    BaseActivity <|-- StatistiquesActivity

    note for DonneurActivity "Rôle Donneur"
    note for DemandeurActivity "Rôle Demandeur"
    note for AgentActivity "Rôle Agent"
    note for AdministrateurActivity "Rôle Administrateur"
```

`AjouterDemandeActivity` sert aussi à la **modification** d'une demande (extra `demande_id`),
et `BesoinsSangActivity` réutilise le layout `activity_demande.xml` en lecture seule.
