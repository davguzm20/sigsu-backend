package com.sigsu.backend.reaperturas.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class DecisionReaperturaRequest {

    @NotNull(message = "La decisión es obligatoria")
    private DecisionReaperturaEnum decision;

    @NotBlank(message = "El motivo de la decisión es obligatorio")
    @Size(max = 250, message = "El motivo no puede superar los 250 caracteres")
    private String motivo;

    public DecisionReaperturaRequest() {
    }

    public DecisionReaperturaEnum getDecision() {
        return decision;
    }

    public void setDecision(DecisionReaperturaEnum decision) {
        this.decision = decision;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }
}
