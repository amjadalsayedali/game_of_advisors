package de.propra.game_of_advisors.topic.application;

import de.propra.game_of_advisors.topic.domain.TopicId;

public class TopicNotFoundException extends RuntimeException {

    public TopicNotFoundException(TopicId id) {
        super("Topic not found: " + id.value());
    }
}