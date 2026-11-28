package com.fintrack.auth;

import com.fintrack.FinanceApiTestSupport;
import com.fintrack.auth.dto.LoginRequest;
import com.fintrack.auth.dto.RegisterRequest;
import com.fintrack.security.SecurityUser;
import com.fintrack.user.dto.ProfileUpdateRequest;
import jakarta.servlet.http.Cookie;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpSession;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AuthenticationApiTest extends FinanceApiTestSupport {
    private record Browser(MockHttpSession session, String token) { }

    private Browser csrfToken(MockHttpSession session) throws Exception {
        var request = get("/api/v1/auth/csrf");
        if (session != null) request.session(session);
        var result = anonymousMvc.perform(request).andExpect(status().isOk())
                .andExpect(jsonPath("$.headerName").value("X-CSRF-TOKEN")).andReturn();
        return new Browser((MockHttpSession) result.getRequest().getSession(false),
                mapper.readTree(result.getResponse().getContentAsString()).get("token").asText());
    }

    private Browser login() throws Exception {
        Browser browser = csrfToken(null);
        anonymousMvc.perform(post("/api/v1/auth/login").session(browser.session())
                        .header("X-CSRF-TOKEN", browser.token()).contentType("application/json")
                        .content(mapper.writeValueAsString(Map.of("email", user.getEmail(), "password", TEST_PASSWORD))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(user.getId()));
        return browser;
    }

    @Test
    void registrationNormalizesEmailHashesPasswordAndSeedsOnlyOwnedCategories() throws Exception {
        var response = anonymousMvc.perform(post("/api/v1/auth/register").with(csrf()).contentType("application/json")
                        .content(mapper.writeValueAsString(Map.of(
                                "name", " New User ", "email", " NEW@EXAMPLE.TEST ", "password", TEST_PASSWORD))))
                .andExpect(status().isCreated()).andExpect(header().string("Location", "/api/v1/auth/me"))
                .andExpect(jsonPath("$.name").value("New User")).andExpect(jsonPath("$.email").value("new@example.test"))
                .andExpect(jsonPath("$.password").doesNotExist()).andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.createdAt").exists()).andExpect(jsonPath("$.updatedAt").exists()).andReturn();
        var saved = userRepository.findByEmail("new@example.test").orElseThrow();
        assertThat(saved.getPasswordHash()).startsWith("$2a$12$").isNotEqualTo(TEST_PASSWORD);
        assertThat(new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder()
                .matches(TEST_PASSWORD, saved.getPasswordHash())).isTrue();
        assertThat(categoryRepository.findAllByOwnerId(saved.getId(), org.springframework.data.domain.Sort.by("id")))
                .hasSize(13);
        assertThat(response.getResponse().getContentAsString()).doesNotContain(TEST_PASSWORD, saved.getPasswordHash());
        anonymousMvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void duplicateEmailIsCaseInsensitive() throws Exception {
        anonymousMvc.perform(post("/api/v1/auth/register").with(csrf()).contentType("application/json")
                        .content(mapper.writeValueAsString(Map.of("name", "Duplicate",
                                "email", " OWNER@EXAMPLE.TEST ", "password", TEST_PASSWORD))))
                .andExpect(status().isConflict());
        assertThat(userRepository.count()).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"name\":\" \",\"email\":\"bad\",\"password\":\"weak\"}",
            "{\"name\":\"Test\",\"email\":\"test@example.test\",\"password\":\"shortA1!\"}",
            "{\"name\":\"Test\",\"email\":\"test@example.test\",\"password\":\"alllowercase123!\"}",
            "{\"name\":\"Test\",\"email\":\"test@example.test\",\"password\":\"NOLOWERCASE123!\"}",
            "{\"name\":\"Test\",\"email\":\"test@example.test\",\"password\":\"MissingDigits!!\"}",
            "{\"name\":\"Test\",\"email\":\"test@example.test\",\"password\":\"MissingSymbol123\"}"})
    void invalidRegistrationReturns400WithoutCreatingAccount(String body) throws Exception {
        anonymousMvc.perform(post("/api/v1/auth/register").with(csrf()).contentType("application/json").content(body))
                .andExpect(status().isBadRequest());
        assertThat(userRepository.count()).isEqualTo(1);
    }

    @Test
    void rejectsPasswordBeyondBcryptByteLimitAndLongName() throws Exception {
        for (String password : new String[]{"Aa!9" + "x".repeat(69), "Aa!9" + "\u00e9".repeat(35)}) {
            anonymousMvc.perform(post("/api/v1/auth/register").with(csrf()).contentType("application/json")
                            .content(mapper.writeValueAsString(Map.of("name", "Test", "email", "test@example.test", "password", password))))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.password").exists());
        }
        anonymousMvc.perform(post("/api/v1/auth/register").with(csrf()).contentType("application/json")
                        .content(mapper.writeValueAsString(Map.of("name", "x".repeat(101), "email", "test@example.test", "password", TEST_PASSWORD))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginPersistsSessionRotatesIdAndErasesPasswordFromPrincipal() throws Exception {
        Browser browser = csrfToken(null);
        String originalId = browser.session().getId();
        anonymousMvc.perform(post("/api/v1/auth/login").session(browser.session())
                        .header("X-CSRF-TOKEN", browser.token()).contentType("application/json")
                        .content(mapper.writeValueAsString(Map.of("email", " OWNER@EXAMPLE.TEST ", "password", TEST_PASSWORD))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(header().string("Cache-Control", containsString("no-store")));
        assertThat(browser.session().getId()).isNotEqualTo(originalId);
        var context = (org.springframework.security.core.context.SecurityContext)
                browser.session().getAttribute("SPRING_SECURITY_CONTEXT");
        assertThat(((SecurityUser) context.getAuthentication().getPrincipal()).getPassword()).isNull();
        anonymousMvc.perform(get("/api/v1/auth/me").session(browser.session())).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.getId()));
        anonymousMvc.perform(get("/api/categories").session(browser.session())).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void badPasswordAndUnknownEmailReturnTheSameGeneric401() throws Exception {
        String first = null;
        for (String email : new String[]{user.getEmail(), "missing@example.test"}) {
            var result = anonymousMvc.perform(post("/api/v1/auth/login").with(csrf()).contentType("application/json")
                            .content(mapper.writeValueAsString(Map.of("email", email, "password", "IncorrectPassword!9"))))
                    .andExpect(status().isUnauthorized()).andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                    .andExpect(header().doesNotExist("Location"))
                    .andExpect(content().string(not(containsString("passwordHash")))).andReturn();
            String detail = mapper.readTree(result.getResponse().getContentAsString()).get("detail").asText();
            if (first == null) first = detail;
            else assertThat(detail).isEqualTo(first);
        }
    }

    @Test
    void refreshesCsrfAfterLoginAndLogoutInvalidatesSession() throws Exception {
        Browser browser = login();
        anonymousMvc.perform(post("/api/v1/auth/logout").session(browser.session())
                        .header("X-CSRF-TOKEN", browser.token()))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.detail").value("Missing or invalid CSRF token"));
        Browser refreshed = csrfToken(browser.session());
        anonymousMvc.perform(post("/api/v1/auth/logout").session(refreshed.session())
                        .header("X-CSRF-TOKEN", refreshed.token()))
                .andExpect(status().isNoContent()).andExpect(cookie().maxAge("JSESSIONID", 0));
        assertThat(refreshed.session().isInvalid()).isTrue();
        anonymousMvc.perform(get("/api/v1/auth/me").cookie(new Cookie("JSESSIONID", refreshed.session().getId())))
                .andExpect(status().isUnauthorized());
        csrfToken(null); // A new anonymous session can fetch a fresh token.
    }

    @Test
    void invalidOrExpiredSessionGets401InsteadOfRedirect() throws Exception {
        Browser browser = login();
        String sessionId = browser.session().getId();
        browser.session().invalidate();
        anonymousMvc.perform(get("/api/v1/auth/me").cookie(new Cookie("JSESSIONID", sessionId)))
                .andExpect(status().isUnauthorized()).andExpect(header().doesNotExist("Location"))
                .andExpect(jsonPath("$.status").value(401));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/categories", "/api/transactions", "/api/budgets", "/api/dashboard/summary",
            "/api/dashboard/monthly", "/api/dashboard/spending-by-category", "/api/dashboard/recent-transactions",
            "/api/dashboard/budget-progress", "/api/v1/auth/me"})
    void financialAndProfileEndpointsRequireAuthentication(String path) throws Exception {
        anonymousMvc.perform(get(path)).andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(header().doesNotExist("Location"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/auth/register", "/api/v1/auth/login", "/api/v1/auth/logout", "/api/transactions",
            "/api/categories", "/api/budgets"})
    void allUnsafeEndpointsRequireCsrfEvenRegistrationAndLogin(String path) throws Exception {
        anonymousMvc.perform(post(path).contentType("application/json").content("{}"))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void profileUpdateRequiresPasswordAndCannotChooseAnotherUser() throws Exception {
        var before = userRepository.findById(user.getId()).orElseThrow();
        mvc.perform(put("/api/v1/users/me").contentType("application/json")
                        .content(mapper.writeValueAsString(Map.of("name", "Changed", "email", "changed@example.test",
                                "currentPassword", "WrongPassword!9"))))
                .andExpect(status().isUnauthorized());
        mvc.perform(put("/api/v1/users/me").contentType("application/json")
                        .content(mapper.writeValueAsString(Map.of("name", " Changed ", "email", " CHANGED@EXAMPLE.TEST ",
                                "currentPassword", TEST_PASSWORD))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Changed"))
                .andExpect(jsonPath("$.email").value("changed@example.test"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        var after = userRepository.findById(user.getId()).orElseThrow();
        assertThat(after.getCreatedAt()).isEqualTo(before.getCreatedAt());
        assertThat(after.getUpdatedAt()).isAfterOrEqualTo(before.getUpdatedAt());
        assertThat(after.getPasswordHash()).isEqualTo(before.getPasswordHash());
        mvc.perform(put("/api/v1/users/me").contentType("application/json")
                        .content(mapper.writeValueAsString(Map.of("name", "No", "email", "no@example.test",
                                "currentPassword", TEST_PASSWORD, "userId", 999999))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void duplicateProfileEmailAndInvalidProfileReturnSafeErrors() throws Exception {
        createUser("Other", "other@example.test");
        mvc.perform(put("/api/v1/users/me").contentType("application/json")
                        .content(mapper.writeValueAsString(Map.of("name", "Owner", "email", "OTHER@EXAMPLE.TEST",
                                "currentPassword", TEST_PASSWORD))))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/v1/users/me").contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.currentPassword").exists());
        assertThat(userRepository.findById(user.getId()).orElseThrow().getEmail()).isEqualTo("owner@example.test");
    }


    @Test
    void loginAndProfileRejectPasswordsBeyondUtf8ByteLimit() throws Exception {
        String oversized = "\u00e9".repeat(72);
        anonymousMvc.perform(post("/api/v1/auth/login").with(csrf()).contentType("application/json")
                        .content(mapper.writeValueAsString(Map.of("email", user.getEmail(), "password", oversized))))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/v1/users/me").contentType("application/json")
                        .content(mapper.writeValueAsString(Map.of("name", "Owner", "email", user.getEmail(),
                                "currentPassword", oversized))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void profileEmailChangeWorksForNextLoginAndCurrentSession() throws Exception {
        Browser browser = login();
        Browser refreshed = csrfToken(browser.session());
        anonymousMvc.perform(put("/api/v1/users/me").session(refreshed.session())
                        .header("X-CSRF-TOKEN", refreshed.token()).contentType("application/json")
                        .content(mapper.writeValueAsString(Map.of("name", "Owner", "email", "newlogin@example.test",
                                "currentPassword", TEST_PASSWORD))))
                .andExpect(status().isOk());
        anonymousMvc.perform(get("/api/v1/auth/me").session(refreshed.session()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value("newlogin@example.test"));
        anonymousMvc.perform(post("/api/v1/auth/login").with(csrf()).contentType("application/json")
                        .content(mapper.writeValueAsString(Map.of("email", "newlogin@example.test", "password", TEST_PASSWORD))))
                .andExpect(status().isOk());
        anonymousMvc.perform(post("/api/v1/auth/login").with(csrf()).contentType("application/json")
                        .content(mapper.writeValueAsString(Map.of("email", "owner@example.test", "password", TEST_PASSWORD))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void credentialDtosRedactTheirToString() {
        assertThat(new RegisterRequest("Test", "test@example.test", TEST_PASSWORD).toString()).doesNotContain(TEST_PASSWORD);
        assertThat(new LoginRequest("test@example.test", TEST_PASSWORD).toString()).doesNotContain(TEST_PASSWORD);
        assertThat(new ProfileUpdateRequest("Test", "test@example.test", TEST_PASSWORD).toString()).doesNotContain(TEST_PASSWORD);
    }

    @Test
    void corsAllowsOnlyConfiguredOriginAndCredentials() throws Exception {
        anonymousMvc.perform(options("/api/v1/auth/login").header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "Content-Type,X-CSRF-TOKEN"))
                .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
        anonymousMvc.perform(options("/api/v1/auth/login").header("Origin", "https://evil.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden()).andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
}
