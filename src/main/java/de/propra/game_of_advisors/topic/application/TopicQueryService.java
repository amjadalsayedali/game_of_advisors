package de.propra.game_of_advisors.topic.application;

import de.propra.game_of_advisors.topic.domain.TopicId;

import java.util.List;
import java.util.Optional;

public final class TopicQueryService {

    private final TopicReadRepository topicReadRepository;

    public TopicQueryService(TopicReadRepository topicReadRepository) {
        this.topicReadRepository = topicReadRepository;
    }

    public List<TopicSummary> findAll() {
        return topicReadRepository.findAll();
    }

    public Optional<TopicDetails> findById(long id) {
        if (id <= 0) {
            return Optional.empty();
        }

        return topicReadRepository.findById(new TopicId(id));
    }

    public List<TopicSummary> findByFields(List<String> fields) {
        return topicReadRepository.findByFields(fields);
    }
}
