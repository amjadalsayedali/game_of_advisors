package de.propra.game_of_advisors.topic.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TopicTitleTest {

    @Test
    @DisplayName("rejects blank title")
    void test_01() {
        assertThatThrownBy(() -> new TopicTitle(" "))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("normalizes title")
    void test_02() {
        assertThat(new TopicTitle(" Parsergenerator ").value())
                .isEqualTo("Parsergenerator");
    }
}