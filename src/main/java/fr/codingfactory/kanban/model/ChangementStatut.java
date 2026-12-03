package fr.codingfactory.kanban.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

/**
 * Un changement de statut d'une tâche (US-8), enregistré dans la table CHANGEMENT_STATUT.
 */
@Entity
public class ChangementStatut {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Statut ancienStatut;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Statut nouveauStatut;

    @Column(nullable = false)
    private LocalDateTime dateChangement;

    @ManyToOne(optional = false)
    @JoinColumn(name = "tache_id", nullable = false)
    private Tache tache;

    /** Constructeur sans argument exigé par JPA. */
    protected ChangementStatut() {
    }

    public ChangementStatut(Statut ancienStatut, Statut nouveauStatut, Tache tache) {
        if (ancienStatut == null) {
            throw new IllegalArgumentException("L'ancien statut ne peut pas être null");
        }
        if (nouveauStatut == null) {
            throw new IllegalArgumentException("Le nouveau statut ne peut pas être null");
        }
        if (tache == null) {
            throw new IllegalArgumentException("La tâche ne peut pas être null");
        }

        this.ancienStatut = ancienStatut;
        this.nouveauStatut = nouveauStatut;
        this.tache = tache;
        this.dateChangement = LocalDateTime.now();
    }

    // ---------- Getters (pas de setter : un changement passé ne se modifie pas) ----------
    public Long getId() { return id; }
    public Statut getAncienStatut() { return ancienStatut; }
    public Statut getNouveauStatut() { return nouveauStatut;}
    public LocalDateTime getDateChangement() { return dateChangement;}
    public Tache getTache() { return tache; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ChangementStatut autre)) return false;
        return getId() != null && getId().equals(autre.getId());
    }

    @Override
    public int hashCode() {
        return ChangementStatut.class.hashCode();
    }

    @Override
    public String toString() {
        return "[" + dateChangement + "] Tâche #"
            + tache.getId() + " : "
            + ancienStatut + " -> " + nouveauStatut;
    }
}
