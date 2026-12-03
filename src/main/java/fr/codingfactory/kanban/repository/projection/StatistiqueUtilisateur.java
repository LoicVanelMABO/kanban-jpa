package fr.codingfactory.kanban.repository.projection;

/**
 * US-9 : une ligne du résultat de TacheRepository.statistiquesParUtilisateur,
 * construite par la requête JPQL (select new). charge = tâches non terminées ;
 * tachesEnRetard = celles dont l'échéance est passée.
 */
public record StatistiqueUtilisateur(
        Long utilisateurId,
        String nom,
        Long charge,
        Long tachesEnRetard) {

    @Override
    public String toString() {
        return "#" + utilisateurId + " " + nom + " : " + charge + " tâche(s) non terminée(s), "
                + tachesEnRetard + " en retard";
    }
}
