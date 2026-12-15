package com.epam.gym_crm.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import static org.assertj.core.api.Assertions.assertThat;

class CorsConfigurationTest {

    private final SecurityConfig config = new SecurityConfig();

    private CorsConfiguration forApi(String allowedOrigins) {
        CorsConfigurationSource source = config.corsConfigurationSource(allowedOrigins);
        return source.getCorsConfiguration(new MockHttpServletRequest("GET", "/api/v1/trainees/John.Smith"));
    }

    @Test
    void onlyConfiguredOriginsAreAllowed() {
        CorsConfiguration cors = forApi("http://localhost:3000, https://gym.example.com");

        assertThat(cors.checkOrigin("http://localhost:3000")).isEqualTo("http://localhost:3000");
        assertThat(cors.checkOrigin("https://gym.example.com")).isEqualTo("https://gym.example.com");
        assertThat(cors.checkOrigin("https://evil.example.com")).isNull();
    }

    @Test
    void emptyList_allowsNoOrigin() {
        assertThat(forApi("").checkOrigin("http://localhost:3000")).isNull();
    }

    @Test
    void wildcardIsNeverUsedByDefault() {
        assertThat(forApi("http://localhost:3000").getAllowedOrigins()).doesNotContain("*");
    }

    @Test
    void allowsTheApiMethodsAndTheAuthorizationHeader() {
        CorsConfiguration cors = forApi("http://localhost:3000");

        assertThat(cors.checkHttpMethod(org.springframework.http.HttpMethod.PATCH)).isNotEmpty();
        assertThat(cors.checkHttpMethod(org.springframework.http.HttpMethod.DELETE)).isNotEmpty();
        assertThat(cors.checkHeaders(java.util.List.of("Authorization", "Content-Type"))).hasSize(2);
        assertThat(cors.checkHeaders(java.util.List.of("X-Evil"))).isNull();
    }

    @Test
    void credentialsAreNotAllowed_theTokenTravelsInAHeader() {
        assertThat(forApi("http://localhost:3000").getAllowCredentials()).isFalse();
    }

    @Test
    void exposesTransactionIdAndRetryAfter() {
        assertThat(forApi("http://localhost:3000").getExposedHeaders())
                .contains("X-Transaction-Id", "Retry-After");
    }
}
