package de.propra.game_of_advisors.user.infrastructure;

import de.propra.game_of_advisors.user.application.UserRepository;
import de.propra.game_of_advisors.user.domain.GitHubUserId;
import de.propra.game_of_advisors.user.domain.User;
import de.propra.game_of_advisors.user.domain.UserRole;
import org.springframework.data.jdbc.core.JdbcAggregateTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Optional;

public final class JdbcUserRepository implements UserRepository {

    private final JdbcAggregateTemplate aggregateTemplate;
    private final JdbcTemplate jdbcTemplate;
    private final TransactionTemplate transactionTemplate;
    private final TransactionTemplate readTransactionTemplate;

    public JdbcUserRepository(
            JdbcAggregateTemplate aggregateTemplate,
            JdbcTemplate jdbcTemplate,
            PlatformTransactionManager transactionManager
    ) {
        this.aggregateTemplate = aggregateTemplate;
        this.jdbcTemplate = jdbcTemplate;
        this.transactionTemplate = new TransactionTemplate(transactionManager);

        this.readTransactionTemplate =
                new TransactionTemplate(transactionManager);
        this.readTransactionTemplate.setReadOnly(true);
        this.readTransactionTemplate.setIsolationLevel(
                TransactionDefinition.ISOLATION_REPEATABLE_READ
        );
    }

    @Override
    public Optional<User> findById(GitHubUserId gitHubUserId) {
        return readTransactionTemplate.execute(status -> {
            UserRow row = aggregateTemplate.findById(
                    gitHubUserId.value(),
                    UserRow.class
            );

            return Optional.ofNullable(row)
                    .map(this::toDomain);
        });
    }

    @Override
    public void save(User user) {
        transactionTemplate.executeWithoutResult(status -> {
            jdbcTemplate.update(
                    """
INSERT INTO users (github_user_id)
VALUES (?)
ON CONFLICT (github_user_id) DO NOTHING
""",
                    user.githubUserId().value()
            );

            for (UserRole role : user.roles()) {
                jdbcTemplate.update(
                        """
INSERT INTO user_roles (user_id, role)
VALUES (?, ?)
ON CONFLICT (user_id, role) DO NOTHING
""",
                        user.githubUserId().value(),
                        role.name()
                );
            }
        });
    }

    private User toDomain(UserRow row) {
        User user = new User(
                new GitHubUserId(row.githubUserId())
        );

        boolean hasAdvisorRole = row.roles().stream()
                .anyMatch(role ->
                role.role() == UserRole.ADVISOR
        );

        if (hasAdvisorRole) {
            user.grantAdvisorRole();
        }

        return user;
    }
}
