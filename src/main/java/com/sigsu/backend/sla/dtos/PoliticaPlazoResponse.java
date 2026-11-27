package com.sigsu.backend.sla.dtos;

import com.sigsu.backend.sla.entities.PoliticaPlazoEntity;

public class PoliticaPlazoResponse {

    private final Integer prioridadId;
    private final String prioridadNombre;
    private final Integer categoriaId;
    private final String categoriaNombre;
    private final String estado;
    private final Integer horasHabiles;

    public PoliticaPlazoResponse(Integer prioridadId, String prioridadNombre, Integer categoriaId,
                                 String categoriaNombre, String estado, Integer horasHabiles) {
        this.prioridadId = prioridadId;
        this.prioridadNombre = prioridadNombre;
        this.categoriaId = categoriaId;
        this.categoriaNombre = categoriaNombre;
        this.estado = estado;
        this.horasHabiles = horasHabiles;
    }

    public static PoliticaPlazoResponse from(PoliticaPlazoEntity plazo) {
        return new PoliticaPlazoResponse(
                plazo.getPrioridad().getId(),
                plazo.getPrioridad().getNombre(),
                plazo.getCategoria() == null ? null : plazo.getCategoria().getId(),
                plazo.getCategoria() == null ? null : plazo.getCategoria().getNombre(),
                plazo.getEstado().name(),
                plazo.getHorasHabiles());
    }

    public Integer getPrioridadId() {
        return prioridadId;
    }

    public String getPrioridadNombre() {
        return prioridadNombre;
    }

    public Integer getCategoriaId() {
        return categoriaId;
    }

    public String getCategoriaNombre() {
        return categoriaNombre;
    }

    public String getEstado() {
        return estado;
    }

    public Integer getHorasHabiles() {
        return horasHabiles;
    }
}
