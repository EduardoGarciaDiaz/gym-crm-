package com.epam.gym_crm.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/**
 * Logging del detalle de cada llamada REST: endpoint, petición, estado HTTP y respuesta.
 * Las contraseñas (en el cuerpo o en la query) se enmascaran y el header Authorization nunca se registra.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class RestCallLoggingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RestCallLoggingFilter.class);

    static final int MAX_BODY_LENGTH = 2000;

    private static final Pattern BODY_SECRETS =
            Pattern.compile("(\"(?:password|oldPassword|newPassword|accessToken)\"\\s*:\\s*\")[^\"]*(\")", Pattern.CASE_INSENSITIVE);
    private static final Pattern QUERY_SECRETS =
            Pattern.compile("((?:password|oldPassword|newPassword)=)[^&]*", Pattern.CASE_INSENSITIVE);

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return path.startsWith("/swagger-ui") || path.startsWith("/v3/api-docs")
                || path.startsWith("/actuator");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        ContentCachingRequestWrapper wrappedRequest = new ContentCachingRequestWrapper(request, MAX_BODY_LENGTH);
        ContentCachingResponseWrapper wrappedResponse = new ContentCachingResponseWrapper(response);
        long start = System.currentTimeMillis();

        try {
            chain.doFilter(wrappedRequest, wrappedResponse);
        } finally {
            int status = wrappedResponse.getStatus();
            String message = "REST call {} {} -> status={} ({} ms) request={} response={}";
            Object[] args = {
                    request.getMethod(),
                    describeUri(request),
                    status,
                    System.currentTimeMillis() - start,
                    maskSecrets(toText(wrappedRequest.getContentAsByteArray())),
                    maskSecrets(toText(wrappedResponse.getContentAsByteArray()))
            };
            if (status >= 400) {
                log.warn(message, args);
            } else {
                log.info(message, args);
            }
            wrappedResponse.copyBodyToResponse();
        }
    }

    private static String describeUri(HttpServletRequest request) {
        String query = request.getQueryString();
        return query == null ? request.getRequestURI() : request.getRequestURI() + "?" + maskQuery(query);
    }

    private static String toText(byte[] content) {
        String text = new String(content, StandardCharsets.UTF_8);
        return text.length() > MAX_BODY_LENGTH ? text.substring(0, MAX_BODY_LENGTH) + "...(truncated)" : text;
    }

    static String maskSecrets(String body) {
        return BODY_SECRETS.matcher(body).replaceAll("$1***$2");
    }

    static String maskQuery(String query) {
        return QUERY_SECRETS.matcher(query).replaceAll("$1***");
    }
}
