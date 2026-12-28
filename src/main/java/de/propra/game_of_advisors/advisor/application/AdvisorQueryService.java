package de.propra.game_of_advisors.advisor.application;

import de.propra.game_of_advisors.user.domain.GitHubUserId;

import java.util.List;
import java.util.Optional;

public class AdvisorQueryService {

    private final AdvisorReadRepository advisorReadRepository;

    public AdvisorQueryService(AdvisorReadRepository advisorReadRepository) {
        this.advisorReadRepository = advisorReadRepository;
    }

    public List<AdvisorSummary> findAll() {
        return advisorReadRepository.findAll();
    }

    public Optional<AdvisorDetails> findById(long id) {
        if (id <= 0) {
            return Optional.empty();
        }

        return advisorReadRepository.findById(new GitHubUserId(id));
    }

    public List<AdvisorSummary> findByFields(List<String> fields) {
        return advisorReadRepository.findByFields(fields);
    }
}
