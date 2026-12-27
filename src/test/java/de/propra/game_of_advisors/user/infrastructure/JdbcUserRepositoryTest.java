package de.propra.game_of_advisors.user.infrastructure;

import de.propra.game_of_advisors.user.domain.GitHubUserId;
import de.propra.game_of_advisors.user.domain.User;
import de.propra.game_of_advisors.user.domain.UserRole;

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

import static org.assertj.core.api.Assertions.assertThat;

@DataJdbcTest
@Testcontainers
@Import(JdbcUserRepository.class)
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class JdbcUserRepositoryTest {

    private static final GitHubUserId USER_ID =
            new GitHubUserId(123L);

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:17");

    @Autowired
    JdbcUserRepository repository;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("saves and retrieves a registered user")
    void test_01() {
        // Arrange
        User user = new User(USER_ID);

        // Act
        repository.save(user);

        // Assert
        User stored = repository.findById(USER_ID)
                .orElseThrow();

        assertThat(stored.githubUserId())
                .isEqualTo(USER_ID);

        assertThat(stored.roles())
                .containsExactly(UserRole.STUDENT);
    }

    @Test
    @DisplayName("returns empty for unknown user")
    void test_02() {
        assertThat(repository.findById(
                new GitHubUserId(999L)
        )).isEmpty();
    }

    @Test
    @DisplayName("persists granted advisor role")
    void test_03() {
        // Arrange
        repository.save(new User(USER_ID));

        User user = repository.findById(USER_ID)
                .orElseThrow();

        // Act
        user.grantAdvisorRole();
        repository.save(user);

        // Assert
        User stored = repository.findById(USER_ID)
                .orElseThrow();

        assertThat(stored.roles())
                .containsExactlyInAnyOrder(
                        UserRole.STUDENT,
                        UserRole.ADVISOR
                );
    }

    @Test
    @DisplayName("does not create duplicate users or roles")
    void test_04() {
        User user = new User(USER_ID);

        repository.save(user);
        repository.save(user);

        Long userCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM users
                WHERE github_user_id = ?
                """,
                Long.class,
                USER_ID.value()
        );

        Long roleCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM user_roles
                WHERE user_id = ?
                """,
                Long.class,
                USER_ID.value()
        );

        assertThat(userCount).isEqualTo(1L);
        assertThat(roleCount).isEqualTo(1L);
    }

    @Test
    @DisplayName("preserves advisor role when stale user is saved")
    void test_05() {
        // Arrange
        repository.save(new User(USER_ID));

        User first = repository.findById(USER_ID)
                .orElseThrow();

        User stale = repository.findById(USER_ID)
                .orElseThrow();

        // Act
        first.grantAdvisorRole();

        repository.save(first);
        repository.save(stale);

        // Assert
        User stored = repository.findById(USER_ID)
                .orElseThrow();

        assertThat(stored.roles())
                .containsExactlyInAnyOrder(
                        UserRole.STUDENT,
                        UserRole.ADVISOR
                );
    }
}