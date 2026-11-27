package com.sigsu.backend.sla.dtos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class PoliticaRequest {

    @NotNull(message = "El inicio de la mañana es obligatorio")
    private LocalTime inicioManana;

    @NotNull(message = "El fin de la mañana es obligatorio")
    private LocalTime finManana;

    @NotNull(message = "El inicio de la tarde es obligatorio")
    private LocalTime inicioTarde;

    @NotNull(message = "El fin de la tarde es obligatorio")
    private LocalTime finTarde;

    @Valid
    @NotEmpty(message = "La política debe incluir sus plazos")
    private List<PoliticaPlazoRequest> plazos = new ArrayList<>();

    public PoliticaRequest() {
    }

    public LocalTime getInicioManana() {
        return inicioManana;
    }

    public void setInicioManana(LocalTime inicioManana) {
        this.inicioManana = inicioManana;
    }

    public LocalTime getFinManana() {
        return finManana;
    }

    public void setFinManana(LocalTime finManana) {
        this.finManana = finManana;
    }

    public LocalTime getInicioTarde() {
        return inicioTarde;
    }

    public void setInicioTarde(LocalTime inicioTarde) {
        this.inicioTarde = inicioTarde;
    }

    public LocalTime getFinTarde() {
        return finTarde;
    }

    public void setFinTarde(LocalTime finTarde) {
        this.finTarde = finTarde;
    }

    public List<PoliticaPlazoRequest> getPlazos() {
        return plazos;
    }

    public void setPlazos(List<PoliticaPlazoRequest> plazos) {
        this.plazos = plazos;
    }
}
