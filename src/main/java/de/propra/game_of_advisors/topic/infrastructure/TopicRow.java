package de.propra.game_of_advisors.topic.infrastructure;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.MappedCollection;
import org.springframework.data.relational.core.mapping.Table;

import java.util.Set;

@Table("topics")
public record TopicRow(

        @Id
        @Column("id")
        Long id,

        @Column("advisor_id")
        Long advisorId,

        @Column("title")
        String title,

        @Column("description")
        String description,

        @MappedCollection(idColumn = "topic_id")
        Set<TopicFieldRow> fields,

        @MappedCollection(idColumn = "topic_id")
        Set<TopicCourseRow> requiredCourses,

        @Version
        @Column("version")
        long version

) {
}