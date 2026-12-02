package com.example.proyecto.dto;

/**
 * Resumen de ocupación de un campus, zona o categoría. Los espacios
 * en mantenimiento se informan aparte y no suman capacidad.
 */
public record ResumenDisponibilidad(

        long total,
        long libres,
        long ocupados,
        long mantenimiento,
        int porcentajeOcupacion,
        boolean saturado

) {
}
