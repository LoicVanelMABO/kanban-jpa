package fr.codingfactory.kanban.exception;

public class AccesStatistiquesException extends KanbanException {
    public AccesStatistiquesException() {
        super("Cette opération est réservée au chef de projet ou à l'administrateur");
    }
}
