package de.propra.game_of_advisors.advisor.application;

import de.propra.game_of_advisors.user.domain.GitHubUserId;

public class AdvisorProfileNotFoundException extends RuntimeException {
    public AdvisorProfileNotFoundException(GitHubUserId ownerId)
    {
        super("Advisor profile not found: " + ownerId.value());
    }
}
