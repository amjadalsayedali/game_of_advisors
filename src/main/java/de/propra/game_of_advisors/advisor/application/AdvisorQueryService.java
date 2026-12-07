package de.propra.game_of_advisors.advisor.application;


import de.propra.game_of_advisors.advisor.domain.FieldOfStudy;
import de.propra.game_of_advisors.topic.application.TopicRepository;
import de.propra.game_of_advisors.topic.domain.Course;
import de.propra.game_of_advisors.user.domain.GitHubUserId;

import java.util.List;
import java.util.Optional;

public class AdvisorQueryService {

    private final AdvisorProfileRepository repository;
    private final TopicRepository topicRepository;

    public AdvisorQueryService(
            AdvisorProfileRepository repository,
            TopicRepository topicRepository
    ) {
        this.repository = repository;
        this.topicRepository = topicRepository;
    }

    public List<AdvisorSummary> findAll() {
        return repository.findAll().stream()
                .map(profile -> new AdvisorSummary(
                        profile.ownerId().value(),
                        profile.name(),
                        profile.fields().stream()
                                .map(FieldOfStudy::name)
                                .toList()
                ))
                .toList();
    }

    public Optional<AdvisorDetails> findById(long id) {
        if (id <= 0) {
            return Optional.empty();
        }

        return repository.findByOwnerId(new GitHubUserId(id))
                .map(profile -> new AdvisorDetails(
                        profile.ownerId().value(),
                        profile.name(),
                        profile.contactInformation(),
                        profile.fields().stream()
                                .map(FieldOfStudy::name)
                                .toList(),
                        List.of(),
                        findTopicsByAdvisor(profile.ownerId())
                ));
    }

    public List<AdvisorSummary> findByFields(List<String> fields) {
        if(fields.isEmpty()) {
            return findAll();
        }
        return findAll().stream()
                .filter(advisor -> advisor.fields().stream()
                        .anyMatch(fields::contains)
                )
                .toList();
    }

    private List<TopicSummary> findTopicsByAdvisor(
            GitHubUserId advisorId
    ) {
        return topicRepository.findAll().stream()
                .filter(topic ->
                        topic.advisorId().equals(advisorId)
                )
                .map(topic -> new TopicSummary(
                        topic.id().value(),
                        topic.title().value(),
                        topic.fields().stream()
                                .map(FieldOfStudy::name)
                                .toList(),
                        topic.requiredCourses().stream()
                                .map(Course::name)
                                .toList()
                ))
                .toList();
    }

}
