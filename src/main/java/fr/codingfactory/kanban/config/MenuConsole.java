package fr.codingfactory.kanban.config;

import fr.codingfactory.kanban.exception.KanbanException;
import fr.codingfactory.kanban.model.ChangementStatut;
import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.repository.projection.StatistiqueUtilisateur;
import fr.codingfactory.kanban.service.TacheService;
import fr.codingfactory.kanban.service.UtilisateurService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.annotation.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

/**
 * Menu console (US-7), lancé après le scénario de démonstration.
 * Il ne passe que par les services. Une erreur métier ou une saisie invalide
 * affiche un message et le menu continue : seul « Quitter » arrête le programme.
 * La connexion est facultative (choix 7) : un administrateur connecté voit en plus
 * la section Administration (US-3).
 */
@Component
@Order(2)
public class MenuConsole implements CommandLineRunner {

    private static final DateTimeFormatter DATE_HEURE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final TacheService tacheService;
    private final UtilisateurService utilisateurService;
    private final ConfigurableApplicationContext contexte;
    private Scanner scanner;
    private Utilisateur utilisateurCourant;

    public MenuConsole(TacheService tacheService, UtilisateurService utilisateurService,
                       ConfigurableApplicationContext contexte) {
        this.tacheService = tacheService;
        this.utilisateurService = utilisateurService;
        this.contexte = contexte;
    }

    @Override
    public void run(String... args) {
        scanner = new Scanner(System.in);
        try {
            boucle();
        } catch (FinDeSaisie e) {
            System.out.println();
        }
        quitter();
    }

    private void boucle() {
        while (true) {
            System.out.println(texteMenu());
            String choix = lire("Votre choix : ");
            try {
                switch (choix) {
                    case "1" -> lister();
                    case "2" -> creer();
                    case "3" -> changerStatut();
                    case "4" -> rechercher();
                    case "5" -> historique(lireId("Numéro de la tâche : "));
                    case "6" -> listerPagine();
                    case "7" -> connecterOuDeconnecter();
                    // Les services refusent les options réservées aux rôles concernés
                    case "8" -> listerUtilisateurs();
                    case "9" -> creerUtilisateur();
                    case "10" -> creerChefDeProjet();
                    case "11" -> afficherStatistiques();
                    case "0" -> { return; }
                    default -> System.out.println("Choix inconnu : tapez un numéro du menu.");
                }
            } catch (KanbanException e) {
                System.out.println("Refusé : " + e.getMessage());
            } catch (IllegalArgumentException e) {
                // règles de l'entité, par exemple un titre vide
                System.out.println("Saisie refusée : " + e.getMessage());
            }
        }
    }

    /** Le menu de base, plus les options réservées aux rôles concernés. */
    private String texteMenu() {
        StringBuilder menu = new StringBuilder("\n===== Menu Kanban");
        if (utilisateurCourant != null) {
            menu.append(" — ").append(utilisateurCourant.getNom())
                    .append(" (").append(utilisateurCourant.getRole()).append(")");
        }
        menu.append("""
                 =====
                1. Lister les tâches
                2. Créer une tâche
                3. Changer le statut d'une tâche
                4. Rechercher des tâches
                5. Historique d'une tâche
                6. Trier et paginer les tâches
                """);
        menu.append(utilisateurCourant == null ? "7. Se connecter\n" : "7. Se déconnecter\n");
        if (utilisateurCourant != null && utilisateurCourant.estAdministrateur()) {
            menu.append("""
                    --- Administration ---
                    8. Lister les utilisateurs
                    9. Créer un utilisateur
                    10. Créer un chef de projet
                    """);
        }
        if (utilisateurCourant != null
                && (utilisateurCourant.estAdministrateur() || utilisateurCourant.estChefDeProjet())) {
            menu.append("""
                    --- Pilotage ---
                    11. Statistiques de charge et tâches en retard
                    """);
        }
        return menu.append("0. Quitter").toString();
    }

    // ---------- Actions ----------

    private void lister() {
        afficher(tacheService.lister());
    }

