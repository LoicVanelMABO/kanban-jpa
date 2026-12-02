package fr.codingfactory.kanban;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Point d'entrée. @SpringBootApplication active :
 *  - la configuration automatique (base H2, JPA, Tomcat pour la console H2),
 *  - le scan des composants dans ce package et ses sous-packages
 *    (@Service, @Component, repositories Spring Data...).
 */
@SpringBootApplication
public class KanbanApplication {

    public static void main(String[] args) {
        SpringApplication.run(KanbanApplication.class, args);
    }
}
