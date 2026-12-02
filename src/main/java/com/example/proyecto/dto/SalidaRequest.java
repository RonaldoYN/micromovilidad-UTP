package com.example.proyecto.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SalidaRequest(

        @NotBlank(message = "Ingrese o escanee el código del ticket.")
        @Size(max = 120)
        String codigoQr

) {
}
