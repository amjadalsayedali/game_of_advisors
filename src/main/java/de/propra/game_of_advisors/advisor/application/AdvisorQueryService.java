package de.propra.game_of_advisors.advisor.application;


import de.propra.game_of_advisors.advisor.domain.FieldOfStudy;
import de.propra.game_of_advisors.user.domain.GitHubUserId;

import java.util.List;
import java.util.Optional;

public class AdvisorQueryService {

    private final AdvisorProfileRepository repository;

    public AdvisorQueryService(AdvisorProfileRepository repository) {
        this.repository = repository;
    }

    public List<AdvisorSummary> findAll() {
        return repository.findAll().stream()
                .map(profile -> new AdvisorSummary(
                        profile.owenerId().value(),
                        profile.name(),
                        profile.fields().stream()
                                .map(FieldOfStudy::name)
                                .toList()
                ))
                .toList();
    }

    public Optional<AdvisorDetails> findById(long id) {
        if (id <= 0) {
            return Optional.empty();
        }

        return repository.findByOwnerId(new GitHubUserId(id))
                .map(profile -> new AdvisorDetails(
                        profile.owenerId().value(),
                        profile.name(),
                        profile.contactInfomration(),
                        profile.fields().stream()
                                .map(FieldOfStudy::name)
                                .toList(),
                        List.of(),
                        List.of()
                ));
    }

    public List<AdvisorSummary> findByFields(List<String> fields) {
        if(fields.isEmpty()) {
            return findAll();
        }
        return findAll().stream()
                .filter(advisor -> advisor.fields().stream()
                        .anyMatch(fields::contains)
                )
                .toList();
    }

}
