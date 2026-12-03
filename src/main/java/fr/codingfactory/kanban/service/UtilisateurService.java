package fr.codingfactory.kanban.service;

import fr.codingfactory.kanban.exception.EmailDejaUtiliseException;
import fr.codingfactory.kanban.exception.AccesAdministrateurException;
import fr.codingfactory.kanban.exception.UtilisateurIntrouvableException;
import fr.codingfactory.kanban.model.Role;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.repository.UtilisateurRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Logique métier des utilisateurs.
 */
@Service
public class UtilisateurService {

    private final UtilisateurRepository utilisateurRepository;

    public UtilisateurService(UtilisateurRepository utilisateurRepository) {
        this.utilisateurRepository = utilisateurRepository;
    }

    public List<Utilisateur> lister(Utilisateur administrateur) {
        verifierAdministrateur(administrateur);
        return utilisateurRepository.findAll();
    }

    public Utilisateur creer(Utilisateur administrateur, String nom, String email) {
        verifierAdministrateur(administrateur);
        return creerUtilisateur(nom, email, Role.MEMBRE);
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
