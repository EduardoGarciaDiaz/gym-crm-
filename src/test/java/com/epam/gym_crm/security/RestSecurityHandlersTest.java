package com.epam.gym_crm.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;

import static org.assertj.core.api.Assertions.assertThat;

class RestSecurityHandlersTest {

    @Test
    void entryPoint_returns401JsonWithBearerChallenge() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        new RestAuthenticationEntryPoint().commence(
                new MockHttpServletRequest("GET", "/api/v1/trainees/x"), response, new BadCredentialsException("bad"));

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getHeader("WWW-Authenticate")).startsWith("Bearer");
        assertThat(response.getContentType()).startsWith("application/json");
        assertThat(response.getContentAsString())
                .contains("\"status\":401")
                .contains("\"error\":\"Unauthorized\"")
                .contains("\"message\":\"Authentication required\"")
                .contains("\"timestamp\"")
                .contains("\"details\":[]");
    }

    @Test
    void entryPoint_neverRevealsTheReasonOfTheFailure() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        new RestAuthenticationEntryPoint().commence(new MockHttpServletRequest("GET", "/x"), response,
                new BadCredentialsException("signature mismatch, key=secret"));

        assertThat(response.getContentAsString()).doesNotContain("secret").doesNotContain("signature");
    }

    @Test
    void accessDenied_returns403Json() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        new RestAccessDeniedHandler().handle(
                new MockHttpServletRequest("GET", "/api/v1/trainees/x"), response, new AccessDeniedException("no"));

        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getContentAsString()).contains("\"status\":403").contains("\"error\":\"Forbidden\"");
    }

    @Test
    void jsonWriter_escapesQuotesAndControlCharacters() {
        assertThat(JsonErrorWriter.escape("a\"b\\c\nd")).isEqualTo("a\\\"b\\\\c\\nd");
    }
}
