package de.propra.game_of_advisors.topic.application;

import de.propra.game_of_advisors.topic.domain.TopicId;

public class TopicAccessDeniedException extends RuntimeException {

    public TopicAccessDeniedException(TopicId id) {
        super("Access denied for topic: " + id.value());
    }
}