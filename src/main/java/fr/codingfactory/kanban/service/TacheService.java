package fr.codingfactory.kanban.service;

import fr.codingfactory.kanban.exception.LimiteTachesEnCoursException;
import fr.codingfactory.kanban.exception.TacheIntrouvableException;
import fr.codingfactory.kanban.model.ChangementStatut;
import fr.codingfactory.kanban.model.Commentaire;
import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.model.Utilisateur;
import fr.codingfactory.kanban.repository.ChangementStatutRepository;
import fr.codingfactory.kanban.repository.CommentaireRepository;
import fr.codingfactory.kanban.repository.TacheRepository;
import fr.codingfactory.kanban.repository.projection.StatistiqueUtilisateur;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Logique métier des tâches : c'est la seule classe qui manipule le repository.
 * Toute modification d'une tâche se termine par save(t) pour être enregistrée en base.
 */
@Service
public class TacheService {

    /** Champs de Tache sur lesquels on peut trier (US-11). */
    private static final Set<String> CHAMPS_TRI_AUTORISES = Set.of("id", "titre", "echeance", "statut");

    private final TacheRepository tacheRepository;
    private final UtilisateurService utilisateurService;
    private final CommentaireRepository commentaireRepository;
    private final ChangementStatutRepository changementStatutRepository;
    private final int limiteTachesEnCours;

    public TacheService(TacheRepository tacheRepository, UtilisateurService utilisateurService,
                        CommentaireRepository commentaireRepository,
                        ChangementStatutRepository changementStatutRepository,
                        @Value("${kanban.limite-taches-en-cours}") int limiteTachesEnCours) {
        this.tacheRepository = tacheRepository;
        this.utilisateurService = utilisateurService;
        this.commentaireRepository = commentaireRepository;
        this.changementStatutRepository = changementStatutRepository;
        if (limiteTachesEnCours < 1) {
            throw new IllegalStateException("kanban.limite-taches-en-cours doit valoir au moins 1"
                    + " (valeur lue : " + limiteTachesEnCours + ")");
        }
        this.limiteTachesEnCours = limiteTachesEnCours;
    }

    /** US-10 : nombre maximal de tâches EN_COURS par personne (application.properties). */
    public int getLimiteTachesEnCours() {
        return limiteTachesEnCours;
    }

    /** Toutes les tâches, dans l'ordre naturel (priorité puis échéance). */
    public List<Tache> lister() {
        return tacheRepository.findAll().stream().sorted().toList();
    }

    /** US-11 : liste des tâches avec un tri dynamique. */
    public List<Tache> listerTrie(String champ, Sort.Direction direction) {
        validerTri(champ, direction);
        return tacheRepository.findAll(construireTri(champ, direction));
    }

    /** US-11 : liste paginée des tâches, triées par identifiant. */
    public Page<Tache> listerPagine(int page, int taille) {
        return listerPagine(page, taille, "id", Sort.Direction.ASC);
    }

    /** US-11 : liste paginée et triée des tâches. */
    public Page<Tache> listerPagine(int page, int taille,
                                    String champ, Sort.Direction direction) {
        validerPagination(page, taille);
        validerTri(champ, direction);
        Pageable pageable = PageRequest.of(page, taille, construireTri(champ, direction));
        return tacheRepository.findAll(pageable);
    }

    private void validerTri(String champ, Sort.Direction direction) {
        if (champ == null || direction == null) {
            throw new IllegalArgumentException(
                    "Champ et direction de tri doivent être non nuls");
        }

        if (!CHAMPS_TRI_AUTORISES.contains(champ)) {
            throw new IllegalArgumentException(
                    "Champ de tri invalide : " + champ);
        }
    }

    private void validerPagination(int page, int taille) {
        if (page < 0 || taille <= 0) {
            throw new IllegalArgumentException(
                    "La page doit être >= 0 et la taille > 0");
        }
    }

    /**
     * Tri demandé, puis par id pour un ordre stable d'une page à l'autre.
     * nullsLast : les tâches sans échéance arrivent en dernier, sur H2 comme
     * sur PostgreSQL (par défaut, H2 les mettrait en tête et PostgreSQL à la fin).
     */
    private Sort construireTri(String champ, Sort.Direction direction) {
        Sort sort = Sort.by(new Sort.Order(direction, champ).nullsLast());
        if (!champ.equals("id")) {
            sort = sort.and(Sort.by(Sort.Direction.ASC, "id"));
        }
        return sort;
    }

    public List<Tache> parStatut(Statut statut) {
        return tacheRepository.findByStatut(statut).stream().sorted().toList();
    }

    public Tache trouver(Long id) {
        return tacheRepository.findById(id).orElseThrow(() -> new TacheIntrouvableException(id));
    }

    /** US-6 : commentaire daté du jour ; tâche et auteur doivent exister, le texte est obligatoire. */
    public Commentaire ajouterCommentaire(Long tacheId, Long auteurId, String texte) {
        Tache tache = trouver(tacheId);
        Utilisateur auteur = utilisateurService.trouver(auteurId);
        Commentaire commentaire = new Commentaire(auteur, tache, LocalDate.now(), texte);
        return commentaireRepository.save(commentaire);
    }

    /**
     * Commentaires d'une tâche, du plus ancien au plus récent (US-6).
     * Lève TacheIntrouvableException si la tâche n'existe pas.
     */
    public List<Commentaire> listerCommentaires(Long tacheId) {
        trouver(tacheId);
        return commentaireRepository.findByTacheIdOrderByDateAscIdAsc(tacheId);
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
        if (nouveau == Statut.EN_COURS && ancienStatut != Statut.EN_COURS
                && t.getAssigne() != null) {
            verifierPlaceEnCours(t.getAssigne());
        }
        t.changerStatut(nouveau);
        if (ancienStatut != nouveau) {
            t.ajouterChangementStatut(new ChangementStatut(ancienStatut, nouveau, t));
        }
        return tacheRepository.save(t);
    }

    public Tache assigner(Long id, Long utilisateurId) {
        Tache t = trouver(id);
        Utilisateur u = utilisateurService.trouver(utilisateurId);
        if (t.getStatut() == Statut.EN_COURS && !u.equals(t.getAssigne())) {
            verifierPlaceEnCours(u);
        }
        t.assigner(u);
        return tacheRepository.save(t);
    }

    /**
     * US-10 : refuse une tâche EN_COURS de plus si l'utilisateur a déjà atteint la limite.
     * Le compte est fait en base par une requête dérivée (countByAssigneIdAndStatut).
     */
    private void verifierPlaceEnCours(Utilisateur utilisateur) {
        long nombreEnCours = tacheRepository.countByAssigneIdAndStatut(
                utilisateur.getId(), Statut.EN_COURS);
        if (nombreEnCours >= limiteTachesEnCours) {
            throw new LimiteTachesEnCoursException(utilisateur.getNom(), limiteTachesEnCours);
        }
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

    /**
     * US-9 : par personne, nombre de tâches non terminées (charge) et, parmi elles,
     * celles dont l'échéance est passée. Calculé en base (group by, count) en une requête.
     */
    public List<StatistiqueUtilisateur> statistiquesParUtilisateur() {
        return tacheRepository.statistiquesParUtilisateur(LocalDate.now(), Statut.TERMINEE);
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
