package de.propra.game_of_advisors.advisor.application;

import de.propra.game_of_advisors.user.domain.GitHubUserId;

public final class AdvisorProfileVersionConflictException
        extends RuntimeException {

    public AdvisorProfileVersionConflictException(
            GitHubUserId ownerId
    ) {
        super(
                "Advisor profile was modified concurrently: "
                        + ownerId.value()
        );
    }

    public AdvisorProfileVersionConflictException(
            GitHubUserId ownerId,
            Throwable cause
    ) {
        super(
                "Advisor profile was modified concurrently: "
                        + ownerId.value(),
                cause
        );
    }
}