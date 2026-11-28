package de.propra.game_of_advisors.topic.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.*;

class TopicIdTest {

    @ParameterizedTest
    @ValueSource(longs = {-100L, -1L, 0L})
    @DisplayName("rejects non-positive topic ids")
    void test_01(long id) {
        assertThatThrownBy(()
        -> new TopicId(id))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(longs = {1L, 100L, Long.MAX_VALUE})
    @DisplayName("accepts positive topic ids")
    void test_02(long id) {
        TopicId topicId = new TopicId(id);

        assertThat(topicId.value()).isEqualTo(id);
    }

}