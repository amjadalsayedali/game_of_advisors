package de.propra.game_of_advisors.topic.application;

import de.propra.game_of_advisors.advisor.application.AdvisorProfileRepository;
import de.propra.game_of_advisors.advisor.domain.FieldOfStudy;
import de.propra.game_of_advisors.topic.domain.Course;
import de.propra.game_of_advisors.topic.domain.Topic;
import de.propra.game_of_advisors.topic.domain.TopicId;

import java.util.List;
import java.util.Optional;

public final class TopicQueryService {

    private final TopicRepository topicRepository;
    private final AdvisorProfileRepository advisorProfileRepository;

    public TopicQueryService(
            TopicRepository topicRepository,
            AdvisorProfileRepository advisorProfileRepository
    ) {
        this.topicRepository = topicRepository;
        this.advisorProfileRepository = advisorProfileRepository;
    }

    public List<TopicSummary> findAll() {
        return topicRepository.findAll().stream()
                .map(this::toSummary)
                .toList();
    }

    public Optional<TopicDetails> findById(long id) {
        if (id <= 0) {
            return Optional.empty();
        }

        return topicRepository.findById(new TopicId(id))
                .map(this::toDetails);
    }

    public List<TopicSummary> findByFields(
            List<String> fields
    ) {
        if (fields.isEmpty()) {
            return findAll();
        }

        return topicRepository.findAll().stream()
                .filter(topic -> topic.fields().stream()
                        .map(FieldOfStudy::name)
                        .anyMatch(fields::contains))
                .map(this::toSummary)
                .toList();
    }

    private TopicSummary toSummary(Topic topic) {
        return new TopicSummary(
                topic.id().value(),
                topic.title().value(),
                findAdvisorName(topic),
                topic.fields().stream()
                        .map(FieldOfStudy::name)
                        .toList(),
                topic.requiredCourses().stream()
                        .map(Course::name)
                        .toList()
        );
    }

    private TopicDetails toDetails(Topic topic) {
        return new TopicDetails(
                topic.id().value(),
                topic.title().value(),
                topic.description(),
                findAdvisorName(topic),
                topic.advisorId().value(),
                topic.fields().stream()
                        .map(FieldOfStudy::name)
                        .toList(),
                topic.requiredCourses().stream()
                        .map(Course::name)
                        .toList()
        );
    }

    private String findAdvisorName(Topic topic) {
        return advisorProfileRepository
                .findByOwnerId(topic.advisorId())
                .orElseThrow(() -> new IllegalStateException(
                        "Missing advisor profile for topic: "
                                + topic.id().value()
                ))
                .name();
    }
}