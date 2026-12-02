package fr.codingfactory.kanban.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import fr.codingfactory.kanban.model.Projet;

public interface ProjetRepository extends JpaRepository<Projet, Long> {
}
