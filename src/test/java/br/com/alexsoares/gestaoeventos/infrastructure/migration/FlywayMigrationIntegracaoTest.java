package br.com.alexsoares.gestaoeventos.infrastructure.migration;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class FlywayMigrationIntegracaoTest {

    @Test
    @DisplayName("Migration V2 normaliza status legados usando deleted_at como fonte de verdade sem apagar linhas")
    void migrationV2NormalizaStatusSemApagarLinhas() {
        String dbName = "bd_migration_test_" + UUID.randomUUID().toString().replace("-", "");
        DataSource dataSource = new DriverManagerDataSource(
                "jdbc:h2:mem:" + dbName + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
                "sa",
                ""
        );

        Flyway flywayV1 = Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .target("1")
                .load();
        flywayV1.migrate();

        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        Timestamp agora = Timestamp.from(Instant.parse("2026-12-15T10:00:00Z"));
        Timestamp inicio = Timestamp.from(Instant.parse("2027-01-10T10:00:00Z"));
        Timestamp termino = Timestamp.from(Instant.parse("2027-01-10T12:00:00Z"));

        inserir(jdbcTemplate, "Draft Ativo", "DRAFT", null, inicio, termino, agora);
        inserir(jdbcTemplate, "Completed Ativo", "COMPLETED", null, inicio, termino, agora);
        inserir(jdbcTemplate, "Cancelled Sem DeletedAt", "CANCELLED", null, inicio, termino, agora);
        inserir(jdbcTemplate, "Published Ativo", "PUBLISHED", null, inicio, termino, agora);
        inserir(jdbcTemplate, "Draft Excluido", "DRAFT", agora, inicio, termino, agora);
        inserir(jdbcTemplate, "Published Excluido", "PUBLISHED", agora, inicio, termino, agora);
        inserir(jdbcTemplate, "Completed Excluido", "COMPLETED", agora, inicio, termino, agora);
        inserir(jdbcTemplate, "Cancelled Excluido", "CANCELLED", agora, inicio, termino, agora);

        Flyway flywayV2 = Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration")
                .load();
        flywayV2.migrate();

        List<Map<String, Object>> linhas = jdbcTemplate.queryForList(
                "SELECT title, status, deleted_at FROM events ORDER BY id"
        );

        assertThat(linhas).hasSize(8);
        assertThat(linhas)
                .extracting(l -> l.get("TITLE") + ":" + l.get("STATUS") + ":" + (l.get("DELETED_AT") != null))
                .containsExactly(
                        "Draft Ativo:PUBLISHED:false",
                        "Completed Ativo:PUBLISHED:false",
                        "Cancelled Sem DeletedAt:PUBLISHED:false",
                        "Published Ativo:PUBLISHED:false",
                        "Draft Excluido:CANCELLED:true",
                        "Published Excluido:CANCELLED:true",
                        "Completed Excluido:CANCELLED:true",
                        "Cancelled Excluido:CANCELLED:true"
                );
    }

    private void inserir(
            JdbcTemplate jdbcTemplate,
            String titulo,
            String status,
            Timestamp deletedAt,
            Timestamp inicio,
            Timestamp termino,
            Timestamp agora
    ) {
        jdbcTemplate.update(
                """
                INSERT INTO events (
                    title, description, start_at, end_at, location, capacity,
                    registered_count, status, created_at, updated_at, deleted_at, version
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                titulo, "Desc", inicio, termino, "Local", 50, 0, status, agora, agora, deletedAt, 0L
        );
    }
}
