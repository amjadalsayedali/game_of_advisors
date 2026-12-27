
package de.propra.game_of_advisors.topic.web;

import de.propra.game_of_advisors.SecurityConfig;
import de.propra.game_of_advisors.advisor.application.AdvisorProfileNotFoundException;
import de.propra.game_of_advisors.topic.application.*;
import de.propra.game_of_advisors.topic.domain.TopicId;
import de.propra.game_of_advisors.user.application.UserQueryService;
import de.propra.game_of_advisors.user.domain.GitHubUserId;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.Set;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.beans.HasPropertyWithValue.hasProperty;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TopicManagementController.class)
@Import(SecurityConfig.class)
class TopicManagementControllerTest {

    private static final GitHubUserId ADVISOR_ID =
            new GitHubUserId(123L);

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    TopicManagementService topicManagementService;

    @MockitoBean
    UserQueryService userQueryService;

    @Test
    @DisplayName("advisor can access topic creation form")
    void test_01() throws Exception {
        mockMvc.perform(
                        get("/advisor/topics/new")
                                .with(advisorLogin())
                )
                .andExpect(status().isOk())
                .andExpect(view().name("topic-form"))
                .andExpect(model().attributeExists("form"));
    }

    @Test
    @DisplayName("advisor can create a topic")
    void test_02() throws Exception {
        CreateTopicCommand command = new CreateTopicCommand(
                "Parsergenerator in Rust",
                "Beschreibung",
                Set.of("Compilerbau", "Rust"),
                Set.of("Compilerbau")
        );

        when(topicManagementService.createTopic(
                ADVISOR_ID,
                command
        )).thenReturn(new TopicId(1L));

        mockMvc.perform(
                        post("/advisor/topics/new")
                                .with(advisorLogin())
                                .with(csrf())
                                .param("title", "Parsergenerator in Rust")
                                .param("description", "Beschreibung")
                                .param("fields", "Compilerbau", "Rust")
                                .param("requiredCourses", "Compilerbau")
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/advisor/topics"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(topicManagementService)
                .createTopic(ADVISOR_ID, command);
    }

    @Test
    @DisplayName("rejects blank topic title")
    void test_03() throws Exception {
        mockMvc.perform(
                        post("/advisor/topics/new")
                                .with(advisorLogin())
                                .with(csrf())
                                .param("title", " ")
                )
                .andExpect(status().isOk())
                .andExpect(view().name("topic-form"))
                .andExpect(model().attributeHasFieldErrors(
                        "form",
                        "title"
                ));

        verifyNoInteractions(topicManagementService);
    }

    @Test
    @DisplayName("student cannot create a topic")
    void test_04() throws Exception {
        mockMvc.perform(
                        post("/advisor/topics/new")
                                .with(user("student").roles("STUDENT"))
                                .with(csrf())
                                .param("title", "Ein Thema")
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(topicManagementService);
    }

    @Test
    @DisplayName("rejects topic creation without csrf token")
    void test_05() throws Exception {
        mockMvc.perform(
                        post("/advisor/topics/new")
                                .with(advisorLogin())
                                .param("title", "Ein Thema")
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(topicManagementService);
    }

    @Test
    @DisplayName("shows error when advisor profile is missing")
    void test_06() throws Exception {
        when(topicManagementService.createTopic(
                eq(ADVISOR_ID),
                any(CreateTopicCommand.class)
        )).thenThrow(
                new AdvisorProfileNotFoundException(ADVISOR_ID)
        );

        mockMvc.perform(
                        post("/advisor/topics/new")
                                .with(advisorLogin())
                                .with(csrf())
                                .param("title", "Ein Thema")
                )
                .andExpect(status().isOk())
                .andExpect(view().name("topic-form"))
                .andExpect(model().hasErrors())
                .andExpect(model().attributeHasErrors("form"));
    }

    @Test
    @DisplayName("displays own topics")
    void test_07() throws Exception {
        List<OwnTopicSummary> topics = List.of(
                new OwnTopicSummary(1L, "Parsergenerator")
        );

        when(topicManagementService.findOwnTopics(ADVISOR_ID))
                .thenReturn(topics);

        mockMvc.perform(
                        get("/advisor/topics")
                                .with(advisorLogin())
                )
                .andExpect(status().isOk())
                .andExpect(view().name("advisor-topics"))
                .andExpect(model().attribute("topics", topics));
    }

    @Test
    @DisplayName("displays prefilled topic edit form with version")
    void test_08() throws Exception {
        // Arrange
        when(topicManagementService.findTopicForEditing(
                ADVISOR_ID,
                new TopicId(1L)
        )).thenReturn(new TopicEditData(
                1L,
                "Alter Titel",
                "Alte Beschreibung",
                Set.of("Compilerbau"),
                Set.of(),
                3L
        ));

        // Act & Assert
        mockMvc.perform(
                        get("/advisor/topics/1/edit")
                                .with(advisorLogin())
                )
                .andExpect(status().isOk())
                .andExpect(view().name("topic-form"))
                .andExpect(model().attribute("editing", true))
                .andExpect(model().attribute("topicId", 1L))
                .andExpect(model().attribute(
                        "form",
                        hasProperty("title", is("Alter Titel"))
                ))
                .andExpect(model().attribute(
                        "form",
                        hasProperty(
                                "description",
                                is("Alte Beschreibung")
                        )
                ))
                .andExpect(model().attribute(
                        "form",
                        hasProperty("version", is(3L))
                ));
    }

    @Test
    @DisplayName("updates owned topic with expected version")
    void test_09() throws Exception {
        mockMvc.perform(
                        post("/advisor/topics/1/edit")
                                .with(advisorLogin())
                                .with(csrf())
                                .param("title", "Neuer Titel")
                                .param("description", "Neue Beschreibung")
                                .param("fields", "Java")
                                .param("requiredCourses", "Datenbanken")
                                .param("version", "3")
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/advisor/topics"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(topicManagementService).updateTopic(
                ADVISOR_ID,
                new TopicId(1L),
                new UpdateTopicCommand(
                        "Neuer Titel",
                        "Neue Beschreibung",
                        Set.of("Java"),
                        Set.of("Datenbanken"),
                        3L
                )
        );
    }

    @Test
    @DisplayName("forbids editing foreign topic")
    void test_10() throws Exception {
        doThrow(new TopicAccessDeniedException(new TopicId(1L)))
                .when(topicManagementService)
                .updateTopic(
                        eq(ADVISOR_ID),
                        eq(new TopicId(1L)),
                        any(UpdateTopicCommand.class)
                );

        mockMvc.perform(
                        post("/advisor/topics/1/edit")
                                .with(advisorLogin())
                                .with(csrf())
                                .param("title", "Manipulierter Titel")
                                .param("version", "1")
                )
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("forbids opening edit form for foreign topic")
    void test_11() throws Exception {
        // Arrange
        TopicId topicId = new TopicId(1L);

        when(topicManagementService.findTopicForEditing(
                ADVISOR_ID,
                topicId
        )).thenThrow(new TopicAccessDeniedException(topicId));

        // Act & Assert
        mockMvc.perform(
                        get("/advisor/topics/1/edit")
                                .with(advisorLogin())
                )
                .andExpect(status().isForbidden());

        verify(topicManagementService)
                .findTopicForEditing(ADVISOR_ID, topicId);
    }

    @Test
    @DisplayName("returns not found for unknown topic")
    void test_12() throws Exception {
        // Arrange
        TopicId topicId = new TopicId(999L);

        when(topicManagementService.findTopicForEditing(
                ADVISOR_ID,
                topicId
        )).thenThrow(new TopicNotFoundException(topicId));

        // Act & Assert
        mockMvc.perform(
                        get("/advisor/topics/999/edit")
                                .with(advisorLogin())
                )
                .andExpect(status().isNotFound());

        verify(topicManagementService)
                .findTopicForEditing(ADVISOR_ID, topicId);
    }

    @Test
    @DisplayName("rejects blank title when updating topic")
    void test_13() throws Exception {
        // Arrange
        TopicId topicId = new TopicId(1L);

        when(topicManagementService.findTopicForEditing(
                ADVISOR_ID,
                topicId
        )).thenReturn(existingTopic());

        // Act & Assert
        mockMvc.perform(
                        post("/advisor/topics/1/edit")
                                .with(advisorLogin())
                                .with(csrf())
                                .param("title", " ")
                                .param("description", "Neue Beschreibung")
                                .param("fields", "Java")
                                .param("version", "1")
                )
                .andExpect(status().isOk())
                .andExpect(view().name("topic-form"))
                .andExpect(model().attribute("editing", true))
                .andExpect(model().attribute("topicId", 1L))
                .andExpect(model().attributeHasFieldErrors(
                        "form",
                        "title"
                ))
                .andExpect(model().attribute(
                        "form",
                        hasProperty(
                                "description",
                                is("Neue Beschreibung")
                        )
                ))
                .andExpect(model().attribute(
                        "form",
                        hasProperty("version", is(1L))
                ));

        verify(topicManagementService)
                .findTopicForEditing(ADVISOR_ID, topicId);

        verify(topicManagementService, never())
                .updateTopic(
                        any(GitHubUserId.class),
                        any(TopicId.class),
                        any(UpdateTopicCommand.class)
                );
    }

    @Test
    @DisplayName("student cannot update topic")
    void test_14() throws Exception {
        mockMvc.perform(
                        post("/advisor/topics/1/edit")
                                .with(user("student").roles("STUDENT"))
                                .with(csrf())
                                .param("title", "Neuer Titel")
                                .param("version", "1")
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(topicManagementService);
    }

    @Test
    @DisplayName("rejects topic update without csrf token")
    void test_15() throws Exception {
        mockMvc.perform(
                        post("/advisor/topics/1/edit")
                                .with(advisorLogin())
                                .param("title", "Neuer Titel")
                                .param("version", "1")
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(topicManagementService);
    }

    @Test
    @DisplayName("forbids invalid update of foreign topic")
    void test_16() throws Exception {
        // Arrange
        TopicId topicId = new TopicId(1L);

        when(topicManagementService.findTopicForEditing(
                ADVISOR_ID,
                topicId
        )).thenThrow(new TopicAccessDeniedException(topicId));

        // Act & Assert
        mockMvc.perform(
                        post("/advisor/topics/1/edit")
                                .with(advisorLogin())
                                .with(csrf())
                                .param("title", " ")
                                .param("version", "1")
                )
                .andExpect(status().isForbidden());

        verify(topicManagementService)
                .findTopicForEditing(ADVISOR_ID, topicId);

        verify(topicManagementService, never())
                .updateTopic(
                        any(GitHubUserId.class),
                        any(TopicId.class),
                        any(UpdateTopicCommand.class)
                );
    }

    @Test
    @DisplayName("rejects topic update without version")
    void test_17() throws Exception {
        // Arrange
        TopicId topicId = new TopicId(1L);

        when(topicManagementService.findTopicForEditing(
                ADVISOR_ID,
                topicId
        )).thenReturn(existingTopic());

        // Act & Assert
        mockMvc.perform(
                        post("/advisor/topics/1/edit")
                                .with(advisorLogin())
                                .with(csrf())
                                .param("title", "Neuer Titel")
                )
                .andExpect(status().isOk())
                .andExpect(view().name("topic-form"))
                .andExpect(model().attribute("editing", true))
                .andExpect(model().attribute("topicId", 1L))
                .andExpect(model().attributeHasFieldErrors(
                        "form",
                        "version"
                ));

        verify(topicManagementService)
                .findTopicForEditing(ADVISOR_ID, topicId);

        verify(topicManagementService, never())
                .updateTopic(
                        any(GitHubUserId.class),
                        any(TopicId.class),
                        any(UpdateTopicCommand.class)
                );
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "abc", ""})
    @DisplayName("rejects invalid topic versions")
    void test_18(String invalidVersion) throws Exception {
        // Arrange
        TopicId topicId = new TopicId(1L);

        when(topicManagementService.findTopicForEditing(
                ADVISOR_ID,
                topicId
        )).thenReturn(existingTopic());

        // Act & Assert
        mockMvc.perform(
                        post("/advisor/topics/1/edit")
                                .with(advisorLogin())
                                .with(csrf())
                                .param("title", "Neuer Titel")
                                .param("version", invalidVersion)
                )
                .andExpect(status().isOk())
                .andExpect(view().name("topic-form"))
                .andExpect(model().attribute("editing", true))
                .andExpect(model().attribute("topicId", 1L))
                .andExpect(model().attributeHasFieldErrors(
                        "form",
                        "version"
                ));

        verify(topicManagementService)
                .findTopicForEditing(ADVISOR_ID, topicId);

        verify(topicManagementService, never())
                .updateTopic(
                        any(GitHubUserId.class),
                        any(TopicId.class),
                        any(UpdateTopicCommand.class)
                );
    }

    @Test
    @DisplayName("returns conflict when topic version is stale")
    void test_19() throws Exception {
        // Arrange
        TopicId topicId = new TopicId(1L);

        UpdateTopicCommand command = new UpdateTopicCommand(
                "Veralteter Titel",
                "Meine Beschreibung",
                Set.of("Java"),
                Set.of("Datenbanken"),
                1L
        );

        doThrow(new TopicVersionConflictException(topicId))
                .when(topicManagementService)
                .updateTopic(
                        ADVISOR_ID,
                        topicId,
                        command
                );

        // Act & Assert
        mockMvc.perform(
                        post("/advisor/topics/1/edit")
                                .with(advisorLogin())
                                .with(csrf())
                                .param("title", "Veralteter Titel")
                                .param("description", "Meine Beschreibung")
                                .param("fields", "Java")
                                .param("requiredCourses", "Datenbanken")
                                .param("version", "1")
                )
                .andExpect(status().isConflict())
                .andExpect(view().name("topic-form"))
                .andExpect(model().attributeHasErrors("form"))
                .andExpect(model().attribute("editing", true))
                .andExpect(model().attribute("topicId", 1L))
                .andExpect(model().attribute(
                        "form",
                        hasProperty("title", is("Veralteter Titel"))
                ))
                .andExpect(model().attribute(
                        "form",
                        hasProperty(
                                "description",
                                is("Meine Beschreibung")
                        )
                ))
                .andExpect(model().attribute(
                        "form",
                        hasProperty("version", is(1L))
                ));

        verify(topicManagementService)
                .updateTopic(ADVISOR_ID, topicId, command);
    }

    // Helper methods

    private RequestPostProcessor advisorLogin() {
        return oauth2Login()
                .attributes(attributes ->
                        attributes.put("id", ADVISOR_ID.value())
                )
                .authorities(
                        new SimpleGrantedAuthority("ROLE_ADVISOR")
                );
    }

    private TopicEditData existingTopic() {
        return new TopicEditData(
                1L,
                "Alter Titel",
                "Alte Beschreibung",
                Set.of("Compilerbau"),
                Set.of(),
                1L
        );
    }
}
