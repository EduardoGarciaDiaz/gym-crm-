package com.epam.gym_crm.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Logging a nivel de transacción: asigna un transactionId a cada petición y lo deja en el MDC, de modo que
 * todos los logs de esa petición (controllers, services...) lo incluyan. Si el cliente (u otro servicio)
 * ya manda el header X-Transaction-Id se reutiliza, y siempre se devuelve en la respuesta para poder
 * propagarlo a otros servicios.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TransactionIdFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Transaction-Id";
    public static final String MDC_KEY = "transactionId";

    private static final Pattern SAFE_ID = Pattern.compile("[A-Za-z0-9._-]{1,64}");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String transactionId = request.getHeader(HEADER);
        // Solo se acepta un id "limpio": evita inyectar saltos de línea o texto arbitrario en los logs.
        if (transactionId == null || !SAFE_ID.matcher(transactionId).matches()) {
            transactionId = UUID.randomUUID().toString();
        }

        MDC.put(MDC_KEY, transactionId);
        response.setHeader(HEADER, transactionId);
        try {
            chain.doFilter(request, response);
        } finally {
            MDC.remove(MDC_KEY);
        }
    }
}
