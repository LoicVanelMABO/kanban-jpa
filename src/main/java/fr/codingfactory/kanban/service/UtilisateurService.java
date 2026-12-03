package fr.codingfactory.kanban.service;

import fr.codingfactory.kanban.exception.EmailDejaUtiliseException;
import fr.codingfactory.kanban.exception.AccesAdministrateurException;
import fr.codingfactory.kanban.exception.UtilisateurIntrouvableException;
import fr.codingfactory.kanban.model.Role;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.repository.UtilisateurRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Logique métier des utilisateurs (US-3). Lister et créer sont réservés à un
 * administrateur : la règle est vérifiée ici, quel que soit l'appelant.
 */
@Service
public class UtilisateurService {

    private final UtilisateurRepository utilisateurRepository;

    public UtilisateurService(UtilisateurRepository utilisateurRepository) {
        this.utilisateurRepository = utilisateurRepository;
    }

    /** Tous les utilisateurs, par id ; lève AccesAdministrateurException si l'appelant n'est pas admin. */
    public List<Utilisateur> lister(Utilisateur administrateur) {
        verifierAdministrateur(administrateur);
        return utilisateurRepository.findAll(Sort.by("id"));
    }

    /** Crée un MEMBRE ; lève AccesAdministrateurException si l'appelant n'est pas admin. */
    public Utilisateur creer(Utilisateur administrateur, String nom, String email) {
        verifierAdministrateur(administrateur);
        return creerUtilisateur(nom, email, Role.MEMBRE);
    }

    /** Crée un chef de projet ; l'opération est réservée à un administrateur. */
    public Utilisateur creerChefDeProjet(Utilisateur administrateur, String nom, String email) {
        verifierAdministrateur(administrateur);
        return creerUtilisateur(nom, email, Role.CHEF_DE_PROJET);
    }

    public Utilisateur creerPremierAdministrateur(String nom, String email) {
        if (utilisateurRepository.count() != 0) {
            throw new IllegalStateException("Un administrateur ne peut être créé que sur une base vide");
        }
        return creerUtilisateur(nom, email, Role.ADMIN);
    }

    public void garantirAdministrateurDemonstration(String email) {
        if (utilisateurRepository.existsByRole(Role.ADMIN)) {
            return;
        }
        trouverParEmail(email).ifPresent(utilisateur -> {
            utilisateur.promouvoirAdministrateur();
            utilisateurRepository.save(utilisateur);
        });
    }

    private Utilisateur creerUtilisateur(String nom, String email, Role role) {
        if (email == null) {
            throw new IllegalArgumentException("Email invalide");
        }
        String emailNormalise = email.trim().toLowerCase(Locale.ROOT);
        boolean pris = utilisateurRepository.existsByEmailIgnoreCase(emailNormalise);
        if (pris) {
            throw new EmailDejaUtiliseException(emailNormalise);
        }
        try {
            return utilisateurRepository.save(new Utilisateur(nom, emailNormalise, role));
        } catch (DataIntegrityViolationException e) {
            throw new EmailDejaUtiliseException(emailNormalise);
        }
    }

    private void verifierAdministrateur(Utilisateur administrateur) {
        if (administrateur == null || !administrateur.estAdministrateur()) {
            throw new AccesAdministrateurException();
        }
    }

    public Utilisateur trouver(Long id) {
        return utilisateurRepository.findById(id).orElseThrow(() -> new UtilisateurIntrouvableException(id));
    }

    public Optional<Utilisateur> trouverParEmail(String email) {
        if (email == null) {
            return Optional.empty();
        }
        return utilisateurRepository.findByEmailIgnoreCase(email.trim().toLowerCase(Locale.ROOT));
    }

    public long compter() {
        return utilisateurRepository.count();
    }
}
