package fr.codingfactory.kanban.exception;

public class LimiteTachesEnCoursException extends KanbanException {
    public LimiteTachesEnCoursException(String nomUtilisateur, int limite) {
        super(nomUtilisateur + " a atteint la limite de " + limite + " tâche(s) en cours.");
    }
}
