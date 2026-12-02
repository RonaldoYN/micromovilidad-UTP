package com.example.proyecto.dto;

import com.example.proyecto.enums.EstadoTicket;

/**
 * Ticket ya formateado para la vista «Mis tickets».
 */
public record TicketVista(

        String codigoQr,
        String campus,
        String zona,
        String espacio,
        String ingreso,
        String salida,
        String duracion,
        EstadoTicket estado

) {
}
