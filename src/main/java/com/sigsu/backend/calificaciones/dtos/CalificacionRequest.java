package com.sigsu.backend.calificaciones.dtos;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CalificacionRequest {

    @NotNull(message = "La nota es obligatoria")
    @Min(value = 1, message = "La nota debe estar entre 1 y 5")
    @Max(value = 5, message = "La nota debe estar entre 1 y 5")
    private Integer nota;

    @Size(max = 500, message = "El comentario no puede superar los 500 caracteres")
    private String comentario;

    public CalificacionRequest() {
    }

    public Integer getNota() {
        return nota;
    }

    public void setNota(Integer nota) {
        this.nota = nota;
    }

    public String getComentario() {
        return comentario;
    }

    public void setComentario(String comentario) {
        this.comentario = comentario;
    }
}
