package fr.codingfactory.kanban.config;

import fr.codingfactory.kanban.exception.KanbanException;
import fr.codingfactory.kanban.exception.LimiteTachesEnCoursException;
import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Projet;
import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.service.ProjetService;
import fr.codingfactory.kanban.service.Statistiques;
import fr.codingfactory.kanban.service.TacheService;
import fr.codingfactory.kanban.service.UtilisateurService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Scénario de démonstration, exécuté une fois après le démarrage,
 * avant le menu console (MenuConsole, @Order(2)).
 */
@Component
@Order(1)
public class DemoKanban implements CommandLineRunner {

    private static final String CHAMP_TRI_TITRE = "titre";

    private final TacheService tacheService;
    private final UtilisateurService utilisateurService;
    private final ProjetService projetService;

    public DemoKanban(TacheService tacheService, UtilisateurService utilisateurService,
                      ProjetService projetService) {
        this.tacheService = tacheService;
        this.utilisateurService = utilisateurService;
        this.projetService = projetService;
    }

    @Override
    public void run(String... args) {
        System.out.println();
        System.out.println("=== Au démarrage : " + tacheService.compter() + " tâche(s) enregistrée(s) ===");

        if (utilisateurService.compter() == 0) {
            creerDonneesDeDemo();
        } else {
            utilisateurService.garantirAdministrateurDemonstration("alice@kanban.fr");
        }

        System.out.println("\n--- Toutes les tâches ---");
        tacheService.lister().forEach(System.out::println);

        System.out.println("\n--- Tâches EN_COURS ---");
        tacheService.parStatut(Statut.EN_COURS).forEach(System.out::println);

        System.out.println("\n--- Une transition interdite ---");
        Tache derniere = tacheService.lister().get(tacheService.lister().size() - 1);
        try {
            tacheService.changerStatut(derniere.getId(), Statut.TERMINEE);
        } catch (KanbanException e) {
            System.out.println("Refusé : " + e.getMessage());
        }

        demoGestion();

        System.out.println("\n--- Statistiques ---");
        Statistiques stats = tacheService.statistiques();
        System.out.println("Par statut      : " + stats.nombreParStatutComplet());
        System.out.println("Avancement      : " + Math.round(stats.tauxAvancement()) + " %");
        System.out.println(stats.resumeParUtilisateur());

        demoRecherche();
        demoProjets();
        demoCommentaires();
        demoHistorique();
        demoPagination();
        utilisateurService.trouverParEmail("alice@kanban.fr").ifPresent(this::demoLimiteEnCours);
        demoStatistiques();
        System.out.println();
    }

    /** US-10 : atteindre la limite, vérifier les deux refus, puis libérer une place. */
    private void demoLimiteEnCours(Utilisateur utilisateur) {
        int limiteTachesEnCours = tacheService.getLimiteTachesEnCours();
        System.out.println("\n--- Limite de tâches en cours par personne (" + limiteTachesEnCours + ") ---");
        long dejaEnCours = tacheService.assigneesA(utilisateur.getId()).stream()
                .filter(tache -> tache.getStatut() == Statut.EN_COURS)
                .count();
        if (dejaEnCours >= limiteTachesEnCours) {
            System.out.println(utilisateur.getNom() + " est déjà à la limite : démonstration ignorée.");
            return;
        }

        List<Tache> temporaires = new ArrayList<>();
        try {
            for (long nombre = dejaEnCours; nombre < limiteTachesEnCours; nombre++) {
                Tache tache = tacheService.creer("Brouillon US-10", null, Priorite.BASSE, null);
                temporaires.add(tache);
                tacheService.assigner(tache.getId(), utilisateur.getId());
                tacheService.changerStatut(tache.getId(), Statut.EN_COURS);
            }
            System.out.println(utilisateur.getNom() + " a " + limiteTachesEnCours + " tâche(s) en cours.");

            Tache suivante = tacheService.creer("Démarrage US-10", null, Priorite.BASSE, null);
            temporaires.add(suivante);
            tacheService.assigner(suivante.getId(), utilisateur.getId());
            try {
                tacheService.changerStatut(suivante.getId(), Statut.EN_COURS);
            } catch (LimiteTachesEnCoursException e) {
                System.out.println("Démarrage refusé : " + e.getMessage());
            }

            Tache aAttribuer = tacheService.creer("Attribution US-10", null, Priorite.BASSE, null);
            temporaires.add(aAttribuer);
            tacheService.changerStatut(aAttribuer.getId(), Statut.EN_COURS);
            try {
                tacheService.assigner(aAttribuer.getId(), utilisateur.getId());
            } catch (LimiteTachesEnCoursException e) {
                System.out.println("Attribution refusée : " + e.getMessage());
            }

            tacheService.changerStatut(temporaires.get(0).getId(), Statut.EN_REVUE);
            tacheService.changerStatut(suivante.getId(), Statut.EN_COURS);
            System.out.println("Démarrage accepté après avoir libéré une place.");
        } finally {
            for (Tache tache : temporaires) {
                tacheService.supprimer(tache.getId());
            }
        }
    }

