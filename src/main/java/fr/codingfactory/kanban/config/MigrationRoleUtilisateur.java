package fr.codingfactory.kanban.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Order(0)
public class MigrationRoleUtilisateur implements CommandLineRunner {

    private final JdbcTemplate jdbcTemplate;

    public MigrationRoleUtilisateur(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) {
        jdbcTemplate.execute(
                "ALTER TABLE UTILISATEUR ADD COLUMN IF NOT EXISTS ROLE VARCHAR(20) "
                        + "DEFAULT 'MEMBRE' NOT NULL");
    }
}
