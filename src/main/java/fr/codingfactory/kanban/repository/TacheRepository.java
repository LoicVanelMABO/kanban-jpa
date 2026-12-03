package fr.codingfactory.kanban.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;

public interface TacheRepository extends JpaRepository<Tache, Long> {

    List<Tache> findByStatut(Statut statut);

    List<Tache> findByAssigneId(Long utilisateurId);

    List<Tache> findByTitreContainingIgnoreCase(String mot);

    long countByStatut(Statut statut);

    long countByAssigneIdAndStatut(Long utilisateurId, Statut statut);

    List<Tache> findByProjetId(Long projetId);

    @Query("""
        select distinct t from Tache t
          left join t.assigne a
          left join t.etiquettes e
        where (:statut is null or t.statut = :statut)
          and (:priorite is null or t.priorite = :priorite)
          and (:assigneId is null or a.id = :assigneId)
          and (:mot is null or lower(t.titre) like lower(concat('%', :mot, '%')))
          and (:etiquette is null or e = :etiquette)
        """)
    List<Tache> rechercher(
            @Param("statut") Statut statut,
            @Param("priorite") Priorite priorite,
            @Param("assigneId") Long assigneId,
            @Param("mot") String mot,
            @Param("etiquette") String etiquette);
}