    /** US-11 : consultation interactive des tâches triées et paginées. */
    private void listerPagine() {
        String champ = choisirChampTri();
        Sort.Direction direction = choisir("Direction", Sort.Direction.values(), Sort.Direction.ASC);
        int taille = lireTaille("Nombre de tâches par page : ");
        int numeroPage = 0;

        while (true) {

            Page<Tache> resultat = tacheService.listerPagine(
                    numeroPage, taille, champ, direction);

            if (resultat.isEmpty()) {
                System.out.println("Aucune tâche.");
                return;
            }

            System.out.println("\n--- Page "
                    + (resultat.getNumber() + 1)
                    + "/" + resultat.getTotalPages() + " ---");

            System.out.println("Nombre total de tâches : "
                    + resultat.getTotalElements());

            afficher(resultat.getContent());

            System.out.println("""
                    N. Page suivante
                    P. Page précédente
                    Q. Retour au menu
                    """);

            String choix = lire("Votre choix : ");

            switch (choix.toUpperCase(Locale.ROOT)) {

                case "N" -> {
                    if (resultat.hasNext()) {
                        numeroPage++;
                    } else {
                        System.out.println("Vous êtes sur la dernière page.");
                    }
                }

                case "P" -> {
                    if (resultat.hasPrevious()) {
                        numeroPage--;
                    } else {
                        System.out.println("Vous êtes sur la première page.");
                    }
                }

                case "Q" -> {
                    return;
                }

                default -> System.out.println("Choix invalide.");
            }
        }
    }

    private void creer() {
        String titre = lire("Titre : ");
        while (titre.isEmpty()) {
            System.out.println("Le titre est obligatoire.");
            titre = lire("Titre : ");
        }
        String description = lireFacultatif("Description (Entrée pour aucune) : ");
        Priorite priorite = choisir("Priorité", Priorite.values(), Priorite.MOYENNE);
        LocalDate echeance = lireDate("Échéance AAAA-MM-JJ (Entrée pour aucune) : ");
        String etiquettes = lireFacultatif("Étiquettes séparées par des virgules (Entrée pour aucune) : ");
        String[] liste = etiquettes == null ? new String[0]
                : Arrays.stream(etiquettes.split(","))
                        .map(String::trim).filter(e -> !e.isEmpty()).toArray(String[]::new);
        System.out.println("Créée : " + tacheService.creer(titre, description, priorite, echeance, liste));
    }

    private void changerStatut() {
        Tache tache = tacheService.trouver(lireId("Numéro de la tâche : "));
        System.out.println("Tâche : " + tache);
        Statut actuel = tache.getStatut();
        Statut suivant = actuel == Statut.TERMINEE ? null : Statut.values()[actuel.ordinal() + 1];
        Statut nouveau = choisir("Nouveau statut", Statut.values(), suivant);
        System.out.println("Enregistré : " + tacheService.changerStatut(tache.getId(), nouveau));
        historique(tache.getId());
    }

    /** Historique des statuts (US-8) ; lève TacheIntrouvableException si la tâche n'existe pas. */
    private void historique(Long id) {
        List<ChangementStatut> changements = tacheService.historique(id);
        System.out.println("Historique de la tâche #" + id + " :");
        if (changements.isEmpty()) {
            System.out.println("  aucun changement de statut");
        }
        for (ChangementStatut c : changements) {
            System.out.println("  " + c.getDateChangement().format(DATE_HEURE) + "  "
                    + c.getAncienStatut() + " -> " + c.getNouveauStatut());
        }
    }

    private void rechercher() {
        System.out.println("Chaque critère est facultatif : Entrée pour l'ignorer.");
        String mot = lireFacultatif("Mot du titre : ");
        Statut statut = choisir("Statut", Statut.values(), null);
        Priorite priorite = choisir("Priorité", Priorite.values(), null);
        String etiquette = lireFacultatif("Étiquette : ");
        afficher(tacheService.rechercher(statut, priorite, null, mot, etiquette));
    }

    /** Connexion par email (pas de mot de passe : c'est une identification). Entrée annule. */
    private void connecterOuDeconnecter() {
        if (utilisateurCourant != null) {
            System.out.println("Déconnecté : " + utilisateurCourant);
            utilisateurCourant = null;
            return;
        }
        String email = lireFacultatif("Email (Entrée pour annuler) : ");
        if (email == null) {
            return;
        }
        utilisateurService.trouverParEmail(email).ifPresentOrElse(
                utilisateur -> {
                    utilisateurCourant = utilisateur;
                    System.out.println("Connecté : " + utilisateur + " (" + utilisateur.getRole() + ")");
                },
                () -> System.out.println("Utilisateur inconnu : " + email));
    }

    private void listerUtilisateurs() {
        List<Utilisateur> utilisateurs = utilisateurService.lister(utilisateurCourant);
        if (utilisateurs.isEmpty()) {
            System.out.println("Aucun utilisateur.");
        } else {
            utilisateurs.forEach(utilisateur ->
                    System.out.println("#" + utilisateur.getId() + " " + utilisateur
                            + " (" + utilisateur.getRole() + ")"));
        }
    }

