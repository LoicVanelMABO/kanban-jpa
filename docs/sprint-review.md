# Sprint Review — vendredi 4 décembre 2026 (20 min)

Support : présentation de 14 slides, export à déposer sous `docs/KanbanBoard-Sprint-Review.pptx`. Tableau d'équipe :
<https://claude.ai/artifact/UWhJcCp6ypGfkSpN1MSUgX>

## Déroulé et répartition de la parole (proposition, à valider en équipe)

| Temps  | Partie                                   | Qui                  |
|--------|------------------------------------------|----------------------|
| 1 min  | Le produit, l'équipe, Scrum en 4 jours   | Charbel (PO/SM du jour) |
| 8 min  | Démo en direct (scénario ci-dessous)     | Tout le monde : chacun montre ses stories |
| 5 min  | Conception : entités, relations, choix   | Charbel, Loïc, Dandara |
| 2 min  | Console H2 : les tables et les lignes    | Sabine               |
| 3 min  | Rétrospective                            | Dandara              |
| 1 min  | Non fait et pourquoi                     | Loïc                 |
| reste  | Questions                                | Tout le monde        |

Qui montre quoi pendant la démo (d'après le tableau) :

- **Mob (tous)** : US-1 données conservées, US-2 gérer les tâches, US-4 recherche.
- **Charbel** : US-5 projets, US-7 menu console, US-12 PostgreSQL, bonus N+1 (T-2).
- **Loïc** : US-3 utilisateurs et rôle administrateur, US-9 statistiques en base.
- **Sabine** : US-8 historique des statuts, US-11 tri et pagination.
- **Dandara** : US-6 commentaires, US-10 limite de tâches en cours.

## Avant de commencer (5 min avant)

1. `git switch main && git pull` : la version présentée est celle du tag `v1.0`.
2. Supprimer le dossier `data/` pour partir d'une base neuve.
3. Terminal en grand, police lisible ; navigateur ouvert sur
   <http://localhost:8080/h2-console> (à charger une fois l'application lancée).
4. Optionnel (US-12) : `docker compose up -d` si on montre PostgreSQL.

## Scénario de démo (8 min)

Les frappes à taper sont entre crochets ; `⏎` = Entrée.

1. **Premier lancement** (US-1) : `mvn spring-boot:run`.
   « Au démarrage : 0 tâche(s) » puis « Base vide : création des données ».
   Faire défiler la démonstration : chaque bloc correspond à une story
   (projets, commentaires, historique, tri, limite WIP, statistiques).
2. **Lister** [`1`] : une seule requête SQL s'affiche (bonus T-2).
3. **Créer** [`2`] (US-2) : titre `Préparer la soutenance`, description ⏎,
   priorité [`3`] (HAUTE), échéance `2026-12-04`, étiquettes `review, oral`.
   Noter le numéro affiché (« Créée : #N … »).
4. **Avancer** [`3`] numéro N, ⏎ (= EN_COURS) : l'historique s'affiche (US-8).
5. **Refus métier** [`3`] numéro `1`, [`4`] (TERMINEE) :
   « Transition interdite : A_FAIRE -> TERMINEE ».
6. **Rechercher** [`4`] (US-4) : ⏎ ⏎ ⏎ puis étiquette `ORAL` (insensible à la casse).
7. **Trier et paginer** [`6`] (US-11) : [`3`] échéance, ⏎ (ASC), `2` par page,
   [`N`] page suivante, [`Q`].
8. **Statistiques** [`10`] (US-9) : charge et retards par personne, calculés en base.
9. **Administration** [`7`] `alice@kanban.fr` (US-3) puis [`8`] la liste des
   utilisateurs, et [`9`] nom `Sabine`, email `pas-un-email` : « Email invalide ».
10. **Console H2** (2 min, l'application tourne encore) : voir plus bas.
11. **Arrêt et relance** [`0`] puis `mvn spring-boot:run` :
    « Au démarrage : 5 tâche(s) », pas de nouvelle création de données ;
    [`5`] numéro N : l'historique est toujours là.

Ce que la démo automatique montre aussi (à citer pendant le défilement) :
assigner (US-2), commentaires et suppression en cascade (US-6), limite de
3 tâches en cours refusée puis acceptée (US-10), tâche de Bob en retard (US-9).

## Console H2 (2 min)

JDBC URL `jdbc:h2:file:./data/kanban`, utilisateur `sa`, mot de passe vide.

```sql
SELECT * FROM TACHE;
SELECT * FROM TACHE_ETIQUETTES;
SELECT * FROM UTILISATEUR;
SELECT * FROM CHANGEMENT_STATUT ORDER BY DATE_CHANGEMENT;
SELECT * FROM COMMENTAIRE;
```

Points à dire : les enums sont stockés en texte, `assigne_id` et `projet_id`
sont des clés étrangères, les étiquettes ont leur propre table
(`@ElementCollection`), les ids sont générés par la base.

## Conception (5 min) : les points clés

- 5 entités (Tache, Utilisateur, Projet, ChangementStatut, Commentaire),
  5 repositories Spring Data, des services qui portent les règles métier.
- Relations : `@ManyToOne` côté propriétaire (colonne FK), `@OneToMany(mappedBy)`
  côté inverse ; cascades choisies une par une (projet → tâches → historique,
  commentaires).
- Requêtes : dérivées (`findByStatut`, `countByAssigneIdAndStatut`), JPQL
  multicritère (US-4), agrégat `group by` projeté dans un record (US-9),
  `Sort` / `Pageable` (US-11).
- Transactions : `changerStatut` enregistre le statut et l'historique ensemble.
- Deux bases, un seul code : profil `postgres` (US-12).
- Bonus N+1 : 29 requêtes → 1 avec `@EntityGraph` (voir le README).

## Rétrospective (3 min) — tirée du tableau

- **Continuer** : le mob sur une story difficile ; une branche et une PR par
  story ; le README à jour à chaque story ; lancer deux fois avant de dire « fini ».
- **Arrêter** : les messages de commit vagues ; commencer une story sans regarder
  l'existant ; laisser du code inutilisé.
- **Commencer** : faire relire chaque PR par un autre membre ; nommer PO et SM
  dès le matin ; déplacer soi-même sa carte sur le tableau.

## Questions probables

- *Pourquoi `EAGER` sur les étiquettes ?* Elles sont lues avec la tâche, ce qui
  évite une `LazyInitializationException` hors transaction ; le coût (N+1) est
  corrigé par `@EntityGraph`.
- *Pourquoi pas de rôle chef de projet ?* La US-9 décrit une persona, pas un
  droit ; c'est la US-14, laissée au backlog.
- *Comment passer à PostgreSQL ?* `docker compose up -d` puis
  `mvn spring-boot:run -Dspring-boot.run.profiles=postgres`.
- *Et les tests ?* Pas de tests automatiques (US-13) : vérifications à la main
  sur base neuve et existante, H2 et PostgreSQL ; c'est la suite prévue.
