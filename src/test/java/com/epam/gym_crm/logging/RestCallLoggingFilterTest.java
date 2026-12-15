package com.epam.gym_crm.logging;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class RestCallLoggingFilterTest {

    private final RestCallLoggingFilter filter = new RestCallLoggingFilter();

    @Test
    void maskSecrets_hidesPasswordsInJsonBodies() {
        String masked = RestCallLoggingFilter.maskSecrets(
                "{\"username\":\"John.Smith\",\"password\":\"abc123\",\"oldPassword\": \"x\",\"newPassword\":\"y\"}");

        assertThat(masked)
                .contains("\"username\":\"John.Smith\"")
                .doesNotContain("abc123")
                .doesNotContain("\"x\"")
                .doesNotContain("\"y\"")
                .contains("\"password\":\"***\"");
    }

    @Test
    void maskSecrets_leavesBodiesWithoutSecretsUntouched() {
        String body = "{\"firstName\":\"John\",\"lastName\":\"Smith\"}";

        assertThat(RestCallLoggingFilter.maskSecrets(body)).isEqualTo(body);
    }

    @Test
    void maskQuery_hidesPasswordParameterOnly() {
        assertThat(RestCallLoggingFilter.maskQuery("username=John.Smith&password=secret&x=1"))
                .isEqualTo("username=John.Smith&password=***&x=1");
    }

    @Test
    void shouldNotFilter_swaggerAndApiDocs() {
        assertThat(filter.shouldNotFilter(new MockHttpServletRequest("GET", "/swagger-ui/index.html"))).isTrue();
        assertThat(filter.shouldNotFilter(new MockHttpServletRequest("GET", "/v3/api-docs"))).isTrue();
        assertThat(filter.shouldNotFilter(new MockHttpServletRequest("GET", "/actuator/prometheus"))).isTrue();
        assertThat(filter.shouldNotFilter(new MockHttpServletRequest("GET", "/api/v1/trainees/x"))).isFalse();
    }

    @Test
    void filter_stillDeliversTheResponseBodyToTheClient() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/trainees");
        request.setContent("{\"firstName\":\"John\"}".getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (req, res) -> {
            req.getInputStream().readAllBytes();
            res.getWriter().write("{\"username\":\"John.Smith\",\"password\":\"abc\"}");
        };

        filter.doFilter(request, response, chain);

        assertThat(response.getContentAsString()).isEqualTo("{\"username\":\"John.Smith\",\"password\":\"abc\"}");
    }

    @Test
    void maskSecrets_hidesTheAccessTokenInResponses() {
        String masked = RestCallLoggingFilter.maskSecrets(
                "{\"username\":\"John.Smith\",\"password\":\"abc\",\"accessToken\":\"eyJhbGciOi.payload.sig\",\"tokenType\":\"Bearer\"}");

        assertThat(masked).doesNotContain("eyJhbGciOi").contains("\"accessToken\":\"***\"").contains("\"tokenType\":\"Bearer\"");
    }
}
