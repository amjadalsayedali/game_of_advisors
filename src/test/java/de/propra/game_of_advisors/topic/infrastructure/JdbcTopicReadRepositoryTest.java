package de.propra.game_of_advisors.topic.infrastructure;

import de.propra.game_of_advisors.topic.application.OwnTopicSummary;
import de.propra.game_of_advisors.topic.application.TopicDetails;
import de.propra.game_of_advisors.topic.application.TopicSummary;
import de.propra.game_of_advisors.topic.domain.TopicId;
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

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJdbcTest
@Testcontainers
@Import(JdbcTopicReadRepository.class)
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class JdbcTopicReadRepositoryTest {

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
    JdbcTopicReadRepository repository;

    @Autowired
    JdbcTemplate jdbcTemplate;

    private final TopicSummary first = new TopicSummary(
            1L, "Parsergenerator in Rust", "Karla Turing",
            List.of("Compilerbau", "Rust"), List.of("Algorithmen", "Compilerbau")
    );

    private final TopicSummary second = new TopicSummary(
            2L, "Verifikation verteilter Systeme", "Karla Turing",
            List.of("Formale Methoden"), List.of()
    );

    private final TopicSummary third = new TopicSummary(
            3L, "Datenbankoptimierung", "Ada Lovelace", List.of(), List.of()
    );

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("INSERT INTO users (github_user_id) VALUES (123), (456)");
        jdbcTemplate.update("""
                INSERT INTO advisor_profiles (owner_id, name, contact_information)
                VALUES (123, 'Karla Turing', 'karla@example.org'),
                       (456, 'Ada Lovelace', 'ada@example.org')
                """);
        jdbcTemplate.update("""
                INSERT INTO topics (id, advisor_id, title, description)
                VALUES (3, 456, 'Datenbankoptimierung', ''),
                       (2, 123, 'Verifikation verteilter Systeme', ''),
                       (1, 123, 'Parsergenerator in Rust', 'Implementierung eines Parsergenerators')
                """);
        jdbcTemplate.update("""
                INSERT INTO topic_fields (topic_id, field_name)
                VALUES (1, 'Rust'), (1, 'Compilerbau'), (2, 'Formale Methoden')
                """);
        jdbcTemplate.update("""
                INSERT INTO topic_courses (topic_id, course_name)
                VALUES (1, 'Compilerbau'), (1, 'Algorithmen')
                """);
    }

    @Test
    @DisplayName("returns ordered topics including multiple topics by the same advisor")
    void test_01() {
        assertThat(repository.findAll()).containsExactly(first, second, third);
    }

    @Test
    @DisplayName("maps complete topic details with independently ordered collections")
    void test_02() {
        assertThat(repository.findById(new TopicId(1L))).contains(new TopicDetails(
                1L,
                "Parsergenerator in Rust",
                "Implementierung eines Parsergenerators",
                "Karla Turing",
                123L,
                first.fields(),
                first.requiredCourses()
        ));
    }

    @Test
    @DisplayName("returns empty for an unknown topic")
    void test_03() {
        assertThat(repository.findById(new TopicId(999L))).isEmpty();
    }

    @Test
    @DisplayName("matches any selected field and retains all fields and courses")
    void test_04() {
        assertThat(repository.findByFields(List.of("Compilerbau", "Formale Methoden")))
                .containsExactly(first, second);
    }

    @Test
    @DisplayName("returns a topic only once when several fields match")
    void test_05() {
        assertThat(repository.findByFields(List.of("Rust", "Compilerbau", "Rust")))
                .containsExactly(first);
    }

    @Test
    @DisplayName("maps missing fields and courses to empty lists")
    void test_06() {
        assertThat(repository.findById(new TopicId(3L))).contains(new TopicDetails(
                3L, third.title(), "", "Ada Lovelace", 456L, List.of(), List.of()
        ));
    }

    @Test
    @DisplayName("returns all topics for an empty field filter")
    void test_07() {
        assertThat(repository.findByFields(List.of())).containsExactly(first, second, third);
    }

    @Test
    @DisplayName("matches field names case-sensitively")
    void test_08() {
        assertThat(repository.findByFields(List.of("rust", "Quantencomputing"))).isEmpty();
    }

    @Test
    @DisplayName("reflects advisor renames on subsequent reads")
    void test_09() {
        assertThat(repository.findAll()).containsExactly(first, second, third);

        jdbcTemplate.update(
                "UPDATE advisor_profiles SET name = ? WHERE owner_id = ?",
                "Karla Müller", 123L
        );

        assertThat(repository.findAll()).extracting(TopicSummary::advisorName)
                .containsExactly("Karla Müller", "Karla Müller", "Ada Lovelace");
        assertThat(repository.findByFields(List.of("Rust")))
                .extracting(TopicSummary::advisorName).containsExactly("Karla Müller");
        assertThat(repository.findById(new TopicId(1L)).orElseThrow().advisorName())
                .isEqualTo("Karla Müller");
    }

    @Test
    @DisplayName("treats SQL-like field names as literal values")
    void test_10() {
        String field = "Rust') OR TRUE --";
        assertThat(repository.findByFields(List.of(field))).isEmpty();

        jdbcTemplate.update(
                "INSERT INTO topic_fields (topic_id, field_name) VALUES (?, ?)",
                3L, field
        );

        assertThat(repository.findByFields(List.of(field)))
                .containsExactly(new TopicSummary(
                        3L, third.title(), third.advisorName(), List.of(field), List.of()
                ));
    }

    @Test
    @DisplayName("executes one PostgreSQL statement per read")
    void test_11() {
        jdbcTemplate.execute("CREATE EXTENSION pg_stat_statements");
        // Only track this test transaction, excluding other pool connections.
        jdbcTemplate.execute("SET LOCAL pg_stat_statements.track = 'top'");

        assertSingleStatement(repository::findAll);
        assertSingleStatement(() -> repository.findOwnTopics(new GitHubUserId(123L)));
        assertSingleStatement(() -> repository.findById(new TopicId(1L)));
        assertSingleStatement(() -> repository.findById(new TopicId(999L)));
        assertSingleStatement(() -> repository.findByFields(List.of()));
        assertSingleStatement(() -> repository.findByFields(List.of("Rust", "Formale Methoden")));
    }

    @Test
    @DisplayName("lists only the requested advisor's topic ids and titles in id order")
    void test_12() {
        assertThat(repository.findOwnTopics(new GitHubUserId(123L)))
                .containsExactly(
                        new OwnTopicSummary(first.id(), first.title()),
                        new OwnTopicSummary(second.id(), second.title())
                );

        assertThat(repository.findOwnTopics(new GitHubUserId(456L)))
                .containsExactly(new OwnTopicSummary(third.id(), third.title()));
    }

    @Test
    @DisplayName("returns an empty listing for an advisor without topics")
    void test_13() {
        jdbcTemplate.update("DELETE FROM topics WHERE advisor_id = 456");

        assertThat(repository.findOwnTopics(new GitHubUserId(456L))).isEmpty();
    }

    @Test
    @DisplayName("returns an empty listing for an unknown advisor")
    void test_14() {
        assertThat(repository.findOwnTopics(new GitHubUserId(999L))).isEmpty();
    }

    private void assertSingleStatement(Runnable read) {
        long before = statementCount();
        read.run();
        assertThat(statementCount() - before).isEqualTo(1L);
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
