package de.propra.game_of_advisors.advisor;

import de.propra.game_of_advisors.advisor.application.AdvisorProfileApplicationService;
import de.propra.game_of_advisors.advisor.application.AdvisorProfileRepository;
import de.propra.game_of_advisors.advisor.application.AdvisorQueryService;
import de.propra.game_of_advisors.advisor.infrastructure.JdbcAdvisorProfileRepository;
import de.propra.game_of_advisors.topic.application.TopicRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jdbc.core.JdbcAggregateTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class AdvisorConfiguration {

    @Bean
    AdvisorQueryService advisorQueryService(
            AdvisorProfileRepository repository,
            TopicRepository topicRepository
    ) {
        return new AdvisorQueryService(
                repository,
                topicRepository
        );
    }

    @Bean
    AdvisorProfileRepository advisorProfileRepository(
            JdbcAggregateTemplate aggregateTemplate,
            JdbcTemplate jdbcTemplate,
            PlatformTransactionManager transactionManager
    ) {
        return new JdbcAdvisorProfileRepository(
                aggregateTemplate,
                jdbcTemplate,
                transactionManager
        );
    }

    @Bean
    AdvisorProfileApplicationService advisorProfileApplicationService(AdvisorProfileRepository repository) {
        return new AdvisorProfileApplicationService(repository);
    }
}
