package de.propra.game_of_advisors.advisor.application;

import java.util.Set;

public record UpdateAdvisorProfileCommand(
        String name,
        String contactInformation,
        Set<String> fields,
        long expectedVersion
) {
    public UpdateAdvisorProfileCommand {
        fields = Set.copyOf(fields);

        if (expectedVersion < 0) {
            throw new IllegalArgumentException(
                    "Expected version must not be negative"
            );
        }
    }
}