package de.propra.game_of_advisors.advisor.web;

import de.propra.game_of_advisors.SecurityConfig;
import de.propra.game_of_advisors.advisor.application.AdvisorProfileApplicationService;
import de.propra.game_of_advisors.advisor.application.AdvisorProfileData;
import de.propra.game_of_advisors.advisor.application.AdvisorProfileVersionConflictException;
import de.propra.game_of_advisors.advisor.application.UpdateAdvisorProfileCommand;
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
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.Optional;
import java.util.Set;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AdvisorProfileController.class)
@Import(SecurityConfig.class)
class AdvisorProfileControllerTest {

    private static final GitHubUserId OWNER_ID =
            new GitHubUserId(123456L);

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    UserQueryService userQueryService;

    @MockitoBean
    AdvisorProfileApplicationService profileService;

    @Test
    @DisplayName("advisor can access empty profile form")
    void test_01() throws Exception {
        // Arrange
        when(profileService.findProfile(OWNER_ID))
                .thenReturn(Optional.empty());

        // Act & Assert
        mockMvc.perform(
                        get("/advisor/profile")
                                .with(advisorLogin())
                )
                .andExpect(status().isOk())
                .andExpect(view().name("advisor-profile"))
                .andExpect(model().attribute(
                        "profile",
                        new AdvisorProfileData(
                                "",
                                "",
                                Set.of(),
                                0L
                        )
                ));
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    @DisplayName("student cannot access advisor profile")
    void test_02() throws Exception {
        mockMvc.perform(get("/advisor/profile"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(profileService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("admin without advisor role cannot access advisor profile")
    void test_03() throws Exception {
        mockMvc.perform(get("/advisor/profile"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(profileService);
    }

    @Test
    @DisplayName("anonymous user cannot access advisor profile")
    void test_04() throws Exception {
        mockMvc.perform(get("/advisor/profile"))
                .andExpect(status().is3xxRedirection());

        verifyNoInteractions(profileService);
    }

    @Test
    @DisplayName("advisor can update own profile with expected version")
    void test_05() throws Exception {
        // Arrange
        UpdateAdvisorProfileCommand command =
                new UpdateAdvisorProfileCommand(
                        "Karla Turing",
                        "karla@example.org",
                        Set.of("Compilerbau", "Rust"),
                        3L
                );

        // Act & Assert
        mockMvc.perform(
                        post("/advisor/profile")
                                .with(csrf())
                                .with(advisorLogin())
                                .param("name", "Karla Turing")
                                .param(
                                        "contactInformation",
                                        "karla@example.org"
                                )
                                .param("field", "Compilerbau", "Rust")
                                .param("version", "3")
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/advisor/profile"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(profileService).updateProfile(
                OWNER_ID,
                command
        );
    }

    @Test
    @DisplayName("loads existing profile with current version")
    void test_06() throws Exception {
        // Arrange
        AdvisorProfileData profile = new AdvisorProfileData(
                "Karla Turing",
                "karla@example.org",
                Set.of("Java", "Rust"),
                4L
        );

        when(profileService.findProfile(OWNER_ID))
                .thenReturn(Optional.of(profile));

        // Act & Assert
        mockMvc.perform(
                        get("/advisor/profile")
                                .with(advisorLogin())
                )
                .andExpect(status().isOk())
                .andExpect(view().name("advisor-profile"))
                .andExpect(model().attribute("profile", profile));

        verify(profileService).findProfile(OWNER_ID);
    }

    @Test
    @DisplayName("advisor can create profile with version zero")
    void test_07() throws Exception {
        // Arrange
        UpdateAdvisorProfileCommand command =
                new UpdateAdvisorProfileCommand(
                        "Karla Turing",
                        "karla@example.org",
                        Set.of("Java"),
                        0L
                );

        // Act & Assert
        mockMvc.perform(
                        post("/advisor/profile")
                                .with(csrf())
                                .with(advisorLogin())
                                .param("name", "Karla Turing")
                                .param(
                                        "contactInformation",
                                        "karla@example.org"
                                )
                                .param("field", "Java")
                                .param("version", "0")
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/advisor/profile"))
                .andExpect(flash().attributeExists("successMessage"));

        verify(profileService).updateProfile(
                OWNER_ID,
                command
        );
    }

    @Test
    @DisplayName("rejects profile update without version")
    void test_08() throws Exception {
        mockMvc.perform(
                        post("/advisor/profile")
                                .with(csrf())
                                .with(advisorLogin())
                                .param("name", "Karla Turing")
                                .param(
                                        "contactInformation",
                                        "karla@example.org"
                                )
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(profileService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "abc", ""})
    @DisplayName("rejects invalid profile versions")
    void test_09(String invalidVersion) throws Exception {
        mockMvc.perform(
                        post("/advisor/profile")
                                .with(csrf())
                                .with(advisorLogin())
                                .param("name", "Karla Turing")
                                .param(
                                        "contactInformation",
                                        "karla@example.org"
                                )
                                .param("version", invalidVersion)
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(profileService);
    }

    @Test
    @DisplayName("returns conflict when profile version is stale")
    void test_10() throws Exception {
        // Arrange
        UpdateAdvisorProfileCommand command =
                new UpdateAdvisorProfileCommand(
                        "Veralteter Name",
                        "old@example.org",
                        Set.of("Rust"),
                        1L
                );

        doThrow(new AdvisorProfileVersionConflictException(OWNER_ID))
                .when(profileService)
                .updateProfile(OWNER_ID, command);

        // Act & Assert
        mockMvc.perform(
                        post("/advisor/profile")
                                .with(csrf())
                                .with(advisorLogin())
                                .param("name", "Veralteter Name")
                                .param(
                                        "contactInformation",
                                        "old@example.org"
                                )
                                .param("field", "Rust")
                                .param("version", "1")
                )
                .andExpect(status().isConflict())
                .andExpect(view().name("advisor-profile"))
                .andExpect(model().attributeExists("errorMessage"))
                .andExpect(model().attribute(
                        "profile",
                        new AdvisorProfileData(
                                "Veralteter Name",
                                "old@example.org",
                                Set.of("Rust"),
                                1L
                        )
                ));

        verify(profileService).updateProfile(
                OWNER_ID,
                command
        );
    }

    @Test
    @DisplayName("student cannot update advisor profile")
    @WithMockUser(roles = "STUDENT")
    void test_11() throws Exception {
        mockMvc.perform(
                        post("/advisor/profile")
                                .with(csrf())
                                .param("name", "Manipulierter Name")
                                .param(
                                        "contactInformation",
                                        "student@example.org"
                                )
                                .param("version", "1")
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(profileService);
    }

    @Test
    @DisplayName("rejects profile update without csrf token")
    void test_12() throws Exception {
        mockMvc.perform(
                        post("/advisor/profile")
                                .with(advisorLogin())
                                .param("name", "Karla Turing")
                                .param(
                                        "contactInformation",
                                        "karla@example.org"
                                )
                                .param("version", "1")
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(profileService);
    }

    @Test
    @DisplayName("allows profile update without selected fields")
    void test_13() throws Exception {
        mockMvc.perform(
                        post("/advisor/profile")
                                .with(csrf())
                                .with(advisorLogin())
                                .param("name", "Karla Turing")
                                .param(
                                        "contactInformation",
                                        "karla@example.org"
                                )
                                .param("version", "1")
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/advisor/profile"));

        verify(profileService).updateProfile(
                OWNER_ID,
                new UpdateAdvisorProfileCommand(
                        "Karla Turing",
                        "karla@example.org",
                        Set.of(),
                        1L
                )
        );
    }

    // Helper method

    private RequestPostProcessor advisorLogin() {
        return oauth2Login()
                .attributes(attributes ->
                        attributes.put("id", OWNER_ID.value())
                )
                .authorities(
                        new SimpleGrantedAuthority("ROLE_ADVISOR")
                );
    }
}
