# KanbanBoard — persistance JPA

Application console Spring Boot 4.1 / Java 17 de gestion de tâches Kanban
(« À faire », « En cours », « En revue », « Terminée »). Les données sont
enregistrées dans une base **H2 en fichier** avec **Spring Data JPA** : elles
survivent à l'arrêt du programme.

Projet Coding Factory · Programmation avancée Java.

## Équipe et rôles

- Charbel SONON
- Loïc Vanel MABOMESI
- Dandara SOUZA GOMES
- Sabine BAOUZ

Les rôles de Product Owner (PO) et de Scrum Master (SM) changent chaque jour :

| Rôle | Mardi | Mercredi | Jeudi | Vendredi |
|------|-------|----------|-------|----------|
| PO   | Loïc  | Charbel  | Loïc  |          |
| SM   | Loïc  | Charbel  | Loïc  |          |

Mardi, le projet n'avait pas encore commencé : Loïc a animé les exercices du jour.

Tableau d'équipe (sprints, user stories, DoD, rôles, rétro) :
<https://claude.ai/artifact/UWhJcCp6ypGfkSpN1MSUgX>

## Lancer

    mvn spring-boot:run      (ou ▶ sur KanbanApplication dans l'IDE)

Le scénario de `DemoKanban` s'affiche dans la console. Au premier lancement, la
base est vide et les données de démonstration sont créées ; aux lancements
suivants, elles sont relues depuis la base :

    === Au démarrage : 4 tâche(s) enregistrée(s) ===

Pour repartir d'une base neuve : arrêter l'application et supprimer le dossier `data/`.

## Menu console

Après la démonstration, un menu permet de piloter le Kanban au clavier :

    ===== Menu Kanban =====
    1. Lister les tâches
    2. Créer une tâche
    3. Changer le statut d'une tâche
    4. Rechercher des tâches
    5. Historique d'une tâche
    0. Quitter

- Les choix (priorité, statut) se font par numéro ; **Entrée** garde la valeur
  proposée. Pour le statut, la valeur proposée est la colonne suivante.
- Après un changement de statut, le menu affiche l'historique de la tâche
  (US-8) ; le choix **5** l'affiche pour n'importe quelle tâche.
- Une erreur métier (transition interdite, tâche inconnue) ou une saisie
  invalide affiche un message, et le menu continue.
- **0** arrête l'application (y compris la console H2). Tout ce qui a été créé
  ou modifié est retrouvé au lancement suivant.
- Le SQL affiché par Hibernate (`show-sql`) s'intercale entre les lignes du
  menu ; pour une démo plus lisible : `mvn spring-boot:run -Dspring-boot.run.arguments=--spring.jpa.show-sql=false`.

## Console H2

Pendant que l'application tourne : <http://localhost:8080/h2-console>

| Champ     | Valeur                       |
|-----------|------------------------------|
| JDBC URL  | `jdbc:h2:file:./data/kanban` |
| User Name | `sa`                         |
| Password  | _(vide)_                     |

Requêtes utiles : `SELECT * FROM TACHE`, `SELECT * FROM TACHE_ETIQUETTES`,
`SELECT * FROM UTILISATEUR`, `SELECT * FROM PROJET`,
`SELECT * FROM CHANGEMENT_STATUT ORDER BY DATE_CHANGEMENT ASC`.

## Organisation du code

    config/       DemoKanban (scénario de démonstration, exécuté au démarrage), MenuConsole (menu)
    service/      TacheService, UtilisateurService, ProjetService (règles métier), Statistiques (streams)
    repository/   TacheRepository, UtilisateurRepository, ProjetRepository, ChangementStatutRepository
    model/        Tache, Utilisateur, Projet, ChangementStatut (entités), Statut, Priorite (enums)
    exception/    exceptions métier (KanbanException et ses sous-classes)

Seuls les services utilisent les repositories ; les règles métier restent dans
les entités et les services.

## Schéma des tables

```
UTILISATEUR                 TACHE                          TACHE_ETIQUETTES
-----------                 -----                          ----------------
id (PK)        <──┐         id (PK)              <──────── tache_id (FK)
nom               └──────── assigne_id (FK, null)          etiquette
email (unique)        ┌──── projet_id (FK, null)
                      │     titre (100)
PROJET                │     description (1000)
------                │     statut (texte, enum)
id (PK)        <──────┘     priorite (texte, enum)
nom (100)                   echeance (date, null)

TACHE                       CHANGEMENT_STATUT
-----                       -----------------
id (PK)        <─────────── tache_id (FK, obligatoire)
                            id (PK)
                            ancien_statut (texte, enum)
                            nouveau_statut (texte, enum)
                            date_changement (timestamp)
```

- `Tache.assigne` : `@ManyToOne` vers `Utilisateur` → colonne `assigne_id`.
- `Tache.projet` : `@ManyToOne` vers `Projet` → colonne `projet_id`. C'est le côté
  propriétaire ; `Projet.taches` est le côté inverse (`@OneToMany(mappedBy = "projet")`).
- `Tache.etiquettes` : `@ElementCollection` → table `tache_etiquettes`.
- Enums stockés en texte (`EnumType.STRING`), ids générés par la base (`IDENTITY`).
- `ChangementStatut.tache` : `@ManyToOne` vers `Tache` → colonne `tache_id`.
  C'est le côté propriétaire ; `Tache.historique` est le côté inverse
  (`@OneToMany(mappedBy = "tache")`). La suppression d'une tâche entraîne
  la suppression de son historique.

## User stories

| ID   | Story                                   | Priorité | État     |
|------|-----------------------------------------|----------|----------|
| US-1 | Données conservées à l'arrêt            | Must     | Terminée |
| US-2 | Gérer les tâches                        | Must     | Terminée |
| US-3 | Gérer les utilisateurs                  | Must     | À faire  |
| US-4 | Rechercher des tâches                   | Must     | Terminée |
| US-5 | Organiser les tâches en projets         | Must     | Terminée |
| US-7 | Piloter le Kanban depuis un menu console | Should   | Terminée |
| US-8 | Historique des changements de statut    | Should   | Terminée |

## Choix de conception

- **equals / hashCode des entités** : égalité sur l'id seulement s'il n'est pas
  null, et `hashCode` constant, pour qu'une entité reste retrouvable dans un
  `Set` avant et après l'attribution de son id par la base.
- **Étiquettes chargées en EAGER** : elles sont lues avec la tâche, ce qui évite
  une `LazyInitializationException` hors d'une requête au repository.
- **`save` après chaque modification** dans les services : sans lui, le
  changement reste dans l'objet Java et n'arrive jamais en base.
- **Modifier une tâche** (`TacheService.modifier`) : un paramètre `null` laisse le
  champ inchangé, et les contrôles restent dans l'entité (titre obligatoire,
  règles de transition dans `changerStatut`). Une tâche ou un utilisateur
  inconnu lève une exception métier (`TacheIntrouvableException`,
  `UtilisateurIntrouvableException`).
