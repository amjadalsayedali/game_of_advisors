package de.propra.game_of_advisors.advisor.application;

import de.propra.game_of_advisors.advisor.domain.AdvisorProfile;
import de.propra.game_of_advisors.advisor.domain.FieldOfStudy;
import de.propra.game_of_advisors.user.domain.GitHubUserId;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public final class AdvisorProfileApplicationService {
    private final AdvisorProfileRepository repository;

    public AdvisorProfileApplicationService(
            AdvisorProfileRepository repository
    ) {
        this.repository = repository;
    }

    public void updateProfile(
            GitHubUserId ownerId,
            UpdateAdvisorProfileCommand command
    ) {
        var existingProfile = repository.findByOwnerId(ownerId);

        long currentVersion = existingProfile
                .map(AdvisorProfile::version)
                .orElse(0L);

        if (currentVersion != command.expectedVersion()) {
            throw new AdvisorProfileVersionConflictException(
                    ownerId
            );
        }

        Set<FieldOfStudy> fields = command.fields()
                .stream()
                .map(FieldOfStudy::new)
                .collect(Collectors.toSet());

        AdvisorProfile profile;

        if (existingProfile.isPresent()) {
            profile = existingProfile.get();

            profile.updateDetails(
                    command.name(),
                    command.contactInformation(),
                    fields
            );
        } else {
            profile = new AdvisorProfile(
                    ownerId,
                    command.name(),
                    command.contactInformation(),
                    fields
            );
        }

        repository.save(profile);
    }

    public Optional<AdvisorProfileData> findProfile(
            GitHubUserId ownerId
    ) {
        return repository.findByOwnerId(ownerId)
                .map(profile -> new AdvisorProfileData(
                        profile.name(),
                        profile.contactInformation(),
                        profile.fields().stream()
                                .map(FieldOfStudy::name)
                                .collect(Collectors.toSet()),
                        profile.version()
                ));
    }
}
