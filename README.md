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

    === Au démarrage : 3 tâche(s) enregistrée(s) ===

Pour repartir d'une base neuve : arrêter l'application et supprimer le dossier `data/`.

## Console H2

Pendant que l'application tourne : <http://localhost:8080/h2-console>

| Champ     | Valeur                       |
|-----------|------------------------------|
| JDBC URL  | `jdbc:h2:file:./data/kanban` |
| User Name | `sa`                         |
| Password  | _(vide)_                     |

Requêtes utiles : `SELECT * FROM TACHE`, `SELECT * FROM TACHE_ETIQUETTES`,
`SELECT * FROM UTILISATEUR`.

## Organisation du code

    config/       DemoKanban (scénario de démonstration, exécuté au démarrage)
    service/      TacheService, UtilisateurService, ProjetService (règles métier), Statistiques (streams)
    repository/   TacheRepository, UtilisateurRepository, ProjetRepository (interfaces Spring Data JPA)
    model/        Tache, Utilisateur, Projet (entités), Statut, Priorite (enums)
    exception/    exceptions métier (KanbanException et ses sous-classes)

Seuls les services utilisent les repositories ; les règles métier restent dans
les entités et les services.

## Schéma des tables

```
UTILISATEUR                 TACHE                          TACHE_ETIQUETTES
-----------                 -----                          ----------------
id (PK)        <──┐         id (PK)              <──────── tache_id (FK)
nom                └─────── assigne_id (FK, null)          etiquette
email (unique)        ┌──── projet_id  (FK, null)
                      │     titre (100)
PROJET                │     description (1000)
------                │     statut   (texte, enum)
id (PK)        <──────┘     priorite (texte, enum)
nom (100)                   echeance (date, null)
```

- `Tache.assigne` : `@ManyToOne` vers `Utilisateur` → colonne `assigne_id`.
- `Tache.projet` : `@ManyToOne` vers `Projet` → colonne `projet_id`. C'est le côté
  propriétaire ; `Projet.taches` est le côté inverse (`@OneToMany(mappedBy = "projet")`).
- `Tache.etiquettes` : `@ElementCollection` → table `tache_etiquettes`.
- Enums stockés en texte (`EnumType.STRING`), ids générés par la base (`IDENTITY`).

## User stories

| ID   | Story                                   | Priorité | État     |
|------|-----------------------------------------|----------|----------|
| US-1 | Données conservées à l'arrêt            | Must     | Terminée |
| US-2 | Gérer les tâches                        | Must     | Terminée |
| US-3 | Gérer les utilisateurs                  | Must     | À faire  |
| US-4 | Rechercher des tâches                   | Must     | Terminée |
| US-5 | Organiser les tâches en projets         | Must     | Terminée |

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
- **Requêtes dérivées** pour les cas simples : `findByStatut`, `findByAssigneId`,
  `findByTitreContainingIgnoreCase`, `countByStatut`,
  `UtilisateurRepository.findByEmailIgnoreCase`.

## Non fait et pourquoi

_À compléter en fin de projet._