    /** US-9 : charge et retards par personne, calculés par la base (group by, count). */
    private void demoStatistiques() {
        System.out.println("\n--- Statistiques calculées par la base ---");
        tacheService.statistiquesParUtilisateur().forEach(System.out::println);

        utilisateurService.trouverParEmail("bob@kanban.fr").ifPresent(bob -> {
            Tache enRetard = tacheService.creer("Brouillon US-9 en retard", null, Priorite.BASSE,
                    LocalDate.now().minusDays(2));
            try {
                tacheService.assigner(enRetard.getId(), bob.getId());
                System.out.println("Avec une tâche de Bob échue depuis 2 jours :");
                tacheService.statistiquesParUtilisateur().forEach(System.out::println);
            } finally {
                tacheService.supprimer(enRetard.getId());
            }
        });
    }

    /** US-6 : ajouter et lister les commentaires, puis vérifier leur suppression avec la tâche. */
    private void demoCommentaires() {
        utilisateurService.trouverParEmail("alice@kanban.fr").ifPresent(alice -> {
            System.out.println("\n--- Commentaires d'une tâche ---");
            Tache temporaire = tacheService.creer("Démonstration des commentaires",
                    null, Priorite.BASSE, null);
            tacheService.ajouterCommentaire(temporaire.getId(), alice.getId(),
                    "La tâche est prête à être relue.");

            tacheService.ajouterCommentaire(temporaire.getId(), alice.getId(),
                    "Relue : on peut la passer en TERMINEE.");
            tacheService.listerCommentaires(temporaire.getId()).forEach(System.out::println);

            try {
                tacheService.ajouterCommentaire(temporaire.getId(), alice.getId(), "   ");
            } catch (IllegalArgumentException e) {
                System.out.println("Refusé : " + e.getMessage());
            }

            // La suppression de la tâche entraîne celle de son commentaire.
            tacheService.supprimer(temporaire.getId());
            System.out.println("Tâche temporaire supprimée.");
        });
    }

    /** US-2 : modifier, supprimer, et refuser une tâche inconnue. */
    private void demoGestion() {
        System.out.println("\n--- Modifier une tâche (conservé au prochain lancement) ---");
        tacheService.rechercher(null, null, null, "README", null).stream().findFirst()
                .ifPresent(t -> System.out.println(tacheService.modifier(t.getId(), null,
                        "Lancer, console H2, schéma des tables", Priorite.MOYENNE,
                        LocalDate.now().plusDays(3))));

        System.out.println("\n--- Créer puis supprimer une tâche ---");
        Tache brouillon = tacheService.creer("Tâche à supprimer", null, Priorite.BASSE, null);
        System.out.println("Créée     : " + brouillon + " -> " + tacheService.compter() + " tâche(s)");
        tacheService.supprimer(brouillon.getId());
        System.out.println("Supprimée : " + tacheService.compter() + " tâche(s)");

        System.out.println("\n--- Une tâche inconnue ---");
        try {
            tacheService.supprimer(999L);
        } catch (KanbanException e) {
            System.out.println("Refusé : " + e.getMessage());
        }
    }

