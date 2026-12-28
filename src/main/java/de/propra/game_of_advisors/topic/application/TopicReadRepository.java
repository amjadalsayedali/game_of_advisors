package de.propra.game_of_advisors.topic.application;

import de.propra.game_of_advisors.topic.domain.TopicId;
import de.propra.game_of_advisors.user.domain.GitHubUserId;

import java.util.List;
import java.util.Optional;

public interface TopicReadRepository {
    List<TopicSummary> findAll();
    Optional<TopicDetails> findById(TopicId id);
    List<TopicSummary> findByFields(List<String> fields);
    List<OwnTopicSummary> findOwnTopics(GitHubUserId advisorId);
}
