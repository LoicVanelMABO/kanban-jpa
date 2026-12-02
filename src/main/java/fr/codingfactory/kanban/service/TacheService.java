package fr.codingfactory.kanban.service;

import fr.codingfactory.kanban.exception.TacheIntrouvableException;
import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.repository.TacheRepository;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * Logique métier des tâches : c'est la seule classe qui manipule le repository.
 * Toute modification d'une tâche se termine par save(t) pour être enregistrée en base.
 */
@Service
public class TacheService {

    private final TacheRepository tacheRepository;
    private final UtilisateurService utilisateurs;

    public TacheService(TacheRepository tacheRepository, UtilisateurService utilisateurs) {
        this.tacheRepository = tacheRepository;
        this.utilisateurs = utilisateurs;
    }

    /** Toutes les tâches, dans l'ordre naturel (priorité puis échéance). */
    public List<Tache> lister() {
        return tacheRepository.findAll().stream().sorted().toList();
    }

    public List<Tache> parStatut(Statut statut) {
        return tacheRepository.findByStatut(statut).stream().sorted().toList();
    }

    public Tache trouver(Long id) {
        return tacheRepository.findById(id).orElseThrow(() -> new TacheIntrouvableException(id));
    }

    public Tache creer(String titre, String description, Priorite priorite, LocalDate echeance,
                       String... etiquettes) {
        Tache t = new Tache(titre, description, priorite, echeance);
        for (String e : etiquettes) {
            t.ajouterEtiquette(e);
        }
        return tacheRepository.save(t);
    }

    /** Peut lever TransitionInvalideException (règle du jour 1). Le save envoie l'UPDATE. */
    public Tache changerStatut(Long id, Statut nouveau) {
        Tache t = trouver(id);
        t.changerStatut(nouveau);
        return tacheRepository.save(t);
    }

    public Tache assigner(Long id, Long utilisateurId) {
        Tache t = trouver(id);
        Utilisateur u = utilisateurs.trouver(utilisateurId);
        t.assigner(u);
        return tacheRepository.save(t);
    }

    public void supprimer(Long id) {
        if (!tacheRepository.existsById(id)) {
            throw new TacheIntrouvableException(id);
        }
        tacheRepository.deleteById(id);
    }

    public long compter() {
        return tacheRepository.count();
    }

    /** Les statistiques du jour 1, calculées avec des streams. */
    public Statistiques statistiques() {
        return new Statistiques(tacheRepository.findAll());
    }
}
