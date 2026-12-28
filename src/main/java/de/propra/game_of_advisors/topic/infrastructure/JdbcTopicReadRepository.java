package de.propra.game_of_advisors.topic.infrastructure;

import de.propra.game_of_advisors.topic.application.OwnTopicSummary;
import de.propra.game_of_advisors.topic.application.TopicDetails;
import de.propra.game_of_advisors.topic.application.TopicReadRepository;
import de.propra.game_of_advisors.topic.application.TopicSummary;
import de.propra.game_of_advisors.topic.domain.TopicId;
import de.propra.game_of_advisors.user.domain.GitHubUserId;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class JdbcTopicReadRepository implements TopicReadRepository {

    private static final String TOPIC_COLUMNS = """
            t.id, t.title, a.name AS advisor_name,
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
            JOIN advisor_profiles a ON a.owner_id = t.advisor_id
            """;

    private static final String SUMMARIES = "SELECT " + TOPIC_COLUMNS;

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public JdbcTopicReadRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<TopicSummary> findAll() {
        return jdbcTemplate.query(
                SUMMARIES + "ORDER BY t.id",
                this::toSummary
        );
    }

    @Override
    public Optional<TopicDetails> findById(TopicId id) {
        return jdbcTemplate.query(
                "SELECT t.description, t.advisor_id, " + TOPIC_COLUMNS
                        + "WHERE t.id = :id",
                Map.of("id", id.value()),
                (rs, rowNum) -> new TopicDetails(
                        rs.getLong("id"),
                        rs.getString("title"),
                        rs.getString("description"),
                        rs.getString("advisor_name"),
                        rs.getLong("advisor_id"),
                        readArray(rs, "fields"),
                        readArray(rs, "required_courses")
                )
        ).stream().findFirst();
    }

    @Override
    public List<TopicSummary> findByFields(List<String> fields) {
        if (fields.isEmpty()) {
            return findAll();
        }

        return jdbcTemplate.query(
                SUMMARIES + """
                        WHERE EXISTS (
                            SELECT 1
                            FROM topic_fields f
                            WHERE f.topic_id = t.id
                              AND f.field_name IN (:fields)
                        )
                        ORDER BY t.id
                        """,
                Map.of("fields", fields),
                this::toSummary
        );
    }

    @Override
    public List<OwnTopicSummary> findOwnTopics(GitHubUserId advisorId) {
        return jdbcTemplate.query(
                """
                SELECT id, title
                FROM topics
                WHERE advisor_id = :advisorId
                ORDER BY id
                """,
                Map.of("advisorId", advisorId.value()),
                (rs, rowNum) -> new OwnTopicSummary(
                        rs.getLong("id"),
                        rs.getString("title")
                )
        );
    }

    private TopicSummary toSummary(ResultSet rs, int rowNum) throws SQLException {
        return new TopicSummary(
                rs.getLong("id"),
                rs.getString("title"),
                rs.getString("advisor_name"),
                readArray(rs, "fields"),
                readArray(rs, "required_courses")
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
}