    /** US-4 : requêtes dérivées et recherche multicritère en JPQL. */
    private void demoRecherche() {
        System.out.println("\n--- Recherche : priorité CRITIQUE et mot « base » ---");
        tacheService.rechercher(null, Priorite.CRITIQUE, null, "base", null)
                .forEach(System.out::println);

        System.out.println("\n--- Recherche : étiquette « UX » (insensible à la casse) ---");
        tacheService.rechercher(null, null, null, null, "UX")
                .forEach(System.out::println);

        System.out.println("\n--- Recherche : statut A_FAIRE, sans autre critère ---");
        tacheService.rechercher(Statut.A_FAIRE, null, null, "", null)
                .forEach(System.out::println);

        System.out.println("\n--- Tâches d'Alice ---");
        utilisateurService.trouverParEmail("alice@kanban.fr")
                .ifPresentOrElse(
                        alice -> tacheService.assigneesA(alice.getId()).forEach(System.out::println),
                        () -> System.out.println("Alice n'a pas été trouvée."));

        System.out.println("\n--- Tâches d'un utilisateur inconnu ---");
        try {
            tacheService.assigneesA(999L);
        } catch (KanbanException e) {
            System.out.println("Refusé : " + e.getMessage());
        }
    }

    /** US-5 : tâches rangées en projets, suppression en cascade. */
    private void demoProjets() {
        if (projetService.compter() == 0) {
            creerProjetsDeDemo();
        }

        for (Projet p : projetService.lister()) {
            System.out.println("\n--- " + p + " ---");
            projetService.taches(p.getId()).forEach(System.out::println);
        }

        System.out.println("\n--- Supprimer un projet supprime ses tâches ---");
        Projet temporaire = projetService.creer("Projet temporaire");
        Tache brouillon = tacheService.creer("Tâche de brouillon", null, Priorite.BASSE, null);
        projetService.ajouterTache(temporaire.getId(), brouillon.getId());
        System.out.println("Avant suppression : " + tacheService.compter() + " tâche(s)");
        projetService.supprimer(temporaire.getId());
        System.out.println("Après suppression : " + tacheService.compter() + " tâche(s)");

        System.out.println("\n--- Un projet inconnu ---");
        try {
            projetService.taches(999L);
        } catch (KanbanException e) {
            System.out.println("Refusé : " + e.getMessage());
        }
    }

    /** US-8 : historique des changements de statut. */
    private void demoHistorique() {
        System.out.println("\n--- Historique des changements de statut ---");
        String titre = "Démonstration historique US-8";
        Tache tache = tacheService.rechercher(null, null, null, titre, null).stream()
                .filter(t -> t.getTitre().equals(titre))
                .findFirst()
                .orElseGet(() -> tacheService.creer(titre, null, Priorite.HAUTE, null));
        // Au premier lancement seulement : la tâche fait tout le parcours
        for (Statut suivant : List.of(Statut.EN_COURS, Statut.EN_REVUE, Statut.TERMINEE)) {
            if (tache.getStatut().ordinal() < suivant.ordinal()) {
                tache = tacheService.changerStatut(tache.getId(), suivant);
            }
        }
        Long id = tache.getId();
        tacheService.historique(id).forEach(System.out::println);

        long avant = tacheService.historique(id).size();
        tacheService.changerStatut(id, Statut.TERMINEE);
        try {
            tacheService.changerStatut(id, Statut.A_FAIRE);
        } catch (KanbanException e) {
            System.out.println("Refusé : " + e.getMessage());
        }
        System.out.println("Même statut puis transition refusée : "
                + avant + " -> " + tacheService.historique(id).size() + " changement(s)");

        System.out.println("\n--- Supprimer une tâche supprime son historique ---");
        Tache brouillon = tacheService.creer("Brouillon US-8", null, Priorite.BASSE, null);
        tacheService.changerStatut(brouillon.getId(), Statut.EN_COURS);
        tacheService.changerStatut(brouillon.getId(), Statut.EN_REVUE);
        System.out.println("Changements en base : " + tacheService.compterChangements());
        tacheService.supprimer(brouillon.getId());
        System.out.println("Après suppression   : " + tacheService.compterChangements());

        System.out.println("\n--- Historique d'une tâche inconnue ---");
        try {
            tacheService.historique(999L);
        } catch (KanbanException e) {
            System.out.println("Refusé : " + e.getMessage());
        }
    }

