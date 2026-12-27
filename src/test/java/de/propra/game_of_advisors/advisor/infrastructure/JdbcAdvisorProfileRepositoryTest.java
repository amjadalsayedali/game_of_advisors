package de.propra.game_of_advisors.advisor.infrastructure;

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

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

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

    @BeforeEach
    void setUp() {
        registerAdvisor(ADVISOR_ID);
        registerAdvisor(SECOND_ADVISOR_ID);
    }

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

    @Test
    @DisplayName("saves and retrieves advisor profile")
    void test_01() {
        // Arrange
        AdvisorProfile profile = createProfile();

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
    }

    @Test
    @DisplayName("returns empty when profile does not exist")
    void test_02() {
        assertThat(repository.findByOwnerId(ADVISOR_ID))
                .isEmpty();
    }

    @Test
    @DisplayName("updates existing advisor profile")
    void test_03() {
        // Arrange
        repository.save(createProfile());

        AdvisorProfile profile = repository
                .findByOwnerId(ADVISOR_ID)
                .orElseThrow();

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

        assertThat(repository.findAll()).hasSize(1);
    }

    @Test
    @DisplayName("removes all fields when fields are cleared")
    void test_04() {
        repository.save(createProfile());

        AdvisorProfile profile = repository
                .findByOwnerId(ADVISOR_ID)
                .orElseThrow();

        profile.replaceFields(Set.of());

        repository.save(profile);

        AdvisorProfile stored = repository
                .findByOwnerId(ADVISOR_ID)
                .orElseThrow();

        assertThat(stored.fields()).isEmpty();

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
        repository.save(createProfile());

        repository.save(new AdvisorProfile(
                SECOND_ADVISOR_ID,
                "Ada Lovelace",
                "ada@example.org",
                Set.of(new FieldOfStudy("Datenbanken"))
        ));

        assertThat(repository.findAll())
                .extracting(AdvisorProfile::ownerId)
                .containsExactlyInAnyOrder(
                        ADVISOR_ID,
                        SECOND_ADVISOR_ID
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

        assertThat(second.fields())
                .containsExactly(
                        new FieldOfStudy("Rust")
                );
    }
}