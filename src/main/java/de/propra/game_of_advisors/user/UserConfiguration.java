package de.propra.game_of_advisors.user;

import de.propra.game_of_advisors.user.application.UserManagementService;
import de.propra.game_of_advisors.user.application.UserQueryService;
import de.propra.game_of_advisors.user.application.UserRepository;
import de.propra.game_of_advisors.user.infrastructure.JdbcUserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jdbc.core.JdbcAggregateTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class UserConfiguration {

    @Bean
    UserRepository userRepository(
            JdbcAggregateTemplate aggregateTemplate,
            JdbcTemplate jdbcTemplate,
            PlatformTransactionManager transactionManager
    ) {
        return new JdbcUserRepository(
                aggregateTemplate,
                jdbcTemplate,
                transactionManager
        );
    }
    
    @Bean
    UserManagementService userManagementService(UserRepository userRepository) {
        return new UserManagementService(userRepository);
    }

    @Bean
    UserQueryService userQueryService(UserRepository userRepository) {
        return new UserQueryService(userRepository);
    }
}
