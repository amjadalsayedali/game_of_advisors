package de.propra.game_of_advisors.advisor.application;

import de.propra.game_of_advisors.advisor.domain.AdvisorProfile;
import de.propra.game_of_advisors.advisor.domain.FieldOfStudy;
import de.propra.game_of_advisors.topic.application.TopicRepository;
import de.propra.game_of_advisors.topic.domain.Course;
import de.propra.game_of_advisors.topic.domain.Topic;
import de.propra.game_of_advisors.topic.domain.TopicId;
import de.propra.game_of_advisors.topic.domain.TopicTitle;
import de.propra.game_of_advisors.user.domain.GitHubUserId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AdvisorQueryServiceTest {

    private final TestAdvisorProfileRepository repository = new TestAdvisorProfileRepository();
    private final TopicRepository topicRepository = mock(TopicRepository.class);
    private final AdvisorQueryService service = new AdvisorQueryService(repository, topicRepository);

    @BeforeEach
    void setUp() {
        when(topicRepository.findAll())
                .thenReturn(List.of());

        repository.save(new AdvisorProfile(
                new GitHubUserId(123L),
                "Karla Turing",
                "karla@example.org",
                Set.of(new FieldOfStudy("Compilerbau"))
        ));

        repository.save(new AdvisorProfile(
                new GitHubUserId(456L),
                "Ada Lovelace",
                "ada@example.org",
                Set.of(new FieldOfStudy("Java"))
        ));

        repository.save(new AdvisorProfile(
                new GitHubUserId(789L),
                "Grace Hopper",
                "grace@example.org",
                Set.of(new FieldOfStudy("Datenbanken"))
        ));
    }

    @Test
    @DisplayName("finds advisors by selected fields")
    void test_01() {
        List<AdvisorSummary> result = service.findByFields(
                List.of("Compilerbau", "Java")
        );
        assertThat(result)
                .extracting(AdvisorSummary::name)
                .containsExactlyInAnyOrder(
                        "Karla Turing",
                        "Ada Lovelace"
                );
    }

    @Test
    @DisplayName("returns empty list when no advisor matches sekected fields")
    void test_02() {
        List<AdvisorSummary> result = service.findByFields(
                List.of("Quantencomputing")
        );
        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("returns all advisors when no field is selected")
    void test_03() {
        List<AdvisorSummary> result = service.findByFields(List.of());
        assertThat(result)
                .extracting(AdvisorSummary::name)
                .containsExactlyInAnyOrder(
                        "Karla Turing",
                        "Ada Lovelace",
                        "Grace Hopper"
                );
    }

    @Test
    @DisplayName("finds all profiles")
    void test_04() {
        assertThat(service.findAll())
                .extracting(AdvisorSummary::name)
                .containsExactlyInAnyOrder(
                        "Karla Turing",
                        "Ada Lovelace",
                        "Grace Hopper"
                );
    }

    @Test
    @DisplayName("finds profile by GitHub Id")
    void test_05() {
        assertThat(service.findById(123L))
                .hasValueSatisfying(advisor -> {
                    assertThat(advisor.id()).isEqualTo(123L);
                    assertThat(advisor.name()).isEqualTo("Karla Turing");
                    assertThat(advisor.email()).isEqualTo("karla@example.org");
                    assertThat(advisor.fields()).containsExactly("Compilerbau");
                    assertThat(advisor.files()).isEmpty();
                    assertThat(advisor.topics()).isEmpty();
                });
    }

    @Test
    @DisplayName("returns empty for unknown id")
    void test_06() {
        assertThat(service.findById(999L)).isEmpty();
    }

    @Test
    @DisplayName("returns empty for invalid id")
    void test_07() {
        assertThat(service.findById(0L)).isEmpty();
    }

    @Test
    @DisplayName("filters profiles by field")
    void test_08() {
        assertThat(service.findByFields(List.of("Compilerbau")))
                .extracting(AdvisorSummary::name)
                .containsExactly("Karla Turing");
    }

    @Test
    @DisplayName("returns only topics belonging to advisor")
    void test_09() {
        // Arrange
        Topic first = new Topic(
                new TopicId(1L),
                new GitHubUserId(123L),
                new TopicTitle("Parsergenerator in Rust"),
                "",
                Set.of(new FieldOfStudy("Compilerbau")),
                Set.of(new Course("Compilerbau"))
        );

        Topic second = new Topic(
                new TopicId(2L),
                new GitHubUserId(123L),
                new TopicTitle("Compileroptimierung"),
                "",
                Set.of(new FieldOfStudy("Compilerbau")),
                Set.of()
        );

        Topic foreign = new Topic(
                new TopicId(3L),
                new GitHubUserId(456L),
                new TopicTitle("Verteilte Systeme"),
                "",
                Set.of(new FieldOfStudy("Java")),
                Set.of()
        );

        when(topicRepository.findAll())
                .thenReturn(List.of(first, second, foreign));

        // Act
        AdvisorDetails result = service.findById(123L)
                .orElseThrow();

        // Assert
        assertThat(result.topics())
                .containsExactlyInAnyOrder(
                        new TopicSummary(
                                1L,
                                "Parsergenerator in Rust",
                                List.of("Compilerbau"),
                                List.of("Compilerbau")
                        ),
                        new TopicSummary(
                                2L,
                                "Compileroptimierung",
                                List.of("Compilerbau"),
                                List.of()
                        )
                );
    }

    private static class TestAdvisorProfileRepository implements AdvisorProfileRepository {
        private final Map<GitHubUserId, AdvisorProfile> profiles = new HashMap<>();

        @Override
        public Optional<AdvisorProfile> findByOwnerId(GitHubUserId ownerId) {
            return Optional.ofNullable(profiles.get(ownerId));
        }

        @Override
        public List<AdvisorProfile> findAll() {
            return List.copyOf(profiles.values());
        }

        @Override
        public void save(AdvisorProfile profile) {
            profiles.put(
                    profile.ownerId(),
                    profile
            );
        }
    }
}