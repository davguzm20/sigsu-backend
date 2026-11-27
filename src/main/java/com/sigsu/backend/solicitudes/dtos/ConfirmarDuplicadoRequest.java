package com.sigsu.backend.solicitudes.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ConfirmarDuplicadoRequest {

    @NotNull(message = "La solicitud principal es obligatoria")
    private Integer solicitudPrincipalId;

    @NotBlank(message = "El motivo de la duplicidad es obligatorio")
    @Size(max = 250, message = "El motivo no puede superar los 250 caracteres")
    private String motivo;

    public ConfirmarDuplicadoRequest() {
    }

    public Integer getSolicitudPrincipalId() {
        return solicitudPrincipalId;
    }

    public void setSolicitudPrincipalId(Integer solicitudPrincipalId) {
        this.solicitudPrincipalId = solicitudPrincipalId;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }
}
