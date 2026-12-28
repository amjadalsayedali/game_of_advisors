package de.propra.game_of_advisors.advisor.application;

import de.propra.game_of_advisors.user.domain.GitHubUserId;

import java.util.List;
import java.util.Optional;

public interface AdvisorReadRepository {
    List<AdvisorSummary> findAll();
    Optional<AdvisorDetails> findById(GitHubUserId id);
    List<AdvisorSummary> findByFields(List<String> fields);
}
