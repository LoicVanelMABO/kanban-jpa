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

| Rôle | Mardi | Mercredi | Jeudi   | Vendredi |
|------|-------|----------|---------|----------|
| PO   | Loïc  | Charbel  | Sabine  | Charbel  |
| SM   | Loïc  | Charbel  | Dandara | Charbel  |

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

Une personne a au plus 3 tâches EN_COURS (US-10). La limite se règle dans
`application.properties` (`kanban.limite-taches-en-cours`, au moins 1) ou au
lancement :

    mvn spring-boot:run -Dspring-boot.run.arguments=--kanban.limite-taches-en-cours=5

### Avec PostgreSQL (profil `postgres`, Docker)

Par défaut, l'application utilise H2. Le profil `postgres` la fait tourner sur
une base PostgreSQL 17 lancée par Docker, sans changer une ligne de Java :

    docker compose up -d                                       (démarre PostgreSQL)
    mvn spring-boot:run -Dspring-boot.run.profiles=postgres
    docker compose down                                        (arrête PostgreSQL)

| Paramètre      | Valeur                                    |
|----------------|-------------------------------------------|
| JDBC URL       | `jdbc:postgresql://localhost:5432/kanban` |
| Utilisateur    | `kanban`                                  |
| Mot de passe   | `kanban` (variable `POSTGRES_PASSWORD`)   |

Les données sont gardées dans le volume Docker `kanban-pgdata` ;
`docker compose down -v` efface ce volume et repart d'une base neuve.
Pour consulter les tables : `docker exec -it kanban-postgres psql -U kanban -d kanban`
puis `\dt` ou `SELECT * FROM tache;`. La console H2 est désactivée dans ce profil.

## Menu console

Après la démonstration, un menu permet de piloter le Kanban au clavier :

    ===== Menu Kanban =====
    1. Lister les tâches
    2. Créer une tâche
    3. Changer le statut d'une tâche
    4. Rechercher des tâches
    5. Historique d'une tâche
    6. Trier et paginer les tâches
    7. Se connecter
    --- Pilotage ---
    10. Charge et tâches en retard par personne
    0. Quitter

Connecté comme administrateur (Alice, `alice@kanban.fr`, dans la démo) :

    ===== Menu Kanban — Alice (ADMIN) =====
    1. Lister les tâches
    …
    6. Trier et paginer les tâches
    7. Se déconnecter
    --- Administration ---
    8. Lister les utilisateurs
    9. Créer un utilisateur
    --- Pilotage ---
    10. Charge et tâches en retard par personne
    0. Quitter

- Les choix (priorité, statut) se font par numéro ; **Entrée** garde la valeur
  proposée. Pour le statut, la valeur proposée est la colonne suivante.
- Après un changement de statut, le menu affiche l'historique de la tâche
  (US-8) ; le choix **5** l'affiche pour n'importe quelle tâche.
- Le choix **6** permet de trier et paginer les tâches (US-11) selon
  l'identifiant, le titre, l'échéance ou le statut, dans l'ordre croissant
  (ASC) ou décroissant (DESC).
- Une erreur métier (transition interdite, tâche inconnue) ou une saisie
  invalide affiche un message, et le menu continue.
- Les choix 1 à 6 et 10 sont ouverts à tous, sans connexion. Le choix **7** connecte
  par email (**Entrée** annule) ou déconnecte. Un administrateur voit en plus la
  section Administration (US-3) : lister les utilisateurs et en créer.
  `UtilisateurService` vérifie aussi le rôle : taper 8 ou 9 sans être
  administrateur est refusé.
- Le choix **10** (US-9) affiche, pour chaque personne, ses tâches non terminées
  et combien sont en retard (échéance passée), calculés par la base :

      #1 Alice : 1 tâche(s) non terminée(s), 0 en retard
      #2 Bob : 2 tâche(s) non terminée(s), 1 en retard
- **0** arrête l'application (y compris la console H2). Tout ce qui a été créé
  ou modifié est retrouvé au lancement suivant.
- Le SQL affiché par Hibernate (`show-sql`) s'intercale entre les lignes du
  menu ; pour une démo plus lisible : `mvn spring-boot:run -Dspring-boot.run.arguments=--spring.jpa.show-sql=false`.

