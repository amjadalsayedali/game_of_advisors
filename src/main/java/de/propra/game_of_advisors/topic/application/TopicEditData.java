package de.propra.game_of_advisors.topic.application;

import java.util.Set;

public record TopicEditData(
        long id,
        String title,
        String description,
        Set<String> fields,
        Set<String> requiredCourses,
        long version
) {
}