package de.propra.game_of_advisors.advisor;

import de.propra.game_of_advisors.advisor.application.AdvisorProfileApplicationService;
import de.propra.game_of_advisors.advisor.application.AdvisorProfileRepository;
import de.propra.game_of_advisors.advisor.application.AdvisorQueryService;
import de.propra.game_of_advisors.advisor.infrastructure.InMemoryAdvisorProfileRepository;
import de.propra.game_of_advisors.topic.application.TopicRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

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
    AdvisorProfileRepository advisorProfileRepository() {
        return new InMemoryAdvisorProfileRepository();
    }

    @Bean
    AdvisorProfileApplicationService advisorProfileApplicationService(AdvisorProfileRepository repository) {
        return new AdvisorProfileApplicationService(repository);
    }
}
