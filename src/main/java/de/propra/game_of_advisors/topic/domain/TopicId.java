package de.propra.game_of_advisors.topic.domain;

public record TopicId(long value) {

    public TopicId {
        if (value <= 0) {
            throw new IllegalArgumentException(
                    "Topic ID must be positive"
            );
        }
    }
}
