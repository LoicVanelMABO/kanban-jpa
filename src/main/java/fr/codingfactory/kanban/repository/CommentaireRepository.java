package fr.codingfactory.kanban.repository;

import fr.codingfactory.kanban.model.Commentaire;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CommentaireRepository extends JpaRepository<Commentaire, Long> {

    /** Commentaires d'une tâche, du plus ancien au plus récent ; l'id départage un même jour. */
    List<Commentaire> findByTacheIdOrderByDateAscIdAsc(Long tacheId);
}
