package de.propra.game_of_advisors.topic.infrastructure;

import de.propra.game_of_advisors.topic.application.TopicRepository;
import de.propra.game_of_advisors.topic.application.TopicVersionConflictException;
import de.propra.game_of_advisors.topic.domain.Topic;
import de.propra.game_of_advisors.topic.domain.TopicId;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class InMemoryTopicRepository
        implements TopicRepository {

    private final Map<TopicId, Topic> topics =
            new ConcurrentHashMap<>();

    private final AtomicLong idSequence =
            new AtomicLong(1L);

    @Override
    public TopicId nextId() {
        return new TopicId(idSequence.getAndIncrement());
    }

    @Override
    public void save(Topic topic) {
        topics.compute(topic.id(), (id, existing) -> {

            long currentVersion =
                    existing == null ? 0L : existing.version();

            if (existing != null
                    && !existing.advisorId().equals(topic.advisorId())) {
                throw new IllegalStateException(
                        "Cannot change owner of topic: " + id.value()
                );
            }

            if (topic.version() != currentVersion) {
                throw new TopicVersionConflictException(id);
            }

            return new Topic(
                    topic.id(),
                    topic.advisorId(),
                    topic.title(),
                    topic.description(),
                    topic.fields(),
                    topic.requiredCourses(),
                    currentVersion + 1
            );
        });
    }

    @Override
    public Optional<Topic> findById(TopicId id) {
        return Optional.ofNullable(topics.get(id));
    }

    @Override
    public List<Topic> findAll() {
        return List.copyOf(topics.values());
    }
}