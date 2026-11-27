package com.sigsu.backend.sla.dtos;

import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class PoliticaPlazoRequest {

    @NotNull(message = "La prioridad es obligatoria")
    private Integer prioridadId;

    private Integer categoriaId;

    @NotNull(message = "El estado es obligatorio")
    private EstadoSolicitudEnum estado;

    @NotNull(message = "Las horas hábiles son obligatorias")
    @Min(value = 1, message = "Las horas hábiles deben ser mayores que cero")
    private Integer horasHabiles;

    public PoliticaPlazoRequest() {
    }

    public Integer getPrioridadId() {
        return prioridadId;
    }

    public void setPrioridadId(Integer prioridadId) {
        this.prioridadId = prioridadId;
    }

    public Integer getCategoriaId() {
        return categoriaId;
    }

    public void setCategoriaId(Integer categoriaId) {
        this.categoriaId = categoriaId;
    }

    public EstadoSolicitudEnum getEstado() {
        return estado;
    }

    public void setEstado(EstadoSolicitudEnum estado) {
        this.estado = estado;
    }

    public Integer getHorasHabiles() {
        return horasHabiles;
    }

    public void setHorasHabiles(Integer horasHabiles) {
        this.horasHabiles = horasHabiles;
    }
}
