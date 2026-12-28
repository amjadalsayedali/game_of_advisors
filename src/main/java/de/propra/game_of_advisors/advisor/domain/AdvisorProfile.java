package de.propra.game_of_advisors.advisor.domain;

import de.propra.game_of_advisors.user.domain.GitHubUserId;

import java.util.Objects;
import java.util.Set;

public final class AdvisorProfile {

    private final GitHubUserId ownerId;

    private String name;
    private String contactInformation;
    private Set<FieldOfStudy> fields;
    private final long version;

    public AdvisorProfile(
            GitHubUserId ownerId,
            String name,
            String contactInformation,
            Set<FieldOfStudy> fields
    ) {
        this(ownerId, name, contactInformation, fields, 0L);
    }

    public AdvisorProfile(
            GitHubUserId ownerId,
            String name,
            String contactInformation,
            Set<FieldOfStudy> fields,
            long version
    ) {
        this.ownerId = Objects.requireNonNull(ownerId);

        if (version < 0) {
            throw new IllegalArgumentException(
                    "Version must not be negative"
            );
        }

        this.version = version;

        updateDetails(name, contactInformation, fields);
    }

    public GitHubUserId ownerId() {
        return ownerId;
    }

    public String name() {
        return name;
    }

    public String contactInformation() {
        return contactInformation;
    }

    public long version() {
        return version;
    }

    public Set<FieldOfStudy> fields() {
        return Set.copyOf(fields);
    }

    public void updateDetails(
            String name,
            String contactInformation,
            Set<FieldOfStudy> fields
    ) {
        String validatedName = validateName(name);

        String validatedContactInformation =
                validateContactInformation(contactInformation);

        Set<FieldOfStudy> validatedFields =
                validateFields(fields);

        this.name = validatedName;
        this.contactInformation = validatedContactInformation;
        this.fields = validatedFields;
    }

    public void changeName(String name) {
        this.name = validateName(name);
    }

    public void changeContactInformation(
            String contactInformation
    ) {
        this.contactInformation =
                validateContactInformation(contactInformation);
    }

    public void replaceFields(Set<FieldOfStudy> fields) {
        this.fields = validateFields(fields);
    }

    private static String validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "Advisor name must not be blank"
            );
        }

        return name;
    }

    private static String validateContactInformation(
            String contactInformation
    ) {
        if (contactInformation == null
                || contactInformation.isBlank()) {
            throw new IllegalArgumentException(
                    "Contact information must not be blank"
            );
        }

        return contactInformation.trim();
    }

    private static Set<FieldOfStudy> validateFields(
            Set<FieldOfStudy> fields
    ) {
        if (fields == null
                || fields.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException(
                    "Fields must not be null or contain null"
            );
        }

        return Set.copyOf(fields);
    }
}