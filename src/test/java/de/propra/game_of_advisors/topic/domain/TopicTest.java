package de.propra.game_of_advisors.topic.domain;

import de.propra.game_of_advisors.advisor.domain.FieldOfStudy;
import de.propra.game_of_advisors.user.domain.GitHubUserId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TopicTest {

    @Test
    @DisplayName("creates topic without optional information")
    void test_01() {
        Topic topic = new Topic(
                new TopicId(1L),
                new GitHubUserId(123L),
                new TopicTitle("Parsergenerator in Rust"),
                null,
                Set.of(),
                Set.of()
        );

        assertThat(topic.description()).isEmpty();
        assertThat(topic.fields()).isEmpty();
        assertThat(topic.requiredCourses()).isEmpty();
    }

    @Test
    @DisplayName("protects fields from external modifications")
    void test_02() {
        Set<FieldOfStudy> fields = new HashSet<>();
        fields.add(new FieldOfStudy("Compilerbau"));

        Topic topic = new Topic(
                new TopicId(1L),
                new GitHubUserId(123L),
                new TopicTitle("Parsergenerator in Rust"),
                "",
                fields,
                Set.of()
        );

        fields.add(new FieldOfStudy("Java"));

        assertThat(topic.fields())
                .containsExactly(
                        new FieldOfStudy("Compilerbau")
                );
    }

    @Test
    @DisplayName("protects required courses from modifications")
    void test_03() {
        Topic topic = new Topic(
                new TopicId(1L),
                new GitHubUserId(123L),
                new TopicTitle("Parsergenerator in Rust"),
                "",
                Set.of(),
                Set.of(new Course("Compilerbau"))
        );

        assertThatThrownBy(() -> topic.requiredCourses()
                .add(new Course("Datenbanken"))
        ).isInstanceOf(
                UnsupportedOperationException.class
        );
    }

    @Test
    @DisplayName("rejects topic without responsible advisor")
    void test_04() {
        assertThatThrownBy(() ->
                new Topic(
                        new TopicId(1L),
                        null,
                        new TopicTitle("Parsergenerator in Rust"),
                        "",
                        Set.of(),
                        Set.of()
                )
        ).isInstanceOf(NullPointerException.class);
    }

}