package fr.codingfactory.kanban.repository;

import java.util.List;
import fr.codingfactory.kanban.model.ChangementStatut;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChangementStatutRepository
        extends JpaRepository<ChangementStatut, Long> {

    List<ChangementStatut> findByTacheIdOrderByDateChangementAsc(Long tacheId);
}