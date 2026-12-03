package fr.codingfactory.kanban.exception;

/** US-10 : l'utilisateur a déjà le nombre maximal de tâches EN_COURS. */
public class LimiteTachesEnCoursException extends KanbanException {
    public LimiteTachesEnCoursException(String nomUtilisateur, int limite) {
        super(nomUtilisateur + " a atteint la limite de " + limite + " tâche(s) en cours.");
    }
}
