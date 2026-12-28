package de.propra.game_of_advisors.advisor;

import de.propra.game_of_advisors.advisor.application.AdvisorProfileApplicationService;
import de.propra.game_of_advisors.advisor.application.AdvisorProfileRepository;
import de.propra.game_of_advisors.advisor.application.AdvisorQueryService;
import de.propra.game_of_advisors.advisor.application.AdvisorReadRepository;
import de.propra.game_of_advisors.advisor.infrastructure.JdbcAdvisorProfileRepository;
import de.propra.game_of_advisors.advisor.infrastructure.JdbcAdvisorReadRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jdbc.core.JdbcAggregateTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class AdvisorConfiguration {

    @Bean
    AdvisorQueryService advisorQueryService(
            AdvisorReadRepository advisorReadRepository
    ) {
        return new AdvisorQueryService(advisorReadRepository);
    }

    @Bean
    AdvisorReadRepository advisorReadRepository(
            NamedParameterJdbcTemplate jdbcTemplate,
            PlatformTransactionManager transactionManager
    ) {
        return new JdbcAdvisorReadRepository(jdbcTemplate, transactionManager);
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
