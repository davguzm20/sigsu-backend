package com.sigsu.backend.dashboard.dtos;

public class CalificacionResponsableResponse {

    private final Integer tecnicoId;
    private final String tecnicoNombre;
    private final Long totalCalificaciones;
    private final Double promedio;

    public CalificacionResponsableResponse(Integer tecnicoId, String tecnicoNombre, Long totalCalificaciones,
                                            Double promedio) {
        this.tecnicoId = tecnicoId;
        this.tecnicoNombre = tecnicoNombre;
        this.totalCalificaciones = totalCalificaciones;
        this.promedio = promedio;
    }

    public Integer getTecnicoId() {
        return tecnicoId;
    }

    public String getTecnicoNombre() {
        return tecnicoNombre;
    }

    public Long getTotalCalificaciones() {
        return totalCalificaciones;
    }

    public Double getPromedio() {
        return promedio;
    }
}
