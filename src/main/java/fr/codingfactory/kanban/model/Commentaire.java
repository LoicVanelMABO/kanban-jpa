package fr.codingfactory.kanban.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

import java.time.LocalDate;

@Entity
public class Commentaire {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "auteur_id", nullable = false)
    private Utilisateur auteur;

    @ManyToOne
    @JoinColumn(name = "tache_id", nullable = false)
    private Tache tache;
    private LocalDate date;
    private String texte;

    protected Commentaire() {
    }

    public Commentaire(Utilisateur auteur, Tache tache, LocalDate date, String texte) {
        this.auteur = auteur;
        this.tache = tache;
        this.date = date;
        this.texte = texte;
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
}
