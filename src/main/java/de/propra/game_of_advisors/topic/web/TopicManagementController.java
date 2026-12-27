package de.propra.game_of_advisors.topic.web;

import de.propra.game_of_advisors.advisor.application.AdvisorProfileNotFoundException;
import de.propra.game_of_advisors.security.GitHubIdentity;
import de.propra.game_of_advisors.topic.application.*;
import de.propra.game_of_advisors.topic.domain.TopicId;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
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

    @ModelAttribute("editing")
    public boolean editing() {
        return false;
    }

    @GetMapping("/advisor/topics/new")
    public String createTopicForm(Model model) {
        model.addAttribute("form", new TopicForm());

        return "topic-form";
    }

    @PostMapping("/advisor/topics/new")
    public String createTopic(
            @AuthenticationPrincipal OAuth2User oauth2User,
            @Valid @ModelAttribute("form") TopicForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) {
            return "topic-form";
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

            return "topic-form";
        }

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Thema wurde erfolgreich erstellt."
        );

        return "redirect:/advisor/topics";
    }

    @GetMapping("/advisor/topics")
    public String ownTopics(
            @AuthenticationPrincipal OAuth2User oauth2User,
            Model model
    ) {
        var advisorId = GitHubIdentity.from(oauth2User);

        model.addAttribute(
                "topics",
                topicManagementService.findOwnTopics(advisorId)
        );

        return "advisor-topics";
    }

    @GetMapping("/advisor/topics/{id}/edit")
    public String editTopicForm(
            @PathVariable long id,
            @AuthenticationPrincipal OAuth2User oauth2User,
            Model model
    ) {
        var advisorId = GitHubIdentity.from(oauth2User);

        TopicEditData topic =
                topicManagementService.findTopicForEditing(
                        advisorId,
                        toTopicId(id)
                );

        TopicForm form = new TopicForm();

        form.setVersion(topic.version());
        form.setTitle(topic.title());
        form.setDescription(topic.description());
        form.setFields(new ArrayList<>(topic.fields()));

        form.setRequiredCourses(
                new ArrayList<>(topic.requiredCourses())
        );

        model.addAttribute("form", form);
        model.addAttribute("editing", true);
        model.addAttribute("topicId", id);

        return "topic-form";
    }

    @PostMapping("/advisor/topics/{id}/edit")
    public String updateTopic(
            @PathVariable long id,
            @AuthenticationPrincipal OAuth2User oauth2User,
            @Valid @ModelAttribute("form") TopicForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes,
            HttpServletResponse response
    ) {
        var advisorId = GitHubIdentity.from(oauth2User);
        TopicId topicId = toTopicId(id);

        if (form.getVersion() == null
                && !bindingResult.hasFieldErrors("version")) {

            bindingResult.rejectValue(
                    "version",
                    "topic.version.missing",
                    "Bitte öffne das Bearbeitungsformular erneut."
            );
        }

        if (bindingResult.hasErrors()) {
            topicManagementService.findTopicForEditing(
                    advisorId,
                    topicId
            );

            model.addAttribute("editing", true);
            model.addAttribute("topicId", id);

            return "topic-form";
        }

        UpdateTopicCommand command = new UpdateTopicCommand(
                form.getTitle(),
                form.getDescription(),
                Set.copyOf(form.getFields()),
                Set.copyOf(form.getRequiredCourses()),
                form.getVersion()
        );

        try {
            topicManagementService.updateTopic(
                    advisorId,
                    topicId,
                    command
            );

        } catch (TopicVersionConflictException exception) {

            bindingResult.reject(
                    "topic.version.conflict",
                    "Das Thema wurde zwischenzeitlich geändert. "
                            + "Bitte öffne das Bearbeitungsformular "
                            + "erneut und überprüfe die Änderungen."
            );

            model.addAttribute("editing", true);
            model.addAttribute("topicId", id);

            response.setStatus(HttpStatus.CONFLICT.value());

            return "topic-form";
        }

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Thema wurde erfolgreich aktualisiert."
        );

        return "redirect:/advisor/topics";
    }

    @ExceptionHandler(TopicNotFoundException.class)
    public ResponseEntity<Void> handleTopicNotFound() {
        return ResponseEntity.notFound().build();
    }

    @ExceptionHandler(TopicAccessDeniedException.class)
    public ResponseEntity<Void> handleTopicAccessDenied() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .build();
    }

    private TopicId toTopicId(long id) {
        if (id <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND
            );
        }

        return new TopicId(id);
    }
}