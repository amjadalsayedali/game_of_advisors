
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
import org.springframework.data.jdbc.core.JdbcAggregateTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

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

    @Test
    @DisplayName("reads a consistent topic snapshot across an independent commit")
    void test_10(@Autowired JdbcAggregateTemplate aggregateTemplate) {
        // Arrange
        Topic original = createTopic();
        repository.save(original);

        TestTransaction.flagForCommit();
        TestTransaction.end();

        try {
            Topic persisted = repository.findById(original.id())
                    .orElseThrow();

            Topic updated = persisted.updateDetails(
                    new TopicTitle("Modern Compiler Design"),
                    "Neue Beschreibung",
                    Set.of(new FieldOfStudy("Java")),
                    Set.of(new Course("Software Engineering"))
            );

            TransactionTemplate writer =
                    new TransactionTemplate(transactionManager);
            writer.setPropagationBehavior(
                    TransactionDefinition.PROPAGATION_REQUIRES_NEW
            );

            // Establish the repository's snapshot before the writer commits,
            // then let Spring Data load the aggregate from that same snapshot.
            JdbcAggregateTemplate reader = mock(JdbcAggregateTemplate.class);
            Long id = original.id().value();
            when(reader.findById(id, TopicRow.class)).thenAnswer(invocation -> {
                Long version = jdbcTemplate.queryForObject(
                        "SELECT version FROM topics WHERE id = ?",
                        Long.class,
                        id
                );
                assertThat(version).isEqualTo(persisted.version());
                assertThat(jdbcTemplate.queryForObject(
                        "SHOW transaction_read_only", String.class
                )).isEqualTo("on");
                assertThat(jdbcTemplate.queryForObject(
                        "SHOW transaction_isolation", String.class
                )).isEqualTo("repeatable read");

                writer.executeWithoutResult(status -> repository.save(updated));

                return aggregateTemplate.findById(id, TopicRow.class);
            });

            JdbcTopicRepository snapshotReader = new JdbcTopicRepository(
                    reader, jdbcTemplate, transactionManager
            );

            // Act
            Topic snapshot = snapshotReader.findById(original.id())
                    .orElseThrow();

            // Assert
            assertThat(snapshot.version()).isEqualTo(persisted.version());
            assertThat(snapshot.title()).isEqualTo(persisted.title());
            assertThat(snapshot.description()).isEqualTo(persisted.description());
            assertThat(snapshot.fields()).isEqualTo(persisted.fields());
            assertThat(snapshot.requiredCourses())
                    .isEqualTo(persisted.requiredCourses());

            Topic committed = repository.findById(original.id())
                    .orElseThrow();

            assertThat(committed.version()).isEqualTo(persisted.version() + 1);
            assertThat(committed.title()).isEqualTo(updated.title());
            assertThat(committed.description()).isEqualTo(updated.description());
            assertThat(committed.fields()).isEqualTo(updated.fields());
            assertThat(committed.requiredCourses())
                    .isEqualTo(updated.requiredCourses());
        } finally {
            cleanUpCommittedData();
        }
    }

    @Test
    @DisplayName("only one concurrent update succeeds for the same topic version")
    void test_11() throws Exception {
        // Arrange
        Topic original = createTopic();
        repository.save(original);
        TestTransaction.flagForCommit();
        TestTransaction.end();

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            CountDownLatch ready = new CountDownLatch(2);

            // Act
            Future<Optional<Topic>> first = executor.submit(() ->
                    updateTopic(ready, original.id(), "Java", "Datenbanken")
            );
            Future<Optional<Topic>> second = executor.submit(() ->
                    updateTopic(ready, original.id(), "Python", "Software Engineering")
            );

            Optional<Topic> firstResult = first.get(20, TimeUnit.SECONDS);
            Optional<Topic> secondResult = second.get(20, TimeUnit.SECONDS);

            // Assert
            assertThat(firstResult.isPresent()).isNotEqualTo(secondResult.isPresent());
            Topic winner = firstResult.or(() -> secondResult).orElseThrow();

            Topic stored = repository.findById(original.id()).orElseThrow();

            assertThat(stored.id()).isEqualTo(winner.id());
            assertThat(stored.advisorId()).isEqualTo(winner.advisorId());
            assertThat(stored.title()).isEqualTo(winner.title());
            assertThat(stored.description()).isEqualTo(winner.description());
            assertThat(stored.fields()).isEqualTo(winner.fields());
            assertThat(stored.requiredCourses()).isEqualTo(winner.requiredCourses());
            assertThat(stored.version()).isEqualTo(winner.version() + 1);
        } finally {
            shutDownAndCleanUp(executor);
        }
    }

    @Test
    @DisplayName("concurrent topic id generation produces unique positive ids")
    void test_12() throws Exception {
        // Arrange
        TestTransaction.flagForCommit();
        TestTransaction.end();

        int workers = 4;
        int idsPerWorker = 25;
        ExecutorService executor = Executors.newFixedThreadPool(workers);
        try {
            CountDownLatch ready = new CountDownLatch(workers);
            List<Future<List<Long>>> futures = new ArrayList<>();

            // Act
            for (int i = 0; i < workers; i++) {
                futures.add(executor.submit(() -> generateIds(ready, idsPerWorker)));
            }

            List<Long> ids = new ArrayList<>();
            for (Future<List<Long>> future : futures) {
                ids.addAll(future.get(20, TimeUnit.SECONDS));
            }

            // Assert
            assertThat(ids)
                    .hasSize(workers * idsPerWorker)
                    .doesNotHaveDuplicates()
                    .allSatisfy(id -> assertThat(id).isPositive());
        } finally {
            shutDownAndCleanUp(executor);
        }
    }

    private Optional<Topic> updateTopic(
            CountDownLatch ready,
            TopicId id,
            String language,
            String course
    ) {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        try {
            return transaction.execute(status -> {
                Topic current = repository.findById(id).orElseThrow();
                assertThat(current.version()).isEqualTo(1L);

                Topic updated = current.updateDetails(
                        new TopicTitle("Parsergenerator in " + language),
                        "Implementierung in " + language,
                        Set.of(new FieldOfStudy(language)),
                        Set.of(new Course(course))
                );

                awaitWorkers(ready);
                repository.save(updated);
                return Optional.of(updated);
            });
        } catch (TopicVersionConflictException expected) {
            return Optional.empty();
        }
    }

    private List<Long> generateIds(CountDownLatch ready, int count) {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        return transaction.execute(status -> {
            List<Long> ids = new ArrayList<>();
            awaitWorkers(ready);
            for (int i = 0; i < count; i++) {
                ids.add(repository.nextId().value());
            }
            return ids;
        });
    }

    private void shutDownAndCleanUp(ExecutorService executor)
            throws InterruptedException {
        executor.shutdownNow();
        assertThat(executor.awaitTermination(15, TimeUnit.SECONDS)).isTrue();
        cleanUpCommittedData();
    }

    private void awaitWorkers(CountDownLatch ready) {
        ready.countDown();
        try {
            assertThat(ready.await(10, TimeUnit.SECONDS))
                    .as("all workers reached the synchronization point")
                    .isTrue();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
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
