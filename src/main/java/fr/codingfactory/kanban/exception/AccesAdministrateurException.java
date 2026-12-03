package fr.codingfactory.kanban.exception;

public class AccesAdministrateurException extends KanbanException {
    public AccesAdministrateurException() {
        super("Cette opération est réservée à l'administrateur");
    }
}