### Tri et pagination (US-11)

Le choix **6** propose les critères de tri suivants :

    Champ de tri :
    1. Identifiant
    2. Titre
    3. Échéance
    4. Statut

L'utilisateur choisit ensuite la direction du tri (ASC ou DESC) et le
nombre de tâches à afficher par page.

Exemple : tri par titre croissant, avec deux tâches par page.

    --- Page 1/2 ---
    Nombre total de tâches : 4
    #2 [CRITIQUE] Créer la base de données (EN_COURS)
    #10 [HAUTE] Démonstration historique US-8 (TERMINEE)

    N. Page suivante
    P. Page précédente
    Q. Retour au menu

- **N** : accéder à la page suivante.
- **P** : revenir à la page précédente.
- **Q** : retourner au menu principal.

La navigation est limitée à la première et à la dernière page.
Un numéro de champ inconnu ou une taille de page nulle, négative ou non
numérique est redemandé. Les tâches sans échéance sont toujours affichées
en dernier.

## Console H2

Pendant que l'application tourne : <http://localhost:8080/h2-console>

| Champ     | Valeur                       |
|-----------|------------------------------|
| JDBC URL  | `jdbc:h2:file:./data/kanban` |
| User Name | `sa`                         |
| Password  | _(vide)_                     |

Requêtes utiles : `SELECT * FROM TACHE`, `SELECT * FROM TACHE_ETIQUETTES`,
`SELECT * FROM UTILISATEUR`, `SELECT * FROM PROJET`,
`SELECT * FROM CHANGEMENT_STATUT ORDER BY DATE_CHANGEMENT ASC`,
`SELECT * FROM COMMENTAIRE ORDER BY DATE ASC, ID ASC`.

## Organisation du code

    config/       DemoKanban (scénario de démonstration, exécuté au démarrage), MenuConsole (menu)
    service/      TacheService, UtilisateurService, ProjetService (règles métier), Statistiques (streams)
    repository/   TacheRepository, UtilisateurRepository, ProjetRepository, ChangementStatutRepository,
                  CommentaireRepository ; projection/StatistiqueUtilisateur (record, US-9)
    model/        Tache, Utilisateur, Projet, ChangementStatut, Commentaire (entités), Statut, Priorite (enums)
    exception/    exceptions métier (KanbanException et ses sous-classes)

Seuls les services utilisent les repositories ; les règles métier restent dans
les entités et les services.

## Schéma des tables

