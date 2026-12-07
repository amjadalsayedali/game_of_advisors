package de.propra.game_of_advisors.topic;

import de.propra.game_of_advisors.advisor.application.AdvisorProfileRepository;
import de.propra.game_of_advisors.topic.application.TopicManagementService;
import de.propra.game_of_advisors.topic.application.TopicQueryService;
import de.propra.game_of_advisors.topic.application.TopicRepository;
import de.propra.game_of_advisors.topic.infrastructure.InMemoryTopicRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TopicConfiguration {

    @Bean
    TopicQueryService topicQueryService(
            TopicRepository topicRepository,
            AdvisorProfileRepository advisorProfileRepository
    ) {
        return new TopicQueryService(
                topicRepository,
                advisorProfileRepository
        );
    }

    @Bean
    TopicRepository topicRepository() {
        return new InMemoryTopicRepository();
    }

    @Bean
    TopicManagementService topicManagementService(
            TopicRepository topicRepository,
            AdvisorProfileRepository advisorProfileRepository
    ) {
        return new TopicManagementService(
                topicRepository,
                advisorProfileRepository
        );
    }
}
