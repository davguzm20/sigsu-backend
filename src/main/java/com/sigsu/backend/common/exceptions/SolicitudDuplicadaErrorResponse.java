package com.sigsu.backend.common.exceptions;

import com.sigsu.backend.observability.correlation.CorrelationId;

import java.time.OffsetDateTime;
import java.util.List;

public class SolicitudDuplicadaErrorResponse {

    private final OffsetDateTime timestamp;
    private final int status;
    private final String error;
    private final String message;
    private final String path;
    private final String codigo;
    private final Integer solicitudExistenteId;
    private final String solicitudExistenteCodigo;
    private final String requestId;
    private final List<String> details;

    public SolicitudDuplicadaErrorResponse(OffsetDateTime timestamp, int status, String error, String message,
                                           String path, String codigo, Integer solicitudExistenteId,
                                           String solicitudExistenteCodigo, List<String> details) {
        this.timestamp = timestamp;
        this.status = status;
        this.error = error;
        this.message = message;
        this.path = path;
        this.codigo = codigo;
        this.solicitudExistenteId = solicitudExistenteId;
        this.solicitudExistenteCodigo = solicitudExistenteCodigo;
        this.requestId = CorrelationId.current();
        this.details = details;
    }

    public OffsetDateTime getTimestamp() {
        return timestamp;
    }

    public int getStatus() {
        return status;
    }

    public String getError() {
        return error;
    }

    public String getMessage() {
        return message;
    }

    public String getPath() {
        return path;
    }

    public String getCodigo() {
        return codigo;
    }

    public Integer getSolicitudExistenteId() {
        return solicitudExistenteId;
    }

    public String getSolicitudExistenteCodigo() {
        return solicitudExistenteCodigo;
    }

    public String getRequestId() {
        return requestId;
    }

    public List<String> getDetails() {
        return details;
    }
}
