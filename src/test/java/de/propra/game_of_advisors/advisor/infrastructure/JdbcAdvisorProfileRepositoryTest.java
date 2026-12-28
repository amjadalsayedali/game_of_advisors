package de.propra.game_of_advisors.advisor.infrastructure;

import de.propra.game_of_advisors.advisor.application.AdvisorProfileVersionConflictException;
import de.propra.game_of_advisors.advisor.domain.AdvisorProfile;
import de.propra.game_of_advisors.advisor.domain.FieldOfStudy;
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

import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJdbcTest
@Testcontainers
@Import(JdbcAdvisorProfileRepository.class)
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class JdbcAdvisorProfileRepositoryTest {

    private static final GitHubUserId ADVISOR_ID =
            new GitHubUserId(123L);

    private static final GitHubUserId SECOND_ADVISOR_ID =
            new GitHubUserId(456L);

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:17");

    @Autowired
    JdbcAdvisorProfileRepository repository;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Autowired
    PlatformTransactionManager transactionManager;

    @BeforeEach
    void setUp() {
        registerAdvisor(ADVISOR_ID);
        registerAdvisor(SECOND_ADVISOR_ID);
    }

    @Test
    @DisplayName("saves and retrieves advisor profile")
    void test_01() {
        // Arrange
        AdvisorProfile profile = createProfile();

        assertThat(profile.version()).isZero();

        // Act
        repository.save(profile);

        // Assert
        AdvisorProfile stored = repository
                .findByOwnerId(ADVISOR_ID)
                .orElseThrow();

        assertThat(stored.ownerId())
                .isEqualTo(ADVISOR_ID);

        assertThat(stored.name())
                .isEqualTo("Karla Turing");

        assertThat(stored.contactInformation())
                .isEqualTo("karla@example.org");

        assertThat(stored.fields())
                .containsExactlyInAnyOrder(
                        new FieldOfStudy("Java"),
                        new FieldOfStudy("Rust")
                );

        assertThat(stored.version()).isEqualTo(1L);
    }

    @Test
    @DisplayName("returns empty when profile does not exist")
    void test_02() {
        assertThat(repository.findByOwnerId(ADVISOR_ID))
                .isEmpty();
    }

    @Test
    @DisplayName("updates existing advisor profile and increments version")
    void test_03() {
        // Arrange
        repository.save(createProfile());

        AdvisorProfile profile = repository
                .findByOwnerId(ADVISOR_ID)
                .orElseThrow();

        long previousVersion = profile.version();

        // Act
        profile.updateDetails(
                "Karla Müller",
                "new@example.org",
                Set.of(
                        new FieldOfStudy("Java"),
                        new FieldOfStudy("Datenbanken")
                )
        );

        repository.save(profile);

        // Assert
        AdvisorProfile stored = repository
                .findByOwnerId(ADVISOR_ID)
                .orElseThrow();

        assertThat(stored.ownerId())
                .isEqualTo(ADVISOR_ID);

        assertThat(stored.name())
                .isEqualTo("Karla Müller");

        assertThat(stored.contactInformation())
                .isEqualTo("new@example.org");

        assertThat(stored.fields())
                .containsExactlyInAnyOrder(
                        new FieldOfStudy("Java"),
                        new FieldOfStudy("Datenbanken")
                );

        assertThat(stored.version())
                .isEqualTo(previousVersion + 1);

        assertThat(repository.findAll()).hasSize(1);
    }

    @Test
    @DisplayName("removes all fields when fields are cleared")
    void test_04() {
        // Arrange
        repository.save(createProfile());

        AdvisorProfile profile = repository
                .findByOwnerId(ADVISOR_ID)
                .orElseThrow();

        long previousVersion = profile.version();

        // Act
        profile.replaceFields(Set.of());

        repository.save(profile);

        // Assert
        AdvisorProfile stored = repository
                .findByOwnerId(ADVISOR_ID)
                .orElseThrow();

        assertThat(stored.fields()).isEmpty();

        assertThat(stored.version())
                .isEqualTo(previousVersion + 1);

        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM advisor_fields
                WHERE advisor_id = ?
                """,
                Long.class,
                ADVISOR_ID.value()
        );

        assertThat(count).isZero();
    }

    @Test
    @DisplayName("finds all stored advisor profiles")
    void test_05() {
        // Arrange & Act
        repository.save(createProfile());

        repository.save(new AdvisorProfile(
                SECOND_ADVISOR_ID,
                "Ada Lovelace",
                "ada@example.org",
                Set.of(new FieldOfStudy("Datenbanken"))
        ));

        // Assert
        assertThat(repository.findAll())
                .extracting(AdvisorProfile::ownerId)
                .containsExactlyInAnyOrder(
                        ADVISOR_ID,
                        SECOND_ADVISOR_ID
                );

        assertThat(repository.findAll())
                .allSatisfy(profile ->
                        assertThat(profile.version())
                                .isEqualTo(1L)
                );
    }

    @Test
    @DisplayName("returns empty list when no profiles exist")
    void test_06() {
        assertThat(repository.findAll()).isEmpty();
    }

    @Test
    @DisplayName("updating one profile does not modify another")
    void test_07() {
        // Arrange
        repository.save(createProfile());

        repository.save(new AdvisorProfile(
                SECOND_ADVISOR_ID,
                "Ada Lovelace",
                "ada@example.org",
                Set.of(new FieldOfStudy("Rust"))
        ));

        AdvisorProfile profile = repository
                .findByOwnerId(ADVISOR_ID)
                .orElseThrow();

        // Act
        profile.replaceFields(Set.of());

        repository.save(profile);

        // Assert
        AdvisorProfile second = repository
                .findByOwnerId(SECOND_ADVISOR_ID)
                .orElseThrow();

        assertThat(second.name())
                .isEqualTo("Ada Lovelace");

        assertThat(second.contactInformation())
                .isEqualTo("ada@example.org");

        assertThat(second.fields())
                .containsExactly(
                        new FieldOfStudy("Rust")
                );

        assertThat(second.version()).isEqualTo(1L);

        AdvisorProfile first = repository
                .findByOwnerId(ADVISOR_ID)
                .orElseThrow();

        assertThat(first.fields()).isEmpty();
        assertThat(first.version()).isEqualTo(2L);
    }

    @Test
    @DisplayName("rejects stale updates and preserves committed changes")
    void test_08() {
        // Arrange
        repository.save(createProfile());

        TestTransaction.flagForCommit();
        TestTransaction.end();

        try {
            AdvisorProfile first = repository
                    .findByOwnerId(ADVISOR_ID)
                    .orElseThrow();

            AdvisorProfile stale = repository
                    .findByOwnerId(ADVISOR_ID)
                    .orElseThrow();

            assertThat(first.version()).isEqualTo(1L);
            assertThat(stale.version()).isEqualTo(1L);

            first.updateDetails(
                    "Karla Müller",
                    "new@example.org",
                    Set.of(
                            new FieldOfStudy("Java"),
                            new FieldOfStudy("Datenbanken")
                    )
            );

            repository.save(first);

            AdvisorProfile storedAfterFirstUpdate =
                    repository.findByOwnerId(ADVISOR_ID)
                            .orElseThrow();

            assertThat(storedAfterFirstUpdate.version())
                    .isEqualTo(2L);

            stale.updateDetails(
                    "Veralteter Name",
                    "old@example.org",
                    Set.of(new FieldOfStudy("Rust"))
            );

            // Act & Assert
            assertThatThrownBy(() ->
                    repository.save(stale)
            ).isInstanceOf(
                    AdvisorProfileVersionConflictException.class
            );

            AdvisorProfile stored = repository
                    .findByOwnerId(ADVISOR_ID)
                    .orElseThrow();

            assertThat(stored.ownerId())
                    .isEqualTo(ADVISOR_ID);

            assertThat(stored.name())
                    .isEqualTo("Karla Müller");

            assertThat(stored.contactInformation())
                    .isEqualTo("new@example.org");

            assertThat(stored.fields())
                    .containsExactlyInAnyOrder(
                            new FieldOfStudy("Java"),
                            new FieldOfStudy("Datenbanken")
                    );

            assertThat(stored.version())
                    .isEqualTo(2L);

            assertThat(repository.findAll()).hasSize(1);

        } finally {
            cleanUpCommittedData();
        }
    }

    @Test
    @DisplayName("rejects stale profile creation")
    void test_09() {
        // Arrange
        AdvisorProfile first = createProfile();

        AdvisorProfile stale = new AdvisorProfile(
                ADVISOR_ID,
                "Anderer Name",
                "other@example.org",
                Set.of(new FieldOfStudy("Compilerbau"))
        );

        assertThat(first.version()).isZero();
        assertThat(stale.version()).isZero();

        // Commit the users created by setUp().
        TestTransaction.flagForCommit();
        TestTransaction.end();

        try {
            repository.save(first);

            // Act & Assert
            assertThatThrownBy(() ->
                    repository.save(stale)
            ).isInstanceOf(
                    AdvisorProfileVersionConflictException.class
            );

            AdvisorProfile stored = repository
                    .findByOwnerId(ADVISOR_ID)
                    .orElseThrow();

            assertThat(stored.name())
                    .isEqualTo("Karla Turing");

            assertThat(stored.contactInformation())
                    .isEqualTo("karla@example.org");

            assertThat(stored.fields())
                    .containsExactlyInAnyOrder(
                            new FieldOfStudy("Java"),
                            new FieldOfStudy("Rust")
                    );

            assertThat(stored.version()).isEqualTo(1L);

            assertThat(repository.findAll()).hasSize(1);

        } finally {
            cleanUpCommittedData();
        }
    }

    @Test
    @DisplayName("only one concurrent profile creation succeeds for the same owner")
    void test_10() throws Exception {
        assertConcurrentProfileSaves(0L);
    }

    @Test
    @DisplayName("only one concurrent update succeeds for the same profile version")
    void test_11() throws Exception {
        repository.save(createProfile());

        assertConcurrentProfileSaves(1L);
    }

    private void assertConcurrentProfileSaves(long originalVersion) throws Exception {
        // Arrange
        TestTransaction.flagForCommit();
        TestTransaction.end();

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            CountDownLatch ready = new CountDownLatch(2);

            // Act
            Future<Optional<AdvisorProfile>> first = executor.submit(() ->
                    saveProfile(ready, originalVersion, "Ada", "Compilerbau")
            );
            Future<Optional<AdvisorProfile>> second = executor.submit(() ->
                    saveProfile(ready, originalVersion, "Grace", "Datenbanken")
            );

            Optional<AdvisorProfile> firstResult = first.get(20, TimeUnit.SECONDS);
            Optional<AdvisorProfile> secondResult = second.get(20, TimeUnit.SECONDS);

            // Assert
            assertThat(firstResult.isPresent()).isNotEqualTo(secondResult.isPresent());
            AdvisorProfile winner = firstResult.or(() -> secondResult).orElseThrow();

            AdvisorProfile stored = repository.findByOwnerId(ADVISOR_ID)
                    .orElseThrow();

            assertThat(stored.ownerId()).isEqualTo(winner.ownerId());
            assertThat(stored.name()).isEqualTo(winner.name());
            assertThat(stored.contactInformation())
                    .isEqualTo(winner.contactInformation());
            assertThat(stored.fields()).isEqualTo(winner.fields());
            assertThat(stored.version()).isEqualTo(originalVersion + 1);
            assertThat(repository.findAll()).hasSize(1);
        } finally {
            executor.shutdownNow();
            assertThat(executor.awaitTermination(15, TimeUnit.SECONDS)).isTrue();
            cleanUpCommittedData();
        }
    }

    private Optional<AdvisorProfile> saveProfile(
            CountDownLatch ready,
            long originalVersion,
            String name,
            String field
    ) {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        try {
            return transaction.execute(status -> {
                Optional<AdvisorProfile> current = repository.findByOwnerId(ADVISOR_ID);
                if (originalVersion == 0L) {
                    assertThat(current).isEmpty();
                }

                AdvisorProfile profile = current.orElseGet(this::createProfile);
                assertThat(profile.version()).isEqualTo(originalVersion);

                profile.updateDetails(
                        name,
                        name + "@example.org",
                        Set.of(new FieldOfStudy(field))
                );

                awaitWorkers(ready);
                repository.save(profile);
                return Optional.of(profile);
            });
        } catch (AdvisorProfileVersionConflictException expected) {
            return Optional.empty();
        }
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

    private void registerAdvisor(GitHubUserId id) {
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
    }

    private AdvisorProfile createProfile() {
        return new AdvisorProfile(
                ADVISOR_ID,
                "Karla Turing",
                "karla@example.org",
                Set.of(
                        new FieldOfStudy("Java"),
                        new FieldOfStudy("Rust")
                )
        );
    }

    private void cleanUpCommittedData() {
        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        transactionTemplate.executeWithoutResult(status -> {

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