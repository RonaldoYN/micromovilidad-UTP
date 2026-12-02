package com.example.proyecto.dto;

/**
 * Resultado de la búsqueda asistida de garita.
 */
public record ResultadoBusqueda(

        Long vehiculoId,
        String documento,
        String nombre,
        String vehiculo,
        String estado,
        String ticketCodigo

) {
}
