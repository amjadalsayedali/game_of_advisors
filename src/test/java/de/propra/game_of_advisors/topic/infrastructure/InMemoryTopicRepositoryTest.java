package de.propra.game_of_advisors.topic.infrastructure;

import de.propra.game_of_advisors.topic.domain.Topic;
import de.propra.game_of_advisors.topic.domain.TopicId;
import de.propra.game_of_advisors.topic.domain.TopicTitle;
import de.propra.game_of_advisors.user.domain.GitHubUserId;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryTopicRepositoryTest {

    private final InMemoryTopicRepository repository =
            new InMemoryTopicRepository();

    @Test
    @DisplayName("saves and retrieves a topic")
    void test_01() {
        TopicId id = repository.nextId();
        Topic topic = createTopic(id);

        repository.save(topic);

        assertThat(repository.findById(id))
                .hasValueSatisfying(stored -> {
                    assertThat(stored.id()).isEqualTo(id);
                    assertThat(stored.title())
                            .isEqualTo(topic.title());
                    assertThat(stored.advisorId())
                            .isEqualTo(topic.advisorId());
                });
    }

    @Test
    @DisplayName("returns empty for unknown topic id")
    void test_02() {
        assertThat(repository.findById(new TopicId(999L)))
                .isEmpty();
    }

    @Test
    @DisplayName("returns all stored topics")
    void test_03() {
        Topic first = createTopic(repository.nextId());
        Topic second = createTopic(repository.nextId());

        repository.save(first);
        repository.save(second);

        assertThat(repository.findAll())
                .extracting(Topic::id)
                .containsExactlyInAnyOrder(
                        first.id(),
                        second.id()
                );
    }

    @Test
    @DisplayName("generates distinct topic ids")
    void test_04() {
        TopicId first = repository.nextId();
        TopicId second = repository.nextId();

        assertThat(first).isNotEqualTo(second);
    }

    private Topic createTopic(TopicId id) {
        return new Topic(
                id,
                new GitHubUserId(123L),
                new TopicTitle("Parsergenerator in Rust"),
                "",
                Set.of(),
                Set.of()
        );
    }
}