- **Recherche multicritère en une seule requête JPQL** (`TacheRepository.rechercher`) :
  chaque critère s'écrit `(:critere is null or …)`, donc un critère `null` est
  ignoré et les critères se combinent. `left join` garde les tâches sans
  assigné ni étiquette ; `distinct` évite qu'une tâche à plusieurs étiquettes
  sorte plusieurs fois. Le service transforme les chaînes vides en `null` et
  met l'étiquette en minuscules ; le mot du titre est comparé en minuscules
  dans la requête.
- **Projets et cascade** : `Projet.taches` porte `cascade = ALL` et
  `orphanRemoval = true`, donc supprimer un projet supprime ses tâches (et
  leurs étiquettes). Les tâches d'un projet se lisent avec
  `TacheRepository.findByProjetId` et non `projet.getTaches()` : cette liste est
  chargée tardivement (LAZY) et sa lecture échouerait hors d'une transaction.
  `Projet` n'expose donc pas de getter pour elle.
- **Menu console** (`MenuConsole`) : un second `CommandLineRunner`, ordonné après
  la démonstration (`@Order(1)` puis `@Order(2)`), qui n'appelle que les
  services. Chaque choix est exécuté dans un `try/catch (KanbanException)`.
  « Quitter » appelle `SpringApplication.exit` : sans cela, le serveur web de la
  console H2 garderait l'application en vie. La fin de l'entrée standard vaut
  « Quitter », ce qui permet de tester le menu avec une entrée redirigée.
- **Requêtes dérivées** pour les cas simples : `findByStatut`, `findByAssigneId`,
  `findByTitreContainingIgnoreCase`, `countByStatut`,
  `UtilisateurRepository.findByEmailIgnoreCase`.
  - **Historique des changements de statut (US-8)** : chaque changement
  effectif génère une entité `ChangementStatut` contenant l'ancien statut,
  le nouveau statut, la tâche concernée et la date du changement
  (`LocalDateTime.now()`). Une transition interdite ou un changement
  vers un statut identique ne génère aucun nouvel enregistrement.
  L'historique ne possède pas de setters afin de préserver les événements
  passés.

- **Relation bidirectionnelle et cascade** : `ChangementStatut.tache`
  porte la relation `@ManyToOne`, tandis que `Tache.historique` utilise
  `@OneToMany` avec `cascade = ALL` et `orphanRemoval = true`.
  La méthode `ajouterChangementStatut` maintient la cohérence de la
  relation. La sauvegarde d'une tâche propage la persistance de ses
  nouveaux changements. La suppression d'une tâche ou de son projet
  supprime également son historique.

- **Transactions** : `TacheService.changerStatut` utilise `@Transactional`
  afin que la modification du statut et l'enregistrement de son historique
  appartiennent à une même transaction. En cas d'exception non vérifiée,
  les modifications sont annulées.

- **Consultation de l'historique** :
  `ChangementStatutRepository.findByTacheIdOrderByDateChangementAsc`
  permet de récupérer les changements d'une tâche dans l'ordre
  chronologique. Le service vérifie préalablement l'existence de la tâche.

- **Démonstration US-8** : `DemoKanban.demoHistorique()` présente
  les changements successifs d'une tâche, l'affichage de son historique,
  le refus des transitions interdites, l'absence de doublon lors d'un
  changement vers le même statut et les suppressions en cascade.

## Non fait et pourquoi

_À compléter en fin de projet._
