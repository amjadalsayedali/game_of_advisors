package de.propra.game_of_advisors.topic.domain;

public record TopicTitle(String value) {

    public TopicTitle {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Topic title must not be blank"
            );
        }
        value = value.trim();
    }
}