    /** US-11 : tri dynamique et pagination des tâches. */
    private void demoPagination() {

        System.out.println("\n=== US-11 : Tri et pagination ===");

        System.out.println("\n--- Tri par titre ASC ---");
        tacheService.listerTrie(CHAMP_TRI_TITRE, Sort.Direction.ASC)
                .forEach(System.out::println);

        System.out.println("\n--- Tri par titre DESC ---");
        tacheService.listerTrie(CHAMP_TRI_TITRE, Sort.Direction.DESC)
                .forEach(System.out::println);

        System.out.println("\n--- Pagination : 2 tâches par page ---");

        Page<Tache> page = tacheService.listerPagine(0, 2);

        System.out.println("Nombre total de tâches : "
                + page.getTotalElements());

        System.out.println("Nombre total de pages : "
                + page.getTotalPages());

        for (int i = 0; i < page.getTotalPages(); i++) {

            Page<Tache> resultat = tacheService.listerPagine(
                    i, 2, CHAMP_TRI_TITRE, Sort.Direction.ASC);

            System.out.println("\nPage " + (i + 1)
                    + "/" + resultat.getTotalPages());

            resultat.getContent().forEach(System.out::println);
        }

        System.out.println("\n--- Page inexistante ---");

        Page<Tache> pageVide = tacheService.listerPagine(
                page.getTotalPages(), 2);

        System.out.println("Page vide : " + pageVide.isEmpty());

        System.out.println("\n--- Champ de tri invalide ---");

        try {
            tacheService.listerTrie("inconnu", Sort.Direction.ASC);
        } catch (IllegalArgumentException e) {
            System.out.println("Refusé : " + e.getMessage());
        }

        System.out.println("\n--- Pagination invalide ---");

        try {
            tacheService.listerPagine(-1, 2);
        } catch (IllegalArgumentException e) {
            System.out.println("Refusé : " + e.getMessage());
        }

        try {
            tacheService.listerPagine(0, 0);
        } catch (IllegalArgumentException e) {
            System.out.println("Refusé : " + e.getMessage());
        }

        System.out.println("\n=== Fin de la démonstration US-11 ===");
    }

    /** Range les tâches de démonstration dans deux projets (une seule fois). */
    private void creerProjetsDeDemo() {
        System.out.println("Aucun projet : création des projets de démonstration");
        Projet site = projetService.creer("Site vitrine");
        Projet back = projetService.creer("Back-end");
        for (Tache t : tacheService.lister()) {
            Projet cible = t.getEtiquettes().contains("back") ? back : site;
            projetService.ajouterTache(cible.getId(), t.getId());
        }
    }

    private void creerDonneesDeDemo() {
        System.out.println("Base vide : création des données de démonstration");
        Utilisateur alice = utilisateurService.creerPremierAdministrateur("Alice", "alice@kanban.fr");
        Utilisateur bob = utilisateurService.creer(alice, "Bob", "bob@kanban.fr");

        LocalDate j = LocalDate.now();
        Tache t1 = tacheService.creer("Maquetter l'écran d'accueil", "Figma",
                Priorite.HAUTE, j.plusDays(2), "ux");
        Tache t2 = tacheService.creer("Créer la base de données", null,
                Priorite.CRITIQUE, j.plusDays(1), "back", "jpa");
        tacheService.creer("Écrire le README", null, Priorite.BASSE, null, "doc");

        tacheService.assigner(t1.getId(), alice.getId());
        tacheService.assigner(t2.getId(), bob.getId());
        tacheService.changerStatut(t2.getId(), Statut.EN_COURS);
    }
}
