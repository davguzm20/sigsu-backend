package com.sigsu.backend.solicitudes.dtos;

import com.sigsu.backend.solicitudes.entities.TipoSeguimientoEnum;
import jakarta.validation.constraints.NotBlank;

public class CrearSeguimientoRequest {

    @NotBlank(message = "El contenido del comentario es obligatorio")
    private String contenido;

    private TipoSeguimientoEnum tipo;

    public CrearSeguimientoRequest() {
    }

    public String getContenido() {
        return contenido;
    }

    public void setContenido(String contenido) {
        this.contenido = contenido;
    }

    public TipoSeguimientoEnum getTipo() {
        return tipo;
    }

    public void setTipo(TipoSeguimientoEnum tipo) {
        this.tipo = tipo;
    }
}
