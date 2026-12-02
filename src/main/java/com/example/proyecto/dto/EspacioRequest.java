package com.example.proyecto.dto;

import jakarta.validation.constraints.*;

public record EspacioRequest(

        @NotNull(message = "Seleccione la zona.")
        Long zonaId,

        @NotBlank(message = "Ingrese el código del espacio.")
        @Size(max = 30)
        String codigo

) {
}
