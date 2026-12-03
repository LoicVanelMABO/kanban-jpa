package fr.codingfactory.kanban.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Un utilisateur, enregistré dans la table UTILISATEUR.
 * Ce n'est plus un record : une entité JPA a besoin d'un constructeur
 * sans argument et d'un id attribué par la base après la création.
 */
@Entity
public class Utilisateur {

    private static final Pattern EMAIL_VALIDE =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nom;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    /**
     * MEMBRE par défaut. @ColumnDefault donne aussi cette valeur aux lignes déjà
     * en base quand Hibernate ajoute la colonne (sinon NOT NULL échouerait).
     */
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @ColumnDefault("'MEMBRE'")
    @Column(nullable = false, length = 20)
    private Role role = Role.MEMBRE;

    /** Constructeur sans argument exigé par JPA. */
    protected Utilisateur() {
    }

    public Utilisateur(String nom, String email) {
        this(nom, email, Role.MEMBRE);
    }

    public Utilisateur(String nom, String email, Role role) {
        if (nom == null || nom.trim().isEmpty()) {
            throw new IllegalArgumentException("Le nom est obligatoire");
        }
        if (email == null || !EMAIL_VALIDE.matcher(email.trim()).matches()) {
            throw new IllegalArgumentException("Email invalide");
        }
        if (role == null) {
            throw new IllegalArgumentException("Le rôle est obligatoire");
        }
        this.nom = nom.trim();
        this.email = email.trim().toLowerCase(Locale.ROOT);
        this.role = role;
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

    public Role getRole() {
        return role;
    }

    public boolean estAdministrateur() {
        return role == Role.ADMIN;
    }

    public boolean estChefDeProjet() {
        return role == Role.CHEF_DE_PROJET;
    }

    public void promouvoirAdministrateur() {
        this.role = Role.ADMIN;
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
