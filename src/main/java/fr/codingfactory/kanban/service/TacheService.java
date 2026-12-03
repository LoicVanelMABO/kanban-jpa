package fr.codingfactory.kanban.service;

import fr.codingfactory.kanban.exception.TacheIntrouvableException;
import fr.codingfactory.kanban.model.ChangementStatut;
import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.repository.ChangementStatutRepository;
import fr.codingfactory.kanban.repository.TacheRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * Logique métier des tâches : c'est la seule classe qui manipule le repository.
 * Toute modification d'une tâche se termine par save(t) pour être enregistrée en base.
 */
@Service
public class TacheService {

    private final TacheRepository tacheRepository;
    private final UtilisateurService utilisateurService;
    private final ChangementStatutRepository changementStatutRepository;

    public TacheService(TacheRepository tacheRepository, UtilisateurService utilisateurService,
                        ChangementStatutRepository changementStatutRepository) {
        this.tacheRepository = tacheRepository;
        this.utilisateurService = utilisateurService;
        this.changementStatutRepository = changementStatutRepository;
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

    /**
     * Recherche multicritère (US-4) : chaque critère est facultatif (null = ignoré)
     * et les critères se combinent. Une chaîne vide compte comme absente ;
     * l'étiquette est mise en minuscules, comme à l'enregistrement.
     */
    public List<Tache> rechercher(Statut statut, Priorite priorite, Long assigneId,
                                  String mot, String etiquette) {
        String motNormalise = videEnNull(mot);
        String etiquetteNormalisee = videEnNull(etiquette);
        if (etiquetteNormalisee != null) {
            etiquetteNormalisee = etiquetteNormalisee.toLowerCase(Locale.ROOT);
        }
        return tacheRepository.rechercher(statut, priorite, assigneId, motNormalise, etiquetteNormalisee)
                .stream().sorted().toList();
    }

    /** Tâches assignées à un utilisateur ; lève UtilisateurIntrouvableException s'il n'existe pas. */
    public List<Tache> assigneesA(Long utilisateurId) {
        utilisateurService.trouver(utilisateurId);
        return tacheRepository.findByAssigneId(utilisateurId).stream().sorted().toList();
    }

    private static String videEnNull(String texte) {
        return texte == null || texte.isBlank() ? null : texte.trim();
    }

    public Tache creer(String titre, String description, Priorite priorite, LocalDate echeance,
                       String... etiquettes) {
        Tache t = new Tache(titre, description, priorite, echeance);
        for (String e : etiquettes) {
            t.ajouterEtiquette(e);
        }
        return tacheRepository.save(t);
    }

    /**
     * Modifie les informations d'une tâche.
     */
    public Tache modifier(Long id, String titre, String description,
                          Priorite priorite, LocalDate echeance) {
        Tache t = trouver(id);
        if (titre != null) {
            t.setTitre(titre);
        }
        if (description != null) {
            t.setDescription(description);
        }
        if (priorite != null) {
            t.setPriorite(priorite);
        }
        if (echeance != null) {
            t.setEcheance(echeance);
        }
        return tacheRepository.save(t);
    }

    /**
     * Peut lever TransitionInvalideException (règle du jour 1). Un changement effectif
     * est ajouté à l'historique (US-8) ; le save enregistre la tâche et, par cascade,
     * ce changement, dans une seule transaction.
     */
    @Transactional
    public Tache changerStatut(Long id, Statut nouveau) {
        Tache t = trouver(id);
        Statut ancienStatut = t.getStatut();
        t.changerStatut(nouveau);
        if (ancienStatut != nouveau) {
            t.ajouterChangementStatut(new ChangementStatut(ancienStatut, nouveau, t));
        }
        return tacheRepository.save(t);
    }

    public Tache assigner(Long id, Long utilisateurId) {
        Tache t = trouver(id);
        Utilisateur u = utilisateurService.trouver(utilisateurId);
        t.assigner(u);
        return tacheRepository.save(t);
    }

    /** Lève TacheIntrouvableException si la tâche n'existe pas. */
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

    /**
     * Historique d'une tâche, du plus ancien au plus récent changement (US-8).
     * Lève TacheIntrouvableException si la tâche n'existe pas.
     */
    public List<ChangementStatut> historique(Long tacheId) {
        trouver(tacheId);
        return changementStatutRepository.findByTacheIdOrderByDateChangementAscIdAsc(tacheId);
    }

    /** Nombre total de changements enregistrés, toutes tâches confondues. */
    public long compterChangements() {
        return changementStatutRepository.count();
    }
}
