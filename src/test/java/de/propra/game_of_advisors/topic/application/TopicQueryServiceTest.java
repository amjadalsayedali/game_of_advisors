package de.propra.game_of_advisors.topic.application;

import de.propra.game_of_advisors.topic.domain.TopicId;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TopicQueryServiceTest {

    private final TopicReadRepository repository = mock(TopicReadRepository.class);
    private final TopicQueryService service = new TopicQueryService(repository);

    private final TopicSummary first = new TopicSummary(
            1L, "Parsergenerator in Rust", "Karla Turing",
            List.of("Compilerbau", "Rust"), List.of("Compilerbau")
    );

    private final TopicSummary second = new TopicSummary(
            2L, "Verifikation verteilter Systeme", "Karla Turing",
            List.of("Formale Methoden"), List.of()
    );

    @Test
    @DisplayName("returns all stored topics")
    void test_01() {
        when(repository.findAll()).thenReturn(List.of(first, second));

        assertThat(service.findAll()).containsExactly(first, second);
    }

    @Test
    @DisplayName("finds topic details by id")
    void test_02() {
        TopicDetails details = new TopicDetails(
                first.id(),
                first.title(),
                "Implementierung eines Parsergenerators",
                first.advisorName(),
                123L,
                first.fields(),
                first.requiredCourses()
        );
        when(repository.findById(new TopicId(1L)))
                .thenReturn(Optional.of(details));

        assertThat(service.findById(1L)).contains(details);
    }

    @Test
    @DisplayName("returns empty for unknown topic id")
    void test_03() {
        assertThat(service.findById(999L)).isEmpty();
        verify(repository).findById(new TopicId(999L));
    }

    @Test
    @DisplayName("rejects non-positive ids without querying the repository")
    void test_04() {
        assertThat(service.findById(0L)).isEmpty();
        assertThat(service.findById(-1L)).isEmpty();
        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("passes all selected fields to the read repository")
    void test_05() {
        List<String> fields = List.of("Compilerbau", "Formale Methoden");
        when(repository.findByFields(fields)).thenReturn(List.of(first, second));

        assertThat(service.findByFields(fields)).containsExactly(first, second);
    }

    @Test
    @DisplayName("returns empty list when no topic matches")
    void test_06() {
        List<String> fields = List.of("Quantencomputing");

        assertThat(service.findByFields(fields)).isEmpty();
        verify(repository).findByFields(fields);
    }

    @Test
    @DisplayName("returns all topics when no field is selected")
    void test_07() {
        when(repository.findByFields(List.of())).thenReturn(List.of(first, second));

        assertThat(service.findByFields(List.of())).containsExactly(first, second);
    }
}
