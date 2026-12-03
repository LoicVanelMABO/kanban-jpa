package fr.codingfactory.kanban.repository.projection;

public record StatistiqueUtilisateur(
        Long utilisateurId,
        String nom,
        Long charge,
        Long tachesEnRetard) {
}
