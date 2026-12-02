package com.example.proyecto.dto;

import com.example.proyecto.enums.TipoVehiculo;

/**
 * Fila de disponibilidad por zona para las vistas de consulta.
 */
public record ZonaDisponibilidad(

        Long id,
        String nombre,
        String campus,
        TipoVehiculo tipo,
        long total,
        long libres,
        long ocupados,
        long mantenimiento,
        int porcentaje

) {
}
