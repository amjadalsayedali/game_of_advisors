package de.propra.game_of_advisors.topic.application;

import de.propra.game_of_advisors.topic.domain.TopicId;

import java.util.List;
import java.util.Optional;

public interface TopicReadRepository {
    List<TopicSummary> findAll();
    Optional<TopicDetails> findById(TopicId id);
    List<TopicSummary> findByFields(List<String> fields);
}
