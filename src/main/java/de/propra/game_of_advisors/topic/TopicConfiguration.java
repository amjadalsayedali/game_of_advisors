package de.propra.game_of_advisors.topic;

import de.propra.game_of_advisors.advisor.application.AdvisorProfileRepository;
import de.propra.game_of_advisors.topic.application.TopicManagementService;
import de.propra.game_of_advisors.topic.application.TopicQueryService;
import de.propra.game_of_advisors.topic.application.TopicRepository;
import de.propra.game_of_advisors.topic.infrastructure.JdbcTopicRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jdbc.core.JdbcAggregateTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;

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
    TopicRepository topicRepository(
            JdbcAggregateTemplate aggregateTemplate,
            JdbcTemplate jdbcTemplate,
            PlatformTransactionManager transactionManager
    ) {
        return new JdbcTopicRepository(
                aggregateTemplate,
                jdbcTemplate,
                transactionManager
        );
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