    private void creerUtilisateur() {
        String nom = lire("Nom : ");
        String email = lire("Email : ");
        System.out.println("Créé : " + utilisateurService.creer(utilisateurCourant, nom, email));
    }

    private void creerChefDeProjet() {
        String nom = lire("Nom : ");
        String email = lire("Email : ");
        System.out.println("Créé : "
                + utilisateurService.creerChefDeProjet(utilisateurCourant, nom, email));
    }

    private void afficherStatistiques() {
        List<StatistiqueUtilisateur> statistiques =
                tacheService.statistiquesParUtilisateur(utilisateurCourant);
        if (statistiques.isEmpty()) {
            System.out.println("Aucune tâche en cours assignée.");
            return;
        }
        statistiques.forEach(statistique -> System.out.println(
                "#" + statistique.utilisateurId() + " " + statistique.nom()
                        + " : " + statistique.charge() + " tâche(s), "
                        + statistique.tachesEnRetard() + " en retard"));
    }

    private void quitter() {
        System.out.println("Au revoir. Les données sont enregistrées en base.");
        // La console H2 garde un serveur web actif : on ferme Spring explicitement.
        System.exit(SpringApplication.exit(contexte));
    }

    // ---------- Saisie ----------

    private void afficher(List<Tache> taches) {
        if (taches.isEmpty()) {
            System.out.println("Aucune tâche.");
        } else {
            taches.forEach(System.out::println);
        }
    }

    private String lire(String invite) {
        System.out.print(invite);
        if (!scanner.hasNextLine()) {
            throw new FinDeSaisie();
        }
        return scanner.nextLine().trim();
    }

    private String lireFacultatif(String invite) {
        String texte = lire(invite);
        return texte.isEmpty() ? null : texte;
    }

    private Long lireId(String invite) {
        while (true) {
            try {
                return Long.parseLong(lire(invite));
            } catch (NumberFormatException e) {
                System.out.println("Entrez un nombre, par exemple 3.");
            }
        }
    }

    private LocalDate lireDate(String invite) {
        while (true) {
            String texte = lire(invite);
            if (texte.isEmpty()) {
                return null;
            }
            try {
                return LocalDate.parse(texte);
            } catch (DateTimeParseException e) {
                System.out.println("Date invalide, par exemple " + LocalDate.now().plusDays(7) + ".");
            }
        }
    }

    /** Champ de tri de la US-11 ; redemande tant que le numéro est invalide. */
    private String choisirChampTri() {
        System.out.println("""
                Champ de tri :
                1. Identifiant
                2. Titre
                3. Échéance
                4. Statut""");
        while (true) {
            String champ = switch (lire("Votre choix : ")) {
                case "1" -> "id";
                case "2" -> "titre";
                case "3" -> "echeance";
                case "4" -> "statut";
                default -> null;
            };
            if (champ != null) {
                return champ;
            }
            System.out.println("Entrez un numéro entre 1 et 4.");
        }
    }

    /** Taille de page : redemande tant que ce n'est pas un entier strictement positif. */
    private int lireTaille(String invite) {
        while (true) {
            try {
                int taille = Integer.parseInt(lire(invite));
                if (taille > 0) {
                    return taille;
                }
            } catch (NumberFormatException e) {
                // redemandé ci-dessous
            }
            System.out.println("Entrez un nombre supérieur à 0, par exemple 5.");
        }
    }

    /**
     * Fait choisir une valeur d'enum par son numéro. Entrée renvoie la valeur
     * par défaut (null si le critère est facultatif).
     */
    private <E extends Enum<E>> E choisir(String libelle, E[] valeurs, E parDefaut) {
        StringBuilder options = new StringBuilder();
        for (int i = 0; i < valeurs.length; i++) {
            options.append("  ").append(i + 1).append(". ").append(valeurs[i]);
        }
        String defaut = parDefaut == null ? "aucun" : parDefaut.name();
        while (true) {
            System.out.println(libelle + " :" + options);
            String texte = lire("Numéro (Entrée = " + defaut + ") : ");
            if (texte.isEmpty()) {
                return parDefaut;
            }
            try {
                int n = Integer.parseInt(texte);
                if (n >= 1 && n <= valeurs.length) {
                    return valeurs[n - 1];
                }
            } catch (NumberFormatException e) {
                // redemandé ci-dessous
            }
            System.out.println("Entrez un numéro entre 1 et " + valeurs.length + ".");
        }
    }

    /** Signale la fin de l'entrée standard pour sortir proprement de la boucle. */
    private static class FinDeSaisie extends RuntimeException {
    }
}
