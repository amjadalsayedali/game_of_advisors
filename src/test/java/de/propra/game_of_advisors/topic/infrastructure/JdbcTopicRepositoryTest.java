
package de.propra.game_of_advisors.topic.infrastructure;

import de.propra.game_of_advisors.advisor.domain.FieldOfStudy;
import de.propra.game_of_advisors.topic.application.TopicVersionConflictException;
import de.propra.game_of_advisors.topic.domain.Course;
import de.propra.game_of_advisors.topic.domain.Topic;
import de.propra.game_of_advisors.topic.domain.TopicId;
import de.propra.game_of_advisors.topic.domain.TopicTitle;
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
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJdbcTest
@Testcontainers
@Import(JdbcTopicRepository.class)
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class JdbcTopicRepositoryTest {

    private static final GitHubUserId ADVISOR_ID =
            new GitHubUserId(123L);

    private static final GitHubUserId SECOND_ADVISOR_ID =
            new GitHubUserId(456L);

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:17");

    @Autowired
    JdbcTopicRepository repository;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Autowired
    PlatformTransactionManager transactionManager;

    @BeforeEach
    void setUp() {
        registerAdvisor(ADVISOR_ID, "Karla Turing");
        registerAdvisor(SECOND_ADVISOR_ID, "Ada Lovelace");
    }

    @Test
    @DisplayName("generates distinct positive topic ids")
    void test_01() {
        // Act
        TopicId first = repository.nextId();
        TopicId second = repository.nextId();

        // Assert
        assertThat(first.value()).isPositive();
        assertThat(second.value()).isPositive();

        assertThat(first).isNotEqualTo(second);
    }

    @Test
    @DisplayName("saves and retrieves complete topic")
    void test_02() {
        // Arrange
        Topic topic = createTopic();

        assertThat(topic.version()).isZero();

        // Act
        repository.save(topic);

        // Assert
        Topic stored = repository.findById(topic.id())
                .orElseThrow();

        assertThat(stored.id())
                .isEqualTo(topic.id());

        assertThat(stored.advisorId())
                .isEqualTo(ADVISOR_ID);

        assertThat(stored.title())
                .isEqualTo(topic.title());

        assertThat(stored.description())
                .isEqualTo(topic.description());

        assertThat(stored.fields())
                .containsExactlyInAnyOrderElementsOf(
                        topic.fields()
                );

        assertThat(stored.requiredCourses())
                .containsExactlyInAnyOrderElementsOf(
                        topic.requiredCourses()
                );

        assertThat(stored.version()).isEqualTo(1L);
    }

    @Test
    @DisplayName("returns empty for unknown topic")
    void test_03() {
        // Arrange
        TopicId unknownId = repository.nextId();

        // Act & Assert
        assertThat(repository.findById(unknownId))
                .isEmpty();
    }

    @Test
    @DisplayName("updates topic and replaces both collections")
    void test_04() {
        // Arrange
        Topic original = createTopic();
        repository.save(original);

        Topic persisted = repository.findById(original.id())
                .orElseThrow();

        // Act
        Topic updated = persisted.updateDetails(
                new TopicTitle("Modern Compiler Design"),
                "Neue Beschreibung",
                Set.of(new FieldOfStudy("Java")),
                Set.of(new Course("Software Engineering"))
        );

        repository.save(updated);

        // Assert
        Topic stored = repository.findById(original.id())
                .orElseThrow();

        assertThat(stored.id())
                .isEqualTo(original.id());

        assertThat(stored.advisorId())
                .isEqualTo(ADVISOR_ID);

        assertThat(stored.title().value())
                .isEqualTo("Modern Compiler Design");

        assertThat(stored.description())
                .isEqualTo("Neue Beschreibung");

        assertThat(stored.fields())
                .containsExactly(
                        new FieldOfStudy("Java")
                );

        assertThat(stored.requiredCourses())
                .containsExactly(
                        new Course("Software Engineering")
                );

        assertThat(stored.version())
                .isEqualTo(persisted.version() + 1);

        assertThat(repository.findAll()).hasSize(1);
    }

    @Test
    @DisplayName("removes dependent rows when collections are cleared")
    void test_05() {
        // Arrange
        Topic topic = createTopic();

        repository.save(topic);

        Topic persisted = repository.findById(topic.id())
                .orElseThrow();

        // Act
        Topic updated = persisted.updateDetails(
                persisted.title(),
                persisted.description(),
                Set.of(),
                Set.of()
        );

        repository.save(updated);

        // Assert
        Topic stored = repository.findById(topic.id())
                .orElseThrow();

        assertThat(stored.fields()).isEmpty();
        assertThat(stored.requiredCourses()).isEmpty();

        assertThat(stored.version())
                .isEqualTo(persisted.version() + 1);

        Long fieldCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM topic_fields
                WHERE topic_id = ?
                """,
                Long.class,
                topic.id().value()
        );

        Long courseCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM topic_courses
                WHERE topic_id = ?
                """,
                Long.class,
                topic.id().value()
        );

        assertThat(fieldCount).isZero();
        assertThat(courseCount).isZero();
    }

    @Test
    @DisplayName("finds all stored topics")
    void test_06() {
        // Arrange
        Topic first = createTopic();

        Topic second = new Topic(
                repository.nextId(),
                SECOND_ADVISOR_ID,
                new TopicTitle("Verteilte Systeme"),
                "",
                Set.of(new FieldOfStudy("Java")),
                Set.of()
        );

        // Act
        repository.save(first);
        repository.save(second);

        // Assert
        assertThat(repository.findAll())
                .extracting(Topic::id)
                .containsExactlyInAnyOrder(
                        first.id(),
                        second.id()
                );
    }

    @Test
    @DisplayName("returns empty list when no topics exist")
    void test_07() {
        assertThat(repository.findAll()).isEmpty();
    }

    @Test
    @DisplayName("rejects changing the owner of an existing topic")
    void test_08() {
        // Arrange
        Topic original = createTopic();

        repository.save(original);

        Topic persisted = repository.findById(original.id())
                .orElseThrow();

        Topic reassigned = new Topic(
                persisted.id(),
                SECOND_ADVISOR_ID,
                persisted.title(),
                persisted.description(),
                persisted.fields(),
                persisted.requiredCourses(),
                persisted.version()
        );

        // Act & Assert
        assertThatThrownBy(() ->
                repository.save(reassigned)
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Cannot change owner");
    }

    @Test
    @DisplayName("rejects stale updates and preserves committed changes")
    void test_09() {
        // Arrange
        Topic original = createTopic();
        repository.save(original);

        // Commit the test fixtures so that subsequent repository
        // operations execute in independent transactions.
        TestTransaction.flagForCommit();
        TestTransaction.end();

        try {
            Topic first = repository.findById(original.id())
                    .orElseThrow();

            Topic stale = repository.findById(original.id())
                    .orElseThrow();

            assertThat(first.version())
                    .isEqualTo(stale.version());

            Topic firstUpdate = first.updateDetails(
                    new TopicTitle("Erste Änderung"),
                    "Erste Beschreibung",
                    Set.of(new FieldOfStudy("Java")),
                    Set.of(new Course("Datenbanken"))
            );

            repository.save(firstUpdate);

            Topic storedAfterFirstUpdate =
                    repository.findById(original.id())
                            .orElseThrow();

            assertThat(storedAfterFirstUpdate.version())
                    .isEqualTo(first.version() + 1);

            Topic staleUpdate = stale.updateDetails(
                    new TopicTitle("Veraltete Änderung"),
                    "Veraltete Beschreibung",
                    Set.of(new FieldOfStudy("Rust")),
                    Set.of(new Course("Compilerbau"))
            );

            // Act & Assert
            assertThatThrownBy(() ->
                    repository.save(staleUpdate)
            ).isInstanceOf(
                    TopicVersionConflictException.class
            );

            Topic stored = repository.findById(original.id())
                    .orElseThrow();

            assertThat(stored.id())
                    .isEqualTo(original.id());

            assertThat(stored.advisorId())
                    .isEqualTo(ADVISOR_ID);

            assertThat(stored.title())
                    .isEqualTo(
                            new TopicTitle("Erste Änderung")
                    );

            assertThat(stored.description())
                    .isEqualTo("Erste Beschreibung");

            assertThat(stored.fields())
                    .containsExactly(
                            new FieldOfStudy("Java")
                    );

            assertThat(stored.requiredCourses())
                    .containsExactly(
                            new Course("Datenbanken")
                    );

            assertThat(stored.version())
                    .isEqualTo(first.version() + 1);

        } finally {
            cleanUpCommittedData();
        }
    }

    // Helper methods

    private void registerAdvisor(
            GitHubUserId id,
            String name
    ) {
        jdbcTemplate.update(
                """
                INSERT INTO users (github_user_id)
                VALUES (?)
                """,
                id.value()
        );

        jdbcTemplate.update(
                """
                INSERT INTO user_roles (user_id, role)
                VALUES (?, 'STUDENT'), (?, 'ADVISOR')
                """,
                id.value(),
                id.value()
        );

        jdbcTemplate.update(
                """
                INSERT INTO advisor_profiles
                    (owner_id, name, contact_information)
                VALUES (?, ?, ?)
                """,
                id.value(),
                name,
                "advisor@example.org"
        );
    }

    private Topic createTopic() {
        return new Topic(
                repository.nextId(),
                ADVISOR_ID,
                new TopicTitle("Parsergenerator in Rust"),
                "Implementierung eines Parsergenerators",
                Set.of(
                        new FieldOfStudy("Rust"),
                        new FieldOfStudy("Compilerbau")
                ),
                Set.of(
                        new Course("Compilerbau"),
                        new Course("Algorithmen")
                )
        );
    }

    private void cleanUpCommittedData() {
        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        transactionTemplate.executeWithoutResult(status -> {

            jdbcTemplate.update(
                    """
                    DELETE FROM topics
                    WHERE advisor_id IN (?, ?)
                    """,
                    ADVISOR_ID.value(),
                    SECOND_ADVISOR_ID.value()
            );

            jdbcTemplate.update(
                    """
                    DELETE FROM advisor_profiles
                    WHERE owner_id IN (?, ?)
                    """,
                    ADVISOR_ID.value(),
                    SECOND_ADVISOR_ID.value()
            );

            jdbcTemplate.update(
                    """
                    DELETE FROM users
                    WHERE github_user_id IN (?, ?)
                    """,
                    ADVISOR_ID.value(),
                    SECOND_ADVISOR_ID.value()
            );
        });
    }
}
