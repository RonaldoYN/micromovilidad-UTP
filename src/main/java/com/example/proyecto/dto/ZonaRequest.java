package com.example.proyecto.dto;

import com.example.proyecto.enums.TipoVehiculo;

import jakarta.validation.constraints.*;

public record ZonaRequest(

        @NotNull(message = "Seleccione el campus.")
        Long campusId,

        @NotBlank(message = "Ingrese el nombre de la zona.")
        @Size(max = 100)
        String nombre,

        @NotNull(message = "Seleccione el tipo de vehículo.")
        TipoVehiculo tipoVehiculo

) {
}
