package com.sigsu.backend.observability.correlation;

import org.slf4j.MDC;

/**
 * Contrato único para correlacionar una petición HTTP con sus logs, métricas y trazas.
 */
public final class CorrelationId {

    public static final String HEADER = "X-Request-Id";
    public static final String MDC_KEY = "requestId";

    private CorrelationId() {
    }

    public static String current() {
        return MDC.get(MDC_KEY);
    }
}
