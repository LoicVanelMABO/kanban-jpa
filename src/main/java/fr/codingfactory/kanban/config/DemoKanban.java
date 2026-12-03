package fr.codingfactory.kanban.config;

import fr.codingfactory.kanban.exception.KanbanException;
import fr.codingfactory.kanban.model.ChangementStatut;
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
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * Scénario de démonstration, exécuté une fois après le démarrage,
 * avant le menu console (MenuConsole, @Order(2)).
 */
@Component
@Order(1)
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
        demoHistorique();
        System.out.println();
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

        System.out.println("\n=== US-8 : Historique des changements de statut ===");

        String titre = "Démonstration historique US-8";

        // Retrouver ou créer la tâche de démonstration
        Tache tache = tacheService
                .rechercher(null, null, null, titre, null)
                .stream()
                .filter(t -> t.getTitre().equals(titre))
                .findFirst()
                .orElseGet(() -> tacheService.creer(
                        titre,
                        "Vérification des changements de statut",
                        Priorite.HAUTE,
                        null
                ));

        Long id = tache.getId();

        System.out.println("Tâche concernée : " + tache);

        // Effectuer les transitions selon le statut actuel
        // pour éviter de répéter les changements au redémarrage
        if (tache.getStatut() == Statut.A_FAIRE) {
            tache = tacheService.changerStatut(id, Statut.EN_COURS);
            System.out.println("Transition vers EN_COURS");
        }

        if (tache.getStatut() == Statut.EN_COURS) {
            tache = tacheService.changerStatut(id, Statut.EN_REVUE);
            System.out.println("Transition vers EN_REVUE");
        }

        if (tache.getStatut() == Statut.EN_REVUE) {
            tache = tacheService.changerStatut(id, Statut.TERMINEE);
            System.out.println("Transition vers TERMINEE");
        }

        // Afficher l'historique complet
        System.out.println("\n--- Historique de la tâche #" + id + " ---");

        List<ChangementStatut> historique = tacheService.historique(id);

        historique.forEach(System.out::println);

        System.out.println("Nombre de changements : " + historique.size());

        // Tester un changement vers le même statut
        System.out.println("\n--- Test : statut identique ---");

        int nombreAvant = tacheService.historique(id).size();

        tacheService.changerStatut(id, Statut.TERMINEE);

        int nombreApres = tacheService.historique(id).size();

        System.out.println("Avant : " + nombreAvant);
        System.out.println("Après : " + nombreApres);
        System.out.println("Test réussi : " + (nombreAvant == nombreApres));

        // Tester une transition interdite
        System.out.println("\n--- Test : transition interdite ---");

        try {
            tacheService.changerStatut(id, Statut.A_FAIRE);
            System.out.println("ÉCHEC : la transition aurait dû être refusée");
        } catch (KanbanException e) {
            System.out.println("Refusé : " + e.getMessage());
        }

        System.out.println("Historique inchangé : "
                + (nombreApres == tacheService.historique(id).size()));

        // Tester la consultation d'une tâche inexistante
        System.out.println("\n--- Test : historique d'une tâche inconnue ---");

        try {
            tacheService.historique(-1L);
            System.out.println("ÉCHEC : une exception était attendue");
        } catch (KanbanException e) {
            System.out.println("Refusé : " + e.getMessage());
        }

        System.out.println("\n--- Test : suppression en cascade ---");

        // Créer une tâche temporaire
        Tache temporaire = tacheService.creer(
                "Test cascade US-8",
                null,
                Priorite.BASSE,
                null
        );

        Long temporaireId = temporaire.getId();

        // Générer deux changements de statut
        tacheService.changerStatut(temporaireId, Statut.EN_COURS);
        tacheService.changerStatut(temporaireId, Statut.EN_REVUE);

        System.out.println("ID tâche temporaire : " + temporaireId);

        System.out.println("Historique avant suppression : "
                + tacheService.historique(temporaireId).size());

        // Supprimer la tâche
        tacheService.supprimer(temporaireId);

        System.out.println("Tâche temporaire supprimée.");

        System.out.println("\n--- Test : cascade depuis un projet ---");

        Projet projetTest = projetService.creer("Test projet US-8");

        Tache tacheTest = tacheService.creer(
                "Test historique projet US-8",
                null,
                Priorite.BASSE,
                null
        );

        Long tacheTestId = tacheTest.getId();

        projetService.ajouterTache(projetTest.getId(), tacheTestId);

        tacheService.changerStatut(tacheTestId, Statut.EN_COURS);
        tacheService.changerStatut(tacheTestId, Statut.EN_REVUE);

        System.out.println("ID projet temporaire : " + projetTest.getId());
        System.out.println("ID tâche temporaire : " + tacheTestId);

        System.out.println("Historique avant suppression : "
                + tacheService.historique(tacheTestId).size());

        projetService.supprimer(projetTest.getId());

        System.out.println("Projet temporaire supprimé.");
                
        System.out.println("\n=== Fin de la démonstration US-8 ===");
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
