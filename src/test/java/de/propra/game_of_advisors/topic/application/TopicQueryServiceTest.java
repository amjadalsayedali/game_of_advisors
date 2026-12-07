package de.propra.game_of_advisors.topic.application;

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

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TopicQueryServiceTest {

    private static final GitHubUserId ADVISOR_ID =
            new GitHubUserId(123L);

    private TopicRepository topicRepository;
    private AdvisorProfileRepository advisorProfileRepository;
    private TopicQueryService service;

    private Topic first;
    private Topic second;
    private Topic third;

    @BeforeEach
    void setUp() {
        topicRepository = mock(TopicRepository.class);

        advisorProfileRepository =
                mock(AdvisorProfileRepository.class);

        service = new TopicQueryService(
                topicRepository,
                advisorProfileRepository
        );

        AdvisorProfile advisor = new AdvisorProfile(
                ADVISOR_ID,
                "Karla Turing",
                "karla@example.org",
                Set.of()
        );

        first = new Topic(
                new TopicId(1L),
                ADVISOR_ID,
                new TopicTitle("Parsergenerator in Rust"),
                "Implementierung eines Parsergenerators",
                Set.of(
                        new FieldOfStudy("Compilerbau"),
                        new FieldOfStudy("Rust")
                ),
                Set.of(new Course("Compilerbau"))
        );

        second = new Topic(
                new TopicId(2L),
                ADVISOR_ID,
                new TopicTitle("Verifikation verteilter Systeme"),
                "",
                Set.of(new FieldOfStudy("Formale Methoden")),
                Set.of()
        );

        third = new Topic(
                new TopicId(3L),
                ADVISOR_ID,
                new TopicTitle("Datenbankoptimierung"),
                "",
                Set.of(new FieldOfStudy("Datenbanken")),
                Set.of()
        );

        when(topicRepository.findAll())
                .thenReturn(List.of(first, second, third));

        when(advisorProfileRepository.findByOwnerId(ADVISOR_ID))
                .thenReturn(Optional.of(advisor));
    }

    @Test
    @DisplayName("returns all stored topics")
    void test_01() {
        assertThat(service.findAll())
                .extracting(TopicSummary::title)
                .containsExactlyInAnyOrder(
                        "Parsergenerator in Rust",
                        "Verifikation verteilter Systeme",
                        "Datenbankoptimierung"
                );
    }

    @Test
    @DisplayName("finds topic details by id")
    void test_02() {
        when(topicRepository.findById(new TopicId(1L)))
                .thenReturn(Optional.of(first));

        assertThat(service.findById(1L))
                .hasValueSatisfying(topic -> {

                    assertThat(topic.id()).isEqualTo(1L);

                    assertThat(topic.title())
                            .isEqualTo("Parsergenerator in Rust");

                    assertThat(topic.description())
                            .isEqualTo(
                                    "Implementierung eines Parsergenerators"
                            );

                    assertThat(topic.advisorName())
                            .isEqualTo("Karla Turing");

                    assertThat(topic.advisorId())
                            .isEqualTo(123L);

                    assertThat(topic.fields())
                            .containsExactlyInAnyOrder(
                                    "Compilerbau",
                                    "Rust"
                            );

                    assertThat(topic.requiredCourses())
                            .containsExactly("Compilerbau");
                });
    }

    @Test
    @DisplayName("returns empty for unknown topic id")
    void test_03() {
        when(topicRepository.findById(new TopicId(999L)))
                .thenReturn(Optional.empty());

        assertThat(service.findById(999L)).isEmpty();
    }

    @Test
    @DisplayName("returns empty for invalid topic id")
    void test_04() {
        assertThat(service.findById(0L)).isEmpty();
    }

    @Test
    @DisplayName("finds topics matching any selected field")
    void test_05() {
        assertThat(service.findByFields(
                List.of("Compilerbau", "Formale Methoden")
        ))
                .extracting(TopicSummary::title)
                .containsExactlyInAnyOrder(
                        "Parsergenerator in Rust",
                        "Verifikation verteilter Systeme"
                );
    }

    @Test
    @DisplayName("returns empty list when no topic matches")
    void test_06() {
        assertThat(service.findByFields(
                List.of("Quantencomputing")
        )).isEmpty();
    }

    @Test
    @DisplayName("returns all topics when no field is selected")
    void test_07() {
        assertThat(service.findByFields(List.of()))
                .extracting(TopicSummary::title)
                .containsExactlyInAnyOrder(
                        "Parsergenerator in Rust",
                        "Verifikation verteilter Systeme",
                        "Datenbankoptimierung"
                );
    }

    @Test
    @DisplayName("uses current advisor name")
    void test_08() {
        AdvisorProfile renamedAdvisor = new AdvisorProfile(
                ADVISOR_ID,
                "Karla Müller",
                "karla@example.org",
                Set.of()
        );

        when(advisorProfileRepository.findByOwnerId(ADVISOR_ID))
                .thenReturn(Optional.of(renamedAdvisor));

        assertThat(service.findAll())
                .extracting(TopicSummary::advisorName)
                .containsOnly("Karla Müller");
    }
}