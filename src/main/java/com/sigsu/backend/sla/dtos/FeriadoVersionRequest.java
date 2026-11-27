package com.sigsu.backend.sla.dtos;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.ArrayList;
import java.util.List;

public class FeriadoVersionRequest {

    @Valid
    @NotEmpty(message = "El calendario debe incluir sus feriados")
    private List<FeriadoItemRequest> feriados = new ArrayList<>();

    public FeriadoVersionRequest() {
    }

    public List<FeriadoItemRequest> getFeriados() {
        return feriados;
    }

    public void setFeriados(List<FeriadoItemRequest> feriados) {
        this.feriados = feriados;
    }
}
