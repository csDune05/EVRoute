package com.evroute.routing.infrastructure.persistence;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.sql.DriverManager;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("integration")
class DatabaseMigrationIntegrationTest {

    private static final String BASELINE = "2";

    @Test
    void freshDatabase_shouldMigrateValidateAndDoNothingOnSecondRun() {
        Flyway flyway = migration(testUrl(""), null);

        flyway.migrate();
        flyway.validate();

        assertThat(flyway.info().pending()).isEmpty();
        assertThat(flyway.migrate().migrationsExecuted).isZero();
        assertThat(flyway.getConfiguration().isCleanDisabled()).isTrue();
    }

    @Test
    void existingDatabase_shouldRequireExplicitBaselineAndPreserveData() throws Exception {
        String url = testUrl("_upgrade");
        prepareLegacySchema(url);
        try (var connection = connect(url); var statement = connection.createStatement()) {
            statement.execute("CREATE TABLE public.r0_migration_probe (id integer PRIMARY KEY)");
            statement.execute("INSERT INTO public.r0_migration_probe VALUES (42)");
        }
        Flyway adopted = migration(url, null);

        assertThatThrownBy(adopted::migrate).isInstanceOf(FlywayException.class);
        adopted.baseline();
        adopted.migrate();
        adopted.validate();

        try (var connection = connect(url); var statement = connection.createStatement();
                var result = statement.executeQuery("SELECT id FROM public.r0_migration_probe")) {
            assertThat(result.next()).isTrue();
            assertThat(result.getInt(1)).isEqualTo(42);
        }
        assertThat(adopted.migrate().migrationsExecuted).isZero();
    }

    @Test
    void incompleteLegacySchema_shouldFailInsteadOfSilentlyAcceptingBaseline() throws Exception {
        String url = testUrl("_invalid");
        prepareLegacySchema(url);
        try (var connection = connect(url); var statement = connection.createStatement()) {
            statement.execute("ALTER TABLE routing.station_read_model DROP COLUMN bookable");
        }
        Flyway adopted = migration(url, null);
        adopted.baseline();

        assertThatThrownBy(adopted::migrate).isInstanceOf(FlywayException.class)
                .hasStackTraceContaining("Incomplete routing baseline");
    }

    private void prepareLegacySchema(String url) throws Exception {
        migration(url, BASELINE).migrate();
        try (var connection = connect(url); var statement = connection.createStatement()) {
            // Only the explicit disposable *_test URL is allowed; simulate a pre-Flyway database.
            statement.execute("DROP TABLE public.flyway_schema_history");
        }
    }

    private Flyway migration(String url, String target) {
        var configuration = Flyway.configure().dataSource(url, required("EVROUTE_TEST_DB_USERNAME"),
                        required("EVROUTE_TEST_DB_PASSWORD"))
                .defaultSchema("public").schemas("public").locations("classpath:db/migration")
                .baselineVersion(BASELINE).baselineOnMigrate(false).cleanDisabled(true);
        if (target != null) {
            configuration.target(target);
        }

        return configuration.load();
    }

    private String testUrl(String variant) {
        String url = required("EVROUTE_TEST_DB_URL");
        if (!url.matches("jdbc:postgresql://[^/]+/evroute_r0_routing_test")) {
            throw new IllegalStateException("Migration tests require explicit evroute_r0_routing_test database");
        }

        return url.replace("_test", variant + "_test");
    }

    private java.sql.Connection connect(String url) throws java.sql.SQLException {
        return DriverManager.getConnection(url, required("EVROUTE_TEST_DB_USERNAME"),
                required("EVROUTE_TEST_DB_PASSWORD"));
    }

    private String required(String name) {
        return Objects.requireNonNull(System.getenv(name), name + " is required; never fall back to a live DB");
    }
}
