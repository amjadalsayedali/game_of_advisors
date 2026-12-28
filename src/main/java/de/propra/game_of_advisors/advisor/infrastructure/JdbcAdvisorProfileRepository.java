
package de.propra.game_of_advisors.advisor.infrastructure;

import de.propra.game_of_advisors.advisor.application.AdvisorProfileRepository;
import de.propra.game_of_advisors.advisor.application.AdvisorProfileVersionConflictException;
import de.propra.game_of_advisors.advisor.domain.AdvisorProfile;
import de.propra.game_of_advisors.advisor.domain.FieldOfStudy;
import de.propra.game_of_advisors.user.domain.GitHubUserId;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.jdbc.core.JdbcAggregateTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public final class JdbcAdvisorProfileRepository
        implements AdvisorProfileRepository {

    private final JdbcAggregateTemplate aggregateTemplate;
    private final JdbcTemplate jdbcTemplate;
    private final TransactionTemplate transactionTemplate;
    private final TransactionTemplate readTransactionTemplate;

    public JdbcAdvisorProfileRepository(
            JdbcAggregateTemplate aggregateTemplate,
            JdbcTemplate jdbcTemplate,
            PlatformTransactionManager transactionManager
    ) {
        this.aggregateTemplate = aggregateTemplate;
        this.jdbcTemplate = jdbcTemplate;

        this.transactionTemplate =
                new TransactionTemplate(transactionManager);

        this.readTransactionTemplate =
                new TransactionTemplate(transactionManager);
        this.readTransactionTemplate.setReadOnly(true);
        this.readTransactionTemplate.setIsolationLevel(
                TransactionDefinition.ISOLATION_REPEATABLE_READ
        );
    }

    @Override
    public Optional<AdvisorProfile> findByOwnerId(
            GitHubUserId ownerId
    ) {
        return readTransactionTemplate.execute(status -> {
            AdvisorProfileRow row = aggregateTemplate.findById(
                    ownerId.value(),
                    AdvisorProfileRow.class
            );

            return Optional.ofNullable(row)
                    .map(this::toDomain);
        });
    }

    @Override
    public List<AdvisorProfile> findAll() {
        return readTransactionTemplate.execute(status ->
                aggregateTemplate
                        .findAll(AdvisorProfileRow.class)
                        .stream()
                        .map(this::toDomain)
                        .toList()
        );
    }

    @Override
    public void save(AdvisorProfile profile) {
        AdvisorProfileRow row = toRow(profile);

        try {
            transactionTemplate.executeWithoutResult(status -> {

                jdbcTemplate.queryForObject(
                        """
                        SELECT github_user_id
                        FROM users
                        WHERE github_user_id = ?
                        FOR UPDATE
                        """,
                        Long.class,
                        row.ownerId()
                );

                boolean exists = aggregateTemplate.existsById(
                        row.ownerId(),
                        AdvisorProfileRow.class
                );

                if (!exists) {
                    if (row.version() != 0L) {
                        throw new AdvisorProfileVersionConflictException(
                                profile.ownerId()
                        );
                    }

                    aggregateTemplate.insert(row);
                    return;
                }

                if (row.version() == 0L) {
                    throw new AdvisorProfileVersionConflictException(
                            profile.ownerId()
                    );
                }

                aggregateTemplate.update(row);
            });

        } catch (OptimisticLockingFailureException exception) {
            throw new AdvisorProfileVersionConflictException(
                    profile.ownerId(),
                    exception
            );
        }
    }

    private AdvisorProfileRow toRow(
            AdvisorProfile profile
    ) {
        Set<AdvisorFieldRow> fields = profile.fields()
                .stream()
                .map(FieldOfStudy::name)
                .map(AdvisorFieldRow::new)
                .collect(Collectors.toSet());

        return new AdvisorProfileRow(
                profile.ownerId().value(),
                profile.name(),
                profile.contactInformation(),
                fields,
                profile.version()
        );
    }

    private AdvisorProfile toDomain(
            AdvisorProfileRow row
    ) {
        Set<FieldOfStudy> fields = row.fields()
                .stream()
                .map(AdvisorFieldRow::name)
                .map(FieldOfStudy::new)
                .collect(Collectors.toSet());

        return new AdvisorProfile(
                new GitHubUserId(row.ownerId()),
                row.name(),
                row.contactInformation(),
                fields,
                row.version()
        );
    }
}
