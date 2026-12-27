package de.propra.game_of_advisors.topic.infrastructure;

import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

@Table("topic_courses")
public record TopicCourseRow(
        @Column("course_name") String name
) {
}