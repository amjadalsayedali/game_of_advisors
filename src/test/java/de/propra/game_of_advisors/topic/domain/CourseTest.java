package de.propra.game_of_advisors.topic.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CourseTest {

    @Test
    @DisplayName("rejects blank course name")
    void test_01() {
        assertThatThrownBy(()
        -> new Course(" "))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("normalizes course name")
    void test_02() {
        assertThat(new Course(" Datenbanken ").name())
                .isEqualTo("Datenbanken");
    }
}