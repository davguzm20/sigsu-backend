package com.sigsu.backend.sla.entities;

import com.sigsu.backend.catalogos.entities.CategoriaEntity;
import com.sigsu.backend.catalogos.entities.PrioridadEntity;
import com.sigsu.backend.solicitudes.entities.EstadoSolicitudEnum;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "politica_plazos")
public class PoliticaPlazoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "politica_id", nullable = false)
    private PoliticaEntity politica;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prioridad_id", nullable = false)
    private PrioridadEntity prioridad;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "categoria_id")
    private CategoriaEntity categoria;

    @Column(name = "categoria_clave", insertable = false, updatable = false)
    private Integer categoriaClave;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 20)
    private EstadoSolicitudEnum estado;

    @Column(name = "horas_habiles", nullable = false)
    private Integer horasHabiles;

    public Integer getId() {
        return id;
    }

    public PoliticaEntity getPolitica() {
        return politica;
    }

    public void setPolitica(PoliticaEntity politica) {
        this.politica = politica;
    }

    public PrioridadEntity getPrioridad() {
        return prioridad;
    }

    public void setPrioridad(PrioridadEntity prioridad) {
        this.prioridad = prioridad;
    }

    public CategoriaEntity getCategoria() {
        return categoria;
    }

    public void setCategoria(CategoriaEntity categoria) {
        this.categoria = categoria;
    }

    public Integer getCategoriaClave() {
        return categoriaClave;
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
