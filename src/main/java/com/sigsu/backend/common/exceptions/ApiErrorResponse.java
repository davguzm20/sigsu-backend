package com.sigsu.backend.common.exceptions;

import com.sigsu.backend.common.time.Tiempo;
import com.sigsu.backend.observability.correlation.CorrelationId;

import java.time.OffsetDateTime;
import java.util.List;

public class ApiErrorResponse {

    private final OffsetDateTime timestamp;
    private final int status;
    private final String error;
    private final String message;
    private final String path;
    private final String requestId;
    private final List<String> details;

    public ApiErrorResponse(int status, String error, String message, String path, List<String> details) {
        this.timestamp = Tiempo.aLima(Tiempo.ahoraUtc());
        this.status = status;
        this.error = error;
        this.message = message;
        this.path = path;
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

    public String getRequestId() {
        return requestId;
    }

    public List<String> getDetails() {
        return details;
    }
}
