package com.example.proyecto.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record IncidenciaRequest(

        @NotBlank(message = "Describa la incidencia detectada.")
        @Size(max = 500)
        String descripcion

) {
}
