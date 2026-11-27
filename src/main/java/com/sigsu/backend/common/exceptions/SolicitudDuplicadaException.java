package com.sigsu.backend.common.exceptions;

public class SolicitudDuplicadaException extends RuntimeException {

    private final Integer solicitudExistenteId;
    private final String solicitudExistenteCodigo;

    public SolicitudDuplicadaException(String message, Integer solicitudExistenteId, String solicitudExistenteCodigo) {
        super(message);
        this.solicitudExistenteId = solicitudExistenteId;
        this.solicitudExistenteCodigo = solicitudExistenteCodigo;
    }

    public Integer getSolicitudExistenteId() {
        return solicitudExistenteId;
    }

    public String getSolicitudExistenteCodigo() {
        return solicitudExistenteCodigo;
    }
}
