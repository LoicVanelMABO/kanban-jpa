package fr.codingfactory.kanban.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import fr.codingfactory.kanban.model.Utilisateur;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

    boolean existsByEmailIgnoreCase(String email);
}
