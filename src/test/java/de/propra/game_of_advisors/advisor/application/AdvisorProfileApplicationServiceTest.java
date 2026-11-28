package de.propra.game_of_advisors.advisor.application;

import de.propra.game_of_advisors.advisor.domain.AdvisorProfile;
import de.propra.game_of_advisors.advisor.domain.FieldOfStudy;
import de.propra.game_of_advisors.user.domain.GitHubUserId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.*;

class AdvisorProfileApplicationServiceTest {

    @Test
    @DisplayName("creates Profile when none exists")
    void test_01() {
        TestAdvisorProfileRepository repository = new TestAdvisorProfileRepository();
        AdvisorProfileApplicationService service = new AdvisorProfileApplicationService(repository);

        GitHubUserId ownerId = new GitHubUserId(123L);

        service.updateProfile(
                ownerId,
                new UpdateAdvisorProfileCommand(
                        "Karla Turing",
                        "karla@example.org",
                        Set.of("Compilerbau")
                )
        );

        AdvisorProfile stored = repository
                .findByOwnerId(ownerId).
                orElseThrow();

        assertThat(stored.name()).isEqualTo("Karla Turing");
        assertThat(stored.fields()).containsExactly(new FieldOfStudy("Compilerbau"));
    }

    @Test
    @DisplayName("updates existing profile")
    void test_02() {
        GitHubUserId ownerId = new GitHubUserId(123L);

        AdvisorProfile existing =
                new AdvisorProfile(
                        ownerId,
                        "Alter Name",
                        "alt@example.org",
                        Set.of()
                );

        TestAdvisorProfileRepository repository =
                new TestAdvisorProfileRepository();

        repository.save(existing);

        AdvisorProfileApplicationService service =
                new AdvisorProfileApplicationService(repository);

        service.updateProfile(
                ownerId,
                new UpdateAdvisorProfileCommand(
                        "Karla Turing",
                        "karla@example.org",
                        Set.of(
                                "Compilerbau",
                                "Formale Methoden"
                        )
                )
        );

        AdvisorProfile stored =
                repository.findByOwnerId(ownerId)
                        .orElseThrow();

        assertThat(stored.name())
                .isEqualTo("Karla Turing");

        assertThat(stored.fields())
                .containsExactlyInAnyOrder(
                        new FieldOfStudy("Compilerbau"),
                        new FieldOfStudy("Formale Methoden")
                );
    }

    @Test
    @DisplayName("does not partially update profile when input is invalid")
    void test_03() {
        GitHubUserId ownerId = new GitHubUserId(123L);

        TestAdvisorProfileRepository repository =
                new TestAdvisorProfileRepository();

        repository.save(new AdvisorProfile(
                ownerId,
                "Karla Turing",
                "karla@example.org",
                Set.of(new FieldOfStudy("Compilerbau"))
        ));

        AdvisorProfileApplicationService service =
                new AdvisorProfileApplicationService(repository);

        UpdateAdvisorProfileCommand command =
                new UpdateAdvisorProfileCommand(
                        "Karla Müller",
                        "",
                        Set.of("Java")
                );

        assertThatThrownBy(() ->
                service.updateProfile(ownerId, command)
        ).isInstanceOf(IllegalArgumentException.class);

        AdvisorProfile storedProfile =
                repository.findByOwnerId(ownerId).orElseThrow();

        assertThat(storedProfile.name())
                .isEqualTo("Karla Turing");

        assertThat(storedProfile.contactInfomration())
                .isEqualTo("karla@example.org");

        assertThat(storedProfile.fields())
                .containsExactly(new FieldOfStudy("Compilerbau"));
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
                    profile.owenerId(),
                    profile
            );
        }
    }
}