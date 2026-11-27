package com.sigsu.backend.calificaciones.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CerrarRevisionRequest {

    @NotBlank(message = "La causa es obligatoria")
    @Size(max = 250, message = "La causa no puede superar los 250 caracteres")
    private String causa;

    @NotBlank(message = "La acción correctiva o justificación es obligatoria")
    private String accion;

    public CerrarRevisionRequest() {
    }

    public String getCausa() {
        return causa;
    }

    public void setCausa(String causa) {
        this.causa = causa;
    }

    public String getAccion() {
        return accion;
    }

    public void setAccion(String accion) {
        this.accion = accion;
    }
}
