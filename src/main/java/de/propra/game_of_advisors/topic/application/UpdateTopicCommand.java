package de.propra.game_of_advisors.topic.application;

import java.util.Set;

public record UpdateTopicCommand(
        String title,
        String description,
        Set<String> fields,
        Set<String> requiredCourses
) {
    public UpdateTopicCommand {
        fields = Set.copyOf(fields);
        requiredCourses = Set.copyOf(requiredCourses);
    }
}