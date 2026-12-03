package fr.codingfactory.kanban.config;

import fr.codingfactory.kanban.exception.KanbanException;
import fr.codingfactory.kanban.model.Commentaire;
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
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * Scénario de démonstration, exécuté une fois après le démarrage.
 * C'est le "main" de notre application console.
 */
@Component
public class DemoKanban implements CommandLineRunner {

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
        System.out.println();
    }

    /** US-6 : ajouter et lister les commentaires, puis vérifier leur suppression avec la tâche. */
    private void demoCommentaires() {
        utilisateurService.trouverParEmail("alice@kanban.fr").ifPresent(alice -> {
            System.out.println("\n--- Commentaires d'une tâche ---");
            Tache temporaire = tacheService.creer("Démonstration des commentaires",
                    null, Priorite.BASSE, null);
            tacheService.ajouterCommentaire(temporaire.getId(), alice.getId(),
                    "La tâche est prête à être relue.");

            for (Commentaire commentaire : tacheService.listerCommentaires(temporaire.getId())) {
                System.out.println(commentaire.getDate() + " - " + commentaire.getAuteur().getNom()
                        + " : " + commentaire.getTexte());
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
        Utilisateur alice = utilisateurService.creer("Alice", "alice@kanban.fr");
        Utilisateur bob = utilisateurService.creer("Bob", "bob@kanban.fr");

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
