package de.propra.game_of_advisors.topic.infrastructure;

import de.propra.game_of_advisors.advisor.domain.FieldOfStudy;
import de.propra.game_of_advisors.topic.application.TopicRepository;
import de.propra.game_of_advisors.topic.application.TopicVersionConflictException;
import de.propra.game_of_advisors.topic.domain.Course;
import de.propra.game_of_advisors.topic.domain.Topic;
import de.propra.game_of_advisors.topic.domain.TopicId;
import de.propra.game_of_advisors.topic.domain.TopicTitle;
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

public final class JdbcTopicRepository implements TopicRepository {

    private final JdbcAggregateTemplate aggregateTemplate;
    private final JdbcTemplate jdbcTemplate;
    private final TransactionTemplate transactionTemplate;
    private final TransactionTemplate readTransactionTemplate;

    public JdbcTopicRepository(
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
    public TopicId nextId() {
        Long id = jdbcTemplate.queryForObject(
                "SELECT nextval('topic_id_seq')",
                Long.class
        );

        return new TopicId(id);
    }

    @Override
    public void save(Topic topic) {
        TopicRow row = toRow(topic);

        try {
            transactionTemplate.executeWithoutResult(status -> {

                List<Long> existingOwners = jdbcTemplate.queryForList(
                        """
                        SELECT advisor_id
                        FROM topics
                        WHERE id = ?
                        FOR UPDATE
                        """,
                        Long.class,
                        row.id()
                );

                if (existingOwners.isEmpty()) {
                    if (row.version() != 0L) {
                        throw new TopicVersionConflictException(
                                topic.id()
                        );
                    }

                    aggregateTemplate.insert(row);
                    return;
                }

                if (!existingOwners.getFirst().equals(row.advisorId())) {
                    throw new IllegalStateException(
                            "Cannot change owner of topic: " + row.id()
                    );
                }

                if (row.version() == 0L) {
                    throw new TopicVersionConflictException(
                            topic.id()
                    );
                }

                aggregateTemplate.update(row);
            });

        } catch (OptimisticLockingFailureException exception) {
            throw new TopicVersionConflictException(
                    topic.id(),
                    exception
            );
        }
    }

    @Override
    public Optional<Topic> findById(TopicId id) {
        return readTransactionTemplate.execute(status -> {
            TopicRow row = aggregateTemplate.findById(
                    id.value(),
                    TopicRow.class
            );

            return Optional.ofNullable(row)
                    .map(this::toDomain);
        });
    }

    @Override
    public List<Topic> findAll() {
        return readTransactionTemplate.execute(status ->
                aggregateTemplate.findAll(TopicRow.class)
                        .stream()
                        .map(this::toDomain)
                        .toList()
        );
    }

    private TopicRow toRow(Topic topic) {
        Set<TopicFieldRow> fields = topic.fields()
                .stream()
                .map(FieldOfStudy::name)
                .map(TopicFieldRow::new)
                .collect(Collectors.toSet());

        Set<TopicCourseRow> requiredCourses =
                topic.requiredCourses().stream()
                        .map(Course::name)
                        .map(TopicCourseRow::new)
                        .collect(Collectors.toSet());

        return new TopicRow(
                topic.id().value(),
                topic.advisorId().value(),
                topic.title().value(),
                topic.description(),
                fields,
                requiredCourses,
                topic.version()
        );
    }

    private Topic toDomain(TopicRow row) {
        Set<FieldOfStudy> fields = row.fields()
                .stream()
                .map(TopicFieldRow::name)
                .map(FieldOfStudy::new)
                .collect(Collectors.toSet());

        Set<Course> requiredCourses =
                row.requiredCourses().stream()
                        .map(TopicCourseRow::name)
                        .map(Course::new)
                        .collect(Collectors.toSet());

        return new Topic(
                new TopicId(row.id()),
                new GitHubUserId(row.advisorId()),
                new TopicTitle(row.title()),
                row.description(),
                fields,
                requiredCourses,
                row.version()
        );
    }
}