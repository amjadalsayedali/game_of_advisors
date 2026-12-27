package de.propra.game_of_advisors.topic.application;

import de.propra.game_of_advisors.topic.domain.TopicId;

public final class TopicVersionConflictException
        extends RuntimeException {

    public TopicVersionConflictException(TopicId id) {
        super("Topic was modified concurrently: " + id.value());
    }

    public TopicVersionConflictException(
            TopicId id,
            Throwable cause
    ) {
        super(
                "Topic was modified concurrently: " + id.value(),
                cause
        );
    }
}