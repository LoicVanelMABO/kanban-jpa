package fr.codingfactory.kanban.service;

import fr.codingfactory.kanban.exception.EmailDejaUtiliseException;
import fr.codingfactory.kanban.exception.UtilisateurIntrouvableException;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.repository.UtilisateurRepository;

import org.springframework.stereotype.Service;

import java.util.List;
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

    public List<Utilisateur> lister() {
        return utilisateurRepository.findAll();
    }

    public Utilisateur creer(String nom, String email) {
        boolean pris = utilisateurRepository.existsByEmailIgnoreCase(email);
        if (pris) {
            throw new EmailDejaUtiliseException(email);
        }
        return utilisateurRepository.save(new Utilisateur(nom, email));
    }

    public Utilisateur trouver(Long id) {
        return utilisateurRepository.findById(id).orElseThrow(() -> new UtilisateurIntrouvableException(id));
    }

    public Optional<Utilisateur> trouverParEmail(String email) {
        return utilisateurRepository.findByEmailIgnoreCase(email);
    }

    public long compter() {
        return utilisateurRepository.count();
    }
}
