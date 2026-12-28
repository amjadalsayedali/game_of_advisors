package de.propra.game_of_advisors.advisor.infrastructure;

import de.propra.game_of_advisors.advisor.application.AdvisorDetails;
import de.propra.game_of_advisors.advisor.application.AdvisorSummary;
import de.propra.game_of_advisors.advisor.application.TopicSummary;
import de.propra.game_of_advisors.user.domain.GitHubUserId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jdbc.test.autoconfigure.DataJdbcTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@DataJdbcTest
@Testcontainers
@Import(JdbcAdvisorReadRepository.class)
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class JdbcAdvisorReadRepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:17")
                    .withCommand(
                            "postgres",
                            "-c", "shared_preload_libraries=pg_stat_statements",
                            "-c", "pg_stat_statements.track=none"
                    );

    @Autowired
    JdbcAdvisorReadRepository repository;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Autowired
    PlatformTransactionManager transactionManager;

    private static final GitHubUserId ADVISOR_ID = new GitHubUserId(123L);

    private final AdvisorSummary first = new AdvisorSummary(
            123L, "Karla Turing", List.of("Compilerbau", "Rust")
    );
    private final AdvisorSummary second = new AdvisorSummary(
            456L, "Ada Lovelace", List.of("Java")
    );
    private final AdvisorSummary third = new AdvisorSummary(
            789L, "Grace Hopper", List.of()
    );

    private final TopicSummary parser = new TopicSummary(
            1L, "Parsergenerator in Rust",
            List.of("Compilerbau", "Rust"), List.of("Algorithmen", "Compilerbau")
    );
    private final TopicSummary compiler = new TopicSummary(
            2L, "Compileroptimierung", List.of(), List.of()
    );

    private final AdvisorDetails original = new AdvisorDetails(
            first.id(), first.name(), "karla@example.org", first.fields(),
            List.of(), List.of(parser, compiler)
    );

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("""
                INSERT INTO users (github_user_id) VALUES (123), (456), (789)
                """);
        jdbcTemplate.update("""
                INSERT INTO advisor_profiles (owner_id, name, contact_information)
                VALUES (789, 'Grace Hopper', 'grace@example.org'),
                       (456, 'Ada Lovelace', 'ada@example.org'),
                       (123, 'Karla Turing', 'karla@example.org')
                """);
        jdbcTemplate.update("""
                INSERT INTO advisor_fields (advisor_id, field_name)
                VALUES (123, 'Rust'), (456, 'Java'), (123, 'Compilerbau')
                """);
        jdbcTemplate.update("""
                INSERT INTO topics (id, advisor_id, title)
                VALUES (3, 456, 'Verteilte Systeme'),
                       (2, 123, 'Compileroptimierung'),
                       (1, 123, 'Parsergenerator in Rust')
                """);
        jdbcTemplate.update("""
                INSERT INTO topic_fields (topic_id, field_name)
                VALUES (1, 'Rust'), (3, 'Java'), (1, 'Compilerbau')
                """);
        jdbcTemplate.update("""
                INSERT INTO topic_courses (topic_id, course_name)
                VALUES (1, 'Compilerbau'), (1, 'Algorithmen')
                """);
    }

    @Test
    @DisplayName("returns ordered advisors including advisors without fields")
    void test_01() {
        assertThat(repository.findAll()).containsExactly(first, second, third);
    }

    @Test
    @DisplayName("maps complete details with only the selected advisor's topics")
    void test_02() {
        assertThat(repository.findById(ADVISOR_ID)).contains(original);

        assertThat(repository.findById(new GitHubUserId(456L)).orElseThrow().topics())
                .containsExactly(new TopicSummary(
                        3L, "Verteilte Systeme", List.of("Java"), List.of()
                ));
    }

    @Test
    @DisplayName("returns empty for an unknown advisor")
    void test_03() {
        assertThat(repository.findById(new GitHubUserId(999L))).isEmpty();
    }

    @Test
    @DisplayName("preserves advisors without fields or topics")
    void test_04() {
        assertThat(repository.findById(new GitHubUserId(789L)))
                .contains(new AdvisorDetails(
                        third.id(), third.name(), "grace@example.org",
                        List.of(), List.of(), List.of()
                ));
    }

    @Test
    @DisplayName("matches any selected field and returns all advisor fields")
    void test_05() {
        assertThat(repository.findByFields(List.of("Compilerbau", "Java")))
                .containsExactly(first, second);
        assertThat(repository.findByFields(List.of("Rust"))).containsExactly(first);
    }

    @Test
    @DisplayName("returns each advisor once even if multiple fields match")
    void test_06() {
        assertThat(repository.findByFields(List.of("Rust", "Compilerbau", "Rust")))
                .containsExactly(first);
    }

    @Test
    @DisplayName("returns all advisors when no fields are selected")
    void test_07() {
        assertThat(repository.findByFields(List.of())).containsExactly(first, second, third);
    }

    @Test
    @DisplayName("matches fields case-sensitively and ignores unknown fields")
    void test_08() {
        assertThat(repository.findByFields(List.of("rust", "Quantencomputing"))).isEmpty();
    }

    @Test
    @DisplayName("treats SQL-like input as a literal field name")
    void test_09() {
        String field = "Rust') OR TRUE --";
        assertThat(repository.findByFields(List.of(field))).isEmpty();

        jdbcTemplate.update(
                "INSERT INTO advisor_fields (advisor_id, field_name) VALUES (?, ?)",
                third.id(), field
        );

        assertThat(repository.findByFields(List.of(field)))
                .containsExactly(new AdvisorSummary(third.id(), third.name(), List.of(field)));
    }

    @Test
    @DisplayName("uses constant PostgreSQL statement counts for summaries and details")
    void test_10() {
        jdbcTemplate.execute("CREATE EXTENSION pg_stat_statements");
        // Only track this test transaction, excluding other pool connections.
        jdbcTemplate.execute("SET LOCAL pg_stat_statements.track = 'top'");

        assertStatements(1, repository::findAll);
        assertStatements(1, () -> repository.findByFields(List.of()));
        assertStatements(1, () -> repository.findByFields(List.of("Rust", "Java")));
        assertStatements(2, () -> repository.findById(ADVISOR_ID));
        assertStatements(2, () -> repository.findById(new GitHubUserId(789L)));
        assertStatements(1, () -> repository.findById(new GitHubUserId(999L)));
    }

    @Test
    @DisplayName("keeps one snapshot across an independent commit and refreshes on the next read")
    void test_11() {
        TestTransaction.flagForCommit();
        TestTransaction.end();

        try {
            TransactionTemplate writer = new TransactionTemplate(transactionManager);
            writer.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

            // Run the writer synchronously after the first real query has completed
            // and before the repository can issue the second one.
            NamedParameterJdbcTemplate reader = new NamedParameterJdbcTemplate(jdbcTemplate) {
                private int queries;

                @Override
                public <T> List<T> query(
                        String sql,
                        Map<String, ?> parameters,
                        RowMapper<T> mapper
                ) {
                    List<T> rows = super.query(sql, parameters, mapper);
                    if (++queries == 1) {
                        assertThat(jdbcTemplate.queryForObject(
                                "SHOW transaction_read_only", String.class
                        )).isEqualTo("on");
                        assertThat(jdbcTemplate.queryForObject(
                                "SHOW transaction_isolation", String.class
                        )).isEqualTo("repeatable read");

                        writer.executeWithoutResult(status -> updateAdvisorAndTopic());
                    }
                    return rows;
                }
            };

            JdbcAdvisorReadRepository snapshotReader =
                    new JdbcAdvisorReadRepository(reader, transactionManager);

            assertThat(snapshotReader.findById(ADVISOR_ID)).contains(original);

            assertThat(repository.findById(ADVISOR_ID)).contains(new AdvisorDetails(
                    first.id(), "Karla Müller", "new@example.org", List.of("Java", "Rust"),
                    List.of(), List.of(
                            new TopicSummary(
                                    1L, "Parsergenerator in Java",
                                    List.of("Compilerbau", "Java"),
                                    List.of("Compilerbau", "Datenbanken")
                            ),
                            compiler
                    )
            ));
            assertThat(repository.findByFields(List.of("Java"))).containsExactly(
                    new AdvisorSummary(first.id(), "Karla Müller", List.of("Java", "Rust")),
                    second
            );
        } finally {
            cleanUpCommittedData();
        }
    }

    private void updateAdvisorAndTopic() {
        jdbcTemplate.update("""
                UPDATE advisor_profiles
                SET name = 'Karla Müller', contact_information = 'new@example.org'
                WHERE owner_id = 123
                """);
        jdbcTemplate.update("""
                UPDATE advisor_fields SET field_name = 'Java'
                WHERE advisor_id = 123 AND field_name = 'Compilerbau'
                """);
        jdbcTemplate.update("UPDATE topics SET title = 'Parsergenerator in Java' WHERE id = 1");
        jdbcTemplate.update("""
                UPDATE topic_fields SET field_name = 'Java'
                WHERE topic_id = 1 AND field_name = 'Rust'
                """);
        jdbcTemplate.update("""
                UPDATE topic_courses SET course_name = 'Datenbanken'
                WHERE topic_id = 1 AND course_name = 'Algorithmen'
                """);
    }

    private void cleanUpCommittedData() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            jdbcTemplate.update("DELETE FROM topics WHERE advisor_id IN (123, 456, 789)");
            jdbcTemplate.update("DELETE FROM advisor_profiles WHERE owner_id IN (123, 456, 789)");
            jdbcTemplate.update("DELETE FROM users WHERE github_user_id IN (123, 456, 789)");
        });
    }

    private void assertStatements(int expected, Runnable read) {
        long before = statementCount();
        read.run();
        assertThat(statementCount() - before).isEqualTo(expected);
    }

    private long statementCount() {
        return jdbcTemplate.queryForObject(
                """
                SELECT COALESCE(SUM(calls), 0)
                FROM pg_stat_statements
                WHERE dbid = (SELECT oid FROM pg_database WHERE datname = current_database())
                  AND query NOT LIKE '%pg_stat_statements%'
                """,
                Long.class
        );
    }
}
