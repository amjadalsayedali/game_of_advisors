package de.propra.game_of_advisors.topic.application;

import de.propra.game_of_advisors.topic.domain.Topic;
import de.propra.game_of_advisors.topic.domain.TopicId;

import java.util.List;
import java.util.Optional;

public interface TopicRepository {
    TopicId nextId();
    void save(Topic topic);
    Optional<Topic> findById(TopicId id);
    List<Topic> findAll();
}
