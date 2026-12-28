package de.propra.game_of_advisors.advisor.infrastructure;

import de.propra.game_of_advisors.advisor.application.AdvisorDetails;
import de.propra.game_of_advisors.advisor.application.AdvisorReadRepository;
import de.propra.game_of_advisors.advisor.application.AdvisorSummary;
import de.propra.game_of_advisors.advisor.application.TopicSummary;
import de.propra.game_of_advisors.user.domain.GitHubUserId;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class JdbcAdvisorReadRepository implements AdvisorReadRepository {

    private static final String ADVISOR_COLUMNS = """
            a.owner_id, a.name,
            ARRAY(
                SELECT f.field_name
                FROM advisor_fields f
                WHERE f.advisor_id = a.owner_id
                ORDER BY f.field_name
            ) AS fields
            FROM advisor_profiles a
            """;

    private static final String SUMMARIES = "SELECT " + ADVISOR_COLUMNS;

    private final NamedParameterJdbcTemplate jdbcTemplate;
    private final TransactionTemplate readTransactionTemplate;

    public JdbcAdvisorReadRepository(
            NamedParameterJdbcTemplate jdbcTemplate,
            PlatformTransactionManager transactionManager
    ) {
        this.jdbcTemplate = jdbcTemplate;

        // PROPAGATION_REQUIRED joins an existing transaction and inherits its
        // isolation and read-only settings, even if its isolation is weaker.
        this.readTransactionTemplate = new TransactionTemplate(transactionManager);
        this.readTransactionTemplate.setReadOnly(true);
        this.readTransactionTemplate.setIsolationLevel(
                TransactionDefinition.ISOLATION_REPEATABLE_READ
        );
    }

    @Override
    public List<AdvisorSummary> findAll() {
        return jdbcTemplate.query(
                SUMMARIES + "ORDER BY a.owner_id",
                this::toSummary
        );
    }

    @Override
    public List<AdvisorSummary> findByFields(List<String> fields) {
        if (fields.isEmpty()) {
            return findAll();
        }

        return jdbcTemplate.query(
                SUMMARIES + """
                        WHERE EXISTS (
                            SELECT 1
                            FROM advisor_fields f
                            WHERE f.advisor_id = a.owner_id
                              AND f.field_name IN (:fields)
                        )
                        ORDER BY a.owner_id
                        """,
                Map.of("fields", fields),
                this::toSummary
        );
    }

    @Override
    public Optional<AdvisorDetails> findById(GitHubUserId id) {
        return readTransactionTemplate.execute(status -> {
            List<AdvisorRow> advisors = jdbcTemplate.query(
                    "SELECT a.contact_information, " + ADVISOR_COLUMNS
                            + "WHERE a.owner_id = :advisorId",
                    Map.of("advisorId", id.value()),
                    (rs, rowNum) -> new AdvisorRow(
                            rs.getString("name"),
                            rs.getString("contact_information"),
                            readArray(rs, "fields")
                    )
            );

            if (advisors.isEmpty()) {
                return Optional.empty();
            }

            AdvisorRow advisor = advisors.getFirst();
            return Optional.of(new AdvisorDetails(
                    id.value(),
                    advisor.name(),
                    advisor.email(),
                    advisor.fields(),
                    List.of(),
                    findTopicsByAdvisor(id)
            ));
        });
    }

    private List<TopicSummary> findTopicsByAdvisor(GitHubUserId id) {
        return jdbcTemplate.query(
                """
                SELECT t.id, t.title,
                       ARRAY(
                           SELECT f.field_name
                           FROM topic_fields f
                           WHERE f.topic_id = t.id
                           ORDER BY f.field_name
                       ) AS fields,
                       ARRAY(
                           SELECT c.course_name
                           FROM topic_courses c
                           WHERE c.topic_id = t.id
                           ORDER BY c.course_name
                       ) AS required_courses
                FROM topics t
                WHERE t.advisor_id = :advisorId
                ORDER BY t.id
                """,
                Map.of("advisorId", id.value()),
                (rs, rowNum) -> new TopicSummary(
                        rs.getLong("id"),
                        rs.getString("title"),
                        readArray(rs, "fields"),
                        readArray(rs, "required_courses")
                )
        );
    }

    private AdvisorSummary toSummary(ResultSet rs, int rowNum) throws SQLException {
        return new AdvisorSummary(
                rs.getLong("owner_id"),
                rs.getString("name"),
                readArray(rs, "fields")
        );
    }

    private List<String> readArray(ResultSet rs, String column) throws SQLException {
        Array array = rs.getArray(column);
        try {
            return List.of((String[]) array.getArray());
        } finally {
            array.free();
        }
    }

    private record AdvisorRow(String name, String email, List<String> fields) {
    }
}
