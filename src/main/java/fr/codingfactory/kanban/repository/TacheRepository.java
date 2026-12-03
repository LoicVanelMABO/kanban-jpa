package fr.codingfactory.kanban.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import fr.codingfactory.kanban.model.Priorite;
import fr.codingfactory.kanban.model.Statut;
import fr.codingfactory.kanban.model.Tache;
import fr.codingfactory.kanban.repository.projection.StatistiqueUtilisateur;

/**
 * Bonus N+1 (T-2) : les listes de tâches chargent l'assigné, le projet et les étiquettes
 * dans la même requête (@EntityGraph). Sans cela, Hibernate lançait une requête de plus
 * par tâche pour ses étiquettes, et une par assigné et par projet différents.
 */
public interface TacheRepository extends JpaRepository<Tache, Long> {

    @Override
    @EntityGraph(Tache.GRAPHE_COMPLET)
    List<Tache> findAll();

    @Override
    @EntityGraph(Tache.GRAPHE_COMPLET)
    List<Tache> findAll(Sort sort);

    /**
     * Paginé : seulement les relations simples. Joindre une collection (étiquettes)
     * forcerait Hibernate à paginer en mémoire ; elles sont lues par lot (@BatchSize).
     */
    @Override
    @EntityGraph(attributePaths = {"assigne", "projet"})
    Page<Tache> findAll(Pageable pageable);

    @EntityGraph(Tache.GRAPHE_COMPLET)
    List<Tache> findByStatut(Statut statut);

    @EntityGraph(Tache.GRAPHE_COMPLET)
    List<Tache> findByAssigneId(Long utilisateurId);

    List<Tache> findByTitreContainingIgnoreCase(String mot);

    long countByStatut(Statut statut);

    long countByAssigneIdAndStatut(Long utilisateurId, Statut statut);

    @EntityGraph(Tache.GRAPHE_COMPLET)
    List<Tache> findByProjetId(Long projetId);

    @Query("""
        select new fr.codingfactory.kanban.repository.projection.StatistiqueUtilisateur(
            u.id, u.nom, count(t.id),
            count(case when t.echeance < :aujourdhui then t.id else null end))
        from Tache t
          join t.assigne u
        where t.statut <> :terminee
        group by u.id, u.nom
        order by u.nom, u.id
        """)
    List<StatistiqueUtilisateur> statistiquesParUtilisateur(
            @Param("aujourdhui") LocalDate aujourdhui,
            @Param("terminee") Statut terminee);

    @EntityGraph(Tache.GRAPHE_COMPLET)
    @Query("""
        select distinct t from Tache t
          left join t.assigne a
          left join t.etiquettes e
        where (:statut is null or t.statut = :statut)
          and (:priorite is null or t.priorite = :priorite)
          and (:assigneId is null or a.id = :assigneId)
          and (:mot is null or lower(t.titre) like lower(concat('%', cast(:mot as String), '%')))
          and (:etiquette is null or e = :etiquette)
        """)
    List<Tache> rechercher(
            @Param("statut") Statut statut,
            @Param("priorite") Priorite priorite,
            @Param("assigneId") Long assigneId,
            @Param("mot") String mot,
            @Param("etiquette") String etiquette);
}
