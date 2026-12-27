package de.propra.game_of_advisors.topic.application;

import de.propra.game_of_advisors.advisor.application.AdvisorProfileNotFoundException;
import de.propra.game_of_advisors.advisor.application.AdvisorProfileRepository;
import de.propra.game_of_advisors.advisor.domain.FieldOfStudy;
import de.propra.game_of_advisors.topic.domain.Course;
import de.propra.game_of_advisors.topic.domain.Topic;
import de.propra.game_of_advisors.topic.domain.TopicId;
import de.propra.game_of_advisors.topic.domain.TopicTitle;
import de.propra.game_of_advisors.user.domain.GitHubUserId;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class TopicManagementService {

    private final TopicRepository topicRepository;
    private final AdvisorProfileRepository advisorProfileRepository;

    public TopicManagementService(TopicRepository topicRepository, AdvisorProfileRepository advisorProfileRepository) {
        this.topicRepository = topicRepository;
        this.advisorProfileRepository = advisorProfileRepository;
    }

    public TopicId createTopic(
            GitHubUserId advisorId,
            CreateTopicCommand command
    ) {
        if (advisorProfileRepository.findByOwnerId(advisorId).isEmpty()) {
           throw new AdvisorProfileNotFoundException(advisorId);
        }

        TopicTitle title = new TopicTitle(command.title());

        Set<FieldOfStudy> fields = command.fields().stream()
                .map(FieldOfStudy::new)
                .collect(Collectors.toSet());

        Set<Course> requiredCourses = command.requiredCourses().stream()
                .map(Course::new)
                .collect(Collectors.toSet());

        TopicId id = topicRepository.nextId();

        Topic topic = new Topic(
                id,
                advisorId,
                title,
                command.description(),
                fields,
                requiredCourses
        );

        topicRepository.save(topic);

        return id;
    }

    public void updateTopic(
            GitHubUserId advisorId,
            TopicId topicId,
            UpdateTopicCommand command
    ) {
        Topic existingTopic = findOwnedTopic(advisorId, topicId);

        if (existingTopic.version() != command.expectedVersion()) {
            throw new TopicVersionConflictException(topicId);
        }

        TopicTitle title = new TopicTitle(command.title());

        Set<FieldOfStudy> fields = command.fields().stream()
                .map(FieldOfStudy::new)
                .collect(Collectors.toSet());

        Set<Course> requiredCourses =
                command.requiredCourses().stream()
                        .map(Course::new)
                        .collect(Collectors.toSet());

        Topic updatedTopic = existingTopic.updateDetails(
                title,
                command.description(),
                fields,
                requiredCourses
        );

        topicRepository.save(updatedTopic);
    }

    public List<OwnTopicSummary> findOwnTopics(
            GitHubUserId advisorId
    ) {
        return topicRepository.findAll().stream()
                .filter(topic ->
                        topic.advisorId().equals(advisorId)
                )
                .map(topic -> new OwnTopicSummary(
                        topic.id().value(),
                        topic.title().value()
                ))
                .toList();
    }

    public TopicEditData findTopicForEditing(
            GitHubUserId advisorId,
            TopicId topicId
    ) {
        Topic topic = findOwnedTopic(advisorId, topicId);

        return new TopicEditData(
                topic.id().value(),
                topic.title().value(),
                topic.description(),
                topic.fields().stream()
                        .map(FieldOfStudy::name)
                        .collect(Collectors.toSet()),
                topic.requiredCourses().stream()
                        .map(Course::name)
                        .collect(Collectors.toSet()),
                topic.version()
        );
    }

    private Topic findOwnedTopic(
            GitHubUserId advisorId,
            TopicId topicId
    ) {
        Topic topic = topicRepository.findById(topicId)
                .orElseThrow(() ->
                        new TopicNotFoundException(topicId)
                );

        if (!topic.advisorId().equals(advisorId)) {
            throw new TopicAccessDeniedException(topicId);
        }

        return topic;
    }
}