```
UTILISATEUR                 TACHE                          TACHE_ETIQUETTES
-----------                 -----                          ----------------
id (PK)        <──┐         id (PK)              <──────── tache_id (FK)
nom (100)         └──────── assigne_id (FK, null)          etiquette
email (254, unique)   ┌──── projet_id (FK, null)
role (texte, enum)    │     titre (100)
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

TACHE                       COMMENTAIRE                    UTILISATEUR
-----                       -----------                    -----------
id (PK)        <─────────── tache_id (FK, obligatoire)
                            auteur_id (FK, obligatoire) ──> id (PK)
                            id (PK)
                            date (date)
                            texte (1000)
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
- `Commentaire.tache` et `Commentaire.auteur` : `@ManyToOne` → colonnes `tache_id`
  et `auteur_id`. `Tache.commentaires` est le côté inverse
  (`@OneToMany(mappedBy = "tache")`) ; supprimer une tâche supprime ses commentaires.

## User stories

| ID   | Story                                   | Priorité | État     |
|------|-----------------------------------------|----------|----------|
| US-1 | Données conservées à l'arrêt            | Must     | Terminée |
| US-2 | Gérer les tâches                        | Must     | Terminée |
| US-3 | Gérer les utilisateurs                  | Must     | Terminée |
| US-4 | Rechercher des tâches                   | Must     | Terminée |
| US-5 | Organiser les tâches en projets         | Must     | Terminée |
| US-6 | Commenter une tâche                     | Should   | Terminée |
| US-7 | Piloter le Kanban depuis un menu console | Should   | Terminée |
| US-8 | Historique des changements de statut    | Should   | Terminée |
| US-9 | Statistiques calculées par la base      | Should   | Terminée |
| US-10 | Limiter les tâches en cours par personne | Could  | Terminée |
| US-11 | Trier et paginer les listes            | Could    | Terminée |
| US-12 | PostgreSQL lancée avec Docker          | Could    | Terminée |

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
- **Historique des changements de statut (US-8)** : chaque changement effectif
  crée un `ChangementStatut` (ancien statut, nouveau statut, date, tâche). Une
  transition interdite ou un changement vers le même statut n'ajoute rien.
  L'entité n'a pas de setter : un événement passé ne se modifie pas.
- **Relation bidirectionnelle et cascade** : `ChangementStatut.tache` porte le
  `@ManyToOne` ; `Tache.historique` est le côté inverse, avec `cascade = ALL` et
  `orphanRemoval = true`. `Tache.ajouterChangementStatut` garde les deux côtés
  cohérents ; le `save` de la tâche enregistre ses nouveaux changements, et
  supprimer une tâche (ou son projet) supprime son historique.
- **Transaction** : `TacheService.changerStatut` porte le `@Transactional` de
  Spring : le nouveau statut et sa ligne d'historique sont enregistrés ensemble,
  ou pas du tout en cas d'exception.
- **Lecture de l'historique** : `findByTacheIdOrderByDateChangementAscIdAsc`,
  par ordre chronologique ; l'id départage deux changements du même instant.
  Le service vérifie d'abord que la tâche existe.
- **Commentaires (US-6)** : un `Commentaire` a un auteur (utilisateur), une date
  et un texte obligatoire (1000 caractères au plus, espaces de bord retirés),
  vérifiés dans le constructeur : un texte vide est refusé avec un message clair
  plutôt qu'une erreur SQL. Pas de setter : un commentaire ne se modifie pas.
  `TacheService.ajouterCommentaire` vérifie que la tâche et l'auteur existent.
  La liste se lit avec `findByTacheIdOrderByDateAscIdAsc` : ordre chronologique,
  l'id départage deux commentaires du même jour.
- **Cascade REMOVE seulement** : `Tache.commentaires` porte `cascade = REMOVE`,
  donc supprimer une tâche (ou son projet, par la cascade du projet) supprime
  ses commentaires. Pas de `ALL` : un commentaire est enregistré par son propre
  repository, pas par le `save` de la tâche ; la liste n'a donc pas de getter
  et n'est jamais lue (elle est LAZY).
- **Statistiques calculées par la base (US-9)** : `TacheRepository.statistiquesParUtilisateur`
  est une seule requête JPQL. `join t.assigne` garde les tâches assignées,
  `group by` regroupe par personne, `count(t.id)` donne la charge (tâches non
  terminées) et `count(case when t.echeance < :aujourdhui then t.id end)` les
  retards : `count` ignore les `null`, donc une tâche sans échéance ou à l'heure
  ne compte pas. La date du jour est passée en paramètre, pour un résultat
  identique sur H2 et PostgreSQL. Les statistiques du jour 1 (`Statistiques`)
  chargent toutes les tâches puis comptent en Java ; ici, seules les lignes
  agrégées sortent de la base.
- **Projection dans un record** : `select new …StatistiqueUtilisateur(…)` construit
  directement le record `StatistiqueUtilisateur` (id, nom, charge, retards) :
  pas d'entité chargée, pas de `Object[]` à décoder. La « charge » de la story
  est le nombre de tâches non terminées (À faire, En cours, En revue).
- **Pas de rôle chef de projet** : la story est écrite « en tant que chef de
  projet » (une persona) et ne demande aucun droit ; le choix 10 est donc ouvert
  à tous (voir US-14 dans « Non fait »).
- **Limite de tâches en cours (US-10)** : la limite vient de `application.properties`
  (`@Value` dans `TacheService`) et est comptée en base par la requête dérivée
  `countByAssigneIdAndStatut`. Elle est vérifiée dans le service à deux moments :
  quand une tâche assignée passe EN_COURS (`changerStatut`) et quand on assigne
  une tâche déjà EN_COURS à quelqu'un d'autre (`assigner`). Un dépassement lève
  `LimiteTachesEnCoursException`, affichée par le menu. Une valeur inférieure à 1
  empêche le démarrage, avec un message qui nomme la propriété.
- **Limite connue (US-10)** : le compte puis l'enregistrement ne sont pas
  atomiques ; deux démarrages exactement simultanés pour la même personne
  pourraient dépasser la limite. Ça n'arrive pas avec un seul menu console ; il
  faudrait sinon un verrou en base.
- **Tri dynamique (US-11)** : `TacheService.listerTrie` utilise `Sort` de
  Spring Data et la méthode `findAll(Sort)` héritée de `JpaRepository`.
  Le tri est directement effectué en base de données (`ORDER BY`), sans
  retrier les résultats en Java.
- **Pagination (US-11)** : `TacheService.listerPagine` utilise `Pageable`
  et `PageRequest.of` avec la méthode `findAll(Pageable)`. Le résultat
  `Page<Tache>` contient les tâches de la page, le nombre total de tâches
  et le nombre total de pages. Les clauses SQL `OFFSET` et `FETCH FIRST`
  limitent les résultats récupérés depuis la base.
- **Surcharge de méthode** : `listerPagine(page, taille)` utilise par défaut
  un tri par identifiant croissant. La surcharge
  `listerPagine(page, taille, champ, direction)` permet de choisir
  dynamiquement le critère et la direction du tri. La méthode `lister()`
  conserve son comportement initial.
- **Dates vides en dernier** : le tri utilise `nullsLast()`. Sans cela, H2
  placerait les tâches sans échéance en tête et PostgreSQL à la fin : le
  résultat dépendrait de la base (US-12).
- **Ordre de tri stable** : un tri secondaire par identifiant croissant
  départage les tâches ayant la même valeur pour le critère principal,
  garantissant un ordre déterministe entre les pages tant que les données
  ne changent pas.
- **Validation des paramètres** : les champs de tri autorisés sont définis
  dans un `Set<String>` (`id`, `titre`, `echeance`, `statut`). La direction
  ne peut pas être nulle, le numéro de page doit être supérieur ou égal à
  zéro et la taille strictement positive. Les méthodes privées `validerTri`,
  `validerPagination` et `construireTri` centralisent les contrôles et la
  construction du tri.
- **Navigation paginée** : `MenuConsole` utilise `hasNext()` et
  `hasPrevious()` pour empêcher la navigation au-delà des pages disponibles.
  Les indices de page commencent à zéro dans Spring Data, mais l'affichage
  utilisateur commence à un.
- **Démonstration US-11** : `DemoKanban.demoPagination()` présente le tri
  croissant et décroissant, la pagination, la combinaison des deux,
  une page inexistante et le refus des paramètres invalides.
  Aucune nouvelle entité, table ou méthode de repository n'est nécessaire.

- **Utilisateurs (US-3)** : nom obligatoire, email validé par une expression
  régulière et enregistré en minuscules sans espaces. L'unicité est vérifiée
  deux fois : par `existsByEmailIgnoreCase` (message clair) et par la contrainte
  UNIQUE en base, qui protège même si deux créations ont lieu en même temps
  (`DataIntegrityViolationException` traduite en `EmailDejaUtiliseException`).
- **Rôle ADMIN / MEMBRE (US-3)** : lister et créer des utilisateurs sont réservés à
  l'administrateur. La règle est vérifiée dans `UtilisateurService` (et pas
  seulement par l'affichage du menu), qui lève `AccesAdministrateurException`.
  La connexion se fait par email, sans mot de passe : c'est une identification,
  pas une sécurité réelle. Elle est facultative pour ne pas bloquer le reste du
  menu. Le premier administrateur (Alice) est créé par la démonstration, sur
  une base vide uniquement.
- **Ajout d'une colonne sur une base existante** : `@ColumnDefault("'MEMBRE'")`
  sur `Utilisateur.role`. Hibernate (`ddl-auto=update`) génère alors
  `add column role … default 'MEMBRE' not null` : les utilisateurs déjà en base
  deviennent membres, sans erreur, sur H2 comme sur PostgreSQL.
- **Deux bases, un seul code (US-12)** : `application-postgres.properties` ne
  remplace que l'URL, l'utilisateur et le mot de passe ; Spring Boot choisit le
  pilote d'après l'URL et Hibernate le dialecte d'après la base. Les entités
  (ids `IDENTITY`, enums en texte) fonctionnent telles quelles sur les deux bases.
  `compose.yaml` décrit le conteneur ; le mot de passe par défaut est un mot de
  passe de développement local, remplaçable par la variable `POSTGRES_PASSWORD`.
  On n'utilise pas le démarrage automatique de Docker par Spring Boot
  (`spring-boot-docker-compose`) : il lancerait PostgreSQL même avec le profil H2.

## Bonus : le problème N+1 et `@EntityGraph` (T-2)

**Le problème.** Lister 24 tâches lançait 29 requêtes SQL : une pour les tâches,
puis une par tâche pour ses étiquettes (`@ElementCollection(fetch = EAGER)`), et
une par assigné et par projet différents (`@ManyToOne` est chargé
immédiatement, mais par une requête séparée). C'est le problème « N+1 » : le
nombre de requêtes grandit avec le nombre de lignes.

**La correction.** Un graphe d'entité nommé sur `Tache`
(`@NamedEntityGraph`, `Tache.GRAPHE_COMPLET` : assigné, projet, étiquettes),
utilisé par les méthodes de liste de `TacheRepository` avec `@EntityGraph`.
Hibernate ajoute les jointures à la requête et charge tout en une fois.
La liste paginée (US-11) ne joint que l'assigné et le projet : joindre une
collection obligerait Hibernate à paginer en mémoire. Ses étiquettes sont lues
par lot grâce à `@BatchSize(size = 50)` (une requête `in (…)` pour toute la page).

**Mesure** (statistiques Hibernate, nombre de requêtes envoyées à la base) :

| Méthode                              | Démo (4 tâches) | + 20 tâches |
|--------------------------------------|-----------------|-------------|
| `lister` (`findAll`)                 | 9 → **1**       | 29 → **1**  |
| `listerTrie` (`findAll(Sort)`)       | 9 → **1**       | 29 → **1**  |
| `listerPagine` (5 par page)          | 9 → **1**       | 11 → **2**  |
| `parStatut` (`findByStatut`)         | 5 → **1**       | 26 → **1**  |
| `rechercher` (JPQL, sans critère)    | 9 → **1**       | 29 → **1**  |
| `assigneesA` (`findByAssigneId`)     | 5 → **2**       | 15 → **2**  |
| `ProjetService.taches` (`findByProjetId`) | 6 → **2**  | 27 → **2**  |

Les deux requêtes restantes de `assigneesA` et `taches` sont voulues : le
service vérifie d'abord que l'utilisateur ou le projet existe. En page : la
requête de la page, puis celle des étiquettes, et le `count` du total quand il
est utile.

**Le voir soi-même.** `show-sql` est activé : au menu, le choix **1** n'affiche
plus qu'un seul `select … from tache … left join … ` au lieu d'une série de
`select … from tache_etiquettes where tache_id=?`.

**Un effet de bord corrigé.** Avec le graphe, PostgreSQL refusait la recherche
quand le mot était absent (`function lower(bytea) does not exist`) : un
paramètre `null` n'a pas de type, et PostgreSQL le recevait comme du binaire.
La requête précise le type : `cast(:mot as String)`. H2 n'était pas concerné.

## Non fait et pourquoi

- **Rôles et droits complets (US-14, Could)** : un rôle « chef de projet » et les
  actions réservées à chaque rôle. Les stories citent l'administrateur (US-3) et
  le chef de projet (US-9) comme utilisateurs, sans demander de gestion de
  droits ; seul le rôle administrateur de la US-3 est fait. Le menu par rôle est
  prêt à recevoir d'autres sections.
- **Tests automatiques des repositories (US-13, Could)** : pas de tests
  `@DataJpaTest`. Chaque story a été vérifiée à la main, en lançant l'application
  sur une base neuve puis sur une base existante, avec H2 et avec PostgreSQL ;
  la démonstration rejoue ces vérifications à chaque lancement. Des tests
  automatiques seraient la suite logique, en commençant par la recherche
  multicritère (US-4) et les statistiques (US-9).
