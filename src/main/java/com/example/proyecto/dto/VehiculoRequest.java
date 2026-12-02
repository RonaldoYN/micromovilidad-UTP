package com.example.proyecto.dto;

import com.example.proyecto.enums.TipoVehiculo;

import jakarta.validation.constraints.*;

public record VehiculoRequest(

        @NotNull(message = "Seleccione el tipo de vehículo.")
        TipoVehiculo tipo,

        @NotBlank(message = "Ingrese la serie o placa.")
        @Size(max = 20)
        String seriePlaca,

        @NotBlank(message = "Ingrese la marca.")
        @Size(max = 50)
        String marca,

        @NotBlank(message = "Ingrese el modelo.")
        @Size(max = 50)
        String modelo,

        @NotBlank(message = "Ingrese el color.")
        @Size(max = 30)
        String color

) {
}
