package com.sigsu.backend.observability.correlation;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Propaga un identificador de petición en el encabezado {@code X-Request-Id} y en el MDC.
 *
 * <p>El identificador se reutiliza si el cliente envía uno válido; de lo contrario se genera.
 * También escribe una línea de acceso estructurada al terminar la petición, sin registrar
 * cuerpos ni parámetros sensibles.</p>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RequestCorrelationFilter extends OncePerRequestFilter {

    private static final Logger LOGGER = LoggerFactory.getLogger(RequestCorrelationFilter.class);
    private static final Pattern VALID_REQUEST_ID = Pattern.compile("[A-Za-z0-9._:-]{1,64}");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String requestId = resolveRequestId(request.getHeader(CorrelationId.HEADER));
        MDC.put(CorrelationId.MDC_KEY, requestId);
        response.setHeader(CorrelationId.HEADER, requestId);

        long start = System.nanoTime();
        try {
            filterChain.doFilter(request, response);
        } finally {
            long durationMs = (System.nanoTime() - start) / 1_000_000;
            logAccess(request, response, durationMs);
            MDC.remove(CorrelationId.MDC_KEY);
        }
    }

    private String resolveRequestId(String supplied) {
        if (supplied == null) {
            return UUID.randomUUID().toString();
        }
        String trimmed = supplied.trim();
        return VALID_REQUEST_ID.matcher(trimmed).matches() ? trimmed : UUID.randomUUID().toString();
    }

    private void logAccess(HttpServletRequest request, HttpServletResponse response, long durationMs) {
        String path = request.getRequestURI();
        int status = response.getStatus();

        if (isInfrastructurePath(path)) {
            LOGGER.atDebug()
                    .addKeyValue("httpMethod", request.getMethod())
                    .addKeyValue("httpPath", path)
                    .addKeyValue("httpStatus", status)
                    .addKeyValue("durationMs", durationMs)
                    .log("HTTP request completed");
            return;
        }

        var builder = status >= 400 ? LOGGER.atWarn() : LOGGER.atInfo();
        builder.addKeyValue("httpMethod", request.getMethod())
                .addKeyValue("httpPath", path)
                .addKeyValue("httpStatus", status)
                .addKeyValue("durationMs", durationMs)
                .log("HTTP request completed");
    }

    private boolean isInfrastructurePath(String path) {
        return path.startsWith("/actuator/health")
                || path.equals("/actuator/prometheus")
                || path.equals("/actuator/info");
    }
}
