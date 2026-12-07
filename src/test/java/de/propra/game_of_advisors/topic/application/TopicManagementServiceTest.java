package de.propra.game_of_advisors.topic.application;

import de.propra.game_of_advisors.advisor.application.AdvisorProfileNotFoundException;
import de.propra.game_of_advisors.advisor.application.AdvisorProfileRepository;
import de.propra.game_of_advisors.advisor.domain.AdvisorProfile;
import de.propra.game_of_advisors.advisor.domain.FieldOfStudy;
import de.propra.game_of_advisors.topic.domain.Course;
import de.propra.game_of_advisors.topic.domain.Topic;
import de.propra.game_of_advisors.topic.domain.TopicId;
import de.propra.game_of_advisors.topic.domain.TopicTitle;
import de.propra.game_of_advisors.user.domain.GitHubUserId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TopicManagementServiceTest {

    private static final GitHubUserId ADVISOR_ID =
            new GitHubUserId(123L);

    private TestAdvisorProfileRepository advisorRepository;
    private TestTopicRepository topicRepository;
    private TopicManagementService service;

    @BeforeEach
    void setUp() {
        advisorRepository = new TestAdvisorProfileRepository();
        topicRepository = new TestTopicRepository();

        service = new TopicManagementService(
                topicRepository,
                advisorRepository
        );
    }

    @Test
    @DisplayName("creates topic for existing advisor")
    void test_01() {
        // Arrange
        createAdvisorProfile();

        CreateTopicCommand command = new CreateTopicCommand(
                "Parsergenerator in Rust",
                "Implementierung eines Parsergenerators",
                Set.of("Compilerbau", "Rust"),
                Set.of("Compilerbau")
        );

        // Act
        TopicId id = service.createTopic(ADVISOR_ID, command);

        // Assert
        Topic stored = topicRepository.findById(id)
                .orElseThrow();

        assertThat(stored.id()).isEqualTo(id);

        assertThat(stored.advisorId())
                .isEqualTo(ADVISOR_ID);

        assertThat(stored.title())
                .isEqualTo(new TopicTitle("Parsergenerator in Rust"));

        assertThat(stored.description())
                .isEqualTo("Implementierung eines Parsergenerators");

        assertThat(stored.fields())
                .containsExactlyInAnyOrder(
                        new FieldOfStudy("Compilerbau"),
                        new FieldOfStudy("Rust")
                );

        assertThat(stored.requiredCourses())
                .containsExactly(new Course("Compilerbau"));
    }

    @Test
    @DisplayName("rejects topic creation for unknown advisor")
    void test_02() {
        // Arrange
        CreateTopicCommand command = new CreateTopicCommand(
                "Parsergenerator in Rust",
                "",
                Set.of(),
                Set.of()
        );

        // Act & Assert
        assertThatThrownBy(() ->
                service.createTopic(ADVISOR_ID, command)
        ).isInstanceOf(AdvisorProfileNotFoundException.class);

        assertThat(topicRepository.findAll()).isEmpty();
    }

    @Test
    @DisplayName("rejects topic with invalid title")
    void test_03() {
        // Arrange
        createAdvisorProfile();

        CreateTopicCommand command = new CreateTopicCommand(
                " ",
                "",
                Set.of(),
                Set.of()
        );

        // Act & Assert
        assertThatThrownBy(() ->
                service.createTopic(ADVISOR_ID, command)
        ).isInstanceOf(IllegalArgumentException.class);

        assertThat(topicRepository.findAll()).isEmpty();
    }

    @Test
    @DisplayName("assigns distinct ids to different topics")
    void test_04() {
        // Arrange
        createAdvisorProfile();

        CreateTopicCommand firstCommand =
                new CreateTopicCommand(
                        "Parsergenerator in Rust",
                        "",
                        Set.of("Compilerbau"),
                        Set.of()
                );

        CreateTopicCommand secondCommand =
                new CreateTopicCommand(
                        "Verifikation verteilter Systeme",
                        "",
                        Set.of("Formale Methoden"),
                        Set.of()
                );

        // Act
        TopicId firstId =
                service.createTopic(ADVISOR_ID, firstCommand);

        TopicId secondId =
                service.createTopic(ADVISOR_ID, secondCommand);

        // Assert
        assertThat(firstId).isNotEqualTo(secondId);

        assertThat(topicRepository.findAll())
                .extracting(Topic::id)
                .containsExactlyInAnyOrder(firstId, secondId);

        assertThat(topicRepository.findById(firstId))
                .hasValueSatisfying(topic ->
                        assertThat(topic.title())
                                .isEqualTo(new TopicTitle(
                                        "Parsergenerator in Rust"
                                ))
                );

        assertThat(topicRepository.findById(secondId))
                .hasValueSatisfying(topic ->
                        assertThat(topic.title())
                                .isEqualTo(new TopicTitle(
                                        "Verifikation verteilter Systeme"
                                ))
                );
    }

    @Test
    @DisplayName("updates existing topic owned by advisor")
    void test_05() {
        // Arrange
        TopicId topicId = createExistingTopic();

        UpdateTopicCommand command = new UpdateTopicCommand(
                "Neuer Titel",
                "Neue Beschreibung",
                Set.of("Java"),
                Set.of("Datenbanken")
        );

        // Act
        service.updateTopic(ADVISOR_ID, topicId, command);

        // Assert
        Topic stored = topicRepository.findById(topicId)
                .orElseThrow();

        assertThat(stored.id()).isEqualTo(topicId);

        assertThat(stored.advisorId()).isEqualTo(ADVISOR_ID);

        assertThat(stored.title())
                .isEqualTo(new TopicTitle("Neuer Titel"));

        assertThat(stored.description())
                .isEqualTo("Neue Beschreibung");

        assertThat(stored.fields())
                .containsExactly(new FieldOfStudy("Java"));

        assertThat(stored.requiredCourses())
                .containsExactly(new Course("Datenbanken"));

        assertThat(topicRepository.findAll()).hasSize(1);
    }

    @Test
    @DisplayName("rejects update of topic owned by another advisor")
    void test_06() {
        // Arrange
        TopicId topicId = createExistingTopic();

        GitHubUserId otherAdvisorId = new GitHubUserId(456L);

        advisorRepository.save(new AdvisorProfile(
                otherAdvisorId,
                "Ada Lovelace",
                "ada@example.org",
                Set.of()
        ));

        UpdateTopicCommand command = new UpdateTopicCommand(
                "Manipulierter Titel",
                "Manipulierte Beschreibung",
                Set.of("Java"),
                Set.of()
        );

        // Act & Assert
        assertThatThrownBy(() ->
                service.updateTopic(
                        otherAdvisorId,
                        topicId,
                        command
                )
        ).isInstanceOf(TopicAccessDeniedException.class);

        Topic stored = topicRepository.findById(topicId)
                .orElseThrow();

        assertThat(stored.title())
                .isEqualTo(new TopicTitle("Alter Titel"));

        assertThat(stored.description())
                .isEqualTo("Alte Beschreibung");

        assertThat(stored.fields())
                .containsExactly(new FieldOfStudy("Compilerbau"));

        assertThat(stored.requiredCourses())
                .containsExactly(new Course("Compilerbau"));

        assertThat(stored.advisorId()).isEqualTo(ADVISOR_ID);
    }

    @Test
    @DisplayName("rejects update of unknown topic")
    void test_07() {
        // Arrange
        createAdvisorProfile();

        TopicId unknownId = new TopicId(999L);

        UpdateTopicCommand command = new UpdateTopicCommand(
                "Neuer Titel",
                "",
                Set.of(),
                Set.of()
        );

        // Act & Assert
        assertThatThrownBy(() ->
                service.updateTopic(
                        ADVISOR_ID,
                        unknownId,
                        command
                )
        ).isInstanceOf(TopicNotFoundException.class);

        assertThat(topicRepository.findAll()).isEmpty();
    }

    @Test
    @DisplayName("preserves topic when update is invalid")
    void test_08() {
        // Arrange
        TopicId topicId = createExistingTopic();

        UpdateTopicCommand command = new UpdateTopicCommand(
                " ",
                "Neue Beschreibung",
                Set.of("Java"),
                Set.of("Datenbanken")
        );

        // Act & Assert
        assertThatThrownBy(() ->
                service.updateTopic(
                        ADVISOR_ID,
                        topicId,
                        command
                )
        ).isInstanceOf(IllegalArgumentException.class);

        Topic stored = topicRepository.findById(topicId)
                .orElseThrow();

        assertThat(stored.title())
                .isEqualTo(new TopicTitle("Alter Titel"));

        assertThat(stored.description())
                .isEqualTo("Alte Beschreibung");

        assertThat(stored.fields())
                .containsExactly(new FieldOfStudy("Compilerbau"));

        assertThat(stored.requiredCourses())
                .containsExactly(new Course("Compilerbau"));
    }

    @Test
    @DisplayName("returns only topics owned by advisor")
    void test_09() {
        // Arrange
        TopicId ownTopicId = createExistingTopic();

        GitHubUserId otherAdvisorId = new GitHubUserId(456L);

        advisorRepository.save(new AdvisorProfile(
                otherAdvisorId,
                "Ada Lovelace",
                "ada@example.org",
                Set.of()
        ));

        service.createTopic(
                otherAdvisorId,
                new CreateTopicCommand(
                        "Fremdes Thema",
                        "",
                        Set.of(),
                        Set.of()
                )
        );

        // Act
        List<OwnTopicSummary> result =
                service.findOwnTopics(ADVISOR_ID);

        // Assert
        assertThat(result)
                .containsExactly(new OwnTopicSummary(
                        ownTopicId.value(),
                        "Alter Titel"
                ));
    }

    @Test
    @DisplayName("loads owned topic for editing")
    void test_10() {
        TopicId topicId = createExistingTopic();

        TopicEditData result = service.findTopicForEditing(
                ADVISOR_ID,
                topicId
        );

        assertThat(result).isEqualTo(new TopicEditData(
                topicId.value(),
                "Alter Titel",
                "Alte Beschreibung",
                Set.of("Compilerbau"),
                Set.of("Compilerbau")
        ));
    }

    @Test
    @DisplayName("rejects loading foreign topic for editing")
    void test_11() {
        TopicId topicId = createExistingTopic();

        GitHubUserId otherAdvisorId = new GitHubUserId(456L);

        assertThatThrownBy(() ->
                service.findTopicForEditing(
                        otherAdvisorId,
                        topicId
                )
        ).isInstanceOf(TopicAccessDeniedException.class);
    }

    // Helper method
    private void createAdvisorProfile() {
        advisorRepository.save(new AdvisorProfile(
                ADVISOR_ID,
                "Karla Turing",
                "karla@example.org",
                Set.of()
        ));
    }

    // Helper method
    private TopicId createExistingTopic() {
        createAdvisorProfile();

        return service.createTopic(
                ADVISOR_ID,
                new CreateTopicCommand(
                        "Alter Titel",
                        "Alte Beschreibung",
                        Set.of("Compilerbau"),
                        Set.of("Compilerbau")
                )
        );
    }

    // Fake Topic Repository

    private static class TestTopicRepository
            implements TopicRepository {

        private final Map<TopicId, Topic> topics =
                new HashMap<>();

        private long nextId = 1L;

        @Override
        public TopicId nextId() {
            return new TopicId(nextId++);
        }

        @Override
        public void save(Topic topic) {
            topics.put(topic.id(), topic);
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

    // Fake Advisor Profile Repository

    private static class TestAdvisorProfileRepository
            implements AdvisorProfileRepository {

        private final Map<GitHubUserId, AdvisorProfile> profiles =
                new HashMap<>();

        @Override
        public Optional<AdvisorProfile> findByOwnerId(
                GitHubUserId ownerId
        ) {
            return Optional.ofNullable(profiles.get(ownerId));
        }

        @Override
        public List<AdvisorProfile> findAll() {
            return List.copyOf(profiles.values());
        }

        @Override
        public void save(AdvisorProfile profile) {
            profiles.put(profile.ownerId(), profile);
        }
    }
}