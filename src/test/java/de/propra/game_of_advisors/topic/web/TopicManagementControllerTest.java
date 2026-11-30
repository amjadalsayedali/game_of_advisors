package de.propra.game_of_advisors.topic.web;

import de.propra.game_of_advisors.SecurityConfig;
import de.propra.game_of_advisors.advisor.application.AdvisorProfileNotFoundException;
import de.propra.game_of_advisors.topic.application.CreateTopicCommand;
import de.propra.game_of_advisors.topic.application.TopicManagementService;
import de.propra.game_of_advisors.topic.domain.TopicId;
import de.propra.game_of_advisors.user.application.UserQueryService;
import de.propra.game_of_advisors.user.domain.GitHubUserId;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.Set;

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
                .andExpect(view().name("topic-create"))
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
                .andExpect(redirectedUrl("/advisor/topics/new"))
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
                .andExpect(view().name("topic-create"))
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
                .andExpect(view().name("topic-create"))
                .andExpect(model().hasErrors())
                .andExpect(model().attributeHasErrors("form"));
    }

    private RequestPostProcessor advisorLogin() {
        return oauth2Login()
                .attributes(attributes ->
                        attributes.put("id", ADVISOR_ID.value())
                )
                .authorities(
                        new SimpleGrantedAuthority("ROLE_ADVISOR")
                );
    }
}