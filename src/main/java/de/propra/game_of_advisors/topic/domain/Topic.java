package de.propra.game_of_advisors.topic.domain;

import de.propra.game_of_advisors.advisor.domain.FieldOfStudy;
import de.propra.game_of_advisors.user.domain.GitHubUserId;

import java.util.Objects;
import java.util.Set;

public final class Topic {
    private final TopicId id;
    private final GitHubUserId advisorId;

    private final TopicTitle title;
    private final String description;
    private final Set<FieldOfStudy> fields;
    private final Set<Course> requiredCourses;

    private final long version;


    public Topic(
            TopicId id,
            GitHubUserId advisorId,
            TopicTitle title,
            String description,
            Set<FieldOfStudy> fields,
            Set<Course> requiredCourses
    ) {
        this(
                id,
                advisorId,
                title,
                description,
                fields,
                requiredCourses,
                0L
        );
    }

    public Topic(
            TopicId id,
            GitHubUserId advisorId,
            TopicTitle title,
            String description,
            Set<FieldOfStudy> fields,
            Set<Course> requiredCourses,
            long version
    ) {
        this.id = Objects.requireNonNull(id);
        this.advisorId = Objects.requireNonNull(advisorId);
        this.title = Objects.requireNonNull(title);
        this.description = description == null ? "" : description;
        this.fields = Set.copyOf(fields);
        this.requiredCourses = Set.copyOf(requiredCourses);

        if (version < 0) {
            throw new IllegalArgumentException(
                    "Version must not be negative"
            );
        }

        this.version = version;
    }

    public Topic updateDetails(
            TopicTitle title,
            String description,
            Set<FieldOfStudy> fields,
            Set<Course> requiredCourses
    ) {
        return new Topic(
                this.id,
                this.advisorId,
                title,
                description,
                fields,
                requiredCourses,
                this.version
        );
    }

    public TopicId id() {
        return id;
    }

    public GitHubUserId advisorId() {
        return advisorId;
    }

    public TopicTitle title() {
        return title;
    }

    public String description() {
        return description;
    }

    public Set<FieldOfStudy> fields() {
        return fields;
    }

    public Set<Course> requiredCourses() {
        return requiredCourses;
    }

    public long version() {
        return version;
    }
}
