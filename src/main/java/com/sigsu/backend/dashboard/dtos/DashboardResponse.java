package com.sigsu.backend.dashboard.dtos;

import java.util.List;

public class DashboardResponse {

    private final Long total;
    private final Long pendientes;
    private final Long atendidas;
    private final Long vencidas;
    private final Long duplicadas;
    private final Double porcentajeResuelto;
    private final Double tiempoPromedioAtencionHoras;
    private final Double calificacionPromedio;
    private final Long totalCalificaciones;
    private final List<CalificacionResponsableResponse> calificacionPorResponsable;
    private final Long totalAtendidas;
    private final Long totalCalificadas;
    private final Double porcentajeParticipacion;
    private final List<IndicadorResponse> porCategoria;
    private final List<IndicadorResponse> porPrioridad;
    private final List<IndicadorResponse> porResponsable;

    public DashboardResponse(Long total, Long pendientes, Long atendidas, Long vencidas, Long duplicadas,
                             Double porcentajeResuelto, Double tiempoPromedioAtencionHoras,
                             Double calificacionPromedio, Long totalCalificaciones,
                             List<CalificacionResponsableResponse> calificacionPorResponsable, Long totalAtendidas,
                             Long totalCalificadas, Double porcentajeParticipacion,
                             List<IndicadorResponse> porCategoria, List<IndicadorResponse> porPrioridad,
                             List<IndicadorResponse> porResponsable) {
        this.total = total;
        this.pendientes = pendientes;
        this.atendidas = atendidas;
        this.vencidas = vencidas;
        this.duplicadas = duplicadas;
        this.porcentajeResuelto = porcentajeResuelto;
        this.tiempoPromedioAtencionHoras = tiempoPromedioAtencionHoras;
        this.calificacionPromedio = calificacionPromedio;
        this.totalCalificaciones = totalCalificaciones;
        this.calificacionPorResponsable = calificacionPorResponsable;
        this.totalAtendidas = totalAtendidas;
        this.totalCalificadas = totalCalificadas;
        this.porcentajeParticipacion = porcentajeParticipacion;
        this.porCategoria = porCategoria;
        this.porPrioridad = porPrioridad;
        this.porResponsable = porResponsable;
    }

    public Long getTotal() {
        return total;
    }

    public Long getPendientes() {
        return pendientes;
    }

    public Long getAtendidas() {
        return atendidas;
    }

    public Long getVencidas() {
        return vencidas;
    }

    public Long getDuplicadas() {
        return duplicadas;
    }

    public Double getPorcentajeResuelto() {
        return porcentajeResuelto;
    }

    public Double getTiempoPromedioAtencionHoras() {
        return tiempoPromedioAtencionHoras;
    }

    public Double getCalificacionPromedio() {
        return calificacionPromedio;
    }

    public Long getTotalCalificaciones() {
        return totalCalificaciones;
    }

    public List<CalificacionResponsableResponse> getCalificacionPorResponsable() {
        return calificacionPorResponsable;
    }

    public Long getTotalAtendidas() {
        return totalAtendidas;
    }

    public Long getTotalCalificadas() {
        return totalCalificadas;
    }

    public Double getPorcentajeParticipacion() {
        return porcentajeParticipacion;
    }

    public List<IndicadorResponse> getPorCategoria() {
        return porCategoria;
    }

    public List<IndicadorResponse> getPorPrioridad() {
        return porPrioridad;
    }

    public List<IndicadorResponse> getPorResponsable() {
        return porResponsable;
    }
}
