package de.propra.game_of_advisors.topic.infrastructure;

import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

@Table("topic_fields")
public record TopicFieldRow(
        @Column("field_name") String name
) {
}