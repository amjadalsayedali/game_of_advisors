package de.propra.game_of_advisors.topic.domain;

public record Course(String name) {

    public Course {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Course name must not be blank"
            );
        }

        name = name.trim();
    }
}
