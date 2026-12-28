package de.propra.game_of_advisors.advisor.application;

import de.propra.game_of_advisors.advisor.domain.AdvisorProfile;
import de.propra.game_of_advisors.advisor.domain.FieldOfStudy;
import de.propra.game_of_advisors.user.domain.GitHubUserId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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
                        Set.of("Compilerbau"),
                        0L
                )
        );

        AdvisorProfile stored = repository
                .findByOwnerId(ownerId).
                orElseThrow();

        assertThat(stored.name()).isEqualTo("Karla Turing");
        assertThat(stored.fields()).containsExactly(new FieldOfStudy("Compilerbau"));
        assertThat(stored.version()).isEqualTo(1L);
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
                        ),
                        1L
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
        assertThat(stored.version()).isEqualTo(2L);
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
                        Set.of("Java"),
                        1L
                );

        assertThatThrownBy(() ->
                service.updateProfile(ownerId, command)
        ).isInstanceOf(IllegalArgumentException.class);

        AdvisorProfile storedProfile =
                repository.findByOwnerId(ownerId).orElseThrow();

        assertThat(storedProfile.name())
                .isEqualTo("Karla Turing");

        assertThat(storedProfile.contactInformation())
                .isEqualTo("karla@example.org");

        assertThat(storedProfile.fields())
                .containsExactly(new FieldOfStudy("Compilerbau"));

        assertThat(storedProfile.version())
                .isEqualTo(1L);
    }

    @Test
    @DisplayName("rejects updates based on stale profile versions")
    void test_04() {
        // Arrange
        GitHubUserId ownerId = new GitHubUserId(123L);

        TestAdvisorProfileRepository repository =
                new TestAdvisorProfileRepository();

        AdvisorProfileApplicationService service =
                new AdvisorProfileApplicationService(repository);

        repository.save(new AdvisorProfile(
                ownerId,
                "Karla Turing",
                "karla@example.org",
                Set.of(new FieldOfStudy("Compilerbau"))
        ));

        service.updateProfile(
                ownerId,
                new UpdateAdvisorProfileCommand(
                        "Karla Müller",
                        "new@example.org",
                        Set.of("Java"),
                        1L
                )
        );

        UpdateAdvisorProfileCommand staleCommand =
                new UpdateAdvisorProfileCommand(
                        "Veralteter Name",
                        "old@example.org",
                        Set.of("Rust"),
                        1L
                );

        // Act & Assert
        assertThatThrownBy(() ->
                service.updateProfile(ownerId, staleCommand)
        ).isInstanceOf(
                AdvisorProfileVersionConflictException.class
        );

        AdvisorProfile stored = repository
                .findByOwnerId(ownerId)
                .orElseThrow();

        assertThat(stored.name())
                .isEqualTo("Karla Müller");

        assertThat(stored.contactInformation())
                .isEqualTo("new@example.org");

        assertThat(stored.fields())
                .containsExactly(new FieldOfStudy("Java"));

        assertThat(stored.version())
                .isEqualTo(2L);
    }

    @Test
    @DisplayName("rejects stale profile creation")
    void test_05() {
        // Arrange
        GitHubUserId ownerId = new GitHubUserId(123L);

        TestAdvisorProfileRepository repository =
                new TestAdvisorProfileRepository();

        AdvisorProfileApplicationService service =
                new AdvisorProfileApplicationService(repository);

        service.updateProfile(
                ownerId,
                new UpdateAdvisorProfileCommand(
                        "Karla Turing",
                        "karla@example.org",
                        Set.of("Java"),
                        0L
                )
        );

        UpdateAdvisorProfileCommand staleCommand =
                new UpdateAdvisorProfileCommand(
                        "Anderer Name",
                        "other@example.org",
                        Set.of("Rust"),
                        0L
                );

        // Act & Assert
        assertThatThrownBy(() ->
                service.updateProfile(ownerId, staleCommand)
        ).isInstanceOf(
                AdvisorProfileVersionConflictException.class
        );

        AdvisorProfile stored = repository
                .findByOwnerId(ownerId)
                .orElseThrow();

        assertThat(stored.name())
                .isEqualTo("Karla Turing");

        assertThat(stored.contactInformation())
                .isEqualTo("karla@example.org");

        assertThat(stored.fields())
                .containsExactly(new FieldOfStudy("Java"));

        assertThat(stored.version())
                .isEqualTo(1L);
    }

    @Test
    @DisplayName("returns profile data with current version")
    void test_06() {
        // Arrange
        GitHubUserId ownerId = new GitHubUserId(123L);

        TestAdvisorProfileRepository repository =
                new TestAdvisorProfileRepository();

        AdvisorProfileApplicationService service =
                new AdvisorProfileApplicationService(repository);

        repository.save(new AdvisorProfile(
                ownerId,
                "Karla Turing",
                "karla@example.org",
                Set.of(new FieldOfStudy("Java"))
        ));

        // Act
        AdvisorProfileData result = service
                .findProfile(ownerId)
                .orElseThrow();

        // Assert
        assertThat(result).isEqualTo(new AdvisorProfileData(
                "Karla Turing",
                "karla@example.org",
                Set.of("Java"),
                1L
        ));
    }

    private static class TestAdvisorProfileRepository
            implements AdvisorProfileRepository {

        private final Map<GitHubUserId, AdvisorProfile> profiles =
                new HashMap<>();

        @Override
        public Optional<AdvisorProfile> findByOwnerId(
                GitHubUserId ownerId
        ) {
            return Optional.ofNullable(profiles.get(ownerId))
                    .map(this::copy);
        }

        @Override
        public List<AdvisorProfile> findAll() {
            return profiles.values().stream()
                    .map(this::copy)
                    .toList();
        }

        @Override
        public void save(AdvisorProfile profile) {
            profiles.compute(profile.ownerId(), (id, existing) -> {

                long currentVersion =
                        existing == null ? 0L : existing.version();

                if (profile.version() != currentVersion) {
                    throw new AdvisorProfileVersionConflictException(id);
                }

                return new AdvisorProfile(
                        profile.ownerId(),
                        profile.name(),
                        profile.contactInformation(),
                        profile.fields(),
                        currentVersion + 1
                );
            });
        }

        private AdvisorProfile copy(AdvisorProfile profile) {
            return new AdvisorProfile(
                    profile.ownerId(),
                    profile.name(),
                    profile.contactInformation(),
                    profile.fields(),
                    profile.version()
            );
        }
    }
}