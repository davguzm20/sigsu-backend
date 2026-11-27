package com.sigsu.backend.sla.entities;

import com.sigsu.backend.auth.entities.UsuarioEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "politicas")
@EntityListeners(AuditingEntityListener.class)
public class PoliticaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @Column(name = "version", nullable = false, unique = true)
    private Integer version;

    @Column(name = "vigente_desde", nullable = false)
    private LocalDateTime vigenteDesde;

    @Column(name = "inicio_manana", nullable = false)
    private LocalTime inicioManana;

    @Column(name = "fin_manana", nullable = false)
    private LocalTime finManana;

    @Column(name = "inicio_tarde", nullable = false)
    private LocalTime inicioTarde;

    @Column(name = "fin_tarde", nullable = false)
    private LocalTime finTarde;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "administrador_id")
    private UsuarioEntity administrador;

    @CreatedDate
    @Column(name = "creado_en", nullable = false, updatable = false)
    private LocalDateTime creadoEn;

    @OneToMany(mappedBy = "politica", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PoliticaPlazoEntity> plazos = new ArrayList<>();

    public Integer getId() {
        return id;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    public LocalDateTime getVigenteDesde() {
        return vigenteDesde;
    }

    public void setVigenteDesde(LocalDateTime vigenteDesde) {
        this.vigenteDesde = vigenteDesde;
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

    public UsuarioEntity getAdministrador() {
        return administrador;
    }

    public void setAdministrador(UsuarioEntity administrador) {
        this.administrador = administrador;
    }

    public LocalDateTime getCreadoEn() {
        return creadoEn;
    }

    public List<PoliticaPlazoEntity> getPlazos() {
        return plazos;
    }

    public void agregarPlazo(PoliticaPlazoEntity plazo) {
        plazo.setPolitica(this);
        plazos.add(plazo);
    }
}
