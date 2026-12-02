package fr.codingfactory.kanban.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;

import java.util.ArrayList;
import java.util.List;

/**
 * Un projet regroupe des tâches (US-5), enregistré dans la table PROJET.
 * La clé étrangère projet_id est dans TACHE : c'est Tache.projet qui porte la
 * relation (côté propriétaire). Ici, mappedBy indique le côté inverse.
 */
@Entity
public class Projet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nom;

    /**
     * Côté inverse de Tache.projet. Il sert à la cascade : supprimer le projet
     * supprime ses tâches. Pas de getter : la liste est chargée tardivement (LAZY),
     * on lit les tâches d'un projet avec TacheRepository.findByProjetId.
     */
    @OneToMany(mappedBy = "projet", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Tache> taches = new ArrayList<>();

    /** Constructeur sans argument exigé par JPA. */
    protected Projet() {
    }

    public Projet(String nom) {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom du projet est obligatoire");
        }
        this.nom = nom.trim();
    }

    public Long getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    /** Égalité JPA : même id en base ; un projet non enregistré n'est égal qu'à lui-même. */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Projet autre)) return false;
        return id != null && id.equals(autre.id);
    }

    /** Constant : le hashCode ne doit pas changer quand la base attribue l'id. */
    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "Projet #" + id + " « " + nom + " »";
    }
}
