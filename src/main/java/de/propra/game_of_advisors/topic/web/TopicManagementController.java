package de.propra.game_of_advisors.topic.web;

import de.propra.game_of_advisors.advisor.application.AdvisorProfileNotFoundException;
import de.propra.game_of_advisors.security.GitHubIdentity;
import de.propra.game_of_advisors.topic.application.CreateTopicCommand;
import de.propra.game_of_advisors.topic.application.TopicManagementService;

import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Set;

@Controller
public class TopicManagementController {

    private final TopicManagementService topicManagementService;

    public TopicManagementController(
            TopicManagementService topicManagementService
    ) {
        this.topicManagementService = topicManagementService;
    }

    @ModelAttribute("availableFields")
    public List<String> availableFields() {
        return List.of(
                "Compilerbau",
                "Formale Methoden",
                "Rust",
                "Java"
        );
    }

    @ModelAttribute("availableCourses")
    public List<String> availableCourses() {
        return List.of(
                "Compilerbau",
                "Software Engineering",
                "Datenbanken",
                "Formale Methoden"
        );
    }

    @GetMapping("/advisor/topics/new")
    public String createTopicForm(Model model) {
        model.addAttribute("form", new CreateTopicForm());

        return "topic-create";
    }

    @PostMapping("/advisor/topics/new")
    public String createTopic(
            @AuthenticationPrincipal OAuth2User oauth2User,
            @Valid @ModelAttribute("form") CreateTopicForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            return "topic-create";
        }

        var advisorId = GitHubIdentity.from(oauth2User);

        CreateTopicCommand command = new CreateTopicCommand(
                form.getTitle(),
                form.getDescription(),
                Set.copyOf(form.getFields()),
                Set.copyOf(form.getRequiredCourses())
        );

        try {
            topicManagementService.createTopic(
                    advisorId,
                    command
            );
        } catch (AdvisorProfileNotFoundException exception) {
            bindingResult.reject(
                    "advisor.profile.missing",
                    "Bitte erstelle zuerst ein Betreuendenprofil."
            );

            return "topic-create";
        }

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Thema wurde erfolgreich erstellt."
        );

        return "redirect:/advisor/topics/new";
    }
}