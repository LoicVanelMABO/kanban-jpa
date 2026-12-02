package fr.codingfactory.kanban.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

/**
 * Un utilisateur, enregistré dans la table UTILISATEUR.
 * Ce n'est plus un record : une entité JPA a besoin d'un constructeur
 * sans argument et d'un id attribué par la base après la création.
 */
@Entity
public class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nom;

    @Column(nullable = false, unique = true)
    private String email;

    /** Constructeur sans argument exigé par JPA. */
    protected Utilisateur() {
    }

    public Utilisateur(String nom, String email) {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom est obligatoire");
        }
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("Email invalide : " + email);
        }
        this.nom = nom;
        this.email = email;
    }

    public Long getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public String getEmail() {
        return email;
    }

    /**
     * Égalité JPA : même id en base. Un utilisateur pas encore enregistré
     * (id null) n'est égal qu'à lui-même.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Utilisateur autre)) return false;
        return id != null && id.equals(autre.id);
    }

    /** Constant : le hashCode ne doit pas changer quand la base attribue l'id. */
    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return nom + " <" + email + ">";
    }
}
