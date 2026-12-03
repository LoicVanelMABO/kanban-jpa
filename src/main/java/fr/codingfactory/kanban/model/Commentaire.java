package fr.codingfactory.kanban.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

import java.time.LocalDate;

/**
 * Commentaire laissé par un utilisateur sur une tâche (US-6).
 * C'est le côté propriétaire de la relation : la colonne tache_id est dans cette table.
 * Pas de setter : un commentaire ne se modifie pas après coup.
 */
@Entity
public class Commentaire {

    /** Taille maximale du texte, la même en base et dans le contrôle du constructeur. */
    public static final int TAILLE_MAX_TEXTE = 1000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "auteur_id", nullable = false)
    private Utilisateur auteur;

    @ManyToOne
    @JoinColumn(name = "tache_id", nullable = false)
    private Tache tache;

    @Column(nullable = false)
    private LocalDate date;

    @Column(nullable = false, length = TAILLE_MAX_TEXTE)
    private String texte;

    /** Constructeur sans argument exigé par JPA. */
    protected Commentaire() {
    }

    public Commentaire(Utilisateur auteur, Tache tache, LocalDate date, String texte) {
        if (auteur == null || tache == null || date == null) {
            throw new IllegalArgumentException("L'auteur, la tâche et la date sont obligatoires");
        }
        if (texte == null || texte.isBlank()) {
            throw new IllegalArgumentException("Le texte du commentaire est obligatoire");
        }
        String texteNettoye = texte.trim();
        if (texteNettoye.length() > TAILLE_MAX_TEXTE) {
            throw new IllegalArgumentException(
                    "Le commentaire dépasse " + TAILLE_MAX_TEXTE + " caractères");
        }
        this.auteur = auteur;
        this.tache = tache;
        this.date = date;
        this.texte = texteNettoye;
    }

    public Long getId() {
        return id;
    }

    public Utilisateur getAuteur() {
        return auteur;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getTexte() {
        return texte;
    }

    @Override
    public String toString() {
        return date + " - " + auteur.getNom() + " : " + texte;
    }
}
