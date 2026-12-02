package fr.codingfactory.kanban.service;

import fr.codingfactory.kanban.exception.ProjetIntrouvableException;
import fr.codingfactory.kanban.model.Projet;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.repository.ProjetRepository;
import fr.codingfactory.kanban.repository.TacheRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Logique métier des projets (US-5) : regrouper des tâches, les lister,
 * supprimer un projet avec ses tâches.
 */
@Service
public class ProjetService {

    private final ProjetRepository projetRepository;
    private final TacheRepository tacheRepository;
    private final TacheService tacheService;

    public ProjetService(ProjetRepository projetRepository, TacheRepository tacheRepository,
                         TacheService tacheService) {
        this.projetRepository = projetRepository;
        this.tacheRepository = tacheRepository;
        this.tacheService = tacheService;
    }

    public Projet creer(String nom) {
        return projetRepository.save(new Projet(nom));
    }

    public List<Projet> lister() {
        return projetRepository.findAll();
    }

    public Projet trouver(Long id) {
        return projetRepository.findById(id).orElseThrow(() -> new ProjetIntrouvableException(id));
    }

    /** Range une tâche dans un projet : Tache porte la clé projet_id, c'est elle qu'on enregistre. */
    public Tache ajouterTache(Long projetId, Long tacheId) {
        Projet p = trouver(projetId);
        Tache t = tacheService.trouver(tacheId);
        t.setProjet(p);
        return tacheRepository.save(t);
    }

    /**
     * Tâches d'un projet, par une requête (et non p.getTaches() : la liste est
     * chargée tardivement et sa lecture échouerait hors d'une transaction).
     */
    public List<Tache> taches(Long projetId) {
        trouver(projetId);
        return tacheRepository.findByProjetId(projetId).stream().sorted().toList();
    }

    /** Supprime le projet ; la cascade (CascadeType.ALL) supprime aussi ses tâches. */
    public void supprimer(Long projetId) {
        if (!projetRepository.existsById(projetId)) {
            throw new ProjetIntrouvableException(projetId);
        }
        projetRepository.deleteById(projetId);
    }

    public long compter() {
        return projetRepository.count();
    }
}
