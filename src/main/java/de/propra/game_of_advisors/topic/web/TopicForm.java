package de.propra.game_of_advisors.topic.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

import java.util.ArrayList;
import java.util.List;

public class TopicForm {

    @NotBlank(message = "Bitte gib einen Titel ein.")
    private String title = "";

    private String description = "";

    private List<@NotBlank String> fields = new ArrayList<>();

    private List<@NotBlank String> requiredCourses = new ArrayList<>();

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<String> getFields() {
        return fields;
    }

    public void setFields(List<String> fields) {
        this.fields = fields;
    }

    public List<String> getRequiredCourses() {
        return requiredCourses;
    }

    public void setRequiredCourses(List<String> requiredCourses) {
        this.requiredCourses = requiredCourses;
    }

    @Positive(message = "Ungültige Themenversion.")
    private Long version;

    public Long getVersion() { return version; }

    public void setVersion(Long version) { this.version = version; }
}