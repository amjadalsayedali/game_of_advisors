package de.propra.game_of_advisors.advisor.application;

import de.propra.game_of_advisors.user.domain.GitHubUserId;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AdvisorQueryServiceTest {

    private final AdvisorReadRepository repository = mock(AdvisorReadRepository.class);
    private final AdvisorQueryService service = new AdvisorQueryService(repository);

    private final AdvisorSummary first = new AdvisorSummary(
            123L, "Karla Turing", List.of("Compilerbau")
    );
    private final AdvisorSummary second = new AdvisorSummary(
            456L, "Ada Lovelace", List.of("Java")
    );
    private final AdvisorSummary third = new AdvisorSummary(
            789L, "Grace Hopper", List.of("Datenbanken")
    );

    @Test
    @DisplayName("finds advisors by selected fields")
    void test_01() {
        List<String> fields = List.of("Compilerbau", "Java");
        when(repository.findByFields(fields)).thenReturn(List.of(first, second));

        assertThat(service.findByFields(fields)).containsExactly(first, second);
    }

    @Test
    @DisplayName("returns empty list when no advisor matches selected fields")
    void test_02() {
        List<String> fields = List.of("Quantencomputing");

        assertThat(service.findByFields(fields)).isEmpty();
        verify(repository).findByFields(fields);
    }

    @Test
    @DisplayName("returns all advisors when no field is selected")
    void test_03() {
        when(repository.findByFields(List.of())).thenReturn(List.of(first, second, third));

        assertThat(service.findByFields(List.of())).containsExactly(first, second, third);
    }

    @Test
    @DisplayName("finds all profiles")
    void test_04() {
        when(repository.findAll()).thenReturn(List.of(first, second, third));

        assertThat(service.findAll()).containsExactly(first, second, third);
    }

    @Test
    @DisplayName("finds profile by GitHub id")
    void test_05() {
        AdvisorDetails details = new AdvisorDetails(
                first.id(), first.name(), "karla@example.org",
                first.fields(), List.of(), List.of()
        );
        when(repository.findById(new GitHubUserId(123L)))
                .thenReturn(Optional.of(details));

        assertThat(service.findById(123L)).contains(details);
    }

    @Test
    @DisplayName("returns empty for unknown id")
    void test_06() {
        assertThat(service.findById(999L)).isEmpty();
        verify(repository).findById(new GitHubUserId(999L));
    }

    @Test
    @DisplayName("rejects non-positive ids without querying the repository")
    void test_07() {
        assertThat(service.findById(0L)).isEmpty();
        assertThat(service.findById(-1L)).isEmpty();
        verifyNoInteractions(repository);
    }

    @Test
    @DisplayName("filters profiles by a single field")
    void test_08() {
        List<String> fields = List.of("Compilerbau");
        when(repository.findByFields(fields)).thenReturn(List.of(first));

        assertThat(service.findByFields(fields)).containsExactly(first);
    }
}
