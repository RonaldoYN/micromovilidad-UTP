package com.example.proyecto.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Datos mínimos para registrar un ingreso. El espacio se asigna
 * automáticamente dentro de la zona indicada.
 */
public record IngresoRequest(

        @NotNull(message = "Seleccione el vehículo.")
        Long vehiculoId,

        @NotNull(message = "Seleccione la zona.")
        Long zonaId

) {
}